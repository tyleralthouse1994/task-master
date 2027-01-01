package app.taskmaster;

import java.awt.Component;
import java.awt.Container;
import java.awt.Insets;
import java.awt.event.MouseEvent;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;
import net.runelite.client.ui.laf.RuneLiteLAF;

/** Exercise real Swing navigation and hit targets without launching a browser. */
public final class ProgressWindowTest
{
    private static int checks;

    private static void check(boolean result, String label)
    {
        if (!result) throw new AssertionError(label);
        checks++;
    }

    private static JComponent find(Component c, String name)
    {
        if (!c.isVisible()) return null;
        if (c instanceof JComponent && name.equals(c.getName())) return (JComponent)c;
        if (c instanceof JButton && name.equals(((JButton)c).getText())) return (JButton)c;
        if (c instanceof Container)
        {
            for (Component child : ((Container)c).getComponents())
            {
                JComponent hit = find(child,name);
                if (hit != null) return hit;
            }
        }
        return null;
    }

    private static JButton button(JComponent window, String name)
    {
        JComponent hit = find(window,name);
        check(hit instanceof JButton, "missing button " + name);
        return (JButton)hit;
    }

    private static void arrange(JComponent window)
    {
        PanelTest.arrange(window);
        PanelTest.arrange(window);
    }

    private static void click(JComponent window, String name)
    {
        button(window,name).doClick(0);
        arrange(window);
    }

    private static void hitRow(JComponent window, String name)
    {
        JButton row = button(window,name);
        int width = row.getWidth(), height = row.getHeight();
        check(width > 140 && height > 20, "laid out " + name);
        for (int x : new int[]{1,12,36,75,width/2,width-35,width-2})
            for (int y : new int[]{2,height/2,height-2})
                check(SwingUtilities.getDeepestComponentAt(row,x,y) == row,"full row hit area " + name);
    }

    private static int items(JComponent window, boolean missing)
    {
        JComponent grid = find(window,"Collection items");
        check(grid != null && grid.getMouseListeners().length > 0,"item wiki links");
        int count = 0;
        for (int y=22; y<grid.getHeight(); y+=46)
        {
            String prev = null;
            for (int x=0; x<grid.getWidth(); x+=10)
            {
                String tip = grid.getToolTipText(new MouseEvent(grid,MouseEvent.MOUSE_MOVED,0,0,x,y,0,false));
                if (tip != null && !tip.equals(prev))
                {
                    check(tip.contains("Wiki") && (!missing || tip.contains("Missing")), "grid item status");
                    count++;
                }
                prev = tip;
            }
        }
        return count;
    }

    private static void nextTier()
    {
        for (DisplayStyle style : DisplayStyle.values())
        {
            Snapshot s = Fixtures.max();
            s.logged.remove(32090);
            s.logged.remove(13576);
            s.rank();
            Board board = new Board(new Board.Save(),new java.util.Random(1));
            TaskBook book = new TaskBook();
            book.appearance(style,true);
            book.setSize(640,480);
            book.present(new TrackerView(s,board,true,false));
            arrange(book);
            click(book,"Elite");
            click(book,"Next tier");
            check(find(book,"Remaining Dragon warhammer") == null && find(book,"Remaining Combat level") == null,
                "no later or completed requirements");
            hitRow(book,"Remaining Shark paint");
            click(book,"Remaining Shark paint");
            check(items(book,true)==1,"only the missing Shark paint");
            click(book,"Back to remaining");
            click(book,"Remaining Shark paint");
            s.logged.add(32090);
            s.rank();
            book.present(new TrackerView(s,board,true,false));
            arrange(book);
            check(find(book,"Remaining Dragon warhammer") != null && find(book,"Collection items")==null,
                "automatically follow the next incomplete tier");
            click(book,"Remaining Dragon warhammer");
            check(items(book,true)==1,"correct new tier item");

            // Moving a shared dragon axe to the higher Kings quota can reopen Wintertodt.
            s = Fixtures.max();
            s.logged.remove(20704);
            s.rank();
            TrackerView inherited = new TrackerView(s,board,true,false);
            check(s.tier==6 && inherited.promotionChecks().stream().anyMatch(c -> !c.met() && c.title.equals("Wintertodt")),
                "inherited unmet requirement included in sidebar percentage");
            book.present(inherited);
            arrange(book);
            click(book,"Remaining Wintertodt");
            check(items(book,true) > 0,"shared reward deficit drilldown");
            s.logged=null;
            s.rank();
            book.present(new TrackerView(s,board,true,false));
            arrange(book);
            check(find(book,"Collection items")==null && find(book,"Remaining Wintertodt")==null,"clear stale items while syncing");
            book.present(new TrackerView(Fixtures.max(),board,true,false));
            arrange(book);
            check(find(book,"Grandmaster complete")!=null,"final tier complete");

            Snapshot safe = Fixtures.sample(3,false);
            book.present(new TrackerView(safe,board,true,false));
            arrange(book);
            for (String gate : List.of("Combat level","Total level","Combat Achievement points","Diaries through Medium","Quest points"))
            {
                click(book,"Remaining "+gate);
                check(find(book,"Back to remaining")!=null, "inspect "+gate+" with character block disabled");
                click(book,"Back to remaining");
            }
            click(book,"Medium");
            check(find(book,"Remaining Combat level")==null && find(book,"Character")==null,"ordinary tab settings preserved");
        }
    }

