package app.taskmaster;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/** One local RS profile. The only cross-thread write is a completed HTTP status. */
final class HiscoresEnrollment
{
    static final String KEY = "hiscoresEntry";
    private static final Pattern NAME = Pattern.compile("(?=.*[A-Za-z0-9])[A-Za-z0-9 -]{1,12}");
    private static final Pattern CODE = Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}");
    private static final long INTERVAL = 60000L;

    private String name, code;
    private boolean registered, elsewhere, hidden, missing;
    private long retryAt, updateAt;
    private int sentTier, sentPercent = -1;
    private transient boolean invalid;
    private transient boolean dirty;
    private transient Request pending;
    // A pasted key never becomes a saved ownership claim until the site acknowledges it.
    private transient String candidate;
    private transient boolean rejected;

    static final class Request
    {
        final String action, name, code;
        final int tier, percent;
        volatile int response = -1;

        Request(String action, String name, String code, int tier, int percent)
        {
            this.action = action;
            this.name = name;
            this.code = code;
            this.tier = tier;
            this.percent = percent;
        }
    }

    static HiscoresEnrollment read(Gson gson, String value)
    {
        if (value == null || value.isBlank()) return new HiscoresEnrollment();
        try
        {
            HiscoresEnrollment entry = gson.fromJson(value, HiscoresEnrollment.class);
            if (entry != null && entry.valid()) return entry;
        }
        catch (JsonParseException ignored) { }
        // Don't overwrite a damaged key or accidentally publish a private character.
        HiscoresEnrollment disabled = new HiscoresEnrollment();
        disabled.invalid = true;
        return disabled;
    }

    static boolean synced(int tier, int percent)
    {
        return tier >= 1 && tier < Snapshot.TIERS.length && percent >= 0 && percent <= (tier == 7 ? 100 : 99);
    }

    private boolean valid()
    {
        if ((sentTier != 0 || sentPercent != -1) && (!registered || !synced(sentTier, sentPercent))) return false;
        if (retryAt < 0 || updateAt < 0 || elsewhere && missing) return false;
        if (name == null) return hidden && code == null && !registered && !elsewhere && !missing;
        return NAME.matcher(name).matches() && (elsewhere || missing ? code == null && !registered
            : code != null && CODE.matcher(code).matches());
    }

    Request poll(String display, boolean enabled, long now, TrackerView view)
    {
        PublicScore score = view != null && view.name.equals(display) ? view.publicScore : PublicScore.UNKNOWN;
        return poll(display, enabled, now, score.tier, score.percent);
    }

    Request poll(String display, boolean enabled, long now)
    {
        return poll(display, enabled, now, 0, -1);
    }

    // Run after a stable sample of the local player, never on a list of saved profiles.
    Request poll(String display, boolean enabled, long now, int tier, int percent)
    {
        if (invalid) return null;
        if (pending != null)
        {
            int result = pending.response;
            if (result < 0) return null;
            finish(pending, result, now);
            pending = null;
            dirty = true;
        }
        if (!enabled || display == null || now < retryAt) return null;
        String current = display.replace('\u00a0', ' ').replace('_', ' ').trim();
        if (!NAME.matcher(current).matches()) return null;
        boolean renamed = name != null && !current.equalsIgnoreCase(name);
        if ((elsewhere || missing) && renamed) forget();
        if (code != null && (hidden || renamed)) return start("remove", code, now, 0, -1);
        if (hidden) return null;
        if (registered || candidate != null)
        {
            if (!synced(tier, percent) || now < updateAt || sentTier == tier && sentPercent == percent) return null;
            return start("progress", candidate == null ? code : candidate, now, tier, percent);
        }
        if (elsewhere || missing || !synced(tier, percent) && (tier != 0 || percent != -1)) return null;
        if (code == null)
        {
            name = current;
            code = UUID.randomUUID().toString();
        }
        return start("join", code, now, tier, percent);
    }

    private void finish(Request request, int result, long now)
    {
        retryAt = 0;
        if (request.action.equals("remove") && (result == 200 || result == 404))
        {
            forget();
        }
        else if (result == 200)
        {
            registered = true;
            elsewhere = missing = rejected = false;
            code = request.code;
            candidate = null;
            // A late reply acknowledges the submitted pair, never a newer local reading.
            sentTier = request.tier;
            sentPercent = request.percent;
        }
        else if (request.action.equals("join") && result == 409)
        {
            elsewhere = true;
            code = null;
            updateAt = 0;
        }
        else if (request.action.equals("progress") && result == 404)
        {
            if (candidate != null)
            {
                candidate = null;
                rejected = true;
            }
            else
            {
                // The website can remove an entry independently. Never recreate it automatically.
                String old = name;
                forget();
                if (!hidden)
                {
                    name = old;
                    missing = true;
                }
            }
        }
        else if (request.action.equals("progress"))
        {
            // This delay must not block a requested removal or rename.
            updateAt = Math.max(updateAt, now + (result == 429 ? INTERVAL : 300000L));
        }
        else if (!hidden || request.action.equals("remove"))
        {
            // A new or unranked character may need to log out before Jagex lists it.
            retryAt = now + (result == 404 ? 3600000L : result == 429 ? 30000L : 300000L);
            if (request.tier != 0) retryAt = Math.max(retryAt, updateAt);
        }
    }

    private Request start(String action, String key, long now, int tier, int percent)
    {
        // Persist the delay before dispatch, so a lost reply or a hop cannot
        // cause rapid replays. Keep the last acknowledged progress until success.
        dirty = true;
        if (!action.equals("progress")) retryAt = now + INTERVAL;
        if (tier != 0) updateAt = now + INTERVAL;
        return pending = new Request(action, name, key, tier, percent);
    }

    private void forget()
    {
        name = code = candidate = null;
        registered = elsewhere = missing = rejected = false;
        retryAt = updateAt = 0;
        sentTier = 0;
        sentPercent = -1;
        dirty = true;
    }

    void hide(boolean value)
    {
        if (invalid || (value ? !canHide() : !canResume())) return;
        if (elsewhere || missing) forget();
        hidden = value;
        if (pending == null) retryAt = 0;
        dirty = true;
    }

    boolean canLink()
    {
        return !invalid && !hidden && (elsewhere || missing) && pending == null && candidate == null;
    }

    void link(String value)
    {
        if (!canLink() || value == null) return;
        String key = value.trim().toLowerCase(Locale.ROOT);
        if (!CODE.matcher(key).matches()) return;
        candidate = key;
        rejected = false;
    }

    String saveIfChanged(Gson gson)
    {
        if (!dirty || invalid) return null;
        dirty = false;
        // A rename can finish withdrawing its old name just as the setting
        // is turned off. Persist the same idle state as a fresh character.
        return name == null && !hidden ? "" : gson.toJson(this);
    }

    String name() { return name; }
    String code() { return code; }
    boolean canHide() { return !invalid && !hidden && !elsewhere && !missing; }
    boolean canResume() { return canLink() || (hidden && code == null && pending == null); }

    String status(boolean enabled)
    {
        if (invalid) return "Check saved hiscores data";
        if (!enabled) return "Auto-publishing off";
        if (candidate != null) return pending == null ? "Waiting to verify code" : "Verifying code…";
        if (rejected) return "Check your removal code";
        if (elsewhere) return "Listed elsewhere";
        if (missing) return "Entry missing · retry to publish";
        if (hidden && code == null) return "Publishing paused for this character";
        if (pending != null)
        {
            if (pending.action.equals("progress")) return "Updating progress…";
            return pending.action.equals("remove") ? "Removing entry…" : "Joining…";
        }
        if (hidden) return "Removal pending";
        if (retryAt > 0) return "Will retry automatically";
        return registered ? "Enrollment complete" : "Waiting for a regular world";
    }
}
