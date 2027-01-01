package app.taskmaster;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.BiConsumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;
import javax.swing.plaf.basic.BasicScrollBarUI;

import static app.taskmaster.SidebarCanvas.*;

/** Tasks always advance through observations. Sidebar actions never change progress. */
final class TrackerPanel extends JPanel
{
    static final String DISPLAY_NAME = "Task Master";
    private static final BufferedImage EMBLEM = TrackerArt.emblem(26);
    private final String title;
    private DisplayStyle sidebar = DisplayStyle.COLLECTION_LOG;
    private DisplayStyle progression = DisplayStyle.COLLECTION_LOG;
    private PanelStyle layoutStyle = PanelStyle.COMPACT;
    private boolean larger;
    private Consumer<TrackerView> handler = v -> {};
    private BiConsumer<TrackerView,String> rerollHandler = (v, id) -> {};
    private Consumer<String> pinHandler = id -> {};
    private String status, expanded, pinned;
    private TrackerView view;
    private Map<String, List<Integer>> observed = Map.of();
    private JDialog window;
    private TaskBook book, embedded;
    private Runnable guide;
    private BiConsumer<TrackerView,Integer> modeHandler = (v, i) -> {};
    private boolean choosing;
    final JButton mode = new Action("Mode · Progression");
    final JButton[] choices = new JButton[Snapshot.TIERS.length];
    private final JButton hiscores = new Action("Community hiscores");
    private static final String PUBLISH_SETTING = "Task Master settings → Publish all characters";
    private JDialog codeDialog;
    private String menuPlayer, codeOwner, removalCode;
    final JButton roll = new Action("Roll a task");
    private final Action open = new Action("Tasks, ranks & history");
    private final Action inspect = new Action("Inspect");
    private final Action reroll = new Action("Reroll");
    private final Action paused = new Action("Paused tasks");
    private final Action blocked = new Action("Blocked rolls");
    private final Action pin = new Action("Pin");
    private final Action wiki = new Action("Wiki");
    private final Action[] cards = new Action[Board.SIZE];
    private final Body body = new Body();
    private final JScrollPane scroll = new JScrollPane(body);

    TrackerPanel() { this(DISPLAY_NAME); }