    private static void run()
    {
        nextTier();
        Snapshot s = Fixtures.sample(3);
        s.totals.put("level:ATTACK",99);
        s.logged.add(13576);
        s.logged.addAll(LogData.BOSSES.get("Scurrius"));
        Board board = TrackerTest.setup(s);
        TrackerView v = new TrackerView(s,board);
        TrackerView hidden = new TrackerView(s,board,true);
        check(v.tier == 3,"Medium fixture");
        for (int tier=1; tier<=7; tier++)
        {
            List<Progress.Check> page = v.tierChecks(tier);
            check(page.stream().anyMatch(c -> c.title.equals("Shark paint")) == (tier == 3), "Shark paint tier");
            check(page.stream().anyMatch(c -> c.title.equals("Dragon warhammer")) == (tier == 6), "Dragon warhammer tier");
            check(page.stream().anyMatch(c -> c.title.equals("Brutus")) == (tier <= 2), "recurring target");
        }
        Snapshot safe = Fixtures.sample(3);
        safe.risk = false;
        TrackerView filtered = new TrackerView(safe,TrackerTest.setup(safe));
        board.save.history.add(new Board.Finish(board.save.active.get(0).goal,1L));
        TrackerView recorded = new TrackerView(s,board);
        for (DisplayStyle style : DisplayStyle.values())
        {
            for (boolean large : new boolean[]{false,true})
            {
                TaskBook book = new TaskBook();
                book.appearance(style,large);
                book.setSize(large ? 616 : 800,large ? 435 : 520);
                book.present(v);
                arrange(book);
                Insets inset = book.getInsets();
                check(inset.top >= 20 && inset.bottom >= 20, "clear of frame artwork");
                for (String title : List.of("Tasks","Progress","Skills","History"))
                {
                    JButton tab = button(book,title);
                    check(!tab.isOpaque() && !tab.isContentAreaFilled(), "transparent header");
                }
                String character = style == DisplayStyle.DASHBOARD ? "Combat level" : "Character";
                check(find(book,character)!=null,"character targets available");
                if (style != DisplayStyle.DASHBOARD) click(book,"Character");
                for (String requirement : List.of("Quest points","Combat Achievement points","Combat level","Diaries through Medium"))
                    check(find(book,requirement)!=null,"visible requirement " + requirement);
                click(book,"Master");
                for (String requirement : List.of("Quests and miniquests","Combat Achievement points","Combat level","Diaries through Elite"))
                    check(find(book,requirement)!=null,"full master requirements " + requirement);
                book.present(new TrackerView(s,board,false,false));
                arrange(book);
                check(find(book,character)==null && find(book,"Combat Achievement points")==null,"hidden character block");
                click(book,"Medium");
                book.present(v);
                arrange(book);
                check(find(book,character)!=null,"character toggle restored");
                click(book,"Bosses");
                hitRow(book,"Barrows");
                click(book,"Barrows");
                check(find(book,"Scurrius") != null, "completed rows initially visible");
                check(find(book,"Wiki") != null, "selected page wiki");
                int full = items(book,false);
                book.present(hidden);
                arrange(book);
                check(find(book,"Scurrius") == null, "completed rows hidden on left");
                check(items(book,true) < full,"logged items hidden on right");
                click(book,"Elite");
                check(find(book,"Scorpia") != null,"opt-in includes Wilderness row");
                book.present(filtered);
                arrange(book);
                check(find(book,"Scorpia") == null && find(book,"Chaos Fanatic") == null,
                    "risk toggle removes restricted rows from an open book");
                book.present(hidden);
                click(book,"Master");
                check(find(book,"Fortis Colosseum") != null, "stay on Bosses while changing tiers");
                check(find(book,"Brutus") == null, "no inherited boss");
                if (style != DisplayStyle.COLLECTION_LOG)
                {
                    click(book,"Back to Bosses");
                    if (style == DisplayStyle.DASHBOARD) click(book,"Overview");
                }
                click(book,style == DisplayStyle.DASHBOARD ? "Miscellaneous" : "Other");
                check(find(book,"Dragon warhammer") == null,"hide setting persists across tabs");
                book.present(v);
                arrange(book);
                check(find(book,"Dragon warhammer") != null && find(book,"Shark paint") == null,
                    "Master page excludes lower-tier named goal");
                click(book,"Medium");
                check(find(book,"Shark paint") != null && find(book,"Dragon warhammer") == null,
                    "switch back without losing category");
                click(book,"Tasks");
                check(find(book,"Wiki") != null,"selected task wiki");
                click(book,"Skills");
                check(find(book,"Attack") != null, "skill wiki");
                book.present(hidden);
                check(find(book,"Attack") == null && find(book,"Defence") != null,"hide maxed skills");
                book.present(recorded);
                click(book,"History");
                check(find(book,"Wiki") != null,"history Wiki");
                click(book,"Road");
                for (int i = 1; i < 8; i++)
                    hitRow(book, "Preview " + Snapshot.TIERS[i]);
                click(book,"Preview Master");
                check(find(book, "Remaining Quests and miniquests") != null && find(book, "Remaining Dragon warhammer") == null, "preview only unmet Master requirements");
                click(book, "Road");
                click(book, "Preview Medium");
                check(find(book, "Remaining Combat level") != null, "preview earned tier");
                click(book, "Road");
                click(book, "Preview Beginner");
                check(find(book, "Beginner requirements met") != null, "completed tier preview");
                book.present(new TrackerView(Fixtures.max(),board,true));
                click(book,"Progress");
                for (int i=1;i<=7;i++) click(book,Snapshot.TIERS[i]);
                check(find(book,"Collection items") == null,"complete account has no stale grid");
            }
        }
        System.out.println("Progress window passed ("+checks+" checks).");
    }

    public static void main(String[] args) throws Exception
    {
        if (!RuneLiteLAF.setup()) throw new AssertionError("LAF");
        SwingUtilities.invokeAndWait(ProgressWindowTest::run);
    }
}
