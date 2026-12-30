package app.taskmaster;

import com.google.gson.Gson;
import java.util.List;
import java.util.Random;

/** Exercises real draw pools, journal IDs and persisted character history. */
public final class FatigueTest
{
    private static int checks;

    private static void check(boolean value, String message)
    {
        if (!value) throw new AssertionError(message);
        checks++;
    }

    private static Goal achievement(String source)
    {
        return CombatAchievements.JOURNAL.stream().filter(t -> source.equals(t.encounter))
            .findFirst().orElseThrow().goal;
    }

    private static Goal log(String source)
    {
        Page page = Page.ALL.stream().filter(p -> p.sources.containsKey(source)).findFirst().orElseThrow();
        String key = page.sourceKey(source);
        return new Goal(key, page.category, 4, page.name, "Get a new unique.", key, 1, "unique");
    }

    private static void variety()
    {
        Goal barrows = log("Barrows Chests"), obor = log("Obor"), brutus = log("Brutus");
        Goal moleCA = achievement("mole"), barrowsCA = achievement("barrows");
        Board.Save save = new Board.Save();
        save.history.add(new Board.Finish(barrowsCA, 1));
        Board b = new Board(save, new Random(42));
        check(b.choose(List.of(barrows, obor, moleCA), 4) == obor, "avoid a repeated boss and a second CA");
        check(b.choose(List.of(barrowsCA, moleCA), 4) == moleCA, "when only CAs remain, change encounter");
        check(b.choose(List.of(barrowsCA), 4) == barrowsCA, "permit a forced repeat");
        check(b.choose(List.of(), 4) == null, "never invent an objective");

        save.history.add(0, new Board.Finish(brutus, 1));
        check(b.choose(List.of(barrows, brutus, obor, moleCA), 4) == obor, "respect simultaneous finishes");
        save.history.clear();
        save.history.add(new Board.Finish(barrows, 2));
        check(b.choose(List.of(barrowsCA, moleCA), 4) == moleCA, "log to CA");
        save.history.clear();
        Snapshot s = Fixtures.sample(4);
        save.active.add(new Assignment(barrows, s));
        check(b.choose(List.of(barrowsCA, moleCA), 4) == moleCA, "avoid active boss in CA");
        save.active.add(new Assignment(brutus, s));
        check(b.choose(List.of(obor, moleCA), 4) == moleCA, "avoid three active bosses");
        check(b.choose(List.of(obor), 4) == obor, "third boss allowed if nothing else is eligible");

        for (String[] pair : new String[][]{
            {"Dagannoth Kings", "prime"}, {"The Gauntlet", "cg"}, {"The Nightmare", "phosani"},
            {"Chambers of Xeric", "cox-cm"}, {"Theatre of Blood", "tob-hard"}, {"Tombs of Amascut", "toa-expert"},
            {"Venenatis and Spindel", "venenatis"}, {"Dragon warhammer", "shaman"}})
        {
            check(RollVariety.activity(log(pair[0]).id).equals(RollVariety.activity(achievement(pair[1]).id)), pair[0]);
        }
        check(RollVariety.activity("cape-toa-expert").equals(RollVariety.activity(log("Tombs of Amascut").id)), "raid cape");
        check(RollVariety.activity("cape-lms").equals(RollVariety.activity(log("Last Man Standing").id)), "LMS cape");
        check(RollVariety.activity("level:ATTACK:31").equals(RollVariety.activity("level:ATTACK:32")), "next level");
    }

    private static void recovery()
    {
        Goal obor = log("Obor"), other = log("Giant Mole");
        Board.Save save = new Board.Save();
        save.history.add(new Board.Finish(achievement("obor"), 1));
        Gson gson = new Gson();
        for (int i = 1; i <= 4; i++)
        {
            save.history.add(0, new Board.Finish(log("Brutus"), i + 1));
            String json = gson.toJson(save);
            Board b = new Board(Board.decode(gson, json), new Random(23));
            RollVariety variety = new RollVariety(b.save);
            check(variety.weight(obor) == i && variety.weight(other) == 4, "gradual recovery after reload " + i);
            check(variety.penalty(obor) == 0, "re-enters after one other finish");
            b.choose(List.of(obor, other), 4);
            check(json.equals(gson.toJson(b.save)), "draw preferences must not change the save");
        }
        check(new RollVariety(new Board.Save()).weight(log("Brutus")) == 4, "account isolation");
    }

    private static void lastRequirement()
    {
        Snapshot s = Fixtures.max();
        Goal last = log("Brutus");
        s.logged.removeAll(Page.POOLS.get(last.id));
        s.totals.put("collection", s.logged.size());
        s.rank();
        Board b = new Board(new Board.Save(), new Random(5));
        b.autoFill = true;
        b.tick(s, 1);
        check(b.save.active.size() == 1 && b.save.active.get(0).goal.id.equals(last.id), "only eligible task");
        Fixtures.event(s, b.save.active.get(0).goal);
        s.rank();
        b.refreshCatalog();
        b.tick(s, 2);
        check(b.save.completed == 1 && b.save.active.size() == 1 && b.save.active.get(0).goal.id.equals(last.id),
            "forced repeat after tier up cannot stall the real board");
    }

    public static void main(String[] args)
    {
        variety();
        recovery();
        lastRequirement();
        System.out.println("Roll variety passed (" + checks + " checks).");
    }
}
