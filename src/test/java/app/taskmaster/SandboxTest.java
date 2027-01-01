package app.taskmaster;

import com.google.gson.Gson;
import java.util.List;
import java.util.Random;
import java.util.Set;
import javax.swing.JButton;
import javax.swing.SwingUtilities;

public final class SandboxTest
{
    private static int checks;
    private static final Gson GSON = new Gson();

    private static void check(boolean pass, String message)
    {
        if (!pass) throw new AssertionError(message);
        checks++;
    }

    private static Board reload(Board board)
    {
        Board.Save saved = Board.decode(GSON, GSON.toJson(board.save));
        check(saved != null, "valid save after switch");
        return new Board(saved, new Random(7));
    }

    private static void switches()
    {
        Snapshot s = Fixtures.sample(3, false);
        Board b = new Board(new Board.Save(), new Random(747));
        b.tick(s, 0);
        b.request();
        b.tick(s, 1);
        String original = GSON.toJson(b.save.active);
        check(b.save.version == 2 && b.save.mode == 0 && b.save.active.size() == 1, "default progression");
        b.request();
        b.selectTier(6);
        b.request();
        b.tick(s, 2);
        check(b.save.active.isEmpty() && b.canRoll() && b.save.version == 3, "cancel queued roll on switch");
        check(s.tier == 3 && !s.complete, "no unearned promotion");
        check(b.pool().stream().allMatch(g -> g.tier == 6), "Master only");
        b.request();
        b.tick(s, 3);
        check(b.save.active.size() == 1 && b.save.active.get(0).goal.tier == 6, "one manual Master");
        String master = GSON.toJson(b.save.active);
        b = reload(b);
        b.tick(s, 4);
        check(b.save.mode == 6 && master.equals(GSON.toJson(b.save.active)), "persist Master");
        b.selectTier(0);
        b.tick(s, 5);
        check(original.equals(GSON.toJson(b.save.active)), "restore progression tasks");
        b.selectTier(6);
        b.tick(s, 6);
        check(master.equals(GSON.toJson(b.save.active)), "restore sandbox tasks");
        Fixtures.event(s, b.save.active.get(0).goal);
        b.refreshCatalog();
        check(b.tick(s, 7).size() == 1 && b.save.history.get(0).sandbox == 6, "tagged sandbox history");
        check(b.save.completed == 1 && s.tier == 3, "real completion without rank override");
        b.autoFill = true;
        b.tick(s, 8);
        check(!b.save.active.isEmpty() && b.save.active.stream().allMatch(a -> a.goal.tier == 6), "strict autofill");
        s.members = false;
        b.refreshCatalog();
        b.tick(s, 9);
        check(b.save.active.isEmpty() && !b.canRoll() && !b.save.parked.isEmpty(), "no free-world fallback");
        b.selectTier(3);
        b.tick(s, 10);
        s.members = true;
        b.refreshCatalog();
        b.tick(s, 11);
        check(b.save.active.stream().allMatch(a -> a.goal.tier == 3), "no Master leakage on members return");
        b.selectTier(6);
        b.tick(s, 12);
        check(b.save.parked.isEmpty() && b.save.active.stream().allMatch(a -> a.goal.tier == 6), "resume members");
        Set<Integer> logged = s.logged;
        s.logged = null;
        b.refreshCatalog();
        b.tick(s, 13);
        check(b.pool().isEmpty() && !b.canRoll() && new TrackerView(s, b).active.isEmpty(), "resync pause");
        s.logged = logged;
        b.refreshCatalog();
        b.tick(s, 14);
        check(b.save.completed == 1 && s.tier == 3, "no phantom completions");
        String json = GSON.toJson(b.save);
        for (String invalid : List.of("-1", "8", "3.1", "null", "\"6\""))
            check(Board.decode(GSON, json.replace("\"mode\":6", "\"mode\":" + invalid)) == null, "invalid mode");
        check(Board.decode(GSON, json.replace("\"mode\":6", "\"mode\":2")) == null, "cross-tier save");
        check(Board.decode(GSON, json.replace("\"version\":3", "\"version\":2")) == null, "unsafe downgrade");
        check(Board.decode(GSON, null).mode == 0, "other character isolated");
    }

