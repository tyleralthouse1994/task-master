package app.taskmaster;

import java.awt.*;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import net.runelite.api.Skill;
import static app.taskmaster.TrackerArt.*;
import static app.taskmaster.TrackerPanel.*;
import static app.taskmaster.Snapshot.*;

/** A modeless guide. Has no reference to Client, Board or the persisted save. */
final class TaskBook extends JPanel
{
    private static final String ALL = "All categories";
    private static final String ALL_TIERS = "All tiers";
    private static final String POOL = "Current pool";
    private static final String ACTIVE = "Active tasks";
    static final String BLOCKED = "Blocked rolls";
    static final String PAUSED = "Paused tasks";
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM d   HH:mm", Locale.ENGLISH)
        .withZone(ZoneId.systemDefault());
    private final JButton[] tabs = {button("Tasks"), button("Progress"), button("Skills"), button("History"), button("Road")};
    private final CardLayout layout = new CardLayout();
    private final JPanel pages = new JPanel(layout);
    private final JLabel caption = label("", MINT, 12);
    private final JLabel matches = label("", ASH, 12);
    private final JTextField query = new JTextField();
    private final JLabel searchLabel = label("Search",GOLD,13);
    private final JComboBox<String> group = new JComboBox<>();
    private final JComboBox<String> tierFilter = new JComboBox<>();
    private final JList<Goal> goals = new JList<>();
    private final JPanel detail = new JPanel(new BorderLayout());
    private final JPanel history = new JPanel();
    private final JPanel road = transparent(new BorderLayout());
    private final Stats stats = new Stats();
    private final List<Goal> all = new ArrayList<>();
    private TrackerView view;
    private boolean changing;
    private final ProgressWindow progression = new ProgressWindow();
    private final JLabel title = label(DISPLAY_NAME, PAPER, 18);
    private DisplayStyle appearance = DisplayStyle.COLLECTION_LOG;
    private int selectedTab;
    private boolean larger;

    TaskBook()
    {
        super(new BorderLayout(0, 8));
        // The outer bevel occupies up to 20 pixels, including the corners.
        setBorder(BorderFactory.createEmptyBorder(21,22,23,22));
        JPanel header = transparent(new BorderLayout(8,0));
        JPanel brand = transparent(new BorderLayout(7,0));
        brand.add(new JLabel(new ImageIcon(TrackerArt.emblem(30))),BorderLayout.WEST);
        JPanel headings = new JPanel(new BorderLayout(10,0))
        {
            @Override public void doLayout()
            {
                // At minimum window width keep the character and rank visible.
                // The emblem still identifies the plugin in compact mode.
                title.setVisible(title.getPreferredSize().width + caption.getPreferredSize().width + 10 <= getWidth());
                super.doLayout();
            }
        };
        headings.setOpaque(false);
        headings.add(title,BorderLayout.WEST);
        caption.setHorizontalAlignment(SwingConstants.RIGHT);
        headings.add(caption,BorderLayout.CENTER);
        brand.add(headings, BorderLayout.CENTER);
        header.add(brand,BorderLayout.CENTER);
        JPanel tabsRow = transparent(new GridLayout(1,tabs.length,4,0));
        for (int i = 0; i < tabs.length; i++)
        {
            int index = i;
            tabs[i].addActionListener(e -> select(index));
            tabsRow.add(tabs[i]);
        }
        tabs[4].setToolTipText("Road to Grandmaster · Preview remaining requirements for all seven tiers");
        tabsRow.setPreferredSize(new Dimension(361,33));
        header.add(tabsRow, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);
        pages.setOpaque(false);
        add(pages, BorderLayout.CENTER);
        pages.add(catalogPage(), "0");
        pages.add(progression, "1");
        pages.add(stats, "2");
        history.setLayout(new BoxLayout(history, BoxLayout.Y_AXIS));
        history.setBackground(INK);
        pages.add(scroll(history), "3");
        pages.add(road, "4");
        select(1);
    }

