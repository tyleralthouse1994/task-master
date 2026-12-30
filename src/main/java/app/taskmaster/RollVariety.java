package app.taskmaster;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Preferences for one draw. Only the character's existing board contributes history. */
final class RollVariety
{
    private static final Map<String, String> ACTIVITIES = activities();
    static final int FULL = 4;

    private final Set<String> active = new HashSet<>();
    private final Map<String, Integer> categories = new HashMap<>();
    private final Map<String, Integer> recent = new HashMap<>();
    private boolean lastCA;

    RollVariety(Board.Save save)
    {
        for (Assignment assignment : save.active)
        {
            Goal g = assignment.goal;
            active.add(activity(g.id));
            categories.merge(g.category, 1, Integer::sum);
        }
        // Newest first. A single tick can finish multiple tasks, so give
        // everything completed together the same break.
        int age = 0;
        long previous = 0;
        for (int i = 0; i < save.history.size(); i++)
        {
            Board.Finish finish = save.history.get(i);
            if (i > 0 && previous != finish.time) age = i;
            if (age >= FULL) break;
            previous = finish.time;
            recent.putIfAbsent(activity(finish.id), age);
            if (age == 0 && CombatAchievements.CATEGORY.equals(finish.category)) lastCA = true;
        }
    }

    // Prefer the lowest penalty still available. Never block the last
    // remaining objective, or draw from outside the eligible pool.
    int penalty(Goal goal)
    {
        int count = categories.getOrDefault(goal.category, 0);
        String activity = activity(goal.id);
        int penalty = count >= 2 ? 16 : count;
        if (recent.getOrDefault(activity, FULL) == 0) penalty += 8;
        if (lastCA && CombatAchievements.CATEGORY.equals(goal.category)) penalty += 4;
        if (active.contains(activity)) penalty += 2;
        return penalty;
    }

    // One, two, three and four intervening finishes restore 25%, 50%,
    // 75% and 100% of normal weight. A forced repeat always has a ticket.
    int weight(Goal goal)
    {
        return Math.max(1, recent.getOrDefault(activity(goal.id), FULL));
    }

    static String activity(String id)
    {
        if (id.startsWith("cape-")) return encounter(id.substring(5));
        if (id.startsWith("level:") || id.startsWith("total:") || id.startsWith("combat:") || id.startsWith("diary:"))
            return id.substring(0, id.lastIndexOf(':'));
        return ACTIVITIES.getOrDefault(id, id);
    }

    private static Map<String, String> activities()
    {
        Map<String, String> result = new HashMap<>();
        for (CombatAchievements.Task task : CombatAchievements.JOURNAL)
            result.put(task.goal.id, encounter(task.encounter));
        for (Page page : Page.ALL)
        {
            for (String source : page.sources.keySet())
            {
                String key = page.sourceKey(source);
                result.put(key, encounter(LogData.ENCOUNTERS.getOrDefault(source, source)));
            }
            if (page.category.equals("Miscellaneous"))
                for (int id : page.ids) result.put("item:" + id, page.name);
        }
        return result;
    }

    private static String encounter(String name)
    {
        switch (name)
        {
            case "prime": case "supreme": return "rex";
            case "cg": return "gauntlet";
            case "phosani": return "nightmare";
            case "artio": return "callisto";
            case "calvarion": return "vetion";
            case "spindel": return "venenatis";
            case "jad-challenge": return "jad";
            case "cox-cm": return "cox";
            case "toa-expert": return "toa";
            case "tob-hard": return "tob";
            case "Last Man Standing": return "lms";
            case "Dragon warhammer": return "shaman";
            case "Demonic gorillas": return "demonic-gorilla";
            case "Tormented Demons": return "tormented";
            default: return name;
        }
    }
}
