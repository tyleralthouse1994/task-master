package app.taskmaster;

import com.google.gson.Gson;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import javax.swing.SwingUtilities;
import net.runelite.client.ui.laf.RuneLiteLAF;

/** Verify the cumulative catalogue without synthesizing completions in the saved board. */
public final class TaskIndexTest
{
    private static int checks;
    private static void check(boolean ok, String message)
    {
        if (!ok) throw new AssertionError(message);
        checks++;
    }

    private static TaskIndex index(Snapshot s)
    {
        s.rank();
        return new TaskIndex(s, false);
    }

    private static Goal find(TaskIndex list, String key)
    {
        return list.goals.stream().filter(g -> key.equals(g.key)).findFirst().orElseThrow();
    }

    private static void checkAccount()
    {
        Snapshot s = Fixtures.max();
        TaskIndex full = index(s);
        check(full.goals.size() == full.completed(), "existing account credited on first use");
        int previous = 0;
        Set<String> ids = new HashSet<>();
        for (Goal goal : full.goals)
        {
            check(goal.valid() && ids.add(goal.id), "distinct, valid goal " + goal.id);
            check(goal.tier >= previous, "difficulty order");
            previous = goal.tier;
            check(!goal.title.contains("excluding Angler") && !goal.title.contains("excluding Lumberjack"), "caption");
            check(!goal.key.equals("ca:points"), "no point-roll alternatives");
            check(Wiki.forKey(goal.key).startsWith("https://oldschool.runescape.wiki/w/"), "official wiki");
        }
        check(full.goals.stream().filter(g -> g.key.startsWith("ca:task:")).count() == 655, "whole CA journal");
        check(full.goals.stream().filter(g -> g.category.equals("Diaries")).count() == 48, "all regional diaries");
        check(full.goals.stream().filter(g -> g.title.equals("Brutus")).count() == 2, "no duplicate plateaus");
        check(full.goals.stream().filter(g -> g.category.equals("Pets") && g.amount == 1).count() == 1,
            "first pet counted once");
        check(find(full,"ca:task:24").tier == 2, "Barrows Novice is Easy");
        s.totals.put("ca:task:24",0);
        TaskIndex one = index(s);
        check(!one.done(find(one,"ca:task:24")) && one.completed() == full.completed()-1,
            "CA points never fabricate a named unlock");
        check(full.done(find(full,"ca:task:24")), "published counts are independent");
        s.logged.remove(13576);
        TaskIndex two = index(s);
        check(two.completed() == one.completed()-1 && two.goals.size() == one.goals.size(),
            "one missing named slot is not repeated at higher ranks");
        s.totals.put("diary:falador:easy:done",0);
        check(index(s).completed() == two.completed()-1, "diary completion belongs to its region");
        s.logged = null;
        check(index(s).fraction().startsWith("? / "), "sync gap is not a zero");
        s = Fixtures.max();
        s.risk = false;
        TaskIndex safe = index(s);
        check(safe.goals.stream().noneMatch(g -> g.title.equals("Scorpia") || g.key.equals("ca:task:162")
            || g.key.startsWith("diary:wilderness:")), "unsafe rows absent");
        check(safe.goals.size() < full.goals.size(), "only allowed tasks in total");
        s.risk = true;
        s.rank();
        TaskIndex extra = new TaskIndex(s,true);
        check(extra.goals.size() == full.goals.size()+26, "optional cape milestones count once each");
        check(extra.goals.stream().filter(g -> g.key.equals("kc:lms") && extra.done(g)).count()==3,
            "existing LMS wins");
        s.totals.put("kc:lms", -1);
        s.logged.add(net.runelite.api.gameval.ItemID.BR_CAPE_100);
        TaskIndex logOnly = new TaskIndex(s,true);
        check(logOnly.goals.stream().filter(g -> g.key.equals("kc:lms") && logOnly.done(g)).count()==4,
            "logged cape confirms earlier milestones without scoreboard");
        System.out.println("Full catalogue " + full.fraction() + " · safe sample " + safe.fraction());
    }

    private static void run()
    {
        Snapshot s = Fixtures.max();
        s.logged.remove(13576);
        s.logged.remove(32090);
        s.rank();
        Board board = new Board(new Board.Save(),new Random(24));
        board.save.completed = 71;
        String before = new Gson().toJson(board.save);
        TrackerView v = new TrackerView(s,board);
        check(v.rollsCompleted == 71 && v.tasks.completed() > 1000, "rolls and prior progress kept separate");
        TrackerView missing = new TrackerView(s,board,true);
        check(v.tasks.fraction().equals(missing.tasks.fraction()),"filter preserves denominator");
        TaskBook book = new TaskBook();
        book.setSize(648,455);
        book.present(v);
        book.select(0);
        check(book.results() == v.tasks.goals.size(), "all tiers");
        book.category("Combat tasks");
        book.tier("Easy");
        check(book.results() == 41, "all Easy CAs");
        book.filter("Barrows Novice");
        check(book.results() == 1, "named CA search");
        book.tier("Master");
        check(book.results() == 0, "tier retained while searching");
        book.filter("");
        book.category("All categories");
        book.present(missing);
        check(book.results() == 1, "one missing Master item");
        book.filter("Dragon warhammer");
        check(book.results() == 1, "Master item");
        book.tier("Medium");
        check(book.results() == 0, "no inherited Master goal");
        book.filter("Shark paint");
        check(book.results() == 1, "missing Medium item");
        book.tier("All tiers");
        book.filter("");
        check(book.results() == 2, "all tiers, unfinished only");
        book.present(v);
        check(book.results() == v.tasks.goals.size(), "unhide finished tasks");
        for (int rank=1;rank<=7;rank++)
        {
            TrackerView noCharacter = new TrackerView(s,board,false,false);
            check(noCharacter.inspectChecks(rank).stream().noneMatch(c -> c.category.equals("Character")),
                "inspect switch hides character");
            check(v.inspectChecks(rank).stream().anyMatch(c -> c.title.equals("Combat level")),
                "show full combat target including unchanged values");
            if (rank >= 2) check(v.inspectChecks(rank).stream().filter(c -> c.category.equals("Character")).count() == 5,
                "complete character block");
            check(v.tier == noCharacter.tier && v.tasks.fraction().equals(noCharacter.tasks.fraction()),
                "presentation never alters rank or credit");
        }
        check(new Gson().toJson(board.save).equals(before), "no invented history");
    }

    public static void main(String[] args) throws Exception
    {
        checkAccount();
        if (!RuneLiteLAF.setup()) throw new AssertionError("LAF");
        SwingUtilities.invokeAndWait(TaskIndexTest::run);
        System.out.println("Task catalogue passed (" + checks + " checks).");
    }
}
