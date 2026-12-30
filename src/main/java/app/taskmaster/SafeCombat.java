package app.taskmaster;

import java.util.function.IntUnaryOperator;
import net.runelite.api.Quest;
import net.runelite.api.gameval.VarPlayerID;

/** Cumulative server points stay intact. Remove only the unfinished, inaccessible
 * achievements from the plugin's personal final goal. Earlier reward tiers can
 * be met using other achievements. Never mark an in-game CA as completed.
 */
final class SafeCombat
{
    // OSRS cache build 243, tier enums 3981..3986. Struct parameter 1306
    // is the zero-based task bit. These groups are ordered by point value.
    private static final int[][] WILDERNESS = {
        {162},
        {61, 63, 70, 72, 73, 163, 164, 165, 166},
        {42, 57, 59, 60, 62, 64, 71, 167, 218, 220, 221, 264, 266},
        {43, 58, 219, 265, 267}
    };
    private static final int[][] DRAGON_SLAYER = {
        {}, {}, {}, {81, 268, 271, 273}, {269, 270, 272, 276, 278}, {274, 275, 277}
    };
    private static final int[][] MUSPAH = {
        {}, {}, {478}, {473, 475, 479, 482}, {472, 474, 476, 480, 481, 483}, {477, 484}
    };
    private static final int[][] DESERT_TREASURE = {
        {}, {}, {},
        {485, 488, 494, 497, 501, 503, 506, 507, 512, 515},
        {486, 489, 491, 493, 495, 498, 500, 504, 509, 510, 513, 516, 518, 519},
        {487, 490, 492, 496, 499, 502, 505, 508, 511, 514, 517, 520}
    };
    private static final int[][] TORMENTED = {
        {}, {}, {}, {551, 552, 553, 555}, {554}
    };
    private static final int[] WORDS = {
        -1, VarPlayerID.CA_TASK_COMPLETED_1, VarPlayerID.CA_TASK_COMPLETED_2, -1, -1,
        VarPlayerID.CA_TASK_COMPLETED_5, VarPlayerID.CA_TASK_COMPLETED_6, -1,
        VarPlayerID.CA_TASK_COMPLETED_8, -1, -1, -1, -1, -1, VarPlayerID.CA_TASK_COMPLETED_14,
        VarPlayerID.CA_TASK_COMPLETED_15, VarPlayerID.CA_TASK_COMPLETED_16, VarPlayerID.CA_TASK_COMPLETED_17
    };

    private SafeCombat() {}

    static boolean read(Snapshot s, IntUnaryOperator vars)
    {
        boolean changed = false;
        for (int i = 0; i < WORDS.length; i++)
        {
            if (WORDS[i] < 0) continue;
            int word = vars.applyAsInt(WORDS[i]);
            Integer old = s.totals.put("ca:word:" + i, word);
            changed |= old == null || old != word;
        }
        return changed;
    }

    private static int remaining(Snapshot s, int[][] tasks)
    {
        int total = 0;
        for (int i = 0; i < tasks.length; i++)
        {
            for (int id : tasks[i])
            {
                int word = s.totals.getOrDefault("ca:word:" + (id / 32), 0);
                if ((word & (1 << (id % 32))) == 0) total += i + 1;
            }
        }
        return total;
    }

    static int unavailable(Snapshot s)
    {
        int points = remaining(s, WILDERNESS);
        if (s.filter.blocked.contains(Quest.DRAGON_SLAYER_II)) points += remaining(s, DRAGON_SLAYER);
        if (s.filter.blocked.contains(Quest.SECRETS_OF_THE_NORTH)) points += remaining(s, MUSPAH);
        if (s.filter.blocked.contains(Quest.DESERT_TREASURE_II__THE_FALLEN_EMPIRE))
            points += remaining(s, DESERT_TREASURE);
        if (s.filter.blocked.contains(Quest.WHILE_GUTHIX_SLEEPS)) points += remaining(s, TORMENTED);
        return points;
    }
}