    @Override protected void paintComponent(Graphics graphics)
    {
        if (appearance == DisplayStyle.DASHBOARD) super.paintComponent(graphics);
        else ThemeArt.frame((Graphics2D)graphics,0,0,getWidth(),getHeight());
    }

    void appearance(DisplayStyle style, boolean large)
    {
        if (appearance == style && larger == large) return;
        appearance = style;
        larger = large;
        progression.appearance(style,large);
        query.setFont(font(larger ? 16 : 14,false));
        group.setFont(font(larger ? 15 : 13,false));
        tierFilter.setFont(group.getFont());
        searchLabel.setFont(font(larger ? 15 : 13,true));
        matches.setFont(font(larger ? 14 : 12,true));
        goals.setFixedCellHeight(larger ? 59 : 52);
        select(selectedTab);
        if (view != null) present(view);
        revalidate();
        repaint();
    }

    private static JPanel transparent(LayoutManager layout)
    {
        JPanel p = new JPanel(layout);
        p.setOpaque(false);
        return p;
    }

    private static JLabel label(String title, Color color, int size)
    {
        JLabel b = new JLabel(title);
        b.setForeground(color);
        b.setFont(font(size, true));
        return b;
    }

    private static JScrollPane scroll(Component body)
    {
        JScrollPane sp = new JScrollPane(body);
        sp.setBorder(null);
        sp.getViewport().setBackground(INK);
        sp.getVerticalScrollBar().setUnitIncrement(24);
        sp.getVerticalScrollBar().setPreferredSize(new Dimension(8,0));
        sp.getVerticalScrollBar().setUI(new javax.swing.plaf.basic.BasicScrollBarUI()
        {
            @Override protected void configureScrollBarColors() { trackColor = INK; thumbColor = TRACK; }
            @Override protected JButton createIncreaseButton(int i) { return blank(); }
            @Override protected JButton createDecreaseButton(int i) { return blank(); }
            private JButton blank()
            {
                JButton b = new JButton();
                b.setPreferredSize(new Dimension(0,0));
                return b;
            }
        });
        sp.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        return sp;
    }

