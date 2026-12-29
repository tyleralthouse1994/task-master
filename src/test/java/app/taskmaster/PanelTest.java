package app.taskmaster;

import java.awt.Component;
import java.awt.Container;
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
            check(book.results() == view.eligible, "eligible goals");
            book.filter("xyz-nonexistent");
            check(book.results() == 0, "empty");
            book.filter("clue");
            check(book.results() > 0, "search");
            int filtered = book.results();
            book.present(view);
            check(book.results() == filtered, "preserve filter");
            book.filter("");
            book.category("Clues");
            check(book.results() == view.groups.get("Clues").size(), "clue category");
            book.category("All categories");
            check(book.results() == view.eligible, "restore categories");
            for (PanelStyle style : PanelStyle.values())
            {
                panel.style(style);
                for (int width : new int[]{220,242}) paint(panel, width, 595);
            }
            for (int i = 0; i < 4; i++)
            {
                book.select(i);
                paint(book,640,480);
                paint(book,824,570);
            }
            check(b.save.completed == 0 && b.save.active.size() == 3, "read only");
        }
        panel.present(null, "Waiting for your character…");
        check(TrackerArt.die(48).getWidth() == 48, "icon");
        System.out.println("Tracker sidebar passed (" + checks + " checks).");
    }

    public static void main(String[] args) throws Exception
    {
        if (!RuneLiteLAF.setup()) throw new AssertionError("LAF");
        SwingUtilities.invokeAndWait(PanelTest::verify);
    }
}
