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
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM d   HH:mm", Locale.ENGLISH)
        .withZone(ZoneId.systemDefault());
    private final JButton[] tabs = {button("Tasks"), button("Progress"), button("Skills"), button("History")};
    private final CardLayout layout = new CardLayout();
    private final JPanel pages = new JPanel(layout);
    private final JLabel caption = label("", MINT, 12);
    private final JLabel matches = label("", ASH, 12);
    private final JTextField query = new JTextField();
    private final JLabel searchLabel = label("Search",GOLD,13);
    private final JComboBox<String> group = new JComboBox<>();
    private final JList<Goal> goals = new JList<>();
    private final JPanel detail = new JPanel(new BorderLayout());
    private final JPanel history = new JPanel();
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
        JPanel tabsRow = transparent(new GridLayout(1,4,4,0));
        for (int i = 0; i < tabs.length; i++)
        {
            int index = i;
            tabs[i].addActionListener(e -> select(index));
            tabsRow.add(tabs[i]);
        }
        tabsRow.setPreferredSize(new Dimension(305,33));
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
        query.getAccessibleContext().setAccessibleName("Search eligible tasks");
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
        top.add(group, BorderLayout.EAST);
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
                text(g,goal.category.toUpperCase(Locale.ENGLISH)+"    ·    "+TIERS[goal.tier],15,18,
                    accent(goal.category),font(larger ? 12 : 10,true));
                Font nameFont = font(larger ? 15 : 13,true);
                String name = goal.title;
                if (g.getFontMetrics(nameFont).stringWidth(name) > getWidth()-25)
                {
                    int n = name.length();
                    while (n>0 && g.getFontMetrics(nameFont).stringWidth(name.substring(0,n)+"…") > getWidth()-25) n--;
                    name = name.substring(0,n)+"…";
                }
                text(g,name,15,larger ? 44 : 39,PAPER,nameFont);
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
        next.groups.keySet().stream().sorted().forEach(group::addItem);
        if (next.groups.containsKey(selected)) group.setSelectedItem(selected);
        all.clear();
        next.groups.values().forEach(all::addAll);
        all.sort(Comparator.comparingInt((Goal g) -> g.tier).reversed().thenComparing(g -> g.title));
        changing = false;
        update(false);
        history.removeAll();
        record(Catalog.num(view.completed)+(view.completed == 1 ? " task completed" : " tasks completed"), "Last "+view.history.size()+" shown",GOLD,null);
        for (Board.Finish f : next.history)
        {
            record(f.title, DATE.format(Instant.ofEpochMilli(f.time))+"    ·    "+f.category+"    ·    "
                +Catalog.num(f.amount)+" "+f.unit,accent(f.category),f);
        }
        if (next.history.isEmpty()) record("Your first task is waiting", "Finish any active task to start your history.",MINT,null);
        history.revalidate();
        stats.present(next);
        progression.present(view);
        repaint();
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
        lines.add(label(note,color,larger ? 14 : 12));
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
            if (tab.getFontMetrics(face).stringWidth(tab.getText()) > 71) face = font(14,i==index);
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
    void category(String category) { group.setSelectedItem(category); }
    int results() { return goals.getModel().getSize(); }

    private void update(boolean reset)
    {
        if (changing || view == null) return;
        Goal last = goals.getSelectedValue();
        String category = (String)group.getSelectedItem();
        String search = query.getText().trim().toLowerCase(Locale.ENGLISH);
        List<Goal> list = new ArrayList<>();
        int index = 0;
        for (Goal g : all)
        {
            if (!ALL.equals(category) && !g.category.equals(category)) continue;
            if (!search.isEmpty() && !(g.title+" "+g.detail+" "+g.category+" "+TIERS[g.tier]+" "+g.id)
                .toLowerCase(Locale.ENGLISH).contains(search)) continue;
            if (!reset && last != null && g.id.equals(last.id)) index = list.size();
            list.add(g);
        }
        changing = true;
        goals.setListData(list.toArray(new Goal[0]));
        if (!list.isEmpty()) goals.setSelectedIndex(index);
        changing = false;
        if (reset && !list.isEmpty()) goals.ensureIndexIsVisible(0);
        matches.setText(Catalog.num(results())+" of "+Catalog.num(all.size())+" eligible tasks     ·     "
            +"Wilderness "+(view.risk ? "on" : "off")+"     ·     "+(view.members ? "Members" : "Free world"));
        explain();
    }

    private static String signal(Goal g)
    {
        if (g.key.startsWith("log:") || g.key.startsWith("item:")) return "New Collection Log slots";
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
        TrackerView.Card active = selected == null ? null : view.active.stream().filter(a -> a.goal.id.equals(selected.id)).findFirst().orElse(null);
        Goal g = active == null ? selected : active.goal;
        if (g == null)
        {
            detail.add(label("No matches. Try a shorter search.", ASH,13));
        }
        else
        {
            JPanel sheet = new JPanel(new BorderLayout(0,12))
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
            sheet.setBorder(BorderFactory.createEmptyBorder(16,20,18,20));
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
            JScrollPane inner = scroll(description(g));
            inner.setOpaque(false);
            inner.getViewport().setOpaque(false);
            sheet.add(inner);
            JPanel foot = transparent(new GridLayout(3,1,0,4));
            foot.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1,0,0,0,TRACK),
                BorderFactory.createEmptyBorder(10,0,0,0)));
            foot.add(label(active == null ? "WHEN ASSIGNED" : "ACTIVE TASK",accent(g.category),larger ? 12 : 10));
            foot.add(label(signal(g), PAPER,larger ? 15 : 13));
            foot.add(label(active == null ? "Goal    ·    "+Catalog.num(g.amount)+" "+g.unit : active.counter,PAPER,larger ? 15 : 13));
            sheet.add(foot,BorderLayout.SOUTH);
            detail.add(sheet);
        }
        detail.revalidate();
        detail.repaint();
    }

    // A text pane tracks the viewport width, keeping the description
    // readable when large text or a narrow window needs an extra line.
    private JTextPane description(Goal goal)
    {
        JTextPane text = new JTextPane();
        text.setEditable(false);
        text.setOpaque(false);
        text.setBorder(BorderFactory.createEmptyBorder(0,0,0,4));
        text.setFont(font(larger ? 16 : 14,false));
        text.setForeground(PAPER);
        text.setText(goal.title + "\n\n" + goal.detail);
        javax.swing.text.SimpleAttributeSet titleStyle = new javax.swing.text.SimpleAttributeSet();
        javax.swing.text.StyleConstants.setFontSize(titleStyle, larger ? 23 : 21);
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
        category(ALL);
        filter("");
        select(0);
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
