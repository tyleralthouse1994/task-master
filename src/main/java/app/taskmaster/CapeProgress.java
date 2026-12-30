package app.taskmaster;

import java.util.List;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.runelite.api.Client;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.widgets.Widget;

/** Optional Grandmaster side goals. A cape's lifetime requirement can span two raid modes,
 * but a rolled task always tracks just the specified mode. */
final class CapeProgress
{
    private static final int[] RAID = {100, 500, 1000, 1500, 2000};
    private static final int[] WINS = {1, 10, 50, 100, 500, 1000};
    private static final Pattern SCORE = Pattern.compile(
        "(?:wins\\s*:\\s*)?([0-9]{1,7}|[0-9]{1,3}(?:,[0-9]{3}){1,2})");

    private static final class Mode
    {
        final String key;
        final String title;

        Mode(String id, String title)
        {
            this.key = "kc:" + id;
            this.title = title;
        }
    }

    private static final class Track
    {
        final String id;
        final int[] steps;
        final int[] items;
        final Mode[] modes;

        Track(String id, int[] steps, int[] items, Mode... modes)
        {
            this.id = id;
            this.steps = steps;
            this.items = items;
            this.modes = modes;
        }

        int total(Snapshot s)
        {
            // A missing baseline or a lower reading than an already logged cape is
            // evidence of an incomplete sync. Never roll from an assumed zero.
            if (s.logged == null) return -1;
            long current = 0;
            for (Mode mode : modes)
            {
                int total = s.value(mode.key);
                if (total < 0) return -1;
                current += total;
            }
            for (int i = items.length - 1; i >= 0; --i)
            {
                if (s.logged.contains(items[i]) && current < steps[i]) return -1;
            }
            return (int) Math.min(current, Integer.MAX_VALUE);
        }

        int next(int total)
        {
            if (total < 0) return 0;
            for (int step : steps)
            {
                if (total < step) return step;
            }
            return 0;
        }
    }

    private static final Track[] TRACKS = {
        new Track("cox", RAID, new int[]{ItemID.COX_CHALLENGE_CAPE_T1, ItemID.COX_CHALLENGE_CAPE_T2,
            ItemID.COX_CHALLENGE_CAPE_T3, ItemID.COX_CHALLENGE_CAPE_T4, ItemID.COX_CHALLENGE_CAPE_T5},
            new Mode("cox-cm", "Chambers of Xeric · Challenge")),
        new Track("tob", RAID, new int[]{ItemID.SINHAZA_SHROUD_TIER1, ItemID.SINHAZA_SHROUD_TIER2,
            ItemID.SINHAZA_SHROUD_TIER3, ItemID.SINHAZA_SHROUD_TIER4, ItemID.SINHAZA_SHROUD_TIER5},
            new Mode("tob", "Theatre of Blood · Normal"),
            new Mode("tob-hard", "Theatre of Blood · Hard")),
        new Track("toa", RAID, new int[]{ItemID.ICTHLARINS_SHROUD_1, ItemID.ICTHLARINS_SHROUD_2,
            ItemID.ICTHLARINS_SHROUD_3, ItemID.ICTHLARINS_SHROUD_4, ItemID.ICTHLARINS_SHROUD_5},
            new Mode("toa", "Tombs of Amascut · Normal"),
            new Mode("toa-expert", "Tombs of Amascut · Expert")),
        new Track("archive", RAID, new int[]{ItemID.TFA_CAPE_T1, ItemID.TFA_CAPE_T2, ItemID.TFA_CAPE_T3,
            ItemID.TFA_CAPE_T4, ItemID.TFA_CAPE_T5}, new Mode("archive", "Fractured Archive · Standard")),
        new Track("lms", WINS, new int[]{ItemID.BR_CAPE_1, ItemID.BR_CAPE_10, ItemID.BR_CAPE_50,
            ItemID.BR_CAPE_100, ItemID.BR_CAPE_500, ItemID.BR_CAPE_1000},
            new Mode("lms", "Last Man Standing · Competitive"))
    };

