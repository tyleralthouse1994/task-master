package app.taskmaster;

import java.util.*;
import net.runelite.api.Quest;
import net.runelite.api.Skill;

/** Mutable facts owned by the RuneLite client thread. */
final class Snapshot
{
    static final String[] TIERS = {"", "Beginner", "Easy", "Medium", "Hard", "Elite", "Master", "Grandmaster"};
    static final Set<Skill> SKILLS = EnumSet.allOf(Skill.class);
    static final int[] LEVELS = {0,200,500,1100,1600,2100,2300,99 * SKILLS.size()};
    static final int[] COMBAT = {0,20,50,75,100,120,126,126};
    final Map<String, Integer> totals = new HashMap<>();
    final Map<String, Goal> combatDetails = new HashMap<>();
    Set<Integer> logged;
    int logTotal = -1;
    String logHint = "";
    int total;
    int combat;
    boolean members;
    boolean risk;
    Wilderness filter;
    int tier = 1;
    String name = "";
    boolean complete;
    final Progress[] ranks = new Progress[8];
    boolean synced;

    int value(String key)
    {
        if (key.equals("combat")) return combat;
        if (key.equals("total")) return total;
        return totals.getOrDefault(key, -1);
    }

    int level(Skill skill) { return Math.max(1, value("level:" + skill.name())); }
    boolean done(Quest quest) { return value("quest:" + quest.name()) == 1; }

    // Reuse the real allocations for all seven tiers. Do not temporarily
    // overwrite the live rank, even if a provider fails while building a pool.
    Snapshot forRolls(int selected)
    {
        Snapshot view = new Snapshot();
        view.totals.putAll(totals);
        view.combatDetails.putAll(combatDetails);
        view.logged = logged == null ? null : Collections.unmodifiableSet(logged);
        view.total = total;
        view.combat = combat;
        view.members = members;
        view.risk = risk;
        view.filter = filter;
        view.complete = complete;
        view.synced = synced;
        System.arraycopy(ranks, 0, view.ranks, 0, ranks.length);
        if (ranks[selected] == null || selected > 1 && ranks[selected - 1] == null
            || (filter == null) != risk) view.rank();
        view.tier = selected;
        return view;
    }

    void rank()
    {
        // No speculative demotion/roll while a character's log is unavailable.
        filter = Wilderness.forPlayer(this);
        synced = logged != null;
        complete = false;
        for (int i = 1; i <= 7; i++) ranks[i] = new Progress(this, i);
        if (!synced) return;
        tier = 1;
        while (tier < 7 && ranks[tier].finished()) tier++;
        complete = tier == 7 && ranks[7].finished();
    }
}
