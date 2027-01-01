package app.taskmaster;

import com.google.gson.Gson;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.runelite.api.gameval.VarPlayerID;

/** Exercise the same eligibility rules for displayed targets, rolls and restored assignments. */
public final class WildernessTest
{
    private static int checks;
    private static final Set<String> HIDDEN = Set.of("King Black Dragon", "Chaos Elemental", "Scorpia",
        "Chaos Fanatic", "Crazy Archaeologist", "Wilderness trio and variants", "Revenants",
        "Ecumenical key", "Amulet of eternal glory", "Elder Chaos Druids");

    private static void check(boolean ok, String label)
    {
        if (!ok) throw new AssertionError(label);
        checks++;
    }

    private static Page page(String name)
    {
        return Page.ALL.stream().filter(p -> p.name.equals(name)).findFirst().orElseThrow();
    }

    private static void ranks()
    {
        Snapshot s = Fixtures.max();
        Set<Integer> actual = Set.copyOf(s.logged);
        s.risk = false;
        s.rank();
        check(s.complete, "safe maxed profile");
        for (int tier = 1; tier <= 7; tier++)
        {
            Progress progress = s.ranks[tier];
            Page.Allocation a = progress.allocation;
            check(a.required == a.used.size() && a.opportunities.isEmpty(), "solvable tier " + tier);
            check(progress.checks.stream().noneMatch(c -> HIDDEN.contains(c.title)), "hidden checks");
            for (String name : HIDDEN)
            {
                Page p = page(name);
                check(a.target(p) == 0 && a.ids(p).isEmpty(), name);
                for (String source : p.sources.keySet())
                    check(a.pool(p.sourceKey(source)).isEmpty(), source);
            }
        }
        Page.Allocation a = s.ranks[7].allocation;
        check(a.used.get(11920).name.equals("Kalphite Queen"), "safe source for dragon pickaxe");
        check(a.used.containsKey(11286) && a.used.containsKey(7158), "keep shared safe drops");
        check(!a.used.containsKey(7980) && !a.used.containsKey(11995), "KBD head and Wilderness pet excluded");
        check(!a.used.containsKey(24288) && !a.used.containsKey(29455), "Slayer exclusions");
        check(a.used.containsKey(13262) && a.used.containsKey(4151), "other pet and Slayer slots");
        check(a.target(page("Last Man Standing shop")) > 0, "safe minigames retained");
        check(actual.equals(s.logged), "never edit the synced profile");
        s.logged = new HashSet<>(a.used.keySet());
        s.rank();
        check(s.complete && Catalog.offers(s, new Random(1), false).isEmpty(), "safe union reaches Grandmaster");
        s.risk = true;
        s.rank();
        check(s.ranks[7].required == 1584 && !s.complete, "all original targets restored");
        check(Catalog.offers(s).stream().anyMatch(g -> HIDDEN.contains(g.title)), "Wilderness rolls restored");
    }

    private static void access()
    {
        Snapshot s = Fixtures.max();
        s.risk = false;
        s.logged.removeAll(page("Guardians of the Rift").ids);
        s.totals.put("quest:ENTER_THE_ABYSS", 0);
        s.totals.put("quest:TEMPLE_OF_THE_EYE", 0);
        s.totals.put("quest:MAGE_ARENA_II", 0);
        s.totals.put("diary:lumbridge:elite:done", 0);
        s.totals.put("diary:ardougne:easy:done", 0);
        Fixtures.diaries(s, 1);
        s.rank();
        check(QuestRoutes.journalCount(s) == QuestRoutes.journalTarget(s), "no unsafe quest dependency");
        check(!QuestRoutes.nextHint(s).contains("Abyss"), "hide blocked quest hints");
        check(s.ranks[2].allocation.target(page("Guardians of the Rift")) == 0, "blocked page bypassed");
        check(Milestones.diaryTarget(s, 2) == 10, "no Wilderness or unfinished lever");
        List<Goal> offered = Catalog.offers(s);
        check(offered.stream().noneMatch(g -> g.key.contains("wilderness") || g.key.contains("ardougne")
            || g.key.equals("quest:ENTER_THE_ABYSS")), "safe rolls");
        s.totals.put("quest:ENTER_THE_ABYSS", 1);
        AchievementBook.readCounters(id -> 0, id -> id == VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY ? 1 << 9 : 0, s);
        s.rank();
        check(s.ranks[2].allocation.target(page("Guardians of the Rift")) == 2, "safe follow-up restored");
        check(Milestones.diaryTarget(s, 2) == 11, "finished lever restores safe region");
        check(Catalog.offers(s).stream().anyMatch(g -> g.key.equals("quest:TEMPLE_OF_THE_EYE")),
            "safe quest dependency rolls");
    }

