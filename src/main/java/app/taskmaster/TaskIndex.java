package app.taskmaster;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.Quest;
import net.runelite.api.Skill;

/**
 * An account checklist, independent of the random board and its saved history.
 * Count fixed destinations, never the number of rolls it might have taken to get there.
 * Only the current pool uses a Goal's amount as a relative increment.
 */
final class TaskIndex
{
    final List<Goal> goals = new ArrayList<>();
    private final Map<Goal, Integer> readings = new IdentityHashMap<>();
    private int completed;
    private final boolean synced;

    TaskIndex(Snapshot s, boolean capes)
    {
        synced = s.logged != null;
        String tutorial = "quest:LEARNING_THE_ROPES";
        add(new Goal(tutorial, "Quests", 1, Quest.LEARNING_THE_ROPES.getName(),
            "Finish the Tutorial Island introduction.", tutorial, 1, "quest"), s.value(tutorial));
        for (Goal goal : QuestRoutes.allQuests(s)) add(goal, s.value(goal.key));
        for (Goal goal : Milestones.allDiaries(s)) add(goal, s.value(goal.key));
        for (Goal goal : CombatAchievements.all(s)) add(goal, Assignment.read(s, goal.key));

        for (int tier = 1; tier <= 7; tier++)
        {
            if (tier < 7)
            {
                int total = Snapshot.LEVELS[tier];
                add(new Goal("total:" + total, "Levels", tier, "Reach " + Catalog.num(total) + " total",
                    "Gain levels in any skill. Individual level rolls contribute to this target.",
                    "total", total, "levels"), s.total);
                int combat = Snapshot.COMBAT[tier];
                add(new Goal("combat:" + combat, "Combat", tier, "Reach combat " + combat,
                    "Train any combat style to reach this combat level.", "combat", combat, "levels"), s.combat);
            }
            int qp = QuestRoutes.qpTarget(tier);
            if (qp > 0)
                add(new Goal("qp:" + qp, "Quests", tier, "Reach " + qp + " quest points",
                    "Earn points by finishing quests.", "qp", qp, "QP"), s.value("qp"));
            pages(s, tier);
        }
        for (Skill skill : Snapshot.SKILLS)
        {
            String key = "level:" + skill.name();
            add(new Goal(key + ":99", "Levels", 7, skill.getName() + " 99",
                "Reach base level 99 in " + skill.getName() + ".", key, 99, "levels"), s.value(key));
        }
        if (capes) CapeProgress.addTargets(s, this);
        goals.sort(Comparator.comparingInt((Goal g) -> g.tier).thenComparing(g -> g.category)
            .thenComparing(g -> g.title));
    }

    private void pages(Snapshot s, int tier)
    {
        Page.Allocation now = s.ranks[tier].allocation;
        for (Page p : Page.ALL)
        {
            int need = now.target(p);
            int previous = tier > 1 ? s.ranks[tier-1].allocation.target(p) : 0;
            // The optional Medium pet and the first compulsory Hard pet are the same unlock.
            if (p.category.equals("Pets") && tier == 3 && !now.ids(p).isEmpty()) need = 1;
            if (p.category.equals("Pets") && tier == 4) previous = 1;
            if (need <= previous) continue;
            int have = !synced ? -1 : now.credit.getOrDefault(p, 0);
            if (tier == 3 && p.category.equals("Pets") && synced)
                have = Math.min(1, LogGoals.count(s.logged, now.ids(p)));
            String title = p.category.equals("Clues") ? p.name + " clues" : p.name;
            String unit = need == 1 ? "slot" : "slots";
            String detail;
            if (p.ids.size() == 1) detail = "Unlock this specific Collection Log slot.";
            else
            {
                detail = "Log " + need + " eligible " + unit + " in total. Earlier unlocks count.";
                if (p.sources.size() > 1) detail += " Shared target for " + String.join(", ", p.sources.keySet()) + ".";
                if (p.category.equals("Pets") && tier == 3) detail += " Optional in Medium. Required in Hard.";
                if (p.category.equals("Raids")) detail += " Use normal or higher difficulty.";
                if (!s.risk && p.category.equals("Clues") && tier >= 3)
                    detail += " Skip steps that require entering the Wilderness.";
            }
            add(new Goal(p.key + ":tier:" + tier, p.category, tier, title, detail, p.key, need, unit), have);
        }
    }

    void add(Goal goal, int have)
    {
        goals.add(goal);
        readings.put(goal, have);
        if (have >= goal.amount) completed++;
    }

    boolean done(Goal goal) { return readings.getOrDefault(goal, -1) >= goal.amount; }
    int completed() { return completed; }

    String progress(Goal goal)
    {
        int value = readings.getOrDefault(goal, -1);
        return (value < 0 ? "?" : Catalog.num(Math.min(value,goal.amount))) + " / " + Catalog.num(goal.amount)
            + " " + goal.unit;
    }

    String fraction()
    {
        return (synced ? Catalog.num(completed) : "?") + " / " + Catalog.num(goals.size());
    }
}
