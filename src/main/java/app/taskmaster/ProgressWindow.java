package app.taskmaster;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.swing.*;

import static app.taskmaster.Snapshot.TIERS;

/** Three presentations of the same tier checks. No client reads or writes on the EDT. */
final class ProgressWindow extends JPanel
{
    static final Color ORANGE = new Color(0xff981f), TAN = new Color(0xe6d3aa);
    private static final Color DONE = new Color(0x45ef41);
    private static final String CHARACTER = "Character";
    private DisplayStyle style = DisplayStyle.COLLECTION_LOG;
    private boolean large, unfinished, missing, detail, drill;
    private String category, selected, source;
    private TrackerView view;
    private int tier;
    private final Map<String,List<Progress.Check>> groups = new LinkedHashMap<>();
    private JScrollPane indexScroll, contentScroll;

    ProgressWindow()
    {
        super(new BorderLayout(0,7));
        setOpaque(false);
    }

    void appearance(DisplayStyle next, boolean larger)
    {
        boolean change = style != next;
        style = next;
        large = larger;
        if (change) reset();
        rebuild(!change);
    }

    void present(TrackerView next)
    {
        boolean newPlayer = view == null || view.tier != next.tier || !view.name.equals(next.name);
        boolean changed = newPlayer || view.logSynced != next.logSynced || !view.logged.equals(next.logged)
            || !view.guidance.equals(next.guidance);
        if (!changed)
        {
            List<Progress.Check> before = view.ranks[tier].checks;
            List<Progress.Check> after = next.ranks[tier].checks;
            changed = before.size() != after.size();
            for (int i=0; !changed && i<before.size(); i++)
            {
                Progress.Check a = before.get(i), b = after.get(i);
                changed = a.have != b.have || a.need != b.need;
            }
        }
        view = next;
        if (newPlayer) inspect(next.tier);
        else if (changed) rebuild(true);
    }

    void inspect(int requested)
    {
        if (view == null || requested < 1 || requested >= TIERS.length) return;
        tier = requested;
        reset();
        rebuild(false);
    }

    private void reset()
    {
        source = null;
        unfinished = missing = detail = drill = false;
        category = style == DisplayStyle.DIARY ? "Bosses" : "Clues";
        selected = style == DisplayStyle.DIARY ? "Barrows" : "Hard clues";
    }

    boolean inspect(Goal goal)
    {
        Page owner = Page.OWNER.get(goal.key);
        if (owner == null && goal.key.startsWith("item:"))
        {
            for (Page p : Page.ALL)
                if (p.category.equals(goal.category) && p.ids.stream().anyMatch(id -> goal.key.equals("item:"+id)))
                {
                    owner = p;
                    break;
                }
        }
        if (owner == null || owner.targets[view.tier] == 0) return false;
        tier = view.tier;
        reset();
        category = owner.category;
        selected = title(owner);
        if (owner.sources.size() > 1)
        {
            for (String name : owner.sources.keySet())
                if (owner.sourceKey(name).equals(goal.key)) source = name;
        }
        drill = detail = true;
        rebuild(false);
        reveal();
        return true;
    }

    private void reveal()
    {
        JScrollPane scroll = indexScroll;
        if (scroll == null) return;
        SwingUtilities.invokeLater(() -> {
            if (scroll != indexScroll) return;
            for (Component c : ((Container)scroll.getViewport().getView()).getComponents())
                if (selected.equals(c.getName()))
                    ((JComponent)c).scrollRectToVisible(new Rectangle(0,0,c.getWidth(),c.getHeight()));
        });
    }

    private static String title(Page p) { return p.name + ("Clues".equals(p.category) ? " clues" : ""); }
    private static String shortName(String k) { return "Miscellaneous".equals(k) ? "Other" : k; }
    private static String pair(int have, int need)
    {
        return (have < 0 ? "?" : Catalog.num(have))+" / "+Catalog.num(need);
    }
    private int count(String kind)
    {
        int n=0;
        for (Progress.Check c : groups.get(kind)) if (c.met()) n++;
        return n;
    }
    private Progress current() { return view.ranks[tier]; }
    private boolean dark() { return style == DisplayStyle.DASHBOARD; }
    private Font face(boolean bold) { return ThemeArt.font(large ? 18 : 16,bold); }

