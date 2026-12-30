package app.taskmaster;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import net.runelite.api.Client;
import net.runelite.api.Quest;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

/** Absolute server counters. No chat notifications or open interfaces required. */
final class Milestones
{
    private static final String[] CODE = {"easy", "medium", "hard", "elite"};

    private static final class Region
    {
        final String name;
        final boolean wilderness;
        final String[] task = new String[4];
        final String[] complete = new String[4];
        final int[] bits;

        Region(String id, String name, int... bits)
        {
            this.name = name;
            wilderness = id.equals("wilderness");
            this.bits = bits;
            for (int i = 0; i < task.length; i++)
            {
                task[i] = "diary:" + id + ":" + CODE[i];
                complete[i] = task[i] + ":done";
            }
        }
    }

    // Each pair is a task count followed by the corresponding tier completion bit.
    // The original three Karamja tiers predate the other diary variable names.
    private static final Region[] REGIONS = {
        new Region("lumbridge", "Lumbridge & Draynor",
            VarbitID.LUMBRIDGE_EASY_COUNT, VarbitID.LUMBRIDGE_DIARY_EASY_COMPLETE,
            VarbitID.LUMBRIDGE_MED_COUNT, VarbitID.LUMBRIDGE_DIARY_MEDIUM_COMPLETE,
            VarbitID.LUMBRIDGE_HARD_COUNT, VarbitID.LUMBRIDGE_DIARY_HARD_COMPLETE,
            VarbitID.LUMBRIDGE_ELITE_COUNT, VarbitID.LUMBRIDGE_DIARY_ELITE_COMPLETE),
        new Region("varrock", "Varrock",
            VarbitID.VARROCK_EASY_COUNT, VarbitID.VARROCK_DIARY_EASY_COMPLETE,
            VarbitID.VARROCK_MED_COUNT, VarbitID.VARROCK_DIARY_MEDIUM_COMPLETE,
            VarbitID.VARROCK_HARD_COUNT, VarbitID.VARROCK_DIARY_HARD_COMPLETE,
            VarbitID.VARROCK_ELITE_COUNT, VarbitID.VARROCK_DIARY_ELITE_COMPLETE),
        new Region("falador", "Falador",
            VarbitID.FALADOR_EASY_COUNT, VarbitID.FALADOR_DIARY_EASY_COMPLETE,
            VarbitID.FALADOR_MED_COUNT, VarbitID.FALADOR_DIARY_MEDIUM_COMPLETE,
            VarbitID.FALADOR_HARD_COUNT, VarbitID.FALADOR_DIARY_HARD_COMPLETE,
            VarbitID.FALADOR_ELITE_COUNT, VarbitID.FALADOR_DIARY_ELITE_COMPLETE),
        new Region("ardougne", "Ardougne",
            VarbitID.ARDOUGNE_EASY_COUNT, VarbitID.ARDOUGNE_DIARY_EASY_COMPLETE,
            VarbitID.ARDOUGNE_MED_COUNT, VarbitID.ARDOUGNE_DIARY_MEDIUM_COMPLETE,
            VarbitID.ARDOUGNE_HARD_COUNT, VarbitID.ARDOUGNE_DIARY_HARD_COMPLETE,
            VarbitID.ARDOUGNE_ELITE_COUNT, VarbitID.ARDOUGNE_DIARY_ELITE_COMPLETE),
        new Region("kandarin", "Kandarin",
            VarbitID.KANDARIN_EASY_COUNT, VarbitID.KANDARIN_DIARY_EASY_COMPLETE,
            VarbitID.KANDARIN_MED_COUNT, VarbitID.KANDARIN_DIARY_MEDIUM_COMPLETE,
            VarbitID.KANDARIN_HARD_COUNT, VarbitID.KANDARIN_DIARY_HARD_COMPLETE,
            VarbitID.KANDARIN_ELITE_COUNT, VarbitID.KANDARIN_DIARY_ELITE_COMPLETE),
        new Region("desert", "Desert",
            VarbitID.DESERT_EASY_COUNT, VarbitID.DESERT_DIARY_EASY_COMPLETE,
            VarbitID.DESERT_MED_COUNT, VarbitID.DESERT_DIARY_MEDIUM_COMPLETE,
            VarbitID.DESERT_HARD_COUNT, VarbitID.DESERT_DIARY_HARD_COMPLETE,
            VarbitID.DESERT_ELITE_COUNT, VarbitID.DESERT_DIARY_ELITE_COMPLETE),
        new Region("karamja", "Karamja",
            VarbitID.KARAMJA_EASY_COUNT, VarbitID.ATJUN_EASY_DONE,
            VarbitID.KARAMJA_MED_COUNT, VarbitID.ATJUN_MED_DONE,
            VarbitID.KARAMJA_HARD_COUNT, VarbitID.ATJUN_HARD_DONE,
            VarbitID.KARAMJA_ELITE_COUNT, VarbitID.KARAMJA_DIARY_ELITE_COMPLETE),
        new Region("kourend", "Kourend & Kebos",
            VarbitID.KOUREND_EASY_COUNT, VarbitID.KOUREND_DIARY_EASY_COMPLETE,
            VarbitID.KOUREND_MED_COUNT, VarbitID.KOUREND_DIARY_MEDIUM_COMPLETE,
            VarbitID.KOUREND_HARD_COUNT, VarbitID.KOUREND_DIARY_HARD_COMPLETE,
            VarbitID.KOUREND_ELITE_COUNT, VarbitID.KOUREND_DIARY_ELITE_COMPLETE),
        new Region("morytania", "Morytania",
            VarbitID.MORYTANIA_EASY_COUNT, VarbitID.MORYTANIA_DIARY_EASY_COMPLETE,
            VarbitID.MORYTANIA_MED_COUNT, VarbitID.MORYTANIA_DIARY_MEDIUM_COMPLETE,
            VarbitID.MORYTANIA_HARD_COUNT, VarbitID.MORYTANIA_DIARY_HARD_COMPLETE,
            VarbitID.MORYTANIA_ELITE_COUNT, VarbitID.MORYTANIA_DIARY_ELITE_COMPLETE),
        new Region("fremennik", "Fremennik",
            VarbitID.FREMENNIK_EASY_COUNT, VarbitID.FREMENNIK_DIARY_EASY_COMPLETE,
            VarbitID.FREMENNIK_MED_COUNT, VarbitID.FREMENNIK_DIARY_MEDIUM_COMPLETE,
            VarbitID.FREMENNIK_HARD_COUNT, VarbitID.FREMENNIK_DIARY_HARD_COMPLETE,
            VarbitID.FREMENNIK_ELITE_COUNT, VarbitID.FREMENNIK_DIARY_ELITE_COMPLETE),
        new Region("western", "Western Provinces",
            VarbitID.WESTERN_EASY_COUNT, VarbitID.WESTERN_DIARY_EASY_COMPLETE,
            VarbitID.WESTERN_MED_COUNT, VarbitID.WESTERN_DIARY_MEDIUM_COMPLETE,
            VarbitID.WESTERN_HARD_COUNT, VarbitID.WESTERN_DIARY_HARD_COMPLETE,
            VarbitID.WESTERN_ELITE_COUNT, VarbitID.WESTERN_DIARY_ELITE_COMPLETE),
        new Region("wilderness", "Wilderness",
            VarbitID.WILDERNESS_EASY_COUNT, VarbitID.WILDERNESS_DIARY_EASY_COMPLETE,
            VarbitID.WILDERNESS_MED_COUNT, VarbitID.WILDERNESS_DIARY_MEDIUM_COMPLETE,
            VarbitID.WILDERNESS_HARD_COUNT, VarbitID.WILDERNESS_DIARY_HARD_COMPLETE,
            VarbitID.WILDERNESS_ELITE_COUNT, VarbitID.WILDERNESS_DIARY_ELITE_COMPLETE)
    };

