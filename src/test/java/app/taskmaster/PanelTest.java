package app.taskmaster;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;
import javax.swing.JButton;
import javax.swing.SwingUtilities;
import net.runelite.client.ui.laf.RuneLiteLAF;

public class PanelTest
{
    private static int checks;

    private static void check(boolean ok, String name)
    {
        if (!ok) throw new AssertionError(name);
        checks++;
    }

    static void arrange(Component c)
    {
        c.doLayout();
        if (c instanceof Container)
        {
            for (Component child : ((Container) c).getComponents())
            {
                arrange(child);
            }
        }
    }

    private static int buttons(Component c)
    {
        int count = 0;
        if (c instanceof JButton && "Tasks, ranks & history".equals(((JButton)c).getText()))
        {
            JButton b = (JButton) c;
            check(List.of("Tasks, ranks & history").contains(b.getText()), "read-only buttons");

            count++;
        }
        if (c instanceof Container)
        {
            for (Component child : ((Container) c).getComponents())
            {
                count += buttons(child);
            }
        }
        return count;
    }

    private static void paint(Component c, int w, int h)
    {
        c.setSize(w,h);
        arrange(c);
        arrange(c);
        BufferedImage image = new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        c.printAll(g);
        g.dispose();
        int background = image.getRGB(0,0);
        int ink = 0;
        for (int x=0; x<w; x+=10) for (int y=0; y<h; y+=10)
        {
            if (image.getRGB(x,y) != background) ink++;
        }
        check(ink > 100, "rendered");
    }

    private static JButton button(Container parent, String text)
    {
        for (Component c : parent.getComponents())
            if (c instanceof JButton && text.equals(((JButton)c).getText())) return (JButton)c;
        throw new AssertionError("Missing button " + text);
    }

    private static boolean visibleLabel(Component c, String text)
    {
        if (!c.isVisible()) return false;
        if (c instanceof javax.swing.JLabel && text.equals(((javax.swing.JLabel)c).getText())) return true;
        if (c instanceof Container)
            for (Component child : ((Container)c).getComponents())
                if (visibleLabel(child, text)) return true;
        return false;
    }