    private static void combat()
    {
        Snapshot s = Fixtures.max();
        s.risk = false;
        SafeCombat.read(s, id -> 0);
        s.totals.put("ca:points", 2619);
        s.rank();
        check(s.complete && Milestones.requiredPoints(s, 7) == 2619, "exclude 28 unfinished Wilderness CAs");
        check(Milestones.requiredPoints(s, 6) == 1965, "retain Master");
        SafeCombat.read(s, id -> id == VarPlayerID.CA_TASK_COMPLETED_1 ? 1 << 31 : 0);
        check(Milestones.requiredPoints(s, 7) == 2621, "already-earned CA retained even at bit 31");
        SafeCombat.read(s, id -> -1);
        check(Milestones.requiredPoints(s, 7) == 2697, "no double credit for previously earned points");
        SafeCombat.read(s, id -> 0);
        s.totals.put("quest:DRAGON_SLAYER_II", 0);
        s.totals.put("quest:LEGENDS_QUEST", 0);
        s.totals.put("quest:FAMILY_CREST", 0);
        s.rank();
        check(Milestones.requiredPoints(s, 7) == 2560, "also exclude locked Galvek and Vorkath");
        check(s.ranks[7].allocation.ids(page("Vorkath")).isEmpty(), "indirect Wilderness gate");
        s.risk = true;
        s.rank();
        check(Milestones.requiredPoints(s, 7) == 2697 && s.value("ca:points") == 2619, "real CA counters preserved");
    }

    private static void namedCombat()
    {
        Snapshot s = Fixtures.max();
        Fixtures.combat(s, 0);
        for (Goal g : CombatAchievements.all(s))
            if (g.tier == 2 && !g.key.equals("ca:task:162")) Fixtures.event(s, g);
        Board b = new Board(new Board.Save(), new Random(1));
        b.autoFill = true;
        b.tick(s, 1);
        check(s.tier == 2 && s.value("ca:points") == 40 && b.save.active.size() == 1
            && b.save.active.get(0).goal.key.equals("ca:task:162"), "Last Easy CA is a Wilderness task");
        s.risk = false;
        b.tick(s, 2);
        check(CombatAchievements.all(s).size() == 627, "Exclude all 28 Wilderness achievements");
        check(b.save.disabled.size() == 1 && b.save.active.size() == 1 && b.save.active.get(0).goal.tier == 3,
            "Safe mode suspends KBD and offers a single Medium CA to bridge the point deficit");
        check(b.pool().stream().noneMatch(g -> CombatAchievements.excluded(s, g.key)), "Only safe alternatives");
        TrackerView view = new TrackerView(s, b);
        check(!view.canRoll && view.eligible == 0 && view.groups.isEmpty(), "only overlapping combat rolls remain");
        check(view.blocked.size() == b.pool().size() && view.blocked.size() > 1, "all unavailable options explained");
        check(view.blocked.values().stream().anyMatch(v -> v.contains("overlap")), "name conflicting assignment");
        check(view.parked == 1 && view.paused.values().iterator().next().contains("Wilderness"), "suspended task reason");
        check(view.paused.keySet().iterator().next().key.equals("ca:task:162"), "exact suspended task");
        s.risk = true;
        b.tick(s, 3);
        check(b.save.active.size() == 1 && b.save.active.get(0).goal.key.equals("ca:task:162")
            && b.save.completed == 0, "Restore the Easy CA without double credit");
        s.risk = false;
        b.tick(s, 4);
        Fixtures.event(s, b.save.active.get(0).goal);
        b.refreshCatalog();
        check(b.tick(s, 5).size() == 1 && s.tier == 3 && s.value("ca:points") == 42,
            "Promote from safe Easy to Medium on genuine completion");
    }

