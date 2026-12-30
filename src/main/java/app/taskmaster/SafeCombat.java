package app.taskmaster;

import java.util.function.IntUnaryOperator;
import net.runelite.api.gameval.VarPlayerID;

/** The task id is a zero-based bit number, not a varbit id. The packed
 * server varps are not contiguous after the thirteenth word. */
final class SafeCombat
{
    private static final int[] WORDS = {
        VarPlayerID.CA_TASK_COMPLETED_0, VarPlayerID.CA_TASK_COMPLETED_1,
        VarPlayerID.CA_TASK_COMPLETED_2, VarPlayerID.CA_TASK_COMPLETED_3,
        VarPlayerID.CA_TASK_COMPLETED_4, VarPlayerID.CA_TASK_COMPLETED_5,
        VarPlayerID.CA_TASK_COMPLETED_6, VarPlayerID.CA_TASK_COMPLETED_7,
        VarPlayerID.CA_TASK_COMPLETED_8, VarPlayerID.CA_TASK_COMPLETED_9,
        VarPlayerID.CA_TASK_COMPLETED_10, VarPlayerID.CA_TASK_COMPLETED_11,
        VarPlayerID.CA_TASK_COMPLETED_12, VarPlayerID.CA_TASK_COMPLETED_13,
        VarPlayerID.CA_TASK_COMPLETED_14, VarPlayerID.CA_TASK_COMPLETED_15,
        VarPlayerID.CA_TASK_COMPLETED_16, VarPlayerID.CA_TASK_COMPLETED_17,
        VarPlayerID.CA_TASK_COMPLETED_18, VarPlayerID.CA_TASK_COMPLETED_19,
        VarPlayerID.CA_TASK_COMPLETED_20
    };

    private SafeCombat() {}

    static boolean read(Snapshot s, IntUnaryOperator vars)
    {
        boolean changed = false;
        for (int i = 0; i < WORDS.length; i++)
        {
            int word = vars.applyAsInt(WORDS[i]);
            Integer old = s.totals.put("ca:word:" + i, word);
            if (old != null && old == word) continue;
            changed = true;
            for (int bit = 0; bit < 32; bit++)
            {
                int id = 32 * i + bit;
                if (id >= CombatAchievements.COUNT) break;
                s.totals.put("ca:task:" + id, (word >>> bit) & 1);
            }
        }
        return changed;
    }

    // Only inaccessible, unearned points reduce the personal Grandmaster
    // goal. The game's points and completion flags remain authoritative.
    static int unavailable(Snapshot s)
    {
        int total = 0;
        for (CombatAchievements.Task t : CombatAchievements.JOURNAL)
            if (t.excluded(s) && s.value(t.goal.key) != 1) total += t.goal.tier - 1;
        return total;
    }
}