    private static void sidebarLayout()
    {
        Snapshot s = Fixtures.max();
        s.logged.remove(32090); // One Medium requirement left, with completed categories to hide.
        s.rank();
        Board b = TrackerTest.setup(s);
        b.save.active.clear();
        Goal goal = new Goal("paint", "Miscellaneous", 3, "Get Shark paint",
            "Unlock this specific Collection Log slot.", "item:32090", 1, "slot");
        b.save.active.add(new Assignment(goal, s));
        TrackerView view = new TrackerView(s, b);
        check(view.tier == 3, "Medium article fixture");
        for (DisplayStyle style : DisplayStyle.values())
        {
            TrackerPanel panel = new TrackerPanel();
            panel.appearance(style, style, true);
            panel.present(view, null);
            paint(panel, 220, 595);
            Container body = panel.roll.getParent();
            JButton card = button(body, "");
            JButton pin = button(body, "Pin"), inspect = button(body, "Inspect"), wiki = button(body, "Wiki");
            check(!wiki.isVisible(), "collapsed task");
            card.doClick(0);
            paint(panel, 220, 595);
            check(wiki.isVisible() && wiki.getActionListeners().length == 1, "user-operated wiki link");
            check(pin.getX() >= 7 && wiki.getX() + wiki.getWidth() <= body.getWidth() - 7,
                "action row fits the card");
            check(pin.getX() + pin.getWidth() < inspect.getX()
                && inspect.getX() + inspect.getWidth() < wiki.getX()
                && card.getY() + card.getHeight() <= wiki.getY(), "distinct hit areas");
            if (style != DisplayStyle.DASHBOARD)
                check(panel.getInsets().right >= 20 && panel.getInsets().left >= 20, "clear frame edges");
            int full = body.getPreferredSize().height;
            panel.present(new TrackerView(s, b, true), null);
            paint(panel, 220, 595);
            if (style != DisplayStyle.DIARY)
                check(body.getPreferredSize().height < full, "hide completed requirements in sidebar");
            card.doClick(0);
            check(!wiki.isVisible() && !inspect.isVisible() && !pin.isVisible(), "collapse hides actions");
        }

        // The entire visible border must match a bare frame, including under the icon and meter.
        BufferedImage hud = new BufferedImage(TaskHud.MAX_WIDTH, TaskHud.MAX_HEIGHT, BufferedImage.TYPE_INT_ARGB);
        BufferedImage frame = new BufferedImage(hud.getWidth(), hud.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = hud.createGraphics();
        Dimension d = TaskHud.paint(g, view, DisplayStyle.DIARY, OverlayMode.ALL, null, true, 100);
        g.dispose();
        g = frame.createGraphics();
        ThemeArt.frame(g, 0, 0, d.width, d.height);
        g.dispose();
        int covered = 0;
        for (int y = 0; y < d.height; y++)
            for (int x = 0; x < d.width; x++)
                if ((x < 20 || y < 20 || x >= d.width - 20 || y >= d.height - 20)
                    && hud.getRGB(x, y) != frame.getRGB(x, y)) covered++;
        check(covered == 0, "large diary HUD clears all frame edges");
    }

    private static void verify()
    {
        TrackerPanel panel = new TrackerPanel();
        for (int rank = 1; rank <= 7; rank++)
        {
            Snapshot s = Fixtures.sample(rank);
            Board b = TrackerTest.setup(s);
            TrackerView view = new TrackerView(s, b);
            check(view.active.size() == 3 && view.tier == rank, "model");
            panel.present(view, null);
            check(buttons(panel) == 1, "navigation");
            TaskBook book = new TaskBook();
            book.present(view);
            check(book.results() == view.tasks.goals.size(), "all tiers by default");
            book.tier("Current pool");
            check(book.results() == view.eligible && view.eligible == 0 && !view.canRoll,
                "full board has no eligible rolls");
            book.showRolls(TaskBook.BLOCKED);
            check(book.results() == b.pool().size(), "full board explains all blocked rolls");
            check(visibleLabel(book, "BLOCKED"), "blocked page identifies blocked rolls");
            book.showRolls("Active tasks");
            check(book.results() == 3 && visibleLabel(book, "ACTIVE TASK") && !visibleLabel(book, "BLOCKED"),
                "active tasks keep their progress label even when the same goal cannot roll again");
            Board free = new Board(new Board.Save(), new java.util.Random(23));
            free.tick(s, 1);
            TrackerView open = new TrackerView(s, free);
            book.present(open);
            book.tier("Current pool");
            check(book.results() == open.eligible && open.eligible > 0 && open.canRoll, "available rolls");
            book.filter("xyz-nonexistent");
            check(book.results() == 0, "empty");
            book.filter("clue");
            check(book.results() > 0, "search");
            int filtered = book.results();
            book.present(open);
            check(book.results() == filtered, "preserve filter");
            book.filter("");
            book.category("Clues");
            check(book.results() == open.groups.get("Clues").size(), "clue category");
            book.category("All categories");
            check(book.results() == open.eligible, "restore categories");
            book.present(view);
            for (PanelStyle style : PanelStyle.values())
            {
                panel.style(style);
                for (int width : new int[]{220,242}) paint(panel, width, 595);
            }
            for (int i = 0; i < 5; i++)
            {
                book.select(i);
                paint(book,640,480);
                paint(book,824,570);
            }
            check(b.save.completed == 0 && b.save.active.size() == 3, "read only");
        }
        panel.present(null, "Waiting for your character…");
        ThemeArt.use(new PreviewArt());
        sidebarLayout();
        ThemeArt.use(null);
        check(TrackerArt.emblem(48).getWidth() == 48, "icon");
        System.out.println("Tracker sidebar passed (" + checks + " checks).");
    }

    public static void main(String[] args) throws Exception
    {
        if (!RuneLiteLAF.setup()) throw new AssertionError("LAF");
        SwingUtilities.invokeAndWait(PanelTest::verify);
    }
}