    private static void pausedTargets()
    {
        Snapshot s = Fixtures.sample(3, false);
        Board b = new Board(new Board.Save(), new Random(49));
        b.tick(s, 0);
        for (String key : List.of("combat", "total"))
            b.save.active.add(new Assignment(b.pool().stream().filter(g -> g.key.equals(key)).findFirst().orElseThrow(), s));
        int target = s.total + b.save.active.get(1).goal.amount;
        b.selectTier(6);
        b.tick(s, 1);
        s.combat++;
        s.total++;
        b.selectTier(0);
        b.tick(s, 2);
        check(b.save.active.size() == 1 && b.save.completed == 0, "retire reached level without duplicate credit");
        Assignment partial = b.save.active.get(0);
        check(partial.goal.key.equals("total") && partial.progress == 1
            && partial.start + partial.goal.amount == target, "partial absolute target is stable");
        b.selectTier(6);
        b.tick(s, 3);
        b = reload(b);
        b.selectTier(0);
        b.tick(s, 4);
        check(b.save.active.get(0).progress == 1, "partial total survived reload");
        s.total = target;
        check(b.tick(s, 5).size() == 1, "finish absolute destination exactly");
    }

    private static void cycle()
    {
        for (int earned = 1; earned <= 7; earned++)
        {
            Snapshot s = Fixtures.sample(earned, false);
            int rank = s.tier;
            Board b = new Board(new Board.Save(), new Random(10));
            for (int i = 1; i <= 16; i++)
            {
                int mode = i % 8;
                b.autoFill = true;
                b.selectTier(mode);
                b.tick(s, i);
                check(b.save.mode == mode && s.tier == rank && b.save.completed == 0, "separate rank");
                check(mode == 0 || b.pool().stream().allMatch(g -> g.tier == mode), "strict pool");
                check(mode == 0 || b.save.active.stream().allMatch(a -> a.goal.tier == mode), "strict roll");
                check(b.save.active.size() <= 3, "board limit");
                b = reload(b);
            }
        }
    }

    private static void chooser()
    {
        Snapshot s = Fixtures.sample(3, false);
        Board b = TrackerTest.setup(s);
        TrackerPanel panel = new TrackerPanel();
        panel.onMode((v, mode) -> {
            b.selectTier(mode);
            b.tick(s, 2);
            panel.present(new TrackerView(s, b), null);
        });
        check(!panel.mode.isVisible(), "hidden before login");
        for (DisplayStyle style : DisplayStyle.values())
        {
            panel.appearance(style, style, true);
            panel.present(new TrackerView(s, b), null);
            panel.setSize(220, 530);
            PanelTest.arrange(panel);
            panel.mode.doClick(0);
            int end = panel.mode.getY() + panel.mode.getHeight();
            for (JButton button : panel.choices)
            {
                check(button.isVisible() && button.getY() >= end, "tier choices do not overlap");
                end = button.getY() + button.getHeight();
            }
            check(!panel.roll.isVisible(), "rolling hidden while choosing");
            panel.choices[6].doClick(0);
            check(b.save.mode == 6 && panel.mode.getText().contains("Master"), "select Master in sidebar");
            panel.mode.doClick(0);
            panel.choices[0].doClick(0);
            check(b.save.mode == 0 && panel.mode.getText().contains("Progression"), "restore Progression");
        }
        panel.mode.doClick(0);
        panel.present(null, "Logged out");
        check(!panel.mode.isVisible() && !panel.choices[6].isVisible(), "clear menu at logout");
    }

    public static void main(String[] args) throws Exception
    {
        switches();
        pausedTargets();
        cycle();
        SwingUtilities.invokeAndWait(SandboxTest::chooser);
        System.out.println("Sandbox board passed " + checks + " checks.");
    }
}