    private void rebuild(boolean preserve)
    {
        if (view == null) return;
        int oldIndex = indexScroll == null ? 0 : indexScroll.getVerticalScrollBar().getValue();
        int oldContent = contentScroll == null ? 0 : contentScroll.getVerticalScrollBar().getValue();
        indexScroll = contentScroll = null;
        removeAll();
        groups.clear();
        for (Progress.Check c : current().checks)
            groups.computeIfAbsent(c.category,k -> new ArrayList<>()).add(c);
        if (!groups.containsKey(category)) category = CHARACTER;
        List<Progress.Check> rows = groups.get(category);
        if (rows.stream().noneMatch(c -> c.title.equals(selected))) selected = rows.get(0).title;
        JPanel top = clear(new BorderLayout(0,6));
        JPanel tiers = clear(new GridLayout(1,7,3,0));
        for (int i=1; i<TIERS.length; i++)
        {
            int rank = i;
            Progress p = view.ranks[i];
            JButton b = tab(TIERS[i],tier == i,p.finished(),() -> inspect(rank));
            b.setToolTipText(TIERS[i]+"   "+pair(p.met,p.checks.size())+" requirements");
            tiers.add(b);
        }
        top.add(tiers,BorderLayout.NORTH);
        add(top,BorderLayout.NORTH);
        if (style == DisplayStyle.COLLECTION_LOG)
        {
            JPanel cats = clear(new GridLayout(1,groups.size(),3,0));
            for (String k : groups.keySet())
                cats.add(tab(shortName(k),k.equals(category),false,() -> choose(k)));
            top.add(cats);
            add(CHARACTER.equals(category) ? requirements() : log());
        }
        else if (dark() && !drill) add(overview());
        else if (detail && !CHARACTER.equals(category)) add(log());
        else if (dark()) add(requirements());
        else
        {
            add(categories(),BorderLayout.WEST);
            add(requirements());
        }
        if (preserve)
        {
            restore(indexScroll,oldIndex);
            restore(contentScroll,oldContent);
        }
        revalidate();
        repaint();
    }

    private static void restore(JScrollPane pane, int value)
    {
        if (pane == null || value == 0) return;
        SwingUtilities.invokeLater(() -> pane.getVerticalScrollBar().setValue(value));
    }

    private void choose(String key)
    {
        source = null;
        category = key;
        drill = true;
        detail = unfinished = missing = false;
        selected = key.equals("Clues") ? "Hard clues" : key.equals("Bosses") ? "Barrows" : "";
        rebuild(false);
        reveal();
    }

    private JPanel categories()
    {
        JPanel box = inset();
        box.setPreferredSize(new Dimension(large ? 216 : 203,1));
        box.add(label("Categories",ORANGE,true),BorderLayout.NORTH);
        JPanel list = clear(new GridLayout(groups.size(),1));
        for (String k : groups.keySet())
        {
            JButton b = row(shortName(k), k.equals(category), () -> choose(k));
            b.add(icon(k,k),BorderLayout.WEST);
            b.add(label(shortName(k),k.equals(category) ? Color.YELLOW : Color.WHITE,false));
            b.add(score(k),BorderLayout.EAST);
            list.add(b);
        }
        box.add(list);
        return box;
    }

    private JPanel requirements()
    {
        JPanel box = inset();
        JPanel head = clear(new BorderLayout(9,0));
        if (dark())
            head.add(tab("Overview",false,false,() -> { drill = false; rebuild(false); }),BorderLayout.WEST);
        head.add(label(category+"    "+pair(count(category),groups.get(category).size()),ORANGE,true));
        head.add(check("Hide completed",unfinished,() -> {
            unfinished = !unfinished;
            rebuild(false);
        }),BorderLayout.EAST);
        box.add(head,BorderLayout.NORTH);
        JPanel list = clear(new GridLayout(0,1,0,1));
        for (Progress.Check c : groups.get(category))
        {
            if (c.met() && unfinished) continue;
            boolean character = CHARACTER.equals(category);
            JButton r = row(c.title,false,character ? null : () -> {
                source = null;
                selected = c.title;
                detail = true;
                missing = false;
                rebuild(false);
                reveal();
            });
            JPanel start = clear(new BorderLayout(5,0));
            start.add(image(() -> ThemeArt.sprite(c.met()?1217:1215),17),BorderLayout.WEST);
            start.add(icon(c.category,c.title));
            r.add(start,BorderLayout.WEST);
            r.add(caption(c.title,c.met()?DONE:Color.WHITE));
            JPanel end = clear(new BorderLayout(7,0));
            end.add(meter(c.have,c.need,null),BorderLayout.WEST);
            end.add(label(c.text(),c.met()?DONE:TAN,false));
            r.add(end,BorderLayout.EAST);
            r.setToolTipText(c.title+"    "+c.text());
            list.add(r);
        }
        if (list.getComponentCount() == 0) list.add(label("All requirements met",DONE,true));
        contentScroll = scroll(list);
        box.add(contentScroll);
        String total = TIERS[tier]+" requirements    "+pair(current().met,current().checks.size());
        JPanel bottom = clear(new BorderLayout(8,0));
        bottom.add(label(total,Color.YELLOW,true),BorderLayout.EAST);
        if (tier == view.tier && !view.complete)
        {
            JLabel hint = label(view.guidance,TAN,false);
            hint.setToolTipText(view.guidance);
            bottom.add(hint);
        }
        box.add(bottom,BorderLayout.SOUTH);
        return box;
    }

