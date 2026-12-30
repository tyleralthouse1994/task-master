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
