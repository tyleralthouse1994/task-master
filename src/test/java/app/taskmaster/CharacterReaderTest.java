package app.taskmaster;

import java.lang.reflect.Proxy;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.Quest;
import net.runelite.api.ScriptID;
import net.runelite.api.Skill;
import net.runelite.api.StructComposition;
import net.runelite.api.WorldType;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

/** Replay the client-thread reader with two isolated RuneLite interface fixtures. */
public final class CharacterReaderTest
{
    private static int checks;

    private static void check(boolean condition, String message)
    {
        if (!condition) throw new AssertionError(message);
        checks++;
    }

    private static final class Session
    {
        final CharacterReader reader = new CharacterReader();
        final Snapshot state = reader.state;
        final Set<Integer> scanned = new HashSet<>();
        final Set<Integer> done = new HashSet<>();
        final boolean veteran;
        final Map<Integer, Integer> bits = new HashMap<>();
        final Map<Integer, Integer> vars = new HashMap<>();
        final Player player;
        final Client client;
        final Board board = new Board(new Board.Save(), new Random(247));
        int total;
        int questState;
        int scripts;
        int structs;

        Session(boolean veteran)
        {
            this.veteran = veteran;
            total = veteran ? 2328 : 33;
            vars.put(VarPlayerID.COLLECTION_COUNT_MAX, 1800);
            vars.put(VarPlayerID.COLLECTION_COUNT, veteran ? 1200 : 0);
            vars.put(VarPlayerID.TUTORIAL, 1000);
            vars.put(VarPlayerID.QP, veteran ? 357 : 1);
            bits.put(VarbitID.QUESTS_TOTAL_COUNT, 192);
            bits.put(VarbitID.QUESTS_COMPLETED_COUNT, veteran ? 192 : 1);
            bits.put(VarbitID.MINIQUESTS_COMPLETED_COUNT, veteran ? 19 : 0);
            bits.put(VarbitID.CA_THRESHOLD_GRANDMASTER, 2550);
            bits.put(VarbitID.CA_POINTS, veteran ? 2500 : 0);
            bits.put(VarbitID.FALADOR_DIARY_EASY_COMPLETE, veteran ? 1 : 0);
            done.add(Quest.LEARNING_THE_ROPES.getId());
            if (veteran)
            {
                for (Quest q : Quest.values()) done.add(q.getId());
            }
            player = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
                (proxy, method, args) -> {
                    switch (method.getName())
                    {
                        case "getName": return veteran ? "Summit" : "Newcomer";
                        case "getCombatLevel": return veteran ? 126 : 3;
                        default: throw new AssertionError("Unexpected player call " + method);
                    }
                });
            client = (Client) Proxy.newProxyInstance(Client.class.getClassLoader(), new Class<?>[]{Client.class},
                (proxy, method, args) -> {
                    switch (method.getName())
                    {
                        case "getTotalLevel": return total;
                        case "getWorldType": return veteran ? EnumSet.of(WorldType.MEMBERS) : EnumSet.noneOf(WorldType.class);
                        case "getRealSkillLevel": return level((Skill) args[0]);
                        case "getWidget": return null;
                        case "getStructComposition":
                            structs++;
                            if ((int) args[0] != 327 && (int) args[0] != 3164) return null;
                            return Proxy.newProxyInstance(StructComposition.class.getClassLoader(),
                                new Class<?>[]{StructComposition.class}, (ignored, call, params) -> {
                                    if (call.getName().equals("getIntValue")) return 0;
                                    return (int) params[0] == 1308 ? "Noxious Foe" : "Live task description";
                                });
                        case "getVarpValue":
                        case "getServerVarpValue": return vars.getOrDefault((int) args[0], 0);
                        case "getVarbitValue":
                        case "getServerVarbitValue": return bits.getOrDefault((int) args[0], 0);
                        case "runScript":
                            Object[] script = (Object[]) args[0];
                            if (!Integer.valueOf(ScriptID.QUEST_STATUS_GET).equals(script[0]))
                            {
                                throw new AssertionError("Unexpected script " + script[0]);
                            }
                            int id = (int) script[1];
                            scanned.add(id);
                            scripts++;
                            questState = done.contains(id) ? 2 : 1;
                            return null;
                        case "getIntStack": return new int[]{questState};
                        default: throw new AssertionError("Unexpected client call " + method);
                    }
                });
        }

        private int level(Skill skill)
        {
            return veteran ? 97 : skill == Skill.HITPOINTS ? 10 : 1;
        }

        boolean sample()
        {
            scripts = 0;
            return reader.sample(client, player, board);
        }

