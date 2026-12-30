package app.taskmaster;

import java.util.*;
import net.runelite.api.Quest;
import net.runelite.api.Skill;

final class Catalog
{
    static List<Goal> offers(Snapshot s, Random rng, boolean capes)
    {
        List<Goal> out = new ArrayList<>();
        if (QuestRoutes.onIsland(s))
        {
            QuestRoutes.offer(s, out);
            return out;
        }
        if (s.logged == null) return out;
        if (!s.complete)
        {
            QuestRoutes.offer(s, out);
            skills(s, out);
            Milestones.offer(s, out);
            LogGoals.offer(s, out);
        }
        if (capes) CapeProgress.offer(s, out, rng);
        out.removeIf(g -> (g.tier > s.tier && !g.key.startsWith("ca:task:")) || !g.valid() || Assignment.read(s, g.key) < 0
            || s.filter != null && s.filter.excludes(s, g.key));
        return out;
    }

    static List<Goal> offers(Snapshot s) { return offers(s, new Random(), true); }
    static String num(int value) { return String.format(Locale.ENGLISH, "%,d", value); }

    static void skills(Snapshot s, List<Goal> out)
    {
        int combat = Snapshot.COMBAT[s.tier] - s.combat;
        if (combat > 0)
            out.add(new Goal("combat:" + (s.combat+1), "Combat", s.tier, "Reach combat " + (s.combat+1),
                "Gain a combat level. Any combat style counts.", "combat", 1, "level"));
        int left = Snapshot.LEVELS[s.tier] - s.total;
        if (left <= 0 && s.tier != 7) return;
        for (Skill skill : Snapshot.SKILLS)
        {
            if (!s.members && skill.isMembers() || s.value("level:" + skill.name()) < 1
                || skill == Skill.HERBLORE && !s.done(Quest.DRUIDIC_RITUAL)
                || skill == Skill.SAILING && !s.done(Quest.PANDEMONIUM)
                || skill == Skill.RUNECRAFT && !s.done(Quest.RUNE_MYSTERIES)
                || skill == Skill.CONSTRUCTION && !s.done(Quest.DADDYS_HOME) && s.level(skill) == 1
                || skill == Skill.SLAYER && s.combat < 10) continue;
            int level = s.level(skill);
            if (level >= 99) continue;
            String key = "level:" + skill.name();
            out.add(new Goal(key + ":" + (level+1), "Levels", s.tier, skill.getName() + " " + (level+1),
                "Gain a " + skill.getName() + " level. Any training method counts.", key, 1, "level"));
        }
        int n = Math.min(left, s.tier <= 2 ? 3 : s.tier <= 4 ? 2 : 1);
        if (n > 0)
            out.add(new Goal("total:" + (s.total+n), "Levels", s.tier, "Reach " + num(s.total+n) + " total",
                "Gain levels across any skills.", "total", n, n == 1 ? "level" : "levels"));
    }
}
