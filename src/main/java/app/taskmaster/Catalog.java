package app.taskmaster;

import java.util.*;
import net.runelite.api.Quest;
import net.runelite.api.Skill;

final class Catalog
{
    static List<Goal> offers(Snapshot s, Random rng, boolean capes)
    {
        return offers(s, rng, capes, false);
    }

    static List<Goal> sandbox(Snapshot s, Random rng, boolean capes, int tier)
    {
        if (tier < 1 || tier >= Snapshot.TIERS.length) return new ArrayList<>();
        return offers(s.forRolls(tier), rng, capes, true);
    }

    private static List<Goal> offers(Snapshot s, Random rng, boolean capes, boolean exact)
    {
        List<Goal> out = new ArrayList<>();
        if (QuestRoutes.onIsland(s))
        {
            if (!exact || s.tier == 1) QuestRoutes.offer(s, out);
            return out;
        }
        if (s.logged == null) return out;
        if (!s.complete)
        {
            QuestRoutes.offer(s, out, exact);
            skills(s, out);
            Milestones.offer(s, out);
            LogGoals.offer(s, out, exact);
        }
        if (capes) CapeProgress.offer(s, out, rng);
        if (exact) out.removeIf(g -> !inTier(s, g));
        out.removeIf(g -> (g.tier > s.tier && !g.key.startsWith("ca:task:")) || !g.valid() || Assignment.read(s, g.key) < 0
            || s.filter != null && s.filter.excludes(s, g.key));
        return out;
    }

    // Automatic rolls may bridge a points deficit with a different CA
    // difficulty. A selected tier never does. Incremental goals also have
    // to fall inside the selected band, not just carry its label.
    private static boolean inTier(Snapshot s, Goal g)
    {
        if (g.tier != s.tier) return false;
        int previous = s.tier - 1;
        if (g.key.equals("combat")) return s.combat >= Snapshot.COMBAT[previous];
        if (g.key.equals("qp")) return s.value("qp") >= QuestRoutes.qpTarget(previous);
        if (g.key.equals("total")) return s.total >= Snapshot.LEVELS[previous];
        if (g.key.startsWith("level:"))
            return s.total >= Snapshot.LEVELS[previous]
                && s.value(g.key) >= Snapshot.LEVELS[previous] / Snapshot.SKILLS.size();
        // A lower-ranked character can have a zero raid counter without
        // being able to enter the raid, even with the cape option enabled.
        if (g.category.equals("Capes"))
            return g.key.equals("kc:lms") ? s.total >= 750 : Encounters.unlocked(s, g.key.substring(3));
        return true;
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