    private JPanel log()
    {
        JPanel columns = clear(new BorderLayout(7,0));
        JPanel index = inset();
        index.setPreferredSize(new Dimension(large ? 224 : 210,1));
        JPanel head = clear(new BorderLayout());
        if (style == DisplayStyle.COLLECTION_LOG)
        {
            head.add(label(category,ORANGE,true));
            head.add(score(category),BorderLayout.EAST);
        }
        else head.add(tab("Back to "+shortName(category),false,false,() -> {
            detail = false;
            rebuild(false);
        }));
        index.add(head,BorderLayout.NORTH);
        JPanel list = clear(new GridLayout(0,1,0,1));
        Progress.Check target = null;
        for (Progress.Check c : groups.get(category))
        {
            boolean active = c.title.equals(selected);
            if (active) target = c;
            JButton item = row(c.title,active,() -> {
                int offset = indexScroll.getVerticalScrollBar().getValue();
                source = null;
                selected = c.title;
                missing = false;
                rebuild(false);
                restore(indexScroll,offset);
            });
            item.setPreferredSize(new Dimension(1,large?41:36));
            item.add(caption(c.title,active ? Color.YELLOW : c.met()?DONE:Color.WHITE));
            item.add(label(c.text(),c.met()?DONE:TAN,false),BorderLayout.EAST);
            item.setToolTipText(c.title+"    "+c.text());
            list.add(item);
        }
        indexScroll = scroll(list);
        index.add(indexScroll);
        columns.add(index,BorderLayout.WEST);
        for (Page p : Page.ALL)
        {
            if (p.category.equals(category) && title(p).equals(selected))
            {
                columns.add(grid(p,target));
                break;
            }
        }
        return columns;
    }

    private JPanel grid(Page p, Progress.Check c)
    {
        Set<Integer> ids = tier == 7 ? p.finalIds : p.ids;
        boolean restricted = source != null && p.sources.containsKey(source);
        if (restricted)
        {
            ids = new java.util.LinkedHashSet<>(ids);
            ids.retainAll(p.sources.get(source));
        }
        int total = LogGoals.count(view.logged,ids);
        JPanel box = inset();
        JPanel top = clear(new BorderLayout(7,4));
        top.add(caption(restricted ? source : c.title,ORANGE));
        top.add(label(view.logSynced ? pair(total,ids.size())+" logged" : "Sync needed",Color.YELLOW,false),BorderLayout.EAST);
        top.add(meter(c.have,c.need,TIERS[tier]+(restricted ? " group target   " : " target   ")+c.text()),BorderLayout.SOUTH);
        box.add(top,BorderLayout.NORTH);
        if (!view.logSynced)
        {
            JLabel help = label("<html><body style='width:200px'>" + view.guidance + "</body></html>", TAN, true);
            help.setToolTipText(view.guidance);
            box.add(help);
            return box;
        }
        List<Integer> shown = new ArrayList<>();
        for (int id : ids) if (!missing || !view.logged.contains(id)) shown.add(id);
        if (shown.isEmpty()) box.add(label("All slots logged",DONE,true));
        else
        {
            contentScroll = scroll(new ItemGrid(shown));
            box.add(contentScroll);
        }
        JPanel footer = clear(new GridLayout(2,1,0,2));
        JPanel options = clear(new BorderLayout(5,0));
        options.add(label(missing ? "Showing missing items" : "Bright = logged   /   Dim = missing",TAN,false));
        options.add(check("Missing only",missing,() -> {
            int offset = indexScroll.getVerticalScrollBar().getValue();
            missing = !missing;
            rebuild(false);
            restore(indexScroll,offset);
        }),BorderLayout.EAST);
        footer.add(options);
        JPanel note = clear(new BorderLayout(5,0));
        int left = c.need-c.have;
        JLabel status = label(left <= 0 ? "Requirement met" : total == ids.size() ?
            "Shared slots count once" : "Need "+left+" more for "+TIERS[tier],left <= 0 ? DONE : ORANGE,true);
        status.setToolTipText("Each shared slot can count toward only one tier requirement at a time.");
        if (restricted) note.add(tab("Show full group",false,false,() -> { source = null; rebuild(false); }));
        else note.add(status);
        note.add(label(pair(current().slots,current().required)+" tier slots",TAN,false),BorderLayout.EAST);
        footer.add(note);
        box.add(footer,BorderLayout.SOUTH);
        return box;
    }