    private static final int[] CA_THRESHOLDS = {
        0, 0, VarbitID.CA_THRESHOLD_EASY, VarbitID.CA_THRESHOLD_MEDIUM, VarbitID.CA_THRESHOLD_HARD,
        VarbitID.CA_THRESHOLD_ELITE, VarbitID.CA_THRESHOLD_MASTER, VarbitID.CA_THRESHOLD_GRANDMASTER
    };
    private static final int[] CA_STATUS = {
        0, 0, VarbitID.CA_TIER_STATUS_EASY, VarbitID.CA_TIER_STATUS_MEDIUM, VarbitID.CA_TIER_STATUS_HARD,
        VarbitID.CA_TIER_STATUS_ELITE, VarbitID.CA_TIER_STATUS_MASTER, VarbitID.CA_TIER_STATUS_GRANDMASTER
    };
    private static final int[] REFERENCE = {0, 0, 41, 169, 436, 1100, 1965, 2697};
    private static final int[] MIN_POINTS = {0, 0, 3, 5, 10, 15, 20, 10};
    private static final int[] MAX_POINTS = {0, 0, 5, 10, 20, 30, 40, 25};

    private Milestones() {}

    static int caMinimum(int tier)
    {
        return REFERENCE[tier];
    }

    static int caTarget(Snapshot s, int tier)
    {
        // The game supplies the cumulative threshold for this character. Never infer
        // it from all published tasks, including those exempt for a Group Ironman.
        int live = s.value("ca:threshold:" + tier);
        if (live > 0 && tier >= 2) return live;
        // If a threshold has not arrived, honor the game's explicit completed
        // state (2) for an exempt account. Do not invent unearned points.
        int points = s.value("ca:points");
        if (s.value("ca:status:" + tier) == 2 && points > 0) return Math.min(points, caMinimum(tier));
        return caMinimum(tier);
    }