    static boolean isCape(int itemId)
    {
        for (Track track : TRACKS)
        {
            for (int id : track.items)
            {
                if (itemId == id) return true;
            }
        }
        return false;
    }

    private static Track trackFor(String key)
    {
        for (Track track : TRACKS)
        {
            for (Mode mode : track.modes)
            {
                if (mode.key.equals(key)) return track;
            }
        }
        return null;
    }

    static String series(String key)
    {
        Track track = trackFor(key);
        return track == null ? "" : track.id;
    }

    /** Absolute lifetime milestone frozen at the time of the roll. */
    static int threshold(Snapshot s, String key)
    {
        Track track = trackFor(key);
        return track == null ? 0 : track.next(track.total(s));
    }

    /** All contributing modes, including finishes outside the mode of a rolled task. */
    static int total(Snapshot s, String key)
    {
        Track track = trackFor(key);
        return track == null ? -1 : track.total(s);
    }

    /** A shared cape is one lifetime target, even when two modes can advance it. */
    static void addTargets(Snapshot s, TaskIndex index)
    {
        for (Track track : TRACKS)
        {
            String key = track.modes[0].key;
            if (s.filter != null && s.filter.excludes(s, key)) continue;
            int have = track.total(s);
            for (int i = 0; i < track.items.length; i++)
                if (s.logged != null && s.logged.contains(track.items[i])) have = Math.max(have,track.steps[i]);
            String title = track.modes[0].title;
            if (track.modes.length > 1) title = title.substring(0,title.indexOf(" · "));
            boolean lms = track.id.equals("lms");
            for (int need : track.steps)
            {
                String unit = lms ? (need == 1 ? "win" : "wins") : "clears";
                index.add(new Goal("cape:" + track.id + ":" + need, "Capes", 7,
                    title + " · " + Catalog.num(need) + " " + unit,
                    lms ? "Work toward the next win cape. Open the LMS scoreboard to sync wins."
                        : "Work toward this cape in small rolls. Eligible modes share the lifetime target.",
                    key, need, unit), have);
            }
        }
    }

    static void offer(Snapshot s, List<Goal> out, Random rng)
    {
        if (s.tier != 7 || !s.members || s.logged == null) return;
        for (Track track : TRACKS)
        {
            int total = track.total(s);
            if (total < 0) continue;
            int next = track.next(total);
            if (next == 0) continue;
            boolean lms = track.id.equals("lms");
            for (Mode mode : track.modes)
            {
                if (mode.key.equals("kc:tob-hard") && total == 0) continue;
                int amount = Math.min(next - total, 5 + rng.nextInt(6));
                String unit = (lms ? "win" : "clear") + (amount == 1 ? "" : "s");
                String target = String.format(java.util.Locale.ENGLISH, "%,d", next);
                String detail = lms
                    ? "Victor’s cape at " + target + (next == 1 ? " win." : " wins.")
                        + " Open the Ferox LMS scoreboard to sync."
                    : "Next cape at " + target + (track.modes.length > 1
                        ? " combined clears. Only this mode counts for this roll."
                        : " clears in this mode.");
                out.add(new Goal("cape-" + mode.key.substring(3), "Capes", 7, mode.title, detail,
                    mode.key, amount, unit));
            }
        }
    }

    // BR_RANK is a rating and BR_KILLCOUNT counts opponents. Only the personal
    // Wins field on the LMS scoreboard exposes the player's lifetime wins.
    static boolean readWins(Client client, Snapshot s)
    {
        Widget widget = client.getWidget(InterfaceID.BrScoreboard.WINS);
        if (widget == null || widget.isHidden()) return false;
        int wins = parseWins(widget.getText());
        if (wins <= s.value("kc:lms")) return false;
        s.totals.put("kc:lms", wins);
        return true;
    }

    static int parseWins(String text)
    {
        if (text == null || text.length() > 128) return -1;
        Matcher match = SCORE.matcher(Encounters.clean(text));
        return match.matches() ? Integer.parseInt(match.group(1).replace(",", "")) : -1;
    }
}
