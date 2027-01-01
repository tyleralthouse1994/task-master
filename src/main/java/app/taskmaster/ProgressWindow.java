package app.taskmaster;

import java.awt.*;
import java.awt.event.MouseAdapter;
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
    private boolean large, detail, drill;
    private String category, selected, source;
    private boolean nextTier;
    private int preview;
    private String blocker;
    private int returnOffset;
    private TrackerView view;
    private int tier;
    private final Map<String,List<Progress.Check>> groups = new LinkedHashMap<>();
    private int checks, met;
    private JScrollPane indexScroll, contentScroll;
    private JButton selectedRow;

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
        if (change)
        {
            source = null;
            detail = drill = false;
        }
        rebuild(!change);
    }

    void present(TrackerView next)
    {
        boolean newPlayer = view == null || !view.name.equals(next.name);
        boolean followRank = newPlayer || (tier == view.tier && view.tier != next.tier);
        boolean changed = followRank || view.tier != next.tier || view.logSynced != next.logSynced
            || view.showCharacter != next.showCharacter || view.hideCompleted != next.hideCompleted || view.risk != next.risk
            || !view.logged.equals(next.logged) || !view.guidance.equals(next.guidance);
        if (!changed)
        {
            List<Progress.Check> before = view.ranks[tier].checks;
            List<Progress.Check> after = next.ranks[tier].checks;
            changed = before.size() != after.size();
            for (int i=0; !changed && i<before.size(); i++)
            {
                Progress.Check a = before.get(i), b = after.get(i);
                changed = a.have != b.have || a.need != b.need || !a.title.equals(b.title);
            }
        }
        if (!changed && nextTier && blocker != null && blocker.startsWith(CHARACTER + "/"))
            changed = !view.stats.equals(next.stats) || view.tasks.completed() != next.tasks.completed()
                || view.tasks.goals.size() != next.tasks.goals.size() || view.members != next.members;
        view = next;
        if (newPlayer) { nextTier = false; preview = 0; }
        if (nextTier)
        {
            if (followRank || !view.logSynced)
            {
                blocker = null;
                returnOffset = 0;
            }
            tier = preview == 0 ? view.tier : preview;
            if (changed) rebuild(!followRank);
            return;
        }
        if (!next.showCharacter && CHARACTER.equals(category)) reset();
        if (newPlayer)
        {
            reset();
            if (next.hideCompleted)
            {
                List<Progress.Check> items = next.inspectChecks(next.tier);
                if (items.stream().noneMatch(c -> c.category.equals(category) && visible(c)))
                    items.stream().filter(this::visible).findFirst().ifPresent(c -> category = c.category);
            }
        }
        if (followRank) inspect(next.tier);
        else if (changed) rebuild(true);
    }

    void inspect(int requested)
    {
        if (view == null || requested < 1 || requested >= TIERS.length) return;
        nextTier = false;
        preview = 0;
        if (!view.showCharacter && CHARACTER.equals(category)) reset();
        tier = requested;
        source = null;
        rebuild(false);
        reveal();
    }

    private void reset()
    {
        source = null;
        detail = drill = false;
        category = style == DisplayStyle.DIARY ? "Bosses" : "Clues";
        selected = null;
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
        if (owner == null) return false;
        // Inspect retained rolls in their original tier if a later rank no
        // longer adds a target here. Never leak them into the selected tier.
        String ownerTitle = title(owner);
        int rank = view.rollTier;
        while (rank > 0)
        {
            boolean found = false;
            for (Progress.Check c : view.inspectChecks(rank))
                if (c.category.equals(owner.category) && c.title.equals(ownerTitle) && visible(c)) found = true;
            if (found) break;
            if (view.mode != 0) return false;
            --rank;
        }
        if (rank == 0) return false;
        nextTier = false;
        preview = 0;
        tier = rank;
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
        JButton item = selectedRow;
        if (item != null) SwingUtilities.invokeLater(() -> {
            if (item == selectedRow)
                item.scrollRectToVisible(new Rectangle(0,0,item.getWidth(),item.getHeight()));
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
        for (Progress.Check c : groups.getOrDefault(kind,List.of())) if (c.met()) n++;
        return n;
    }
    private Progress current() { return view.ranks[tier]; }
    private boolean dark() { return style == DisplayStyle.DASHBOARD; }
    private Font face(boolean bold) { return ThemeArt.font(large ? 18 : 16,bold,large); }

    private boolean visible(Progress.Check c) { return !view.hideCompleted || !c.met(); }
    private boolean showGroup(String key)
    {
        return groups.getOrDefault(key,List.of()).stream().anyMatch(this::visible);
    }

    private JLabel emptyGroup()
    {
        JLabel empty = label(groups.containsKey(category) ? "All " + shortName(category) + " requirements met"
            : "No " + shortName(category) + " targets in " + TIERS[tier], TAN, false);
        empty.setHorizontalAlignment(SwingConstants.CENTER);
        return empty;
    }

    private void rebuild(boolean preserve)
    {
        if (view == null) return;
        int oldIndex = indexScroll == null ? 0 : indexScroll.getVerticalScrollBar().getValue();
        int oldContent = contentScroll == null ? 0 : contentScroll.getVerticalScrollBar().getValue();
        indexScroll = contentScroll = null;
        selectedRow = null;
        removeAll();
        groups.clear();
        checks = met = 0;
        for (Progress.Check c : view.inspectChecks(tier))
        {
            groups.computeIfAbsent(c.category,k -> new ArrayList<>()).add(c);
            checks++;
            if (c.met()) met++;
        }
        // Preserve the category even when this tier has no remaining rows.
        // A hidden page must not leave a stale item grid or source filter.
        List<Progress.Check> rows = groups.getOrDefault(category,List.of());
        if (rows.stream().noneMatch(c -> visible(c) && c.title.equals(selected)))
        {
            selected = rows.stream().filter(this::visible).map(c -> c.title).findFirst().orElse(null);
            source = null;
        }
        if (selected == null) detail = false;
        JPanel top = clear(new BorderLayout(0,6));
        JPanel tiers = clear(new GridLayout(1,8,3,0));
        JButton upcoming = tab("Next tier",nextTier && preview == 0,view.complete,this::openNextTier);
        upcoming.setToolTipText("What is left to finish " + TIERS[view.tier] + "?");
        tiers.add(upcoming);
        for (int i=1; i<TIERS.length; i++)
        {
            int rank = i;
            List<Progress.Check> goals = view.inspectChecks(i);
            int done = (int)goals.stream().filter(Progress.Check::met).count();
            JButton b = tab(TIERS[i],(!nextTier || preview != 0) && tier == i,view.ranks[i].finished(),() -> inspect(rank));
            b.setToolTipText(TIERS[i]+"   "+pair(done,goals.size())+" requirements");
            tiers.add(b);
        }
        top.add(tiers,BorderLayout.NORTH);
        add(top,BorderLayout.NORTH);
        if (nextTier) add(nextTierPanel());
        else if (style == DisplayStyle.COLLECTION_LOG)
        {
            JPanel cats = clear(new GridLayout(1,0,3,0));
            for (String k : groups.keySet())
                if (showGroup(k)) cats.add(tab(shortName(k),k.equals(category),false,() -> choose(k)));
            if (cats.getComponentCount() > 0) top.add(cats);
            add(selected == null ? emptyGroup() : CHARACTER.equals(category) ? requirements() : log());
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

    // Each row opens the exact list of unmet targets, including any inherited
    // shortfall. Only the current-rank preview follows promotions automatically.
    JPanel road(Runnable showChecks)
    {
        JPanel page = clear(new BorderLayout(0, 6));
        JPanel head = clear(new BorderLayout());
        head.add(label("Road to Grandmaster", ORANGE, true));
        head.add(label("Hiscores · " + view.publicScore.label(), TAN, false), BorderLayout.EAST);
        page.add(head, BorderLayout.NORTH);
        if (!view.logSynced)
        {
            page.add(caption("Sync your Collection Log to see all seven tiers.", TAN));
            return page;
        }
        JPanel list = clear(new GridLayout(7, 1, 0, 3));
        for (int i = 1; i < TIERS.length; i++)
        {
            int rank = i;
            List<Progress.Check> targets = view.promotionChecks(i);
            int total = targets.size();
            int done = (int)targets.stream().filter(Progress.Check::met).count();
            String left = done == total ? "Complete" : (total - done) + " remaining";
            boolean current = rank == view.tier;
            Row row = row("Preview " + TIERS[i], current, () ->
            {
                preview(rank == view.tier ? 0 : rank);
                showChecks.run();
            });
            JPanel name = clear(new BorderLayout());
            name.setPreferredSize(new Dimension(185, 1));
            name.add(image(() -> ThemeArt.tier(rank), 40), BorderLayout.WEST);
            name.add(label(TIERS[i], current ? ORANGE : Color.WHITE, true));
            row.body.add(name, BorderLayout.WEST);
            row.body.add(meter(done, total, total == 0 ? "—" : 100 * done / total + "%"));
            JLabel status = label(left, done == total ? DONE : TAN, false);
            status.setHorizontalAlignment(SwingConstants.RIGHT);
            status.setPreferredSize(new Dimension(165, 1));
            row.body.add(status, BorderLayout.EAST);
            row.setToolTipText(TIERS[i] + " · " + pair(done,total) + " met. Click to inspect requirements.");
            list.add(row);
        }
        page.add(list);
        JPanel foot = clear(new GridLayout(2, 1));
        foot.add(caption("Personal · " + TIERS[view.tier] + " " + view.promotionPercent
            + "%   ·   Select a row to preview requirements.", ORANGE));
        foot.add(caption(view.scoreHint(), TAN));
        page.add(foot, BorderLayout.SOUTH);
        return page;
    }

    private void openNextTier() { preview(0); }

    private void preview(int rank)
    {
        nextTier = true;
        preview = rank;
        tier = rank == 0 ? view.tier : rank;
        source = blocker = null;
        returnOffset = 0;
        rebuild(false);
    }

    private JPanel nextTierPanel()
    {
        JPanel panel = clear(new BorderLayout(0,8));
        if (!view.logSynced)
        {
            JPanel pending = inset();
            pending.add(label("Sync your Collection Log to see remaining requirements",ORANGE,true), BorderLayout.NORTH);
            pending.add(caption(view.guidance,TAN));
            panel.add(pending);
            return panel;
        }
        List<Progress.Check> remaining = new ArrayList<>();
        Progress.Check focus = null;
        for (Progress.Check c : current().checks)
        {
            if (c.met()) continue;
            remaining.add(c);
            if ((c.category + "/" + c.title).equals(blocker)) focus = c;
        }
        int total = view.promotionChecks(tier).size();
        int done = total - remaining.size();
        String goal = preview != 0 ? "Preview · " + TIERS[tier]
            : tier == 7 ? "Grandmaster" : TIERS[tier] + " to " + TIERS[tier+1];
        JPanel head = inset();
        JPanel summary = clear(new BorderLayout(8,0));
        int destination = Math.min(7,tier+1);
        summary.add(image(() -> ThemeArt.tier(destination),32),BorderLayout.WEST);
        summary.add(label(goal,ORANGE,true));
        summary.add(label(pair(done,total) + " met    " + (100 * done / Math.max(total,1)) + "%",DONE,true),BorderLayout.EAST);
        head.add(summary,BorderLayout.NORTH);
        head.add(meter(done,total,null));
        panel.add(head,BorderLayout.NORTH);

        if (focus != null)
        {
            JPanel inspect = clear(new BorderLayout(0,6));
            JPanel nav = clear(new BorderLayout(9,0));
            nav.add(tab("Back to remaining",false,false,() -> {
                blocker = null;
                rebuild(false);
                restore(contentScroll,returnOffset);
            }),BorderLayout.WEST);
            nav.add(label(remaining.size() + " remaining",TAN,false), BorderLayout.EAST);
            inspect.add(nav,BorderLayout.NORTH);
            if (CHARACTER.equals(focus.category)) inspect.add(characterDetail(focus));
            else
                for (Page p : Page.ALL)
                    if (p.category.equals(focus.category) && title(p).equals(focus.title))
                    {
                        inspect.add(grid(p,focus));
                        break;
                    }
            panel.add(inspect);
            return panel;
        }
        blocker = null;
        JPanel box = inset();
        panel.add(box);
        if (remaining.isEmpty())
        {
            String result = preview == 0 ? "Grandmaster complete" : TIERS[tier] + " requirements met";
            JLabel finish = label(result,DONE,true);
            finish.setName(result);
            finish.setHorizontalAlignment(SwingConstants.CENTER);
            box.add(finish);
            return panel;
        }
        JPanel columns = clear(new BorderLayout());
        columns.add(label(remaining.size() + " remaining",ORANGE,true));
        columns.add(label("Select a requirement to inspect it",TAN,false),BorderLayout.EAST);
        box.add(columns,BorderLayout.NORTH);
        JPanel list = clear(new GridLayout(0,1,0,2));
        for (Progress.Check c : remaining)
        {
            String id = c.category + "/" + c.title;
            Row b = row("Remaining " + c.title,false,() -> {
                returnOffset = contentScroll.getVerticalScrollBar().getValue();
                blocker = id;
                rebuild(false);
            });
            b.body.add(icon(c.category,c.title),BorderLayout.WEST);
            JPanel text = clear(new GridLayout(2,1));
            text.add(caption(c.title,Color.WHITE));
            text.add(caption(c.category,TAN));
            b.body.add(text);
            JPanel end = clear(new BorderLayout(8,0));
            JComponent bar = meter(c.have,c.need,null);
            bar.setPreferredSize(new Dimension(78,11));
            end.add(bar,BorderLayout.WEST);
            JLabel amount = label(c.text(),Color.WHITE,false);
            amount.setPreferredSize(new Dimension(104,1));
            amount.setHorizontalAlignment(SwingConstants.CENTER);
            end.add(amount);
            JLabel need = label(c.have < 0 ? "Sync needed" : Catalog.num(c.need-c.have)+" left",ORANGE,true);
            need.setPreferredSize(new Dimension(88,1));
            need.setHorizontalAlignment(SwingConstants.RIGHT);
            end.add(need,BorderLayout.EAST);
            b.body.add(end, BorderLayout.EAST);
            b.setToolTipText(c.title + "    " + c.text() + "    Inspect");
            list.add(b);
        }
        contentScroll = scroll(list);
        box.add(contentScroll);
        return panel;
    }

    private JPanel characterDetail(Progress.Check check)
    {
        JPanel box = inset();
        JPanel summary = clear(new BorderLayout(10,0));
        summary.add(caption(check.title,ORANGE));
        summary.add(label(check.text(),Color.WHITE,true),BorderLayout.EAST);
        box.add(summary,BorderLayout.NORTH);
        JPanel list = clear(new GridLayout(0,1,0,1));
        for (Goal g : view.tasks.goals)
        {
            if (view.tasks.done(g) || !contributes(g,check.title)) continue;
            Row b = row(g.title,false,() -> Wiki.open(g));
            b.body.add(image(() -> ThemeArt.icon(g),34), BorderLayout.WEST);
            b.body.add(caption(g.key.startsWith("level:") ? g.title.replaceFirst(" 99$", "") : g.title,Color.WHITE));
            String label = g.key.startsWith("level:") ? "Level "+view.stat(g.key)
                : g.key.startsWith("ca:task:") ? TIERS[g.tier] + "   +" + (g.tier-1) + (g.tier == 2 ? " pt" : " pts") : g.category;
            b.body.add(label(label+"     Wiki",TAN,false),BorderLayout.EAST);
            b.setToolTipText(g.title+"    Open OSRS Wiki");
            list.add(b);
        }
        if (list.getComponentCount() == 0) list.add(caption("Check your in-game journal for remaining unlocks.",TAN));
        contentScroll = scroll(list);
        box.add(contentScroll);
        box.add(caption(check.title.startsWith("Diaries") ? "Complete these regional diaries."
            : check.title.equals("Quests and miniquests") ? "Complete the remaining quests and miniquests."
            : check.title.equals("Skills at level 99") ? "Reach level 99 in every skill."
            : "Choose how to work toward this target. Select a row to open its Wiki guide.",TAN), BorderLayout.SOUTH);
        return box;
    }

    private boolean contributes(Goal g, String title)
    {
        switch (title)
        {
            case "Combat Achievement points": return g.key.startsWith("ca:task:");
            case "Quest points": return g.key.startsWith("quest:") && g.category.equals("Quests")
                && !g.key.equals("quest:LEARNING_THE_ROPES");
            case "Quests and miniquests": return g.key.startsWith("quest:");
            case "Total level": case "Skills at level 99": return g.key.startsWith("level:");
            case "Combat level":
                return Set.of("level:ATTACK","level:STRENGTH","level:DEFENCE","level:HITPOINTS",
                    "level:PRAYER","level:RANGED","level:MAGIC").contains(g.key);
            default: return title.startsWith("Diaries") && g.category.equals("Diaries") && g.tier <= tier;
        }
    }

    private void choose(String key)
    {
        source = null;
        category = key;
        drill = true;
        detail = false;
        selected = null;
        rebuild(false);
        reveal();
    }

    private JPanel categories()
    {
        JPanel box = inset();
        box.setPreferredSize(new Dimension(large ? 216 : 203,1));
        box.add(label("Categories",ORANGE,true),BorderLayout.NORTH);
        JPanel list = clear(new GridLayout(0,1,0,1));
        for (String k : groups.keySet())
        {
            if (!showGroup(k)) continue;
            Row b = row(shortName(k), k.equals(category), () -> choose(k));
            b.body.add(icon(k,k),BorderLayout.WEST);
            b.body.add(label(shortName(k),k.equals(category) ? Color.YELLOW : Color.WHITE,false));
            b.body.add(score(k),BorderLayout.EAST);
            list.add(b);
        }
        if (list.getComponentCount() == 0) list.add(label(view.showCharacter ? "Tier complete" : "Activities complete", DONE, true));
        box.add(scroll(list));
        return box;
    }

    private JPanel requirements()
    {
        JPanel box = inset();
        JPanel head = clear(new BorderLayout(9,0));
        if (dark())
            head.add(tab("Overview",false,false,() -> { drill = false; rebuild(false); }),BorderLayout.WEST);
        String score = groups.containsKey(category) ? "    "+pair(count(category),groups.get(category).size()) : "";
        head.add(label(category+score,ORANGE,true));
        box.add(head,BorderLayout.NORTH);
        JPanel list = clear(new GridLayout(0,1,0,1));
        for (Progress.Check c : groups.getOrDefault(category, List.of()))
        {
            if (!visible(c)) continue;
            boolean character = CHARACTER.equals(category);
            Row r = row(c.title,false,character ? () -> Wiki.character(c.title) : () -> {
                source = null;
                selected = c.title;
                detail = true;
                rebuild(false);
                reveal();
            });
            JPanel start = clear(new BorderLayout(5,0));
            start.add(image(() -> ThemeArt.sprite(c.met()?1217:1215),17),BorderLayout.WEST);
            start.add(icon(c.category,c.title));
            r.body.add(start,BorderLayout.WEST);
            r.body.add(caption(c.title,c.met()?DONE:Color.WHITE));
            JPanel end = clear(new BorderLayout(7,0));
            end.add(meter(c.have,c.need,null),BorderLayout.WEST);
            end.add(label(c.text(),c.met()?DONE:TAN,false));
            r.body.add(end,BorderLayout.EAST);
            if (character) end.add(label("Wiki",ORANGE,true), BorderLayout.EAST);
            r.setToolTipText(c.title+"    "+c.text()+(character ? "    Open OSRS Wiki" : "    View items"));
            list.add(r);
        }
        if (list.getComponentCount() == 0) list.add(emptyGroup());
        contentScroll = scroll(list);
        box.add(contentScroll);
        String total = TIERS[tier]+(view.showCharacter ? " targets    " : " activities    ")+pair(met,checks);
        JPanel bottom = clear(new BorderLayout(8,0));
        bottom.add(label(total,Color.YELLOW,true),BorderLayout.EAST);
        if (view.showCharacter && tier == view.tier && !view.complete)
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
            if (!visible(c)) continue;
            boolean active = c.title.equals(selected);
            if (active) target = c;
            Row item = row(c.title,active,() -> {
                int offset = indexScroll.getVerticalScrollBar().getValue();
                source = null;
                selected = c.title;
                rebuild(false);
                restore(indexScroll,offset);
            });
            if (active) selectedRow = item;
            item.setPreferredSize(new Dimension(1,large?41:36));
            item.body.add(caption(c.title,active ? Color.YELLOW : c.met()?DONE:Color.WHITE));
            item.body.add(label(c.text(),c.met()?DONE:TAN,false),BorderLayout.EAST);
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
        Set<Integer> ids = current().allocation.ids(p);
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
        JPanel links = clear(new BorderLayout(8,0));
        links.add(label(view.logSynced ? pair(total,ids.size())+" logged" : "Sync needed",Color.YELLOW,false));
        String page = restricted ? source : null;
        JButton wiki = tab("Wiki",false,false,() -> Wiki.page(p,page));
        wiki.setToolTipText("Open the OSRS Wiki for " + (restricted ? source : c.title));
        links.add(wiki,BorderLayout.EAST);
        top.add(links,BorderLayout.EAST);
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
        for (int id : ids) if (!view.hideCompleted || !view.logged.contains(id)) shown.add(id);
        if (shown.isEmpty()) box.add(label("All slots logged",DONE,true));
        else
        {
            contentScroll = scroll(new ItemGrid(shown));
            box.add(contentScroll);
        }
        JPanel footer = clear(new GridLayout(2,1,0,2));
        footer.add(label(view.hideCompleted ? "Missing items    ·    Click for Wiki"
            : "Dim = missing    ·    Click for Wiki",TAN,false));
        JPanel note = clear(new BorderLayout(5,0));
        int left = c.need-c.have;
        JLabel status = label(left <= 0 ? "Requirement met" : total == ids.size() ?
            "Shared slots count once" : "Need "+left+" more",left <= 0 ? DONE : ORANGE,true);
        status.setToolTipText("Each shared slot can count toward only one tier requirement at a time.");
        if (restricted) note.add(tab("Show full group",false,false,() -> { source = null; rebuild(false); }));
        else note.add(status);
        note.add(label(pair(current().slots,current().required)+" total slots",TAN,false),BorderLayout.EAST);
        footer.add(note);
        box.add(footer,BorderLayout.SOUTH);
        return box;
    }

    private JPanel overview()
    {
        JPanel dashboard = clear(new BorderLayout(0,11));
        JPanel band = inset();
        band.setPreferredSize(new Dimension(1,large ? 85 : 75));
        JPanel route = clear(new BorderLayout(8,0));
        route.add(image(() -> ThemeArt.tier(tier),36),BorderLayout.WEST);
        JPanel heading = clear(new GridLayout(2,1));
        heading.add(label(TIERS[tier],ORANGE,true));
        int left = checks-met;
        heading.add(label(left==0 ? "Targets met" : left+" targets left",Color.WHITE,false));
        route.add(heading);
        band.add(route,BorderLayout.WEST);
        JPanel totals = clear(new GridLayout(1,2,15,0));
        totals.add(stat(view.showCharacter ? "Targets" : "Activities",met,checks));
        totals.add(stat("Total slots",current().slots,current().required));
        band.add(totals);
        dashboard.add(band,BorderLayout.NORTH);

        JPanel pair = clear(new GridLayout(1,2,12,0));
        JPanel stats = inset();
        JPanel cap = clear(new BorderLayout());
        cap.add(label(CHARACTER,ORANGE,true));
        cap.add(score(CHARACTER),BorderLayout.EAST);
        stats.add(cap,BorderLayout.NORTH);
        JPanel character = clear(new GridLayout(0,1,0,1));
        for (Progress.Check c : groups.getOrDefault(CHARACTER,List.of()))
        {
            if (!visible(c)) continue;
            Row row = row(c.title,false,() -> Wiki.character(c.title));
            row.body.add(icon(CHARACTER,c.title),BorderLayout.WEST);
            row.body.add(stat(c.title.equals("Combat Achievement points") ? "CA points" : c.title,c.have,c.need));
            row.setToolTipText(c.title + "    Open OSRS Wiki");
            character.add(row);
        }
        if (character.getComponentCount() == 0) character.add(label("All character requirements met",DONE,false));
        stats.add(scroll(character));
        if (view.showCharacter) pair.add(stats);
        JPanel activities = inset();
        JPanel legend = clear(new BorderLayout());
        legend.add(label("Activities",ORANGE,true));
        legend.add(label("Requirements met",TAN,false),BorderLayout.EAST);
        activities.add(legend,BorderLayout.NORTH);
        JPanel list = clear(new GridLayout(0,1,0,1));
        for (String k : groups.keySet())
        {
            if (CHARACTER.equals(k) || !showGroup(k)) continue;
            Row b = row(k,false,() -> choose(k));
            b.body.add(icon(k,k),BorderLayout.WEST);
            b.body.add(caption(shortName(k),Color.WHITE));
            JPanel end = clear(new BorderLayout(10,0));
            end.add(meter(count(k),groups.get(k).size(),null),BorderLayout.WEST);
            end.add(score(k));
            b.body.add(end,BorderLayout.EAST);
            list.add(b);
        }
        if (list.getComponentCount() == 0) list.add(label("All activities complete",DONE,false));
        activities.add(scroll(list));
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
        int n = count(key), total = groups.getOrDefault(key,List.of()).size();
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
                if (large) TrackerArt.smooth(g);
                g.setFont(face(true));
                if (g.getFontMetrics().stringWidth(text)>w-12) g.setFont(ThemeArt.font(16,false,large));
                if (g.getFontMetrics().stringWidth(text)>w-10) g.setFont(TrackerArt.font(11,false));
                FontMetrics fm = g.getFontMetrics();
                String shown = text;
                if (fm.stringWidth(shown)>w-8)
                {
                    if (text.equals("Grandmaster")) shown="GM";
                    else if (text.equals("Minigames")) shown="Games";
                    else if (text.equals("Character")) shown="Stats";
                }
                int x = (w-fm.stringWidth(shown))/2, y = (h-fm.getHeight())/2+fm.getAscent();
                g.setColor(Color.BLACK);
                g.drawString(shown,x+1,y+1);
                g.setColor(getModel().isRollover()? Color.YELLOW : hot?ORANGE:complete?DONE:Color.WHITE);
                g.drawString(shown,x,y);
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

    // Keep decorative child widgets out of Swing's mouse targeting.
    // The button owns the whole rectangle, including its name and meter.
    private static final class Row extends JButton
    {
        private final boolean selected;
        final JPanel body = new JPanel(new BorderLayout(5,0))
        {
            @Override public boolean contains(int x, int y) { return false; }
        };

        Row(boolean selected)
        {
            this.selected = selected;
            setLayout(new BorderLayout());
            body.setOpaque(false);
            add(body);
        }

        @Override protected void paintComponent(Graphics g)
        {
            boolean hover = getModel().isRollover();
            g.setColor(selected || hover ? new Color(255,255,255,28) : new Color(0,0,0,18));
            g.fillRect(0,0,getWidth(),getHeight());
            if (selected || hasFocus())
            {
                g.setColor(ORANGE);
                g.fillRect(0,0,2,getHeight());
            }
        }
    }

    private Row row(String name,boolean selected,Runnable action)
    {
        Row b = new Row(selected);
        prepare(b,action);
        b.getAccessibleContext().setAccessibleName(name);
        b.setName(name);
        b.setToolTipText(name);
        b.setPreferredSize(new Dimension(1,large ? 48 : 44));
        return b;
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
                if (large) TrackerArt.smooth((Graphics2D)g);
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
            setName("Collection items");
            setToolTipText("");
            MouseAdapter links = new MouseAdapter()
            {
                @Override public void mouseMoved(MouseEvent e)
                {
                    setCursor(Cursor.getPredefinedCursor(index(e) < 0 ? Cursor.DEFAULT_CURSOR : Cursor.HAND_CURSOR));
                }
                @Override public void mouseClicked(MouseEvent e)
                {
                    int i = index(e);
                    if (i >= 0 && SwingUtilities.isLeftMouseButton(e) && e.getClickCount() == 1)
                        Wiki.item(ids.get(i));
                }
            };
            addMouseListener(links);
            addMouseMotionListener(links);
        }

        private int index(MouseEvent e)
        {
            if (!contains(e.getPoint())) return -1;
            int n = columns(), i = e.getY()/pitch*n + e.getX()*n/width();
            return i < ids.size() ? i : -1;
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
            int i = index(e);
            if (i < 0) return null;
            int id=ids.get(i);
            String status = view.logged.contains(id) ? "Logged" : "Missing";
            return ThemeArt.itemName(id)+"  ·  "+status+"  ·  Open OSRS Wiki";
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
                    if (!got && !view.hideCompleted) g.setComposite(AlphaComposite.SrcOver.derive(.33f));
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