    private JPanel overview()
    {
        JPanel dashboard = clear(new BorderLayout(0,11));
        JPanel band = inset();
        band.setPreferredSize(new Dimension(1,70));
        JPanel route = clear(new BorderLayout(8,0));
        route.add(image(() -> tier == 1 ? ThemeArt.item(11849) : ThemeArt.sprite(3392+tier),36),BorderLayout.WEST);
        JPanel heading = clear(new GridLayout(2,1));
        heading.add(label(tier == 7 ? TIERS[tier] : "Road to "+TIERS[tier+1],ORANGE,true));
        int left = current().checks.size()-current().met;
        heading.add(label(left==0 ? "Tier complete" : left+" requirements left",Color.WHITE,false));
        route.add(heading);
        band.add(route,BorderLayout.WEST);
        JPanel totals = clear(new GridLayout(1,2,15,0));
        totals.add(stat("Requirements",current().met,current().checks.size()));
        totals.add(stat("Collection slots",current().slots,current().required));
        band.add(totals);
        dashboard.add(band,BorderLayout.NORTH);

        JPanel pair = clear(new GridLayout(1,2,12,0));
        JPanel stats = inset();
        JPanel cap = clear(new BorderLayout());
        cap.add(label(CHARACTER,ORANGE,true));
        cap.add(score(CHARACTER),BorderLayout.EAST);
        stats.add(cap,BorderLayout.NORTH);
        JPanel character = clear(new GridLayout(groups.get(CHARACTER).size(),1,0,1));
        for (Progress.Check c : groups.get(CHARACTER))
        {
            JPanel row = clear(new BorderLayout(8,0));
            row.add(icon(CHARACTER,c.title),BorderLayout.WEST);
            row.add(stat(c.title.equals("Combat Achievement points") ? "CA points" : c.title,c.have,c.need));
            character.add(row);
        }
        stats.add(character);
        pair.add(stats);
        JPanel activities = inset();
        JPanel legend = clear(new BorderLayout());
        legend.add(label("Activities",ORANGE,true));
        legend.add(label("Requirements met",TAN,false),BorderLayout.EAST);
        activities.add(legend,BorderLayout.NORTH);
        JPanel list = clear(new GridLayout(groups.size()-1,1,0,1));
        for (String k : groups.keySet())
        {
            if (CHARACTER.equals(k)) continue;
            JButton b = row(k,false,() -> choose(k));
            b.add(icon(k,k),BorderLayout.WEST);
            b.add(caption(shortName(k),Color.WHITE));
            JPanel end = clear(new BorderLayout(10,0));
            end.add(meter(count(k),groups.get(k).size(),null),BorderLayout.WEST);
            end.add(score(k));
            b.add(end,BorderLayout.EAST);
            list.add(b);
        }
        activities.add(list);
        pair.add(activities);
        dashboard.add(pair);
        return dashboard;
    }