    static int requiredPoints(Snapshot s, int tier)
    {
        int target = caTarget(s, tier);
        if (tier != 7 || s.filter == null) return target;
        return Math.min(target, Math.max(caTarget(s, 6), target - SafeCombat.unavailable(s)));
    }

    static int diaryTarget(int tier)
    {
        return REGIONS.length * Math.min(4, tier - 1);
    }

    static int diaryTarget(Snapshot s, int tier)
    {
        return s.risk ? diaryTarget(tier) : diaryTotal(s, tier, true);
    }

    static int diaryCount(Snapshot s, int tier)
    {
        return diaryTotal(s, tier, false);
    }

    private static int diaryTotal(Snapshot s, int tier, boolean target)
    {
        int count = 0;
        for (Region region : REGIONS)
        {
            if (!s.risk && region.wilderness) continue;
            for (int i = 0; i < 4 && i + 2 <= tier; i++)
            {
                boolean complete = s.value(region.complete[i]) == 1;
                // If a remaining step is unsafe, its dependent higher diaries
                // in the same region are unavailable until that step is done.
                if (!s.risk && !complete && blocked(s, guidance(s, region, i))) break;
                if (target || complete) count++;
            }
        }
        return count;
    }

    static boolean read(Client client, Snapshot s)
    {
        return readCounters(client::getServerVarbitValue, client::getServerVarpValue, s);
    }

    private static boolean update(Snapshot s, String key, int current)
    {
        Integer old = s.totals.put(key, current);
        return old == null || old != current;
    }

    static boolean readCounters(IntUnaryOperator bits, IntUnaryOperator vars, Snapshot s)
    {
        boolean changed = AchievementBook.readCounters(bits, vars, s);
        changed |= SafeCombat.read(s, vars);
        int tiers = 0;
        for (Region region : REGIONS)
        {
            for (int i = 0; i < 4; i++)
            {
                int count = bits.applyAsInt(region.bits[2 * i]);
                int done = bits.applyAsInt(region.bits[2 * i + 1]) > 0 ? 1 : 0;
                changed |= update(s, region.task[i], count);
                changed |= update(s, region.complete[i], done);
                tiers += done;
            }
        }
        s.totals.put("diaries", tiers);
        for (int tier = 2; tier <= 7; tier++)
        {
            changed |= update(s, "ca:threshold:" + tier, bits.applyAsInt(CA_THRESHOLDS[tier]));
            changed |= update(s, "ca:status:" + tier, bits.applyAsInt(CA_STATUS[tier]));
        }
        changed |= update(s, "ca:points", bits.applyAsInt(VarbitID.CA_POINTS));
        // The server's global slot count deduplicates shared items. It is useful
        // for sync diagnostics only. Page targets are evaluated separately.
        int max = vars.applyAsInt(VarPlayerID.COLLECTION_COUNT_MAX);
        int count = vars.applyAsInt(VarPlayerID.COLLECTION_COUNT);
        changed |= update(s, "collection:max", max > 0 ? max : -1);
        changed |= update(s, "collection", max > 0 && count >= 0 && count <= max ? count : -1);
        return changed;
    }