        void scan()
        {
            scanned.clear();
            int ticks = (Quest.values().length + 31) / 32;
            for (int tick = 1; tick <= ticks; tick++)
            {
                check(sample() == (tick == ticks), "Journal readiness on tick " + tick);
                check(scripts <= 32 + board.save.active.size(), "Bounded client scripts");
            }
            for (Quest q : Quest.values()) check(scanned.contains(q.getId()), "Missed " + q);
            check(reader.changed, "Completed scan refreshes catalog");
        }
    }

    private static void profiles()
    {
        Session s = new Session(true);
        s.scan();
        check(s.structs <= 8 * ((Quest.values().length + 31) / 32)
            && s.state.combatDetails.get("ca:task:0").detail.endsWith("Live task description")
            && !s.state.combatDetails.get("ca:task:24").detail.endsWith("Live task description"),
            "Bounded live descriptions and mismatched structure fallback");
        check(s.state.members && s.state.done(Quest.THE_FROZEN_DOOR), "Existing member unlocks");
        check(s.state.value("ca:points") == 2500 && Milestones.caTarget(s.state, 7) == 2550, "Adjusted CA baseline");
        check(s.state.value("collection") == 1200 && s.state.value("combat") == 126, "Automatic baselines");
        check(Milestones.diaryCount(s.state, 2) == 1, "Existing diary");
        check(s.sample() && !s.reader.changed && s.scripts == 3, "Throttled background scan");
        s.bits.put(VarbitID.CA_POINTS, 2506);
        check(s.sample() && s.reader.changed && s.state.value("ca:points") == 2506, "CA points on game tick");
        s.bits.put(VarbitID.ATJUN_EASY_DONE, 1);
        check(s.sample() && s.reader.changed && Milestones.diaryCount(s.state, 2) == 2, "Karamja on game tick");
        s.bits.put(VarbitID.MINIQUESTS_COMPLETED_COUNT, 18);
        s.done.remove(Quest.THE_FRACTURED_ARCHIVE.getId());
        s.scan();
        check(QuestRoutes.journalCount(s.state) == 210 && !s.state.done(Quest.THE_FRACTURED_ARCHIVE),
            "Missing miniquest despite a completed regular quest counter");
        s.done.add(Quest.THE_FRACTURED_ARCHIVE.getId());
        s.bits.put(VarbitID.MINIQUESTS_COMPLETED_COUNT, 19);
        s.scan();
        check(QuestRoutes.journalCount(s.state) == 211, "Journal restored by zero-QP completion");

        for (int n = 0; n < 95; n++) s.sample();
        check(s.structs == CombatAchievements.COUNT, "Local description read once per task");
        Session fresh = new Session(false);
        fresh.total = 0;
        check(!fresh.sample() && fresh.scripts == 0, "Wait for login data");
        fresh.total = 33;
        fresh.scan();
        check(!fresh.state.members && fresh.state.total == 33 && !fresh.state.done(Quest.COOKS_ASSISTANT),
            "Independent free profile");
        check(fresh.state.value("ca:points") == 0 && Milestones.diaryCount(fresh.state, 7) == 0,
            "No progress leaking across accounts");
        fresh.vars.put(VarPlayerID.QP, 2);
        fresh.bits.put(VarbitID.QUESTS_COMPLETED_COUNT, 2);
        fresh.done.add(Quest.COOKS_ASSISTANT.getId());
        fresh.scan();
        check(fresh.state.done(Quest.COOKS_ASSISTANT) && fresh.state.value("qp") == 2, "Fresh quest points");
        fresh.bits.put(VarbitID.BR_INGAME, 1);
        fresh.total = 2000;
        check(!fresh.sample() && fresh.state.total == 33, "No temporary LMS level credit");
        check(CharacterReader.supported(EnumSet.of(WorldType.MEMBERS, WorldType.LAST_MAN_STANDING)),
            "Ferox scoreboard world permitted outside of a match");
        check(!CharacterReader.supported(EnumSet.of(WorldType.SEASONAL, WorldType.MEMBERS)),
            "Seasonal worlds suspended");
    }

    private static void repeatedRolls()
    {
        // With all log, diary, quest and skill targets already met, the board
        // has exactly one available metric. Roll it twice and cross a tier.
        Session p = new Session(true);
        p.bits.put(VarbitID.CA_POINTS, 30);
        p.scan();
        Snapshot s = p.state;
        s.logged = new HashSet<>(Page.ELIGIBLE);
        for (String key : s.totals.keySet())
        {
            if (key.startsWith("diary:") && key.endsWith(":done")) s.totals.put(key, 1);
        }
        Board b = p.board;
        b.request();
        b.tick(s, 1);
        check(s.tier == 2 && b.save.active.size() == 1, "First open tier is Easy");
        Assignment first = b.save.active.get(0);
        check(first.goal.key.startsWith("ca:task:") && first.start == 0 && first.goal.tier == 2,
            "One specific unearned achievement");
        b.autoFill = true;
        b.request();
        b.tick(s, 2);
        check(b.save.active.size() == 1 && !b.canRoll(), "Cannot stack CA rolls");
        s.totals.put("ca:points", 31);
        check(b.tick(s, 3).isEmpty() && first.progress == 0, "Unrelated points earn no credit");
        Fixtures.event(s, first.goal);
        b.refreshCatalog();
        check(b.tick(s, 4).size() == 1 && b.save.completed == 1, "Exact CA assignment fulfilled");
        check(b.save.active.size() == 1 && !b.save.active.get(0).goal.key.equals(first.goal.key),
            "Next assignment excludes obtained and stays single");
        s.totals.put("ca:points", 40);
        Fixtures.event(s, b.save.active.get(0).goal);
        b.refreshCatalog();
        check(b.tick(s, 5).size() == 1 && s.tier == 3, "Cross reward threshold automatically");
        Assignment next = b.save.active.get(0);
        check(next.start == 0 && next.goal.amount == 1 && next.goal.tier == 3, "Medium follows Easy");
        s.totals.put("ca:points", 169);
        s.total = 750;
        b.refreshCatalog();
        check(b.tick(s, 6).isEmpty() && b.save.active.stream().noneMatch(a -> a.goal.key.startsWith("ca:")),
            "Different achievement crossed the threshold, no false task award");
    }

    public static void main(String[] args)
    {
        profiles();
        repeatedRolls();
        System.out.println("Character reader passed (" + checks + " checks).");
    }
}