    private JPanel catalogPage()
    {
        JPanel main = transparent(new BorderLayout(0,12));
        JPanel top = transparent(new BorderLayout(10,0));
        top.add(searchLabel, BorderLayout.WEST);
        query.setBackground(SURFACE);
        query.setForeground(PAPER);
        query.setCaretColor(PAPER);
        query.setFont(font(14,false));
        query.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(TRACK),
            BorderFactory.createEmptyBorder(8,10,8,10)));
        query.getAccessibleContext().setAccessibleName("Search tasks");
        query.getDocument().addDocumentListener(new DocumentListener()
        {
            public void insertUpdate(DocumentEvent e) { update(true); }
            public void removeUpdate(DocumentEvent e) { update(true); }
            public void changedUpdate(DocumentEvent e) { update(true); }
        });
        group.getAccessibleContext().setAccessibleName("Category");
        group.setPreferredSize(new Dimension(175,34));
        group.setFont(font(13,false));
        group.addActionListener(e -> update(true));
        top.add(query, BorderLayout.CENTER);
        tierFilter.getAccessibleContext().setAccessibleName("Task tier");
        tierFilter.setToolTipText("Browse every tier or show tasks available to your character now.");
        tierFilter.setFont(group.getFont());
        tierFilter.addItem(ALL_TIERS);
        for (int i=1; i<TIERS.length; i++) tierFilter.addItem(TIERS[i]);
        tierFilter.addItem(POOL);
        tierFilter.addItem(ACTIVE);
        tierFilter.addItem(BLOCKED);
        tierFilter.addItem(PAUSED);
        tierFilter.addActionListener(e -> update(true));
        JPanel filters = transparent(new BorderLayout(6,0));
        tierFilter.setPreferredSize(new Dimension(144,34));
        filters.add(tierFilter,BorderLayout.WEST);
        filters.add(group,BorderLayout.CENTER);
        top.add(filters, BorderLayout.EAST);
        main.add(top, BorderLayout.NORTH);
        main.add(matches, BorderLayout.SOUTH);
        goals.setBackground(SURFACE);
        goals.setFixedCellHeight(52);
        goals.setFixedCellWidth(1);
        goals.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        goals.setCellRenderer((list,goal,i,selected,focus) -> new JPanel()
        {
            @Override protected void paintComponent(Graphics graphics)
            {
                Graphics2D g = (Graphics2D) graphics.create();
                smooth(g);
                g.setColor(selected ? TRACK : (i % 2 == 0 ? SURFACE : new Color(0x202328)));
                g.fillRect(0,0,getWidth(),getHeight());
                if (selected)
                {
                    g.setColor(GOLD);
                    g.fillRect(0,0,4,getHeight());
                }
                boolean done = view.tasks.done(goal);
                String info = goal.category.toUpperCase(Locale.ENGLISH)+"  ·  "+TIERS[goal.tier];
                Font small = font(larger ? 12 : 10,true);
                int limit = getWidth() - (done ? 46 : 26);
                if (g.getFontMetrics(small).stringWidth(info) > limit) small = font(10,true);
                text(g,info,15,18,done ? MINT : accent(goal.category),small);
                if (done)
                {
                    g.setColor(MINT);
                    g.setStroke(new BasicStroke(2f));
                    g.drawLine(getWidth()-24,13,getWidth()-20,17);
                    g.drawLine(getWidth()-20,17,getWidth()-13,9);
                }
                Font nameFont = font(larger ? 15 : 13,true);
                String name = goal.title;
                if (g.getFontMetrics(nameFont).stringWidth(name) > getWidth()-25)
                {
                    int n = name.length();
                    while (n>0 && g.getFontMetrics(nameFont).stringWidth(name.substring(0,n)+"…") > getWidth()-25) n--;
                    name = name.substring(0,n)+"…";
                }
                text(g,name,15,larger ? 44 : 39,done ? MINT : PAPER,nameFont);
                g.dispose();
            }
        });
        goals.addListSelectionListener(e -> { if (!e.getValueIsAdjusting() && !changing) explain(); });
        JPanel columns = transparent(new GridLayout(1,2,14,0));
        columns.add(scroll(goals));
        detail.setBackground(INK);
        columns.add(detail);
        main.add(columns);
        return main;
    }

    void present(TrackerView next)
    {
        view = next;
        caption.setText(next.name+"   ·   "+TIERS[next.tier]);
        caption.setToolTipText(caption.getText());
        changing = true;
        String selected = (String) group.getSelectedItem();
        group.removeAllItems();
        group.addItem(ALL);
        java.util.Set<String> categories = new java.util.TreeSet<>(next.groups.keySet());
        for (Goal g : next.tasks.goals) categories.add(g.category);
        next.active.forEach(c -> categories.add(c.goal.category));
        next.paused.keySet().forEach(g -> categories.add(g.category));
        next.blocked.keySet().forEach(g -> categories.add(g.category));
        categories.forEach(group::addItem);
        if (selected != null && categories.contains(selected)) group.setSelectedItem(selected);
        changing = false;
        update(false);
        history.removeAll();
        JPanel totals = transparent(new GridLayout(1, 3, 5, 0));
        totals.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));
        totals.add(statistic("Rolls", view.rolls));
        totals.add(statistic("Completed", view.rollsCompleted));
        totals.add(statistic("Rerolls", view.rerolls));
        history.add(totals);
        history.add(Box.createVerticalStrut(5));
        String best = next.counts.entrySet().stream()
            .sorted(java.util.Map.Entry.<String,Integer>comparingByValue().reversed()
                .thenComparing(java.util.Map.Entry.comparingByKey()))
            .limit(3).map(e -> e.getKey() + " " + Catalog.num(e.getValue()))
            .collect(java.util.stream.Collectors.joining("   ·   "));
        record("Current streak    " + Catalog.num(view.streak) + "      Best    " + Catalog.num(view.bestStreak),
            best.isEmpty() ? "Complete tasks without rerolling to build your streak." : "Top categories   ·   " + best, MINT, null);
        record("Recent accomplishments" + (view.history.isEmpty() ? "" : "   ·   Last " + Math.min(10, view.history.size())),
            "Account goals completed    " + view.tasks.fraction(), GOLD, null);
        int index = 0;
        for (Board.Finish f : next.history)
        {
            if (index++ == 10) record("Earlier rolls", "Up to four additional saved completions", ASH, null);
            record(f.title, (f.sandbox == 0 ? "" : "Sandbox · " + TIERS[f.sandbox] + "   ·   ") + DATE.format(Instant.ofEpochMilli(f.time))+"    ·    "+f.category+"    ·    "
                +Catalog.num(f.amount)+" "+f.unit,accent(f.category),f);
        }
        if (next.history.isEmpty()) record("No rolls recorded yet", "Existing progress already counts in Tasks.",MINT,null);
        history.revalidate();
        stats.present(next);
        progression.present(view);
        road.removeAll();
        road.add(progression.road(() -> select(1)));
        road.revalidate();
        repaint();
    }

    private JPanel statistic(String title, int value)
    {
        JPanel card = new JPanel(new GridLayout(2, 1));
        card.setBackground(SURFACE);
        card.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
        card.add(label(title, ASH, larger ? 14 : 12));
        card.add(label(Catalog.num(value), GOLD, larger ? 20 : 18));
        return card;
    }

    private void record(String title, String note, Color color, Board.Finish finish)
    {
        JPanel row = new JPanel(new BorderLayout(8,0));
        row.setBackground(SURFACE);
        row.setBorder(BorderFactory.createEmptyBorder(6,14,6,14));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE,larger ? 68 : 58));
        JLabel name = label(title,PAPER,larger ? 16 : 14);
        name.setToolTipText(title);
        JPanel lines = transparent(new GridLayout(2,1));
        lines.add(name);
        JLabel summary = label(note,color,larger ? 14 : 12);
        summary.setToolTipText(note);
        lines.add(summary);
        row.add(lines);
        if (finish != null) row.add(wiki(title, () -> Wiki.history(finish)),BorderLayout.EAST);
        history.add(row);
        history.add(Box.createVerticalStrut(5));
    }

    private JButton wiki(String topic, Runnable action)
    {
        JButton wiki = button("Wiki");
        wiki.setOpaque(false);
        wiki.setContentAreaFilled(false);
        wiki.setForeground(GOLD);
        wiki.setFont(font(larger ? 15 : 13, true));
        wiki.setBorder(BorderFactory.createEmptyBorder(0,4,0,4));
        wiki.setToolTipText("Open the OSRS Wiki for " + topic);
        wiki.addActionListener(e -> action.run());
        return wiki;
    }

    void select(int index)
    {
        selectedTab = index;
        setBackground(new Color(0x272727));
        title.setForeground(ProgressWindow.ORANGE);
        title.setFont(ThemeArt.font(larger ? 19 : 16, true,larger));
        caption.setFont(ThemeArt.font(larger ? 18 : 16, false,larger));
        caption.setForeground(ProgressWindow.TAN);
        layout.show(pages, Integer.toString(index));
        for (int i = 0; i < tabs.length; i++)
        {
            JButton tab = tabs[i];
            Font face = ThemeArt.font(larger ? 18 : 16, i == index,larger);
            if (tab.getFontMetrics(face).stringWidth(tab.getText()) > 67) face = font(13,i==index);
            tab.setFont(face);
            tab.setOpaque(false);
            tab.setContentAreaFilled(false);
            tab.setBorder(i == index
                ? BorderFactory.createMatteBorder(0,0,2,0,ProgressWindow.ORANGE)
                : BorderFactory.createEmptyBorder(0,0,2,0));
            tab.setForeground(i == index ? ProgressWindow.ORANGE : PAPER);
        }
    }

    void filter(String term) { query.setText(term); }
    void tier(String tier) { tierFilter.setSelectedItem(tier); }
    void category(String category) { group.setSelectedItem(category); }
    int results() { return goals.getModel().getSize(); }

    void showRolls(String filter)
    {
        tier(filter);
        category(ALL);
        filter("");
        select(0);
    }

    private void update(boolean reset)
    {
        if (changing || view == null) return;
        Goal last = goals.getSelectedValue();
        String category = (String)group.getSelectedItem();
        String search = query.getText().trim().toLowerCase(Locale.ENGLISH);
        int rank = tierFilter.getSelectedIndex();
        boolean pool = POOL.equals(tierFilter.getSelectedItem());
        boolean blocked = BLOCKED.equals(tierFilter.getSelectedItem());
        boolean paused = PAUSED.equals(tierFilter.getSelectedItem());
        boolean active = ACTIVE.equals(tierFilter.getSelectedItem());
        all.clear();
        if (pool || blocked || paused || active)
        {
            if (pool) view.groups.values().forEach(all::addAll);
            else if (blocked) all.addAll(view.blocked.keySet());
            else if (paused) all.addAll(view.paused.keySet());
            else view.active.forEach(c -> all.add(c.goal));
            all.sort(Comparator.comparing(g -> g.title));
        }
        else for (Goal g : view.tasks.goals)
        {
            if (rank > 0 && g.tier != rank) continue;
            if (view.hideCompleted && view.tasks.done(g)) continue;
            all.add(g);
        }
        List<Goal> list = new ArrayList<>();
        int index = 0;
        for (Goal g : all)
        {
            if (!ALL.equals(category) && !g.category.equals(category)) continue;
            if (!search.isEmpty() && !(g.title+" "+g.detail+" "+g.category+" "+TIERS[g.tier]+" "+(g.key.startsWith("ca:task:") ? "Combat Achievements " : "")+g.id)
                .toLowerCase(Locale.ENGLISH).contains(search)) continue;
            if (!reset && last != null && g.id.equals(last.id)) index = list.size();
            list.add(g);
        }
        changing = true;
        goals.setListData(list.toArray(new Goal[0]));
        if (!list.isEmpty()) goals.setSelectedIndex(index);
        changing = false;
        if (reset && !list.isEmpty()) goals.ensureIndexIsVisible(0);
        String scope = pool ? " rollable" : blocked ? " blocked" : paused ? " paused" : active ? " active"
            : view.hideCompleted ? " unfinished" : " tasks";
        matches.setText(Catalog.num(results())+" of "+Catalog.num(all.size())+scope
            +"   ·   Completed "+view.tasks.fraction()+"   ·   Wilderness "+(view.risk ? "on" : "off")
            +"   ·   "+(view.members ? "Members" : "Free world"));
        matches.setToolTipText("Completed counts distinct account goals across all tiers. History records rolls. "
            + "Change Hide completed in Task Master settings.");
        explain();
    }

    private static String signal(Goal g)
    {
        if (g.key.startsWith("log:") || g.key.startsWith("item:")) return "New Collection Log slots";
        if (g.key.startsWith("ca:task:")) return "Combat Achievement";
        if (g.key.equals("ca:points")) return "Combat Achievement points";
        if (g.key.startsWith("diary:")) return "Regional diary completion";
        if (g.key.startsWith("quest:")) return "Quest journal";
        if (g.key.startsWith("level:")) return "Base skill level";
        if (g.key.startsWith("kc:")) return g.key.equals("kc:lms") ? "LMS scoreboard" : "Clears in this mode";
        return "Character progress";
    }

    private void explain()
    {
        explainGoal(goals.getSelectedValue());
    }

    private void explainGoal(Goal selected)
    {
        detail.removeAll();
        boolean indexed = selected != null && tierFilter.getSelectedIndex() < TIERS.length;
        // A newly drawn goal can also be the same object in Blocked rolls.
        // Use the selected page to distinguish the two views of that task.
        boolean paused = PAUSED.equals(tierFilter.getSelectedItem());
        boolean blocked = BLOCKED.equals(tierFilter.getSelectedItem());
        TrackerView.Card active = selected == null || indexed || paused || blocked ? null
            : view.active.stream().filter(a -> a.goal.id.equals(selected.id)).findFirst().orElse(null);
        Goal g = active == null ? selected : active.goal;
        if (g == null)
        {
            boolean emptyPool = POOL.equals(tierFilter.getSelectedItem()) && view.eligible == 0;
            if (emptyPool && !view.blocked.isEmpty())
            {
                JButton why = button("0 rollable · View " + view.blocked.size() + " blocked");
                why.addActionListener(e -> showRolls(BLOCKED));
                detail.add(why, BorderLayout.NORTH);
            }
            else detail.add(label(emptyPool ? "Check tier and activity access."
                : view.hideCompleted && query.getText().isEmpty()
                ? "No unfinished tasks here." : "No matches. Try another filter.", ASH,13));
        }
        else
        {
            JPanel sheet = new JPanel(new BorderLayout(0,8))
            {
                @Override protected void paintComponent(Graphics graphics)
                {
                    Graphics2D pen = (Graphics2D)graphics.create();
                    smooth(pen);
                    pen.setColor(SURFACE);
                    pen.fillRect(0,0,getWidth(),getHeight());
                    pen.drawImage(ThemeArt.icon(g),20,18,null);
                    pen.dispose();
                }
            };
            sheet.setBorder(BorderFactory.createEmptyBorder(12,16,12,16));
            JPanel header = transparent(new BorderLayout(5,0));
            header.setBorder(BorderFactory.createEmptyBorder(4,44,4,0));
            JPanel summary = transparent(new GridLayout(2,1));
            JLabel kind = label(g.category.toUpperCase(Locale.ENGLISH),accent(g.category),larger ? 12 : 11);
            kind.setToolTipText(g.category);
            summary.add(kind);
            summary.add(label(TIERS[g.tier],PAPER,larger ? 16 : 15));
            header.add(summary);
            header.add(wiki(g.title, () -> Wiki.open(g)),BorderLayout.EAST);
            sheet.add(header,BorderLayout.NORTH);
            String reason = indexed ? view.readiness.get(g) : paused ? view.paused.get(g)
                : blocked ? view.blocked.get(g) : null;
            JScrollPane inner = scroll(description(g, reason));
            inner.setOpaque(false);
            inner.getViewport().setOpaque(false);
            sheet.add(inner);
            JPanel foot = transparent(new GridLayout(indexed || paused || blocked ? 2 : 3,1,0,3));
            foot.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1,0,0,0,TRACK),
                BorderFactory.createEmptyBorder(10,0,0,0)));
            boolean done = indexed && view.tasks.done(g);
            String status = done ? "COMPLETED" : indexed ? "ACCOUNT PROGRESS"
                : paused ? "PAUSED" : blocked ? "BLOCKED" : active == null ? "WHEN ASSIGNED" : "ACTIVE TASK";
            foot.add(label(status,done ? MINT : accent(g.category),larger ? 12 : 10));
            if (!indexed && !paused && !blocked) foot.add(label(signal(g), PAPER,larger ? 15 : 13));
            String progress = indexed ? view.tasks.progress(g) : active == null
                ? "Goal    ·    "+Catalog.num(g.amount)+" "+g.unit : active.counter;
            foot.add(label(progress,done ? MINT : PAPER,larger ? 15 : 13));
            sheet.add(foot,BorderLayout.SOUTH);
            detail.add(sheet);
        }
        detail.revalidate();
        detail.repaint();
    }

    // A text pane tracks the viewport width, keeping the description
    // readable when large text or a narrow window needs an extra line.
    private JTextPane description(Goal goal, String reason)
    {
        JTextPane text = new JTextPane();
        text.setEditable(false);
        text.setOpaque(false);
        text.setBorder(BorderFactory.createEmptyBorder(0,0,0,4));
        text.setFont(font(larger ? 16 : 14,false));
        text.setForeground(PAPER);
        text.setText(goal.title + (reason == null ? "\n\n" : "\n" + reason + "\n\n") + goal.detail);
        text.setToolTipText(reason);
        javax.swing.text.SimpleAttributeSet titleStyle = new javax.swing.text.SimpleAttributeSet();
        javax.swing.text.StyleConstants.setFontSize(titleStyle, larger ? 21 : 19);
        javax.swing.text.StyleConstants.setBold(titleStyle, true);
        text.getStyledDocument().setCharacterAttributes(0,goal.title.length(),titleStyle,false);
        text.setCaretPosition(0);
        return text;
    }

    void inspect(int tier) { progression.inspect(tier); }

    void inspect(Goal goal)
    {
        if (view == null || goal == null) return;
        if (progression.inspect(goal))
        {
            select(1);
            return;
        }
        showRolls(ACTIVE);
        for (int i=0; i<results(); i++)
        {
            if (goals.getModel().getElementAt(i).id.equals(goal.id))
            {
                goals.setSelectedIndex(i);
                goals.ensureIndexIsVisible(i);
                return;
            }
        }
        // A retained task can outlive its original eligible pool.
        goals.clearSelection();
        explainGoal(goal);
    }

    private final class Stats extends JPanel
    {
        Stats()
        {
            super(new BorderLayout(0,10));
            setBackground(INK);
            setBorder(BorderFactory.createEmptyBorder(8,10,10,10));
        }

        private TrackerView previous;
        private boolean large;

        void present(TrackerView next)
        {
            if (previous != null && next.stats.equals(previous.stats) && next.total == previous.total
                && next.combat == previous.combat && next.hideCompleted == previous.hideCompleted && larger == large)
                return;
            previous = next;
            large = larger;
            removeAll();
            JPanel top = transparent(new BorderLayout());
            top.add(label("Your skills",PAPER,larger ? 22 : 20));
            top.add(label("Total "+Catalog.num(next.total)+"     ·     Combat "+next.combat,MINT,
                larger ? 16 : 14),BorderLayout.EAST);
            add(top,BorderLayout.NORTH);
            JPanel cards = transparent(new GridLayout(6,4,6,6));
            for (Skill skill : SKILLS)
            {
                String key = "level:"+skill.name();
                if (next.hideCompleted && next.stats.getOrDefault(key,-1) >= 99) continue;
                String name = skill.getName();
                JButton card = button("");
                card.setName(name);
                card.setBackground(SURFACE);
                card.setLayout(new GridLayout(2,1));
                card.setBorder(BorderFactory.createEmptyBorder(2,8,2,8));
                card.getAccessibleContext().setAccessibleName(name);
                card.add(label(name,ASH,larger ? 14 : 12));
                card.add(label(next.stat(key),GOLD,larger ? 18 : 16));
                card.addActionListener(e -> Wiki.skill(name));
                card.setToolTipText("Open the OSRS Wiki for " + name);
                cards.add(card);
            }
            if (cards.getComponentCount() == 0) add(label("All skills at level 99",MINT,16));
            else
            {
                // Keep the normal four-column spacing even when maxed skills are hidden.
                while (cards.getComponentCount() < SKILLS.size()) cards.add(Box.createGlue());
                add(cards);
            }
            revalidate();
            repaint();
        }
    }
}
