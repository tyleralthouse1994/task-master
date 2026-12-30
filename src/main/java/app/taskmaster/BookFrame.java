package app.taskmaster;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.function.Supplier;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/** Local decoration for the modeless book. All input stays inside this window. */
final class BookFrame extends JPanel
{
    private static final int EDGE = 5;
    private static final int BAR = 29;
    private final Supplier<DisplayStyle> style;
    private final TaskBook book;
    private final JButton close;

    BookFrame(TaskBook book, Supplier<DisplayStyle> style)
    {
        super(null);
        this.style = style;
        this.book = book;
        close = new JButton()
        {
            @Override protected void paintComponent(Graphics graphics)
            {
                Graphics2D g = (Graphics2D) graphics.create();
                boolean hot = getModel().isRollover() || getModel().isPressed() || hasFocus();
                BufferedImage icon = dark() ? null : ThemeArt.sprite(hot ? 536 : 535);
                if (icon != null)
                    g.drawImage(icon, (getWidth() - icon.getWidth()) / 2, (getHeight() - icon.getHeight()) / 2, null);
                else
                {
                    if (hot)
                    {
                        g.setColor(new Color(0x963831));
                        g.fillRect(0, 0, getWidth(), getHeight());
                    }
                    g.setColor(hot ? Color.WHITE : TrackerArt.ASH);
                    g.setStroke(new java.awt.BasicStroke(2));
                    int x = getWidth() / 2, y = getHeight() / 2;
                    g.drawLine(x - 4, y - 4, x + 4, y + 4);
                    g.drawLine(x - 4, y + 4, x + 4, y - 4);
                }
                g.dispose();
            }
        };
        close.setOpaque(false);
        close.setBorder(null);
        close.setRolloverEnabled(true);
        close.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        close.getAccessibleContext().setAccessibleName("Close Task Master");
        close.setToolTipText("Close (Esc)");
        close.addActionListener(e ->
        {
            Window window = SwingUtilities.getWindowAncestor(this);
            if (window != null) window.dispose();
        });
        registerKeyboardAction(e -> close.doClick(0), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
            WHEN_IN_FOCUSED_WINDOW);
        book.setCursor(Cursor.getDefaultCursor());
        add(book);
        add(close);
        Drag drag = new Drag();
        addMouseListener(drag);
        addMouseMotionListener(drag);
    }

    private boolean dark() { return style.get() == DisplayStyle.DASHBOARD; }

    @Override public void doLayout()
    {
        close.setBounds(getWidth() - EDGE - 32, EDGE, 32, BAR - EDGE);
        book.setBounds(EDGE, BAR, getWidth() - EDGE * 2, getHeight() - BAR - EDGE);
    }

    @Override protected void paintComponent(Graphics graphics)
    {
        Graphics2D g = (Graphics2D) graphics.create();
        int w = getWidth(), h = getHeight();
        boolean dark = dark();
        g.setColor(dark ? new Color(0x202020) : new Color(0x2d261d));
        g.fillRect(0, 0, w, h);
        if (dark)
        {
            g.setColor(new Color(0x444444));
            g.drawRect(0, 0, w - 1, h - 1);
            g.drawLine(0, BAR - 1, w - 1, BAR - 1);
        }
        else ThemeArt.etch(g, 0, 0, w, BAR + 2);
        // The game title, character and tabs are already in the book itself.
        g.setColor(dark ? new Color(0x878787) : new Color(0xb19971));
        for (int x = w / 2 - 17; x <= w / 2 + 15; x += 5)
            for (int y = 13; y <= 18; y += 5) g.fillRect(x, y, 3, 2);
        g.dispose();
    }

    private static int edge(int p, int length)
    {
        return p < EDGE ? -1 : p >= length - EDGE ? 1 : 0;
    }

    // A resize from the top or left must keep the opposite edge fixed,
    // even if the pointer continues past the minimum size.
    static Rectangle bounds(Rectangle start, Dimension min, int x, int y, int dx, int dy)
    {
        if (x == 0 && y == 0) return new Rectangle(start.x + dx, start.y + dy, start.width, start.height);
        int w = Math.max(min.width, start.width + x * dx);
        int h = Math.max(min.height, start.height + y * dy);
        return new Rectangle(start.x + (x < 0 ? start.width - w : 0),
            start.y + (y < 0 ? start.height - h : 0), w, h);
    }

    private final class Drag extends MouseAdapter
    {
        private final int[][] cursors = {
            {Cursor.NW_RESIZE_CURSOR, Cursor.N_RESIZE_CURSOR, Cursor.NE_RESIZE_CURSOR},
            {Cursor.W_RESIZE_CURSOR, Cursor.MOVE_CURSOR, Cursor.E_RESIZE_CURSOR},
            {Cursor.SW_RESIZE_CURSOR, Cursor.S_RESIZE_CURSOR, Cursor.SE_RESIZE_CURSOR}
        };
        private Point press;
        private Rectangle start;
        private int x, y;

        @Override public void mouseMoved(MouseEvent e)
        {
            if (book.getBounds().contains(e.getPoint())) return;
            x = edge(e.getX(), getWidth());
            y = edge(e.getY(), getHeight());
            setCursor(Cursor.getPredefinedCursor(cursors[y + 1][x + 1]));
        }

        @Override public void mousePressed(MouseEvent e)
        {
            Window window = SwingUtilities.getWindowAncestor(BookFrame.this);
            if (window == null || !SwingUtilities.isLeftMouseButton(e) || book.getBounds().contains(e.getPoint())) return;
            mouseMoved(e);
            press = e.getLocationOnScreen();
            start = window.getBounds();
        }

        @Override public void mouseDragged(MouseEvent e)
        {
            Window window = SwingUtilities.getWindowAncestor(BookFrame.this);
            if (start != null && window != null)
                window.setBounds(bounds(start, window.getMinimumSize(), x, y,
                    e.getXOnScreen() - press.x, e.getYOnScreen() - press.y));
        }

        @Override public void mouseReleased(MouseEvent e) { start = null; }
    }
}