    private JPanel stat(String text, int have, int need)
    {
        JPanel value = clear(new BorderLayout(6,0));
        value.add(caption(text,TAN));
        value.add(label(pair(have,need),have >= need ? DONE : Color.WHITE,false),BorderLayout.EAST);
        value.add(meter(have,need,null),BorderLayout.SOUTH);
        JPanel box = clear(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.weightx = 1;
        box.add(value,constraints);
        return box;
    }

    private JLabel score(String key)
    {
        int n = count(key), total = groups.get(key).size();
        return label(pair(n,total),n==total ? DONE : TAN,false);
    }

    private static JPanel clear(LayoutManager layout)
    {
        JPanel p = new JPanel(layout);
        p.setOpaque(false);
        return p;
    }

    private JPanel inset()
    {
        JPanel p = new JPanel(new BorderLayout(7,6))
        {
            @Override protected void paintComponent(Graphics g)
            {
                if (dark())
                {
                    g.setColor(new Color(0x1e1e1e));
                    g.fillRect(0,0,getWidth(),getHeight());
                    g.setColor(new Color(0x141414));
                    g.drawRect(0,0,getWidth()-1,getHeight()-1);
                }
                else ThemeArt.etch((Graphics2D)g,0,0,getWidth(),getHeight());
            }
        };
        p.setBorder(BorderFactory.createEmptyBorder(9,10,9,10));
        return p;
    }

    private static JScrollPane scroll(JComponent content)
    {
        if (!(content instanceof Scrollable))
        {
            JPanel wrap = clear(new BorderLayout());
            wrap.add(content,BorderLayout.NORTH);
            content = wrap;
        }
        JScrollPane p = new JScrollPane(content);
        p.getVerticalScrollBar().setUnitIncrement(32);
        p.getVerticalScrollBar().setPreferredSize(new Dimension(12,0));
        p.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        p.setOpaque(false);
        p.setBorder(null);
        p.getViewport().setOpaque(false);
        return p;
    }

    private JLabel caption(String text,Color color)
    {
        JLabel b = label(text,color,false);
        b.setToolTipText(text);
        b.setMinimumSize(new Dimension(1,b.getPreferredSize().height));
        return b;
    }

    private JLabel label(String text,Color color,boolean bold)
    {
        JLabel b = new JLabel(text);
        b.setForeground(color);
        b.setFont(face(bold));
        b.setBorder(BorderFactory.createEmptyBorder(2,2,2,2));
        return b;
    }

    private JButton tab(String text,boolean selected,boolean complete,Runnable click)
    {
        JButton b = new JButton(text)
        {
            @Override protected void paintComponent(Graphics graphics)
            {
                Graphics2D g = (Graphics2D)graphics.create();
                int w = getWidth(), h = getHeight();
                boolean hot = selected || getModel().isPressed();
                if (dark())
                {
                    g.setColor(new Color(hot ? 0x333333 : 0x242424));
                    g.fillRect(0,0,w,h);
                    g.setColor(hot ? ORANGE : new Color(0x464646));
                    g.fillRect(0,h-2,w,2);
                }
                else ThemeArt.stone(g,0,0,w,h,hot);
                g.setFont(face(true));
                if (g.getFontMetrics().stringWidth(text)>w-10) g.setFont(ThemeArt.font(16,false));
                if (g.getFontMetrics().stringWidth(text)>w-6) g.setFont(ThemeArt.font(14,false));
                FontMetrics fm = g.getFontMetrics();
                int x = (w-fm.stringWidth(text))/2, y = (h-fm.getHeight())/2+fm.getAscent();
                g.setColor(Color.BLACK);
                g.drawString(text,x+1,y+1);
                g.setColor(getModel().isRollover()? Color.YELLOW : hot?ORANGE:complete?DONE:Color.WHITE);
                g.drawString(text,x,y);
                if (hasFocus()) g.drawRect(3,3,w-7,h-7);
                g.dispose();
            }
        };
        prepare(b,click);
        b.setPreferredSize(new Dimension(Math.max(68,b.getFontMetrics(face(true)).stringWidth(text)+20),large ? 36 : 32));
        return b;
    }

    private static void prepare(JButton b, Runnable action)
    {
        b.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        b.setContentAreaFilled(false);
        b.setOpaque(false);
        b.setBorder(BorderFactory.createEmptyBorder(0,5,0,5));
        b.setRolloverEnabled(true);
        b.setFocusable(action != null);
        if (action != null)
        {
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            b.addActionListener(e -> action.run());
        }
    }

    private JButton row(String name,boolean selected,Runnable action)
    {
        JButton b = new JButton()
        {
            @Override protected void paintComponent(Graphics g)
            {
                boolean hover = getModel().isRollover() && action != null;
                g.setColor(selected || hover ? new Color(255,255,255,28) : new Color(0,0,0,18));
                g.fillRect(0,0,getWidth(),getHeight());
                if (selected || hasFocus())
                {
                    g.setColor(ORANGE);
                    g.fillRect(0,0,2,getHeight());
                }
            }
        };
        prepare(b,action);
        b.getAccessibleContext().setAccessibleName(name);
        b.setName(name);
        b.setLayout(new BorderLayout(5,0));
        b.setPreferredSize(new Dimension(1,large ? 48 : 44));
        return b;
    }

    private JButton check(String name,boolean checked,Runnable click)
    {
        JButton box = row(name,false,click);
        box.setPreferredSize(new Dimension(box.getFontMetrics(face(false)).stringWidth(name)+36,27));
        box.add(image(() -> ThemeArt.sprite(checked ? 1217 : 1215),16),BorderLayout.WEST);
        box.add(label(name,checked ? Color.YELLOW : Color.WHITE,false));
        box.setToolTipText(checked ? "On" : "Off");
        return box;
    }

    private JComponent icon(String kind,String title)
    {
        return image(() -> ThemeArt.icon(kind,title),36);
    }

    private static JComponent image(java.util.function.Supplier<BufferedImage> icon,int width)
    {
        JComponent part = new JComponent()
        {
            @Override protected void paintComponent(Graphics g)
            {
                BufferedImage img = icon.get();
                if (img != null) g.drawImage(img,(getWidth()-img.getWidth())/2,(getHeight()-img.getHeight())/2,null);
            }
        };
        part.setPreferredSize(new Dimension(width,width));
        return part;
    }

    private JComponent meter(int have,int need,String text)
    {
        JComponent m = new JComponent()
        {
            @Override protected void paintComponent(Graphics g)
            {
                int h = text == null ? 8 : getHeight(), w = getWidth();
                double part = Math.min(1, Math.max(0, have / (double)Math.max(need,1)));
                ThemeArt.meter((Graphics2D)g,0,(getHeight()-h)/2,w,h,part,dark());
                if (text == null) return;
                g.setFont(face(false));
                FontMetrics fm = g.getFontMetrics();
                int x=(w-fm.stringWidth(text))/2, y=(h-fm.getHeight())/2+fm.getAscent();
                g.setColor(Color.BLACK);
                g.drawString(text,x+1,y+1);
                g.setColor(Color.WHITE);
                g.drawString(text,x,y);
            }
        };
        m.setPreferredSize(new Dimension((dark() ? 78 : 100),text==null ? 11 : 27));
        return m;
    }

    /** Paint only visible item rows. Images and names come from the supplied art provider. */
    private final class ItemGrid extends JComponent implements Scrollable
    {
        private final List<Integer> ids;
        private final int pitch = 46;
        ItemGrid(List<Integer> ids)
        {
            this.ids = ids;
            setToolTipText("");
        }

        private int width()
        {
            return Math.max(pitch,getParent() instanceof JViewport ? getParent().getWidth() : getWidth());
        }
        private int columns() { return Math.max(1,width()/50); }

        @Override public Dimension getPreferredSize()
        {
            int n = columns();
            return new Dimension(width(),pitch*((ids.size()+n-1)/n));
        }
        @Override public String getToolTipText(MouseEvent e)
        {
            int n=columns(), i=e.getY()/pitch*n+e.getX()*n/width();
            if (i<0 || i>=ids.size()) return null;
            int id=ids.get(i);
            String status = view.logged.contains(id) ? "Logged" : "Missing";
            return ThemeArt.itemName(id)+"  ·  "+status;
        }
        @Override protected void paintComponent(Graphics graphics)
        {
            Graphics2D g = (Graphics2D)graphics.create();
            Rectangle clip = g.getClipBounds();
            int n = columns();
            int first = Math.max(0,clip.y/pitch*n), end = (1+(clip.y+clip.height)/pitch)*n;
            for (int i=first; i<Math.min(end,ids.size()); i++)
            {
                int id = ids.get(i), y = i/n*pitch, x = (2*(i%n)+1)*width()/(2*n);
                boolean got = view.logged.contains(id);
                BufferedImage image = ThemeArt.item(id);
                if (image == null)
                {
                    g.setFont(face(false));
                    g.setColor(got ? Color.WHITE : TAN);
                    String key = Integer.toString(id);
                    g.drawString(key,x-g.getFontMetrics().stringWidth(key)/2,y+27);
                }
                else
                {
                    Composite saved = g.getComposite();
                    if (!got && !missing) g.setComposite(AlphaComposite.SrcOver.derive(.33f));
                    g.drawImage(image,x-image.getWidth()/2,y+(pitch-image.getHeight())/2,null);
                    g.setComposite(saved);
                }
            }
            g.dispose();
        }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r,int dir,int sign) { return pitch; }
        @Override public int getScrollableBlockIncrement(Rectangle r,int dir,int sign) { return Math.max(pitch,r.height-pitch); }
    }
}
