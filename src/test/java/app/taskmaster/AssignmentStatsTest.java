package app.taskmaster;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.util.List;
import java.util.Random;

public final class AssignmentStatsTest
{
    private static int checks;

    private static void check(boolean result, String label)
    {
        if (!result) throw new AssertionError(label);
        checks++;
    }

    public static void main(String[] args)
    {
        Snapshot s = Fixtures.sample(3);
        Board b = TrackerTest.setup(s);
        check(b.save.rolls == 3 && b.save.rerolls == 0 && b.save.streak == 0, "automatic initial draws");
        for (int i = 1; i <= 12; i++)
        {
            Goal goal = b.save.active.get(0).goal;
            for (int j = 0; j < goal.amount; j++) Fixtures.event(s, goal);
            b.refreshCatalog();
            b.tick(s, i);
            check(b.save.streak == b.save.completed && b.save.bestStreak == b.save.streak, "consecutive credits");
            check(b.save.history.get(0).id.equals(goal.id), "newest first");
        }
        int previous = b.save.rolls;
        int completed = b.save.completed;
        Assignment a = b.save.active.get(0);
        check(b.canReplace(a) && !b.canRoll(), "replacement can use its own slot");
        b.requestReroll(a.goal.id);
        b.requestReroll(a.goal.id);
        b.tick(s, 42);
        check(b.save.rolls == previous + 1 && b.save.rerolls == 1, "exactly one replacement");
        check(b.save.streak == 0 && b.save.bestStreak == completed, "reroll resets current streak only");
        check(b.save.completed == completed && b.save.history.size() == completed, "reroll gives no credit");
        check(!b.save.active.contains(a) && !b.save.active.get(0).goal.key.equals(a.goal.key), "different task");
        Gson gson = new Gson();
        String json = gson.toJson(b.save);
        b = new Board(Board.decode(gson, json), new Random(23));
        check(b.save.rolls == previous + 1 && b.save.streak == 0 && b.save.bestStreak == completed
            && b.save.rerolls == 1, "reload counters");
        a = b.save.active.get(0);
        b.requestReroll(a.goal.id);
        for (int i = 0; i < a.goal.amount; i++) Fixtures.event(s, a.goal);
        b.tick(s, 43);
        check(b.save.rerolls == 1 && b.save.completed > completed && b.save.streak > 0, "same-tick completion wins");

        a = b.save.active.get(0);
        b.requestReroll(a.goal.id);
        b.selectTier(7);
        b.tick(s, 44);
        TrackerView sandbox = new TrackerView(s, b);
        check(sandbox.mode == 7 && sandbox.rerolls == 1 && sandbox.parked > 0, "no reroll across modes");
        check(sandbox.paused.values().stream().anyMatch(reason -> reason.contains("Progression")), "resume instructions");
        check(b.save.paused.get(0).active.contains(a), "old card preserved");

        JsonObject legacy = gson.fromJson(json, JsonObject.class);
        for (String field : List.of("rolls", "rerolls", "streak", "bestStreak")) legacy.remove(field);
        Board restored = new Board(Board.decode(gson, gson.toJson(legacy)), new Random(24));
        check(restored.save.rolls == completed + 3 && restored.save.streak == completed && restored.save.rerolls == 0,
            "legacy saves retain known assignments");
        check(restored.save.history.size() == completed && !restored.save.counts.isEmpty(), "history retained");
        legacy.addProperty("rerolls", -1);
        check(Board.decode(gson, gson.toJson(legacy)) == null, "invalid stats never overwrite data");

        Snapshot last = Fixtures.max();
        last.logged.remove(32090);
        b = TrackerTest.setup(last);
        Assignment only = b.save.active.get(0);
        check(!b.canReplace(only), "no substitute");
        b.requestReroll(only.goal.id);
        b.tick(last, 2);
        check(b.save.active.contains(only) && b.save.rolls == 1 && b.save.rerolls == 0, "no lost card or fake reset");
        System.out.println("Assignment statistics passed (" + checks + " checks).");
    }
}