    private static void toggle()
    {
        Snapshot s = Fixtures.max();
        s.logged.remove(11929);
        s.rank();
        Board b = new Board(new Board.Save(), new Random(1));
        b.request();
        b.tick(s, 1);
        check(b.save.active.size() == 1 && b.save.active.get(0).goal.title.equals("Crazy Archaeologist"),
            "boss task active");
        s.risk = false;
        b.tick(s, 2);
        check(b.save.active.isEmpty() && b.save.disabled.size() == 1 && !b.canRoll(), "suspend on opt-out");
        Gson gson = new Gson();
        b = new Board(Board.decode(gson, gson.toJson(b.save)), new Random(1));
        b.tick(s, 3);
        check(new TrackerView(s, b).active.isEmpty() && b.save.completed == 0, "stay hidden after reload");
        s.risk = true;
        b.tick(s, 4);
        check(b.save.active.size() == 1 && b.save.active.get(0).progress == 0, "restore without awarding");
        s.logged.add(11929);
        b.refreshCatalog();
        b.tick(s, 5);
        check(b.save.completed == 1, "legitimate completion");

        s = Fixtures.max();
        s.logged.remove(11995);
        s.logged.remove(13262);
        s.rank();
        Goal pet = Catalog.offers(s).stream().filter(g -> g.category.equals("Pets")).findFirst().orElseThrow();
        Assignment a = new Assignment(pet, s);
        s.risk = false;
        s.rank();
        check(!a.observe(s, List.of()), "no free mixed-pool progress");
        s.logged.add(11995);
        check(!a.observe(s, List.of()), "ignore filtered pet");
        s.risk = true;
        s.rank();
        check(!a.observe(s, List.of()), "re-enable without credit");
        s.logged.add(13262);
        check(a.observe(s, List.of()), "normal unlock still works");
    }

    private static void overlappingReplacement(boolean doneWhileSuspended)
    {
        Snapshot s = Fixtures.max();
        s.totals.put("qp", 290);
        s.totals.put("quest:FAMILY_CREST", 0);
        s.totals.put("quest:COOKS_ASSISTANT", 0);
        s.rank();
        Board b = new Board(new Board.Save(), new Random(1));
        Goal quest = Catalog.offers(s).stream().filter(g -> g.key.equals("quest:FAMILY_CREST"))
            .findFirst().orElseThrow();
        b.save.active.add(new Assignment(quest, s));
        s.risk = false;
        b.tick(s, 1);
        Goal points = b.pool().stream().filter(g -> g.key.equals("qp")).findFirst().orElseThrow();
        b.save.active.add(new Assignment(points, s));
        s.risk = true;
        b.tick(s, 2);
        check(b.save.active.size() == 1 && b.save.disabled.size() == 1, "wait for overlapping replacement");
        if (doneWhileSuspended) s.totals.put("quest:FAMILY_CREST", 1);
        s.totals.put("qp", 290 + points.amount);
        b.tick(s, 3);
        b.refreshCatalog();
        b.tick(s, 4);
        check(b.save.completed == 1 && b.save.disabled.isEmpty(), "a paused quest cannot double-credit the QP roll");
        check(b.save.active.size() == (doneWhileSuspended ? 0 : 1), "restore only unfinished assignments");
    }

    public static void main(String... args)
    {
        ranks();
        access();
        combat();
        namedCombat();
        toggle();
        overlappingReplacement(false);
        overlappingReplacement(true);
        System.out.println("Wilderness filtering passed (" + checks + " checks).");
    }
}