    private static int next(Snapshot s, Region region, int tier)
    {
        for (int i = 0; i < 4 && i + 2 <= tier; i++)
        {
            if (s.value(region.complete[i]) != 1)
            {
                // An unread lower tier cannot be bypassed by a later one.
                return s.value(region.complete[i]) == 0 ? i : -1;
            }
        }
        return -1;
    }

    private static String name(Region region, int index)
    {
        return Snapshot.TIERS[index + 2] + " " + region.name + " Diary";
    }

    private static AchievementBook.Guidance guidance(Snapshot s, Region region, int index)
    {
        AchievementBook.Guidance guide = AchievementBook.guidance(s, region.task[index]);
        guide.wilderness |= region.wilderness;
        return guide;
    }

    private static boolean blocked(Snapshot s, AchievementBook.Guidance guide)
    {
        return !s.risk && (guide.wilderness || s.filter != null &&
            (guide.cape && s.filter.capeBlocked || guide.quests.stream().anyMatch(s.filter.blocked::contains)));
    }

    static boolean excludedDiary(Snapshot s, String key)
    {
        for (Region region : REGIONS)
            for (int i = 0; i < region.complete.length; i++)
                if (region.complete[i].equals(key)) return blocked(s, guidance(s, region, i));
        return false;
    }

    static String diaryHint(Snapshot s, int tier)
    {
        for (Region region : REGIONS)
        {
            int i = next(s, region, tier);
            if (i < 0) continue;
            AchievementBook.Guidance guide = guidance(s, region, i);
            if (blocked(s, guide)) continue;
            int count = s.value(region.task[i]);
            String progress = count > 0 ? " · " + count + (count == 1 ? " step done" : " steps done") : "";
            return name(region, i) + progress + ". " + guide.detail();
        }
        return "";
    }

    static Set<Quest> prerequisites(Snapshot s)
    {
        Set<Quest> result = EnumSet.noneOf(Quest.class);
        if (!s.members) return result;
        for (Region region : REGIONS)
        {
            int i = next(s, region, s.tier);
            if (i < 0) continue;
            AchievementBook.Guidance guide = guidance(s, region, i);
            if (blocked(s, guide)) continue;
            result.addAll(guide.quests);
            if (guide.cape) QuestRoutes.addCapeQuests(s, result);
        }
        return result;
    }

    static void offer(Snapshot s, List<Goal> out)
    {
        if (!s.members || s.tier < 2) return;
        for (Region region : REGIONS)
        {
            int i = next(s, region, s.tier);
            if (i < 0) continue;
            AchievementBook.Guidance guide = guidance(s, region, i);
            if (blocked(s, guide)) continue;
            out.add(new Goal(region.task[i], "Diaries", i + 2, "Complete the " + name(region, i),
                guide.detail(), region.complete[i], 1, "diary"));
        }

        int points = s.value("ca:points");
        int left = requiredPoints(s, s.tier) - points;
        if (points < 0 || left <= 0) return;

        // The board picks one amount and freezes its baseline. Alternatives share
        // one counter, so the same points can never finish two CA rolls at once.
        int max = Math.min(left, MAX_POINTS[s.tier]);
        for (int n = Math.min(left, MIN_POINTS[s.tier]); n <= max; n++)
        {
            String unit = n == 1 ? "point" : "points";
            out.add(new Goal("ca:points:" + n, "Combat tasks", s.tier,
                "Earn " + n + " Combat Achievement " + unit,
                !s.risk && s.tier == 7 ? "Earn points toward your safe Grandmaster target."
                    : "Any difficulty counts toward the " + Snapshot.TIERS[s.tier] + " reward tier.",
                "ca:points", n, unit));
        }
    }
}
