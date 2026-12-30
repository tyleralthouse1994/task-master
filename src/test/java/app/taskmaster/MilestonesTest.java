package app.taskmaster;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.runelite.api.Quest;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

public final class MilestonesTest
{
    private final Map<Integer, Integer> bits = new HashMap<>();
    private final Map<Integer, Integer> vars = new HashMap<>();
    private final Snapshot s = new Snapshot();
    private int checks;

    private void check(boolean success, String name)
    {
        if (!success) throw new AssertionError(name);
        checks++;
    }

    private boolean read()
    {
        return Milestones.readCounters(id -> bits.getOrDefault(id, 0), id -> vars.getOrDefault(id, 0), s);
    }

    private List<Goal> offers(String category)
    {
        List<Goal> out = new ArrayList<>();
        Milestones.offer(s, out);
        Set<String> ids = new HashSet<>();
        for (Goal g : out)
        {
            check(g.valid() && ids.add(g.id) && s.value(g.key) >= 0, "Missing or repeated goal " + g.id);
            check(g.key.startsWith("ca:task:") || (g.key.startsWith("diary:") && g.key.endsWith(":done")),
                "Only named CAs and complete regional diaries can roll");
        }
        out.removeIf(g -> !g.category.equals(category));
        return out;
    }

    private void combat()
    {
        int[] ids = {0, 0, VarbitID.CA_THRESHOLD_EASY, VarbitID.CA_THRESHOLD_MEDIUM,
            VarbitID.CA_THRESHOLD_HARD, VarbitID.CA_THRESHOLD_ELITE,
            VarbitID.CA_THRESHOLD_MASTER, VarbitID.CA_THRESHOLD_GRANDMASTER};
        int[] targets = {0, 0, 41, 169, 436, 1100, 1965, 2697};
        int[] counts = {0, 0, 41, 64, 89, 166, 173, 122};
        s.risk = true;
        for (Quest quest : Quest.values()) s.totals.put("quest:" + quest.name(), 1);
        for (net.runelite.api.Skill skill : Snapshot.SKILLS) s.totals.put("level:" + skill.name(), 99);
        s.members = true;
        check(read() && !read(), "Stable empty character");
        check(offers("Combat tasks").isEmpty(), "Beginner has no CA target");
        List<Goal> all = CombatAchievements.all(s);
        check(all.size() == 655, "All journal entries");
        int[] totals = new int[8];
        Set<String> titles = new HashSet<>();
        for (Goal goal : all)
        {
            check(titles.add(goal.title) && s.value(goal.key) == 0, "Unique named entry " + goal.title);
            totals[goal.tier]++;
        }
        check(java.util.Arrays.equals(counts, totals), "Tier distribution");
        for (int id = 0; id < all.size(); id++) check(s.value("ca:task:" + id) == 0, "Flag read " + id);
        vars.put(VarPlayerID.CA_TASK_COMPLETED_0, Integer.MIN_VALUE | 1);
        vars.put(VarPlayerID.CA_TASK_COMPLETED_20, 1 << 14);
        check(read() && s.value("ca:task:0") == 1 && s.value("ca:task:31") == 1
            && s.value("ca:task:654") == 1 && s.value("ca:task:32") == 0,
            "High, low and noncontiguous CA words");
        check(!read(), "No repeated changes from signed words");
        for (int tier = 2; tier <= 7; tier++)
        {
            s.tier = tier;
            int target = targets[tier];
            check(Milestones.caTarget(s, tier) == target, "Reference fallback");
            bits.put(ids[tier], target);
            bits.put(VarbitID.CA_POINTS, targets[tier - 1]);
            read();
            List<Goal> rolls = offers("Combat tasks");
            check(!rolls.isEmpty(), "Available named rolls in each tier");
            for (int i = 0; i < rolls.size(); i++)
            {
                Goal g = rolls.get(i);
                check(g.tier == tier && g.amount == 1 && s.value(g.key) == 0, "Named and unfinished");
            }
            bits.put(VarbitID.CA_POINTS, target - 1);
            check(read(), "Point change refreshes rolls");
            rolls = offers("Combat tasks");
            check(!rolls.isEmpty() && rolls.get(0).amount == 1, "One achievement even near threshold");
            bits.put(VarbitID.CA_POINTS, target);
            read();
            check(offers("Combat tasks").isEmpty(), "Stop at threshold");
            bits.put(ids[tier], target + 1);
            check(read() && Milestones.caTarget(s, tier) == target + 1, "Future reward tier");
            check(offers("Combat tasks").get(0).amount == 1, "Reopens after game update");
            bits.put(ids[tier], target - 1);
            bits.put(VarbitID.CA_POINTS, target - 1);
            read();
            check(offers("Combat tasks").isEmpty(), "Adjusted threshold wins, even for Grandmaster");
            bits.put(ids[tier], target);
        }
        bits.remove(VarbitID.CA_THRESHOLD_GRANDMASTER);
        bits.put(VarbitID.CA_TIER_STATUS_GRANDMASTER, 2);
        bits.put(VarbitID.CA_POINTS, 2550);
        read();
        check(offers("Combat tasks").isEmpty(), "Fallback for a confirmed exempt account");
        bits.put(VarbitID.CA_THRESHOLD_GRANDMASTER, 2600);
        read();
        check(!offers("Combat tasks").isEmpty(), "New game threshold supersedes fallback");
        bits.put(VarbitID.CA_THRESHOLD_GRANDMASTER, 2570);
        bits.put(VarbitID.GIM_GROUPSIZE, 2);
        read();
        check(CombatAchievements.all(s).size() == 632, "Duo excludes oversized teams");
        bits.remove(VarbitID.GIM_GROUPSIZE);
        s.tier = 2;
        bits.put(VarbitID.CA_POINTS, 30);
        read();
        Goal first = offers("Combat tasks").get(0);
        check(first.amount == 1 && first.tier == 2, "One Easy achievement");
        bits.put(VarbitID.CA_POINTS, 33);
        read();
        check(offers("Combat tasks").get(0).amount == 1, "Another roll before threshold");
        bits.put(VarbitID.CA_POINTS, 42);
        read();
        check(offers("Combat tasks").isEmpty(), "Bonus points carry forward");
        s.tier = 3;
        check(offers("Combat tasks").get(0).tier == 3, "Reopens in Medium");
        s.members = false;
        check(offers("Combat tasks").isEmpty(), "No members' rolls on free world");
        for (Quest quest : Quest.values()) s.totals.remove("quest:" + quest.name());
    }

