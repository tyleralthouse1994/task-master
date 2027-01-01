package app.taskmaster;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.runelite.api.Quest;

/** Exact-tier rolls must be genuine tasks of the requested difficulty. */
public final class SandboxCatalogTest
{
    private static int checks;

    private static void check(boolean ok, String message)
    {
        if (!ok) throw new AssertionError(message);
        checks++;
    }

    private static List<Goal> pool(Snapshot s, int tier)
    {
        return Catalog.sandbox(s, new Random(42), false, tier);
    }

    private static boolean has(List<Goal> pool, String key)
    {
        return pool.stream().anyMatch(g -> g.key.equals(key));
    }

    private static void mediumToMaster()
    {
        Snapshot s = Fixtures.sample(3, false);
        Progress earned = s.ranks[3];
        Set<Integer> items = Set.copyOf(s.logged);
        Map<String, Integer> counters = Map.copyOf(s.totals);
        List<Goal> master = pool(s, 6);
        check(s.tier == 3 && !s.complete && s.ranks[3] == earned, "earned Medium remains intact");
        check(items.equals(s.logged) && counters.equals(s.totals), "immutable player readings");
        check(has(master, "log:Miscellaneous:Dragon warhammer"), "Master-only collection reward");
        check(has(master, "ca:task:148"), "Fight Caves Master remains available");
        check(master.stream().noneMatch(g -> g.category.equals("Levels") || g.category.equals("Combat")
            || g.category.equals("Clues") || g.category.equals("Diaries")), "no relabelled lower-tier rolls");
        check(!has(master, "log:Bosses:Barrows"), "first Barrows rewards are lower-tier");
        check(!has(master, "quest:BEAR_YOUR_SOUL"), "no Beginner miniquest");
        check(pool(s, 3).stream().anyMatch(g -> g.category.equals("Diaries")), "Medium regional diaries");
        Goal hammer = master.stream().filter(g -> g.key.equals("log:Miscellaneous:Dragon warhammer"))
            .findFirst().orElseThrow();
        Assignment task = new Assignment(hammer, s);
        check(!task.observe(s, List.of()), "selecting a tier awards nothing");
        s.logged.add(13576);
        check(task.observe(s, List.of()) && task.progress == 1, "read a real new unlock against the earned tier");
        s.rank();
        check(s.tier == 3 && !has(pool(s, 6), hammer.key), "permanent reward retires without promotion");
        s.members = false;
        check(pool(s, 6).isEmpty(), "no members rolls or lower-tier substitutes on this free world");
    }

    private static void quotas()
    {
        Snapshot s = Fixtures.sample(3, false);
        String key = "log:Bosses:Barrows";
        s.totals.put("quest:PRIEST_IN_PERIL", 1);
        s.logged.removeAll(Page.POOLS.get(key));
        for (int id : Page.POOLS.get(key))
        {
            if (LogGoals.value(s, key) == 19) break;
            s.logged.add(id);
        }
        s.rank();
        check(has(pool(s, 5), key) && !has(pool(s, 6), key), "twentieth Barrows reward is Elite");
        Set<Integer> logged = s.logged;
        int next = Page.POOLS.get(key).stream().filter(id -> !logged.contains(id)).findFirst().orElseThrow();
        s.logged.add(next);
        s.rank();
        check(has(pool(s, 6), key) && !has(pool(s, 5), key), "twenty-first Barrows reward is Master");
        s.totals.put("quest:PRIEST_IN_PERIL", 0);
        s.rank();
        check(!has(pool(s, 6), key), "Master never grants quest access");

        s = Fixtures.max();
        s.totals.put("quest:SONG_OF_THE_ELVES", 0);
        s.totals.put("quest:COOKS_ASSISTANT", 0);
        s.rank();
        check(has(pool(s, 6), "quest:SONG_OF_THE_ELVES") && !has(pool(s, 6), "quest:COOKS_ASSISTANT"),
            "stable catalogue difficulty for named quests");
        s.totals.put("level:HUNTER", 69);
        check(!has(pool(s, 6), "quest:SONG_OF_THE_ELVES"), "Hunter requirement preserved");
    }

    private static void noFallback()
    {
        Snapshot s = Fixtures.max();
        Fixtures.combat(s, 0);
        for (Goal g : CombatAchievements.all(s))
            if (g.tier == 2 && !g.key.equals("ca:task:162")) Fixtures.event(s, g);
        s.risk = false;
        s.rank();
        check(s.tier == 2 && s.value("ca:points") == 40, "one blocked Easy achievement");
        check(Catalog.offers(s, new Random(3), false).stream().anyMatch(g -> g.tier == 3),
            "Auto retains the Medium bridge");
        check(pool(s, 2).isEmpty(), "sandbox never bridges into another difficulty");
        s.risk = true;
        s.rank();
        check(has(pool(s, 2), "ca:task:162"), "only opt-in restores dangerous goals");
        s.logged = null;
        s.rank();
        check(pool(s, 6).isEmpty(), "no rolls during sync");
        s.total = 32;
        s.totals.put("tutorial", 10);
        s.totals.put("quest:LEARNING_THE_ROPES", 0);
        s.totals.put("qp", 0);
        check(pool(s, 6).isEmpty() && has(pool(s, 1), "quest:LEARNING_THE_ROPES"), "tutorial only for Beginner");
    }

    private static void tiers()
    {
        Snapshot s = Fixtures.sample(3, false);
        check(pool(s, 0).isEmpty() && pool(s, 8).isEmpty(), "invalid modes do not fall back to Auto");
        for (int tier = 1; tier <= 7; tier++)
        {
            List<Goal> offers = Catalog.sandbox(s, new Random(3), true, tier);
            check(!offers.isEmpty(), "at least one real choice in sample tier " + tier);
            for (Goal g : offers)
            {
                check(g.tier == tier && g.valid() && Assignment.read(s, g.key) >= 0, "eligible tier " + g.title);
                check(!s.filter.excludes(s, g.key), "safe mode " + g.title);
                if (g.category.equals("Capes")) check(tier == 7, "Grandmaster capes only");
            }
        }
        s.totals.put("quest:" + Quest.BENEATH_CURSED_SANDS.name(), 0);
        List<Goal> capes = Catalog.sandbox(s, new Random(3), true, 7);
        check(has(capes, "kc:cox-cm") && !has(capes, "kc:toa"), "cape rolls respect raid access");
        check(!has(pool(s, 7), "kc:cox-cm"), "cape switch respected");
        s = Fixtures.max();
        for (int tier = 1; tier <= 7; tier++) check(pool(s, tier).isEmpty(), "no repeat goals on a maxed profile");
    }

    public static void main(String[] args)
    {
        mediumToMaster();
        quotas();
        noFallback();
        tiers();
        System.out.println("Sandbox catalogue passed (" + checks + " checks).");
    }
}
