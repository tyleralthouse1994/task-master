package app.taskmaster;

import java.util.*;
import net.runelite.api.Skill;

/** One tier's independent checks. Display totals never substitute for a failed check. */
final class Progress
{
    static final class Check
    {
        final String category, title;
        final int have, need;
        Check(String category, String title, int have, int need)
        {
            this.category = category;
            this.title = title;
            this.have = have;
            this.need = need;
        }
        boolean met() { return have >= need; }
        String text() { return (have < 0 ? "?" : Catalog.num(have)) + " / " + Catalog.num(need); }
    }

    final List<Check> checks = new ArrayList<>();
    final Page.Allocation allocation;
    final int tier;
    final int slots, required;
    int met;

    Progress(Snapshot s, int tier)
    {
        this.tier = tier;
        if (tier == 7)
        {
            int maxed = 0;
            for (Skill skill : Snapshot.SKILLS) if (s.level(skill) >= 99) maxed++;
            add("Character", "Skills at level 99", maxed, Snapshot.SKILLS.size());
        }
        else add("Character", "Total level", s.total, Snapshot.LEVELS[tier]);
        add("Character", "Combat level", s.combat, Snapshot.COMBAT[tier]);
        if (tier < 6) add("Character", "Quest points", s.value("qp"), QuestRoutes.qpTarget(tier));
        else add("Character", "Quests and miniquests", QuestRoutes.journalCount(s), QuestRoutes.journalTarget(s));
        if (tier > 1)
        {
            add("Character", "Diaries through " + Snapshot.TIERS[Math.min(tier,5)],
                Milestones.diaryCount(s, tier), Milestones.diaryTarget(s, tier));
            add("Character", "Combat Achievement points", s.value("ca:points"), Milestones.requiredPoints(s, tier));
        }
        allocation = new Page.Allocation(s.logged, tier, s.filter);
        slots = s.logged == null ? -1 : allocation.used.size();
        required = allocation.required;
        for (Page p : Page.ALL)
        {
            if (allocation.target(p) == 0) continue;
            add(p.category, p.name + (p.category.equals("Clues") ? " clues" : ""),
                s.logged == null ? -1 : allocation.credit.get(p), allocation.target(p));
        }
    }

    private void add(String category, String title, int have, int need)
    {
        Check check = new Check(category, title, have, need);
        checks.add(check);
        if (check.met()) met++;
    }
    // Show new targets, plus inherited shortfalls for promotion. A previously
    // satisfied shared drop can be allocated to a different page at this tier.
    List<Check> targets(Progress previous, boolean includeShortfalls)
    {
        Map<String, Integer> prior = new HashMap<>();
        if (previous != null)
            for (Check c : previous.checks) prior.put(c.category + "/" + c.title, c.need);
        List<Check> result = new ArrayList<>();
        for (Check c : checks)
            if (includeShortfalls && !c.met() || c.need > prior.getOrDefault(c.category + "/" + c.title, 0))
                result.add(c);
        return result;
    }

    boolean finished() { return met == checks.size(); }
}
