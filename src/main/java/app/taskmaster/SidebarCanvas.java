package app.taskmaster;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.JButton;

import static app.taskmaster.Catalog.num;
import static app.taskmaster.Snapshot.TIERS;

/** Layout is rebuilt on view/style/width changes. Painting can then load sprites asynchronously. */
final class SidebarCanvas
{
    static final Color ORANGE = new Color(0xff981f);
    static final Color YELLOW = new Color(0xffff00);
    static final Color STONE = new Color(0x493e33);
    static final Color DARK = new Color(0x272727);
    static final Color TAN = new Color(0xe6d3aa);
    private static final Color CARD = new Color(0x1e1e1e);
    private static final Color MUTED = new Color(0xc7c7c7);
    private static final Color GREEN = new Color(0x75e67c);
    private final DisplayStyle style;
    private final PanelStyle layout;
    private final boolean dark;
    private final Font normal, bold;
    private final int line;
    private final List<Consumer<Graphics2D>> layers = new ArrayList<>();
    private final Graphics2D metrics = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB).createGraphics();
    final int width;
    int height;
    private int lower = -1;
    private int afterCards;
    private Consumer<Graphics2D> hintLayer;

    SidebarCanvas(int width, DisplayStyle style, PanelStyle layout, boolean larger)
    {
        this.width = width;
        this.style = style;
        this.layout = layout;
        dark = style == DisplayStyle.DASHBOARD;
        normal = ThemeArt.font(larger ? 18 : 16, false);
        bold = ThemeArt.font(larger ? 18 : 16, true);
        line = larger ? 22 : 18;
    }

    static void image(Graphics2D g, BufferedImage icon, int cx, int cy)
    {
        if (icon != null) g.drawImage(icon, cx - icon.getWidth() / 2, cy - icon.getHeight() / 2, null);
    }

    static void label(Graphics2D g, String s, int x, int cy, Color c, Font f)
    {
        if (f.getSize() == 18 || f.getSize() == 22)
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(f);
        int y = cy + (g.getFontMetrics().getAscent() - g.getFontMetrics().getDescent()) / 2;
        g.setColor(Color.BLACK);
        g.drawString(s, x + 1, y + 1);
        g.setColor(c);
        g.drawString(s, x, y);
    }

    static void box(Graphics2D g, int x, int y, int w, int h, Color c)
    {
        g.setColor(c);
        g.fillRect(x, y, w, h);
        g.setColor(new Color(0x151515));
        g.drawRect(x, y, w - 1, h - 1);
        g.setColor(new Color(0x16ffffff, true));
        g.drawLine(x + 1, y + 1, x + w - 2, y + 1);
    }

    void paint(Graphics2D g, int available)
    {
        for (int i = 0; i < layers.size(); i++)
        {
            if (i == lower && available > height)
            {
                if (hintLayer != null && available - height > line + 10) hintLayer.accept(g);
                g.translate(0, available - height);
            }
            layers.get(i).accept(g);
        }
    }

    private int span(String s, Font f) { return metrics.getFontMetrics(f).stringWidth(s); }

    private void text(String s, int x, int cy, Color c, Font f)
    {
        layers.add(g -> label(g, s, x, cy, c, f));
    }

    private void centered(String s, int cy, Color c)
    {
        text(s, (width - span(s, normal)) / 2, cy, c, normal);
    }

    private void note(String s, int x, int margin, Color c, Font f)
    {
        for (String row : TrackerPanel.wrap(metrics, s, width - x - margin, f))
        {
            text(row, x, height + line / 2, c, f);
            height += line;
        }
    }

    /** Wrap the label before it can collide with a value in the right column. */
    private void pair(String s, String value, int x, int margin, Color c, Font f)
    {
        int right = width - margin - span(value, normal);
        if (x + span(s, f) + 5 > right)
            note(s, x, margin, c, f);
        else
            text(s, x, height + line / 2, c, f);
        text(value, Math.max(1, right), height + line / 2, Color.WHITE, normal);
        height += line;
    }

    private void divider()
    {
        int y = height;
        layers.add(g ->
        {
            g.setColor(new Color(0x26ffffff, true));
            g.drawLine(2, y, width - 3, y);
        });
    }

    private void panel(int index, int y, boolean pinned)
    {
        int h = height - y;
        layers.add(index, g ->
        {
            if (dark) box(g, 0, y, width, h, CARD);
            else ThemeArt.etch(g, 0, y, width, h);
            if (pinned)
            {
                g.setColor(ORANGE);
                g.fillRect(2, y + 5, 2, h - 10);
            }
        });
    }

    private static String ratio(int have, int need)
    {
        return (have < 0 ? "?" : num(have)) + " / " + num(need);
    }

    private void meter(int margin, int h, double fraction, String caption)
    {
        int y = height;
        layers.add(g -> ThemeArt.meter(g, margin, y, width - 2 * margin, h, fraction, dark));
        if (caption != null) centered(caption, y + h / 2, Color.WHITE);
        height += h;
    }

    private void account(TrackerView v, Progress p)
    {
        int cy = height + 17;
        if (dark)
        {
            layers.add(g -> image(g, ThemeArt.icon("Character", "Total level"), 14, cy - 6));
            pair(v.name, TIERS[v.tier] + " tier", 32, 2, Color.WHITE, bold);
            height += 10;
            int start = height, index = layers.size();
            height += 9;
            String title = v.tier < 7 ? "Road to " + TIERS[v.tier + 1] : "Grandmaster";
            pair(title, ratio(p.met, p.checks.size()), 9, 9, ORANGE, bold);
            height += 6;
            meter(9, 6, (double) p.met / p.checks.size(), null);
            height += 6;
            Progress.Check total = p.checks.get(0);
            pair(v.tier < 7 ? "Total level" : "Maxed skills", total.text(), 9, 9, MUTED, normal);
            height += 9;
            panel(index, start, false);
        }
        else
        {
            layers.add(g -> image(g, v.tier == 1 ? ThemeArt.item(11849)
                : ThemeArt.sprite(3391 + v.tier), 18, cy));
            if (style == DisplayStyle.DIARY)
            {
                pair(v.name, TIERS[v.tier], 42, 4, YELLOW, bold);
                pair("Level " + v.combat, num(v.total) + " total", 42, 4, Color.WHITE, normal);
                height += 7;
                String label = ratio(p.met, p.checks.size());
                if (span(label + " requirements", normal) < width - 16) label += " requirements";
                meter(4, line + 4, (double) p.met / p.checks.size(), label);
            }
            else
            {
                String title = TIERS[v.tier];
                String count = ratio(p.slots, p.required);
                if (span(title + " collection", bold) + span(count, normal) <= width - 53) title += " collection";
                pair(title, count, 41, 2, ORANGE, bold);
                int y = height + 4;
                layers.add(g -> ThemeArt.meter(g, 41, y, width - 43, 9,
                    (double) Math.max(0, p.slots) / Math.max(1, p.required), false));
                height += 16;
            }
        }
        height += 12;
    }

    private void ring(int cx, int cy, double fraction)
    {
        layers.add(g ->
        {
            Graphics2D t = (Graphics2D) g.create();
            t.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            t.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            t.setColor(new Color(0x716a60));
            t.drawOval(cx - 23, cy - 23, 46, 46);
            t.setColor(GREEN);
            t.drawArc(cx - 23, cy - 23, 46, 46, 90, -(int) Math.round(fraction * 360));
            t.dispose();
        });
    }

    private void logDetail(TrackerView v, Page page, Goal goal, List<Integer> earned)
    {
        Set<Integer> pool = Page.POOLS.get(goal.key);
        if (pool == null || !v.logSynced) return;
        int count = LogGoals.count(v.logged, pool);
        if (page.category.equals("Clues") || page.category.equals("Pets") || page.category.equals("Jars")
            || pool.size() == 1 || count == pool.size())
        {
            pair("Slots logged", ratio(count, pool.size()), 10, 10, TAN, normal);
            if (!earned.isEmpty())
            {
                int y = height + 20;
                int cap = Math.max(1, (width - 24 - span("This roll", normal)) / 36);
                int n = Math.min(cap, earned.size());
                text("This roll", 10, y, TAN, normal);
                for (int i = 0; i < n; i++)
                {
                    int id = earned.get(i), cx = width - 27 - 36 * (n - i - 1);
                    layers.add(g -> image(g, ThemeArt.item(id), cx, y));
                }
                height += 36;
            }
            return;
        }
        List<Integer> ids = new ArrayList<>();
        for (int id : pool) if (!v.logged.contains(id) && (v.tier != 7 || page.finalIds.contains(id))) ids.add(id);
        if (ids.isEmpty()) return;
        String caption = ids.size() == 1 ? "Missing reward"
            : ids.size() <= 3 ? "Any one of these drops" : "Missing examples";
        centered(caption, height + line / 2, TAN);
        height += line + 4;
        int n = Math.min(3, ids.size()), cy = height + 19;
        for (int i = 0; i < n; i++)
        {
            int id = ids.get(i), cx = width / 2 + (i * 2 - n + 1) * Math.min(29, (width - 14) / 6);
            layers.add(g ->
            {
                box(g, cx - 21, cy - 19, 43, 38, new Color(0x342c24));
                image(g, ThemeArt.item(id), cx, cy);
            });
        }
        height += 38;
    }

    private void taskHeader(Goal goal, Page page, TrackerView.Card card, int x)
    {
        boolean unique = page != null && Set.of("unique", "uniques").contains(goal.unit);
        String title = unique && goal.category.equals("Clues") ? page.name + " clues" : goal.title;
        String detail = unique ? goal.amount + " new " + goal.unit : goal.category;
        note(title, x, 9, ORANGE, bold);
        if (dark || layout == PanelStyle.RINGS)
            pair(detail, ratio(card.progress, goal.amount), x, 9, Color.WHITE, normal);
        else
            note(detail, x, 9, Color.WHITE, normal);
    }

    private void task(TrackerView v, Progress p, TrackerView.Card card, boolean first,
        boolean pinned, boolean expanded, List<Integer> earned, JButton action, JButton inspect, JButton pin)
    {
        Goal goal = card.goal;
        boolean rings = layout == PanelStyle.RINGS;
        boolean details = expanded || (layout == PanelStyle.FOCUS && first);
        Page page = Page.OWNER.get(goal.key);
        int top = height, index = layers.size();
        height += 10;
        if (pinned)
        {
            text("Pinned", 11, height + line / 2, YELLOW, bold);
            height += line + 3;
        }
        int header = height;
        taskHeader(goal, page, card, rings ? 67 : 50);
        height = Math.max(height, header + (rings ? 50 : 34));
        int cy = (height + header) / 2;
        if (rings) ring(33, cy, card.fraction);
        layers.add(g -> image(g, ThemeArt.icon(goal), rings ? 33 : 27, cy));
        if (!rings)
        {
            height += 7;
            meter(10, dark ? 6 : line + 4, card.fraction, dark ? null : ratio(card.progress, goal.amount));
        }
        if (page != null && style == DisplayStyle.DIARY && page.targets[v.tier] > 0)
        {
            height += 7;
            pair(TIERS[v.tier] + " target", ratio(p.allocation.credit.getOrDefault(page, 0), page.targets[v.tier]),
                10, 10, TAN, normal);
        }
        else if (page != null && style == DisplayStyle.COLLECTION_LOG)
        {
            height += 6;
            logDetail(v, page, goal, earned);
        }
        if (details)
        {
            height += 7;
            note(goal.detail, 10, 10, dark ? MUTED : TAN, normal);
            height += 4;
            note(card.counter, 10, 10, GREEN, normal);
        }
        height += 10;
        action.setBounds(0, top, width, height - top);
        action.setVisible(true);
        action.getAccessibleContext().setAccessibleName(goal.title + ", " + card.counter
            + (pinned ? ", pinned" : "") + (expanded ? ", hide details" : ", show details"));
        if (expanded)
        {
            int w = (width - 24) / 2;
            pin.setText(pinned ? "Unpin" : "Pin");
            pin.setBounds(9, height, w, 33);
            inspect.setBounds(14 + w, height, w, 33);
            pin.setVisible(true);
            inspect.setVisible(true);
            height += 42;
        }
        panel(index, top, pinned);
        height += style == DisplayStyle.DIARY ? 11 : 7;
    }

    private void character(Progress p)
    {
        text("Character", 2, height + line / 2, ORANGE, bold);
        height += line + 4;
        for (Progress.Check check : p.checks)
        {
            if (!check.category.equals("Character") || check == p.checks.get(0)) continue;
            int top = height;
            String title = check.title;
            if (title.startsWith("Diaries")) title = "Diaries";
            if (title.startsWith("Combat Achievement")) title = "CA points";
            if (title.startsWith("Quests and")) title = "Quest journal";
            int margin = 38;
            int size = 36;
            if (span(title, normal) + span(check.text(), normal) + margin + 8 > width) size = 2 * line + 5;
            int cy = top + size / 2;
            layers.add(g -> image(g, ThemeArt.icon(check.category, check.title), 18, cy));
            height += (size > 36 ? 2 : (size - line) / 2);
            pair(title, check.text(), margin, 2, check.met() ? GREEN : Color.WHITE, normal);
            height = Math.max(height, top + size);
            divider();
        }
    }

    private void categories(TrackerView v, Progress p)
    {
        note(TIERS[v.tier] + " requirements", 1, 1, ORANGE, bold);
        height += 4;
        int rows = 0;
        for (String name : List.of("Clues", "Bosses", "Minigames", "Miscellaneous"))
        {
            int met = 0, total = 0;
            for (Progress.Check check : p.checks)
            {
                if (name.equals(check.category))
                {
                    total++;
                    if (check.met()) met++;
                }
            }
            if (total == 0) continue;
            int cy = height + 15;
            int id = name.equals("Clues") ? 5853 : name.equals("Bosses") ? 3399
                : name.equals("Minigames") ? 1054 : 6390;
            layers.add(g -> image(g, ThemeArt.sprite(id), 14, cy));
            text(name.equals("Miscellaneous") ? "Other" : name, 33, cy, met == total ? GREEN : Color.WHITE, normal);
            String n = ratio(met, total);
            text(n, width - 2 - span(n, normal), cy, Color.WHITE, normal);
            height += 30;
            if (++rows == 3) break;
            divider();
        }
    }

    private void finish(TrackerView v)
    {
        if (!v.history.isEmpty())
        {
            Board.Finish last = v.history.get(0);
            text("Last completed", 2, height + line / 2, ORANGE, bold);
            height += line + 6;
            int y = height;
            layers.add(g -> image(g, ThemeArt.icon(last.category, last.title), 18, y + 16));
            note(last.title, 41, 3, GREEN, normal);
            height = Math.max(height, y + 34) + 8;
            divider();
        }
        else
        {
            note(v.autoFill ? "New tasks roll automatically." : "Tasks update as you play.",
                3, 3, TAN, normal);
            height += 9;
        }
    }

    private void message(String s)
    {
        note(s, 4, 4, dark ? MUTED : TAN, normal);
        height += 12;
    }

    void compose(TrackerView v, String status, String pinned, String expanded,
        Map<String, List<Integer>> observed, JButton roll, JButton[] cards, JButton inspect, JButton pin)
    {
        try
        {
            inspect.setVisible(false);
            pin.setVisible(false);
            for (int i = 0; i < cards.length; i++)
                if (v == null || i >= v.active.size()) cards[i].setVisible(false);
            height = 6;
            if (v == null)
            {
                message(status == null ? "Reading your character..." : status);
                return;
            }
            Progress p = v.ranks[v.tier];
            if (v.logSynced)
            {
                account(v, p);
            }
            else if (v.active.isEmpty() && !v.canRoll)
            {
                note("Sync collection log", 4, 4, ORANGE, bold);
                height += 8;
                message("Open your Collection Log, select Search and leave it blank for a few seconds. Your tasks resume after sync.");
                return;
            }
            if (v.complete)
            {
                note("Grandmaster complete", 2, 2, GREEN, bold);
                message("Every requirement is met. Cape rolls are optional.");
            }
            if (!v.active.isEmpty() || v.canRoll)
            {
                pair("Active tasks", ratio(v.active.size(), Board.SIZE), 2, 2, ORANGE, bold);
                height += 9;
            }
            if (v.active.isEmpty() && !v.complete)
            {
                message(v.canRoll ? "Roll up to three tasks. Your progress updates as you play."
                    : "Check the tier requirements for remaining unlocks. World, quest and Wilderness settings can affect available tasks.");
            }
            for (int i = 0; i < v.active.size(); i++)
            {
                TrackerView.Card c = v.active.get(i);
                task(v, p, c, i == 0, c.goal.id.equals(pinned), c.goal.id.equals(expanded),
                    observed.getOrDefault(c.goal.id, List.of()), cards[i], inspect, pin);
            }
            if (v.canRoll)
            {
                roll.setBounds(0, height + 3, width, dark ? 36 : 40);
                height += dark ? 46 : 50;
            }
            if (v.parked > 0) message("Paused tasks return when you have access and space.");
            if (!v.complete && !v.canRoll && v.active.isEmpty() && !v.guidance.isBlank()) message(v.guidance);
            if (v.capes && v.tier == 7 && v.wins < 0) message("Open the LMS scoreboard at Ferox to sync wins.");
            height += 7;
            if (!v.active.isEmpty())
            {
                lower = layers.size();
                afterCards = height;
            }
            if (!v.complete && v.logSynced && style == DisplayStyle.COLLECTION_LOG)
            {
                categories(v, p);
            }
            else
            {
                if (!v.complete && v.logSynced && dark) character(p);
                else finish(v);
                height += 10;
                pair("Tasks completed", num(v.completed), 2, 2, Color.WHITE, normal);
            }
            height += 6;
        }
        finally
        {
            String hint = "Click a task for details or to pin.";
            if (lower >= 0 && span(hint, normal) <= width)
            {
                int y = afterCards + line / 2;
                hintLayer = g -> label(g, hint, 2, y, dark ? MUTED : TAN, normal);
            }
            metrics.dispose();
        }
    }
}
