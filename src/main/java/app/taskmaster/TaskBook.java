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
    private final JComboBox<String> group = new JComboBox<>();
    private final JList<Goal> goals = new JList<>();
    private final JPanel detail = new JPanel(new BorderLayout());
    private final JPanel history = new JPanel();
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
        setBorder(BorderFactory.createEmptyBorder(10,12,12,12));
        JPanel header = transparent(new BorderLayout(8,0));
        JPanel brand = transparent(new BorderLayout(7,0));
        brand.add(new JPanel()
        {
            @Override protected void paintComponent(Graphics graphics)
            {
                graphics.drawImage(ThemeArt.item(22711),0,(getHeight()-32)/2,null);
            }
            @Override public Dimension getPreferredSize() { return new Dimension(36,32); }
        },BorderLayout.WEST);
        JPanel headings = transparent(new BorderLayout(10,0));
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
        tabsRow.setPreferredSize(new Dimension(315,35));
        header.add(tabsRow, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);
        pages.setOpaque(false);
        add(pages, BorderLayout.CENTER);
        pages.add(catalogPage(), "0");
        pages.add(progression, "1");
        pages.add(new Stats(), "2");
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
        top.add(label("Search",GOLD,13), BorderLayout.WEST);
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
                    accent(goal.category),font(10,true));
                Font nameFont = font(13,true);
                String name = goal.title;
                if (g.getFontMetrics(nameFont).stringWidth(name) > getWidth()-25)
                {
                    int n = name.length();
                    while (n>0 && g.getFontMetrics(nameFont).stringWidth(name.substring(0,n)+"…") > getWidth()-25) n--;
                    name = name.substring(0,n)+"…";
                }
                text(g,name,15,39,PAPER,nameFont);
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
        record(Catalog.num(view.completed)+(view.completed == 1 ? " task completed" : " tasks completed"), "Last "+view.history.size()+" shown",GOLD);
        for (Board.Finish f : next.history)
        {
            record(f.title, DATE.format(Instant.ofEpochMilli(f.time))+"    ·    "+f.category+"    ·    "
                +Catalog.num(f.amount)+" "+f.unit,accent(f.category));
        }
        if (next.history.isEmpty()) record("Your first task is waiting", "Finish any active task to start your history.",MINT);
        history.revalidate();
        progression.present(view);
        repaint();
    }

    private void record(String title, String note, Color color)
    {
        JPanel row = new JPanel(new GridLayout(2,1));
        row.setBackground(SURFACE);
        row.setBorder(BorderFactory.createEmptyBorder(6,14,6,14));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE,58));
        JLabel name = label(title,PAPER,14);
        name.setToolTipText(title);
        row.add(name);
        row.add(label(note,color,12));
        history.add(row);
        history.add(Box.createVerticalStrut(5));
    }

    void select(int index)
    {
        selectedTab = index;
        boolean dark = appearance == DisplayStyle.DASHBOARD;
        setBackground(new Color(0x272727));
        title.setForeground(ProgressWindow.ORANGE);
        title.setFont(ThemeArt.font(larger ? 19 : 16, true));
        caption.setFont(ThemeArt.font(larger ? 18 : 16, false));
        caption.setForeground(ProgressWindow.TAN);
        layout.show(pages, Integer.toString(index));
        for (int i = 0; i < tabs.length; i++)
        {
            JButton tab = tabs[i];
            tab.setFont(ThemeArt.font(larger ? 18 : 16, i == index));
            tab.setBorder(BorderFactory.createEmptyBorder(0,2,0,2));
            tab.setBackground(dark ? new Color(i == index ? 0x181818 : 0x363636)
                : new Color(i == index ? 0x30271e : 0x4a4035));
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
            JPanel header = transparent(new GridLayout(2,1));
            header.setBorder(BorderFactory.createEmptyBorder(4,58,4,0));
            header.add(label(g.category.toUpperCase(Locale.ENGLISH),accent(g.category),11));
            header.add(label(TIERS[g.tier],PAPER,15));
            sheet.add(header,BorderLayout.NORTH);
            JPanel body = transparent(new BorderLayout(0,12));
            body.add(copy(g.title,face(21)), BorderLayout.NORTH);
            body.add(copy(g.detail,font(14,false)), BorderLayout.CENTER);
            JScrollPane inner = scroll(body);
            inner.setOpaque(false);
            inner.getViewport().setOpaque(false);
            sheet.add(inner);
            JPanel foot = transparent(new GridLayout(3,1,0,4));
            foot.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1,0,0,0,TRACK),
                BorderFactory.createEmptyBorder(10,0,0,0)));
            foot.add(label(active == null ? "WHEN ASSIGNED" : "ACTIVE TASK",accent(g.category),10));
            foot.add(label(signal(g), PAPER,13));
            foot.add(label(active == null ? "Goal    ·    "+Catalog.num(g.amount)+" "+g.unit : active.counter,PAPER,13));
            sheet.add(foot,BorderLayout.SOUTH);
            detail.add(sheet);
        }
        detail.revalidate();
        detail.repaint();
    }

    private static JTextArea copy(String value, Font font)
    {
        JTextArea a = new JTextArea(value);
        a.setFont(font);
        a.setForeground(PAPER);
        a.setOpaque(false);
        a.setEditable(false);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setBorder(null);
        return a;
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
        Stats() { setBackground(INK); }
        @Override protected void paintComponent(Graphics graphics)
        {
            super.paintComponent(graphics);
            if (view == null) return;
            Graphics2D g = (Graphics2D)graphics.create();
            smooth(g);
            int w = getWidth(), h = getHeight();
            {
                text(g,"Your skills",4,24,PAPER,face(22));
                right(g,"Total "+Catalog.num(view.total)+"     ·     Combat "+view.combat,w-5,23,MINT,font(14,true));
                int i = 0;
                for (Skill skill : Skill.values())
                {
                    if ("OVERALL".equals(skill.name())) continue;
                    int x = (i%4)*w/4, y = 42+(i/4)*(h-42)/6;
                    g.setColor(SURFACE);
                    g.fillRoundRect(x,y,w/4-6,(h-42)/6-6,10,10);
                    text(g,skill.getName(),x+11,y+18,ASH,font(12,true));
                    text(g,view.stat("level:"+skill.name()),x+11,y+42,GOLD,face(20));
                    i++;
                }
            }
            g.dispose();
        }
    }
}