    private void diaries()
    {
        s.members = true;
        s.risk = true;
        s.tier = 1;
        check(offers("Diaries").isEmpty(), "Beginner has no diary requirement");
        check(Milestones.allDiaries(s).size() == 48, "All ongoing, future and completed diary targets");
        s.tier = 2;
        check(offers("Diaries").stream().anyMatch(g -> g.title.equals("Complete the Easy Falador Diary")),
            "Whole Falador diary");
        bits.put(VarbitID.FALADOR_EASY_COUNT, 8);
        bits.put(VarbitID.FALADOR_DIARY_MEDIUM_COMPLETE, 1);
        read();
        check(Milestones.diaryCount(s, 2) == 0 && Milestones.diaryCount(s, 3) == 1,
            "Late tiers cannot replace a missing Easy diary");
        s.tier = 4;
        check(offers("Diaries").stream().anyMatch(g -> g.id.equals("diary:falador:easy")),
            "Partial progress never completes a diary");
        bits.put(VarbitID.FALADOR_DIARY_EASY_COMPLETE, 1);
        read();
        check(offers("Diaries").stream().anyMatch(g -> g.id.equals("diary:falador:hard")),
            "First missing tier in the region");
        bits.put(VarbitID.ATJUN_EASY_DONE, 1);
        check(read() && s.value("diary:karamja:easy:done") == 1, "Legacy Karamja completion");
        s.risk = false;
        check(offers("Diaries").stream().noneMatch(g -> g.id.contains("wilderness") || g.id.contains("ardougne")),
            "Wilderness routes disabled");
        vars.put(VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY, 1 << 9);
        check(read() && offers("Diaries").stream().anyMatch(g -> g.id.equals("diary:ardougne:easy")),
            "A finished lever step removes the Wilderness visit");
        s.risk = true;
        bits.clear();
        vars.clear();
        read();
        int[] totals = {0, 0, 12, 24, 36, 48, 48, 48};
        for (s.tier = 1; s.tier <= 7; s.tier++)
        {
            check(Milestones.diaryTarget(s.tier) == totals[s.tier], "Cumulative diary target");
            List<Goal> goals = offers("Diaries");
            check(goals.size() == (s.tier >= 2 && s.tier <= 5 ? 12 : 0), "Eligible diary count");
            for (Goal g : goals)
            {
                check(g.tier == s.tier && g.amount == 1, "One whole regional tier");
                s.totals.put(g.key, 1);
            }
            check(offers("Diaries").isEmpty(), "Retired diary category");
            check(Milestones.diaryCount(s, s.tier) == totals[s.tier], "All needed regions counted");
        }
        s.tier = 5;
        s.totals.put("diary:lumbridge:elite:done", 0);
        check(Milestones.diaryHint(s, 5).contains("quest cape emote"), "Quest cape dependency");
        check(Milestones.prerequisites(s).contains(Quest.SONG_OF_THE_ELVES),
            "Elite unlocks prerequisite routes beyond its normal quest pool");
        AchievementBook.readCounters(id -> 0, id -> id == VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY2 ? 512 : 0, s);
        check(!Milestones.diaryHint(s, 5).contains("quest cape emote"), "Completed cape step retired");
        check(!Milestones.prerequisites(s).contains(Quest.SONG_OF_THE_ELVES),
            "No longer require a new quest for an old emote");
        Milestones.readCounters(id -> 1, id -> 0, s);
        check(Milestones.diaryCount(s, 7) == 48 && offers("Diaries").isEmpty(), "All done on login");
    }

    private void logs()
    {
        vars.put(VarPlayerID.COLLECTION_COUNT_MAX, 1800);
        vars.put(VarPlayerID.COLLECTION_COUNT, 1300);
        read();
        check(s.value("collection") == 1300, "Read server collection total");
        vars.put(VarPlayerID.COLLECTION_COUNT, 1801);
        check(read() && s.value("collection") == -1, "Invalid global count cannot award slots");
    }

    public static void main(String[] args)
    {
        MilestonesTest test = new MilestonesTest();
        test.combat();
        test.diaries();
        test.logs();
        System.out.println("Diaries and Combat Achievement points passed (" + test.checks + " checks).");
    }
}
