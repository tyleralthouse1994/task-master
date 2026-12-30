package app.taskmaster;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.Quest;
import net.runelite.api.StructComposition;
import net.runelite.api.Skill;

/** A CA roll tracks one permanent game flag. The rewards ladder is separate. */
final class CombatAchievements
{
    static final String CATEGORY = "Combat tasks";
    static final List<Task> JOURNAL = CombatData.journal();
    static final int COUNT = JOURNAL.size();
    private static final Map<String, Task> INDEX = new HashMap<>();
    private static final int[] GROUP_POINTS = new int[6];
    private static final Set<String> WILDERNESS = Set.of("callisto", "chaos-ele", "fanatic", "crazy",
        "kbd", "scorpia", "venenatis", "vetion");
    private static final Map<String, Quest> LOCKS = Map.of(
        "galvek", Quest.DRAGON_SLAYER_II, "vorkath", Quest.DRAGON_SLAYER_II,
        "muspah", Quest.SECRETS_OF_THE_NORTH, "tormented", Quest.WHILE_GUTHIX_SLEEPS,
        "duke", Quest.DESERT_TREASURE_II__THE_FALLEN_EMPIRE,
        "leviathan", Quest.DESERT_TREASURE_II__THE_FALLEN_EMPIRE,
        "whisperer", Quest.DESERT_TREASURE_II__THE_FALLEN_EMPIRE,
        "vardorvis", Quest.DESERT_TREASURE_II__THE_FALLEN_EMPIRE);

    static
    {
        for (Task task : JOURNAL)
        {
            INDEX.put(task.goal.key, task);
            for (int size = 2; size <= 5; size++)
                if (task.team <= size) GROUP_POINTS[size] += task.goal.tier - 1;
        }
    }

    private CombatAchievements() {}

    static final class Task
    {
        final int id, struct, team;
        final String encounter;
        final Goal goal;

        Task(int id, int struct, int tier, String encounter, String source, String name)
        {
            this(id, struct, tier, encounter, source, name, 0);
        }

        Task(int id, int struct, int tier, String encounter, String source, String name, int team)
        {
            this.id = id;
            this.struct = struct;
            this.encounter = encounter;
            this.team = team;
            String key = "ca:task:" + id;
            String detail = source + " · " + Snapshot.TIERS[tier] + " · " + (tier - 1)
                + (tier == 2 ? " point." : " points.");
            goal = new Goal(key, CATEGORY, tier, name, detail, key, 1, "achievement");
        }

        boolean excluded(Snapshot s)
        {
            if (s.risk) return false;
            Quest lock = LOCKS.get(encounter);
            return WILDERNESS.contains(encounter) || (s.filter != null && lock != null && s.filter.blocked.contains(lock));
        }

        boolean eligible(Snapshot s)
        {
            switch (encounter)
            {
                case "seren": return s.done(Quest.SONG_OF_THE_ELVES);
                case "glough": case "demonic-gorilla": return s.done(Quest.MONKEY_MADNESS_II);
                case "galvek": return s.done(Quest.DRAGON_SLAYER_II);
                case "tormented": return s.done(Quest.WHILE_GUTHIX_SLEEPS);
                case "thralls": return s.done(Quest.A_KINGDOM_DIVIDED);
                case "bloodveld": return s.level(Skill.SLAYER) >= 50;
                case "spectre": return s.level(Skill.SLAYER) >= 60;
                case "wyrm": return s.level(Skill.SLAYER) >= 62;
                case "basilisk": return s.level(Skill.SLAYER) >= 60 && s.done(Quest.THE_FREMENNIK_EXILES);
                case "gargoyle": return s.level(Skill.SLAYER) >= 75 && s.done(Quest.PRIEST_IN_PERIL);
                case "wyvern": return s.level(Skill.SLAYER) >= 72;
                case "kurask": return s.level(Skill.SLAYER) >= 70;
                case "brutal-dragon": return s.level(Skill.SLAYER) >= 77;
                case "jad-challenge": return s.value("kc:jad") > 0 && (id == 364 || s.value("kc:zuk") > 0);
                case "greater": case "shaman": case "black-dragon": case "fire-giant":
                case "hellhound": case "giant-cave": return true;
                default: return Encounters.unlocked(s, encounter);
            }
        }
    }

    // Only apply size exemptions when the character's own reward threshold
    // corroborates the current journal. Preserve unfamiliar thresholds as-is.
    private static int group(Snapshot s)
    {
        if (s.value("ca:group") > 0)
            for (int n = 2; n <= 5; n++)
                if (s.value("ca:threshold:7") == GROUP_POINTS[n]) return n;
        return 0;
    }

    /** One client-thread lookup per task and session. Missing or changed
     * structures keep their safe encounter, difficulty and points caption. */
    static void describe(Client client, Snapshot s, String key)
    {
        Task t = INDEX.get(key);
        if (t == null || s.combatDetails.containsKey(key)) return;
        Goal g = t.goal;
        s.combatDetails.put(key, g);
        StructComposition row = client.getStructComposition(t.struct);
        if (row == null || row.getIntValue(1306) != t.id || !g.title.equals(row.getStringValue(1308))) return;
        String hint = row.getStringValue(1309);
        if (hint != null && !hint.isBlank() && hint.length() <= 600 && !hint.contains("<"))
            s.combatDetails.put(key, new Goal(key, CATEGORY, g.tier, g.title, g.detail + " " + hint, key, 1, g.unit));
    }

    static boolean excluded(Snapshot s, String key)
    {
        Task t = INDEX.get(key);
        return t != null && t.excluded(s);
    }

    static String article(String key)
    {
        Task t = INDEX.get(key);
        return t == null ? "Combat Achievements" : t.goal.title;
    }

    static List<Goal> all(Snapshot s)
    {
        List<Goal> result = new ArrayList<>(COUNT);
        int group = group(s);
        for (Task t : JOURNAL)
        {
            if (t.excluded(s) || (group > 0 && group < t.team)) continue;
            result.add(s.combatDetails.getOrDefault(t.goal.key, t.goal));
        }
        return result;
    }

    static boolean needed(Snapshot s)
    {
        int points = s.value("ca:points");
        return s.tier >= 2 && points >= 0 && points < Milestones.requiredPoints(s, s.tier);
    }

    static void offer(Snapshot s, List<Goal> out)
    {
        if (!s.members || !needed(s)) return;
        int best = 0;
        boolean outstanding = false;
        int group = group(s);
        List<Goal> choices = new ArrayList<>();
        for (Task t : JOURNAL)
        {
            Goal g = t.goal;
            if (g.tier > s.tier + 1) break;
            if (t.excluded(s) || (group > 0 && group < t.team)) continue;
            // The 41 Easy points include a Wilderness task. When every
            // safe CA through this tier is finished, bridge a deficit with
            // the next difficulty. Never do this just because a boss is locked.
            if (g.tier > s.tier && outstanding) break;
            if (s.value(g.key) != 0) continue;
            if (g.tier <= s.tier) outstanding = true;
            if (!t.eligible(s)) continue;
            if (g.tier > best)
            {
                choices.clear();
                best = g.tier;
            }
            choices.add(s.combatDetails.getOrDefault(g.key, g));
        }
        out.addAll(choices);
    }
}