    TrackerPanel(String title)
    {
        super(new BorderLayout(0, 6));
        this.title = title;
        setBackground(STONE);
        for (int i = 0; i < cards.length; i++)
        {
            final int index = i;
            Action card = new Action("");
            cards[i] = card;
            card.setToolTipText("Click for details. Right-click to pin or unpin the overlay.");
            card.addActionListener(e ->
            {
                Goal goal = task(index);
                if (goal == null) return;
                expanded = goal.id.equals(expanded) ? null : goal.id;
                body.refresh();
                if (inspect.isVisible()) body.scrollRectToVisible(inspect.getBounds());
            });
            card.addMouseListener(new MouseAdapter()
            {
                @Override public void mouseClicked(MouseEvent e)
                {
                    if (SwingUtilities.isRightMouseButton(e)) togglePin(task(index));
                }
            });
            body.add(card);
        }
        body.add(mode);
        mode.setToolTipText("Choose a sandbox tier or follow your earned rank. Other boards are paused.");
        mode.addActionListener(e ->
        {
            choosing = !choosing;
            body.refresh();
            body.scrollRectToVisible(mode.getBounds());
        });
        for (int i = 0; i < choices.length; i++)
        {
            final int tier = i;
            JButton option = new Action(i == 0 ? "Progression" : Snapshot.TIERS[i]);
            choices[i] = option;
            option.addActionListener(e ->
            {
                choosing = false;
                body.refresh();
                if (view != null && view.logSynced && view.mode != tier) modeHandler.accept(view, tier);
            });
            body.add(option);
        }
        body.add(roll);
        body.add(hiscores);
        hiscores.setToolTipText("<html>Click for standings. Right-click for publishing status and controls.<br>"
            + "To join, enable " + PUBLISH_SETTING + ".</html>");
        hiscores.addActionListener(e -> net.runelite.client.util.LinkBrowser.browse(
            "https://task-master-hiscores.tyleralthouse1994.chatgpt.site/"));
        body.add(inspect);
        body.add(paused);
        body.add(blocked);
        body.add(reroll);
        paused.addActionListener(e -> openRolls(TaskBook.PAUSED));
        blocked.addActionListener(e -> openRolls(TaskBook.BLOCKED));
        reroll.addActionListener(e -> confirmReroll());
        body.add(pin);
        body.add(wiki);
        wiki.setToolTipText("Open the Old School RuneScape Wiki in your browser");
        wiki.addActionListener(e ->
        {
            Goal goal = details();
            if (goal != null) Wiki.open(goal);
        });
        pin.addActionListener(e -> togglePin(details()));
        inspect.addActionListener(e -> openBook(details()));
        roll.addActionListener(e -> { if (view != null && view.canRoll) handler.accept(view); });
        open.addActionListener(e -> openBook(null));
        open.setToolTipText("Tasks, ranks, skills and history");
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getViewport().setScrollMode(javax.swing.JViewport.SIMPLE_SCROLL_MODE);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(6, 0));
        scroll.getVerticalScrollBar().setUI(new BasicScrollBarUI()
        {
            @Override protected void configureScrollBarColors()
            {
                trackColor = DARK;
                thumbColor = new Color(0x79694f);
            }
            @Override protected JButton createIncreaseButton(int i) { return blank(); }
            @Override protected JButton createDecreaseButton(int i) { return blank(); }
            private JButton blank()
            {
                JButton b = new JButton();
                b.setPreferredSize(new Dimension(0, 0));
                return b;
            }
        });
        add(scroll, BorderLayout.CENTER);
        add(open, BorderLayout.SOUTH);
        dimensions();
        present(null, "Log in to see your tasks.");
    }

    private void dimensions()
    {
        int margin = dark() ? 10 : 22;
        setBorder(BorderFactory.createEmptyBorder((dark() ? 50 : 63) + (larger ? 4 : 0), margin, margin, margin));
        open.setPreferredSize(new Dimension(184, larger ? 40 : 36));
    }

    void onMode(BiConsumer<TrackerView,Integer> handler) { modeHandler = handler; }
    void onReroll(BiConsumer<TrackerView,String> handler) { rerollHandler = handler; }
    void onRoll(Consumer<TrackerView> handler) { this.handler = handler; }
    void onPin(Consumer<String> handler) { this.pinHandler = handler; }

    void hiscores(String player, String message, String name, String code, Runnable hide, Runnable resume, Consumer<String> link)
    {
        menuPlayer = player;
        JPopupMenu old = hiscores.getComponentPopupMenu();
        if (old != null) old.setVisible(false);
        if (codeDialog != null && (!Objects.equals(name, codeOwner) || !Objects.equals(code, removalCode)))
        {
            codeDialog.dispose();
            codeDialog = null;
        }
        codeOwner = name;
        removalCode = code;
        JPopupMenu menu = new JPopupMenu();
        menu.add((name == null ? "" : name + " · ") + message).setEnabled(false);
        menu.add(PUBLISH_SETTING).setEnabled(false);
        if (name != null && code != null || hide != null || resume != null) menu.addSeparator();
        if (name != null && code != null) option(menu, "View removal code", this::showRemovalCode);
        if (hide != null) option(menu, "Remove and keep private", hide);
        if (link != null) option(menu, "Link existing entry", () -> linkExisting(menu, name, link));
        if (resume != null) option(menu, link != null ? "Retry enrollment" : "Resume publishing", resume);
        hiscores.setComponentPopupMenu(menu);
    }

    private void option(JPopupMenu menu, String text, Runnable action)
    {
        JMenuItem item = menu.add(text);
        item.addActionListener(e ->
        {
            if (menu == hiscores.getComponentPopupMenu()) action.run();
        });
    }

    private void linkExisting(JPopupMenu menu, String name, Consumer<String> link)
    {
        javax.swing.JPasswordField field = new javax.swing.JPasswordField(36);
        int choice = JOptionPane.showConfirmDialog(this, new Object[]{
            "Link " + name + " to its existing entry.",
            "On the website, open My characters and select Copy code.",
            "Paste the private removal code here to sync earned progress.", field
        }, "Task Master · Link existing entry", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION || menu != hiscores.getComponentPopupMenu()) return;
        String value = new String(field.getPassword()).trim();
        field.setText("");
        if (!value.matches("(?i)[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}"))
        {
            JOptionPane.showMessageDialog(this, "Paste the complete removal code for " + name + ".",
                "Task Master", JOptionPane.WARNING_MESSAGE);
            return;
        }
        link.accept(value);
    }

    private void showRemovalCode()
    {
        if (codeDialog != null) codeDialog.dispose();
        JTextField field = new JTextField(removalCode, 36);
        field.setEditable(false);
        field.setCaretPosition(0);
        JOptionPane notice = new JOptionPane(new Object[]{
            "Private removal code for " + codeOwner, field,
            "On the site, choose Join the board → Remove with code.",
            "Enter the name and code. Anyone with this code can remove the entry."
        }, JOptionPane.PLAIN_MESSAGE);
        codeDialog = notice.createDialog(this, "Task Master · Community hiscores");
        codeDialog.setModal(false);
        codeDialog.setVisible(true);
    }

    void pinned(String goalId)
    {
        if (Objects.equals(pinned, goalId)) return;
        pinned = goalId;
        body.refresh();
    }

    private void togglePin(Goal goal)
    {
        if (goal != null) pinHandler.accept(goal.id.equals(pinned) ? null : goal.id);
    }

    private Goal task(int index)
    {
        return view == null || index >= view.active.size() ? null : view.active.get(index).goal;
    }

    private Goal details()
    {
        if (view == null || expanded == null) return null;
        for (TrackerView.Card c : view.active) if (c.goal.id.equals(expanded)) return c.goal;
        return null;
    }

    void guide(Runnable action) { guide = action; }
    void guide(TaskBook target) { embedded = target; }

    private void confirmReroll()
    {
        TrackerView before = view;
        Goal goal = details();
        if (goal == null || !reroll.isEnabled()) return;
        Object[] options = {"Keep task", "Reroll"};
        int answer = JOptionPane.showOptionDialog(this, new Object[]{
            goal.title, "Replace this assignment and reset your streak?",
            "Progress on this roll will be lost. Account unlocks stay saved."},
            "Task Master · Reroll", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
        if (answer == 1 && before == view && goal == details()) rerollHandler.accept(before, goal.id);
    }

    private void openRolls(String filter)
    {
        openBook(null);
        TaskBook target = embedded != null ? embedded : book;
        if (target != null) target.showRolls(filter);
    }

    private void openBook(Goal goal)
    {
        if (view == null) return;
        if (embedded != null)
        {
            if (goal != null) embedded.inspect(goal);
            else embedded.select(1);
            return;
        }
        if (guide != null) { guide.run(); return; }
        if (window == null || !window.isDisplayable())
        {
            Window owner = SwingUtilities.getWindowAncestor(this);
            window = new JDialog(owner, title);
            window.setUndecorated(true);
            window.getRootPane().setWindowDecorationStyle(javax.swing.JRootPane.NONE);
            window.setIconImage(TrackerArt.emblem(32));
            window.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
            book = new TaskBook();
            book.appearance(progression, larger);
            window.setContentPane(new BookFrame(book, () -> progression));
            window.setMinimumSize(new Dimension(650, 514));
            window.setSize(834, 604);
            window.setLocationRelativeTo(owner);
        }
        book.present(view);
        if (goal != null) book.inspect(goal);
        else book.select(1);
        window.setVisible(true);
        window.toFront();
    }

    void close()
    {
        hiscores(null, "Publishing is off", null, null, null, null, null);
        if (window != null)
        {
            window.dispose();
            window = null;
            book = null;
        }
    }

    // A saved task stores its count, not a list of item IDs. Show "This roll"
    // only when every credited clue slot was observed during this session.
    private Map<String, List<Integer>> additions(TrackerView next)
    {
        if (!view.logSynced || !next.logSynced) return Map.of();
        if (view == next) return observed;
        Map<String,List<Integer>> result = new HashMap<>();
        for (TrackerView.Card card : next.active)
        {
            if (card.progress == 0 || !"Clues".equals(card.goal.category)) continue;
            Set<Integer> pool = next.ranks[next.rollTier].allocation.pool(card.goal.key);
            if (pool == null) continue;
            for (TrackerView.Card before : view.active)
            {
                // Assignment goals retain their identity across views of the same roll.
                if (before.goal != card.goal) continue;
                List<Integer> ids = new ArrayList<>(observed.getOrDefault(card.goal.id, List.of()));
                if (ids.size() != before.progress) break;
                for (int id : pool)
                    if (next.logged.contains(id) && !view.logged.contains(id)) ids.add(id);
                if (ids.size() == card.progress && next.logged.containsAll(ids))
                    result.put(card.goal.id, List.copyOf(ids));
                break;
            }
        }
        return result;
    }

    void present(TrackerView next, String message)
    {
        boolean reset = next == null || view == null || !next.name.equals(view.name);
        if (reset && next != null && !next.name.equals(menuPlayer))
            hiscores(null, "Publishing is off", null, null, null, null, null);
        if (reset || next.mode != view.mode || !next.logSynced)
        {
            expanded = null;
            choosing = false;
        }
        observed = reset ? Map.of() : additions(next);
        view = next;
        if (details() == null) expanded = null;
        if (view != null)
            hiscores.setToolTipText("<html>Public score · " + view.publicScore.label()
                + "<br>" + view.scoreHint()
                + "<br>Click for standings. Right-click for publishing controls.</html>");
        status = message;
        roll.setEnabled(view != null && view.canRoll);
        roll.setVisible(roll.isEnabled());
        open.setEnabled(view != null);
        open.setText(view == null ? "Waiting for login" : "Tasks, ranks & history");
        if (view == null) close();
        else if (book != null && window.isShowing()) book.present(view);
        body.refresh();
        if (reset) scroll.getVerticalScrollBar().setValue(0);
        repaint();
    }

    void style(PanelStyle style)
    {
        if (layoutStyle == style) return;
        layoutStyle = style;
        body.refresh();
    }

    void appearance(DisplayStyle sidebar, DisplayStyle progression, boolean larger)
    {
        if (this.sidebar == sidebar && this.progression == progression && this.larger == larger) return;
        this.sidebar = sidebar;
        this.progression = progression;
        this.larger = larger;
        if (book != null) book.appearance(progression, larger);
        if (window != null) window.repaint();
        if (embedded != null) embedded.appearance(progression, larger);
        dimensions();
        body.refresh();
        revalidate();
        repaint();
    }

    void repaintArt()
    {
        repaint();
        if (window != null) window.repaint();
        if (embedded != null) embedded.repaint();
    }

    private boolean dark() { return sidebar == DisplayStyle.DASHBOARD; }

    @Override protected void paintComponent(Graphics graphics)
    {
        Graphics2D g = (Graphics2D) graphics.create();
        int w = getWidth(), h = getHeight();
        if (dark())
        {
            g.setColor(DARK);
            g.fillRect(0, 0, w, h);
            g.setColor(new Color(0x202020));
            g.fillRect(0, 0, w, getInsets().top - 6);
            g.setColor(new Color(0x505050));
            g.drawLine(0, getInsets().top - 6, w, getInsets().top - 6);
        }
        else
        {
            ThemeArt.frame(g, 0, 0, w, h);
            g.setColor(new Color(0x2d261d));
            g.drawLine(20, getInsets().top - 6, w - 21, getInsets().top - 6);
            g.setColor(new Color(0x776c5b));
            g.drawLine(20, getInsets().top - 5, w - 21, getInsets().top - 5);
        }
        Font f = ThemeArt.font(larger ? 22 : 20, true, larger);
        int x = (w - g.getFontMetrics(f).stringWidth(title) - 34) / 2;
        int y = (getInsets().top - 6 + (dark() ? 0 : 20)) / 2;
        image(g, EMBLEM, x + 13, y);
        label(g, title, x + 34, y, ORANGE, f);
        g.dispose();
    }
    static void text(Graphics2D g, String s, int x, int y, Color color, Font font)
    {
        g.setFont(font);g.setColor(color);g.drawString(s,x,y);
    }

    static void right(Graphics2D g, String s, int x, int y, Color color, Font font)
    {
        text(g,s,x-g.getFontMetrics(font).stringWidth(s),y,color,font);
    }

    static List<String> wrap(Graphics2D g, String s, int width, Font font)
    {
        List<String> rows = new ArrayList<>();
        String line = "";
        for (String word : s.split("\\s+"))
        {
            if (word.isEmpty()) continue;
            String next = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && g.getFontMetrics(font).stringWidth(next) > width)
            {
                rows.add(line);
                line = word;
            }
            else line = next;
            while (g.getFontMetrics(font).stringWidth(line) > width && line.length() > 1)
            {
                int n = line.length()-1;
                while (n > 1 && g.getFontMetrics(font).stringWidth(line.substring(0,n)) > width) n--;
                rows.add(line.substring(0,n));
                line = line.substring(n);
            }
        }
        if (!line.isEmpty()) rows.add(line);
        return rows;
    }

    private final class Action extends JButton
    {
        Action(String text)
        {
            super(text);
            setOpaque(false);
            setBorder(null);
            setContentAreaFilled(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addFocusListener(new java.awt.event.FocusAdapter()
            {
                @Override public void focusGained(java.awt.event.FocusEvent e)
                {
                    scrollRectToVisible(new Rectangle(0, 0, getWidth(), getHeight()));
                }
            });
        }

        @Override protected void paintComponent(Graphics graphics)
        {
            Graphics2D g = (Graphics2D) graphics.create();
            int w = getWidth(), h = getHeight();
            boolean hot = getModel().isRollover() || getModel().isPressed();
            if (!getText().isEmpty())
            {
                if (dark()) box(g, 0, 0, w, h, hot ? new Color(0x434343) : new Color(0x373737));
                else ThemeArt.stone(g, 0, 0, w, h, hot);
                String s = getText();
                if (this == open && isEnabled())
                    s = progression == DisplayStyle.DIARY ? "View diary"
                        : progression == DisplayStyle.COLLECTION_LOG ? "View collection log" : "View progression";
                Color c = !isEnabled() ? TAN : hot || this == roll || this == mode && view != null && view.mode != 0 ? dark() ? ORANGE : YELLOW : Color.WHITE;
                Font f = ThemeArt.font(larger ? 18 : 16, true, larger);
                if (g.getFontMetrics(f).stringWidth(s) > w - 14)
                    f = ThemeArt.font(16, true);
                if (g.getFontMetrics(f).stringWidth(s) > w - 14)
                    f = TrackerArt.font(11, true);
                label(g, s, (w - g.getFontMetrics(f).stringWidth(s)) / 2, h / 2, c, f);
            }
            if (hasFocus() || (hot && getText().isEmpty()))
            {
                g.setColor(hasFocus() ? YELLOW : ORANGE);
                g.drawRect(2, 2, w - 5, h - 5);
            }
            g.dispose();
        }
    }

    /** Retain native focusable controls while drawing the client-style card artwork underneath. */
    private final class Body extends JPanel implements Scrollable
    {
        private SidebarCanvas canvas;
        Body()
        {
            super(null);
            setOpaque(false);
            setToolTipText("");
        }

        @Override public String getToolTipText(MouseEvent e)
        {
            return canvas == null ? null : canvas.tierHint(e.getX(), e.getY());
        }

        void refresh()
        {
            canvas = null;
            doLayout();
            revalidate();
            repaint();
        }

        @Override public void doLayout()
        {
            int width = Math.max(120, getWidth() > 0 ? getWidth() : 202);
            if (canvas != null && canvas.width == width) return;
            canvas = new SidebarCanvas(width, sidebar, layoutStyle, larger);
            mode.setText(choosing ? "Cancel" : view == null || view.mode == 0
                ? "Mode · Progression" : "Sandbox · " + Snapshot.TIERS[view.mode]);
            canvas.compose(view, status, pinned, expanded, observed, roll, cards, inspect, pin, wiki,
                mode, choices, choosing, hiscores, reroll, paused, blocked);
        }

        @Override protected void paintComponent(Graphics graphics)
        {
            if (canvas == null) return;
            Graphics2D g = (Graphics2D) graphics.create();
            canvas.paint(g, getHeight());
            g.dispose();
        }

        @Override public Dimension getPreferredSize() { return new Dimension(190, canvas == null ? 100 : canvas.height); }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return getParent() != null && getPreferredSize().height < getParent().getHeight(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int axis, int d) { return 18; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int axis, int d) { return Math.max(18, r.height - 18); }
    }
}
