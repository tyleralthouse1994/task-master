package app.taskmaster;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import java.util.UUID;
import java.util.regex.Pattern;

/** One local RS profile. The only cross-thread write is a completed HTTP status. */
final class HiscoresEnrollment
{
    static final String KEY = "hiscoresEntry";
    private static final Pattern NAME = Pattern.compile("(?=.*[A-Za-z0-9])[A-Za-z0-9 -]{1,12}");
    private static final Pattern CODE = Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}");

    private String name, code;
    private boolean registered, elsewhere, hidden;
    private long retryAt;
    private transient boolean invalid;
    private transient boolean dirty;
    private transient Request pending;

    static final class Request
    {
        final String action, name, code;
        volatile int response = -1;

        Request(boolean remove, String name, String code)
        {
            action = remove ? "remove" : "join";
            this.name = name;
            this.code = code;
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

    private boolean valid()
    {
        if (name == null) return hidden && code == null && !registered && !elsewhere;
        return NAME.matcher(name).matches() && (elsewhere ? code == null && !registered
            : code != null && CODE.matcher(code).matches());
    }

    // Run after a stable sample of the local player, never on a list of saved profiles.
    Request poll(String display, boolean enabled, long now)
    {
        if (invalid) return null;
        if (pending != null)
        {
            int result = pending.response;
            if (result < 0) return null;
            if (pending.action.equals("remove") && (result == 200 || result == 404))
            {
                forget();
            }
            else if (pending.action.equals("join") && (result == 200 || result == 409))
            {
                registered = result == 200;
                elsewhere = result == 409;
                if (elsewhere) code = null;
                retryAt = 0;
            }
            else
            {
                // A new or unranked character may need to log out before Jagex lists it.
                retryAt = now + (result == 404 ? 3600000L : result == 429 ? 30000L : 300000L);
            }
            pending = null;
            dirty = true;
        }
        if (!enabled || display == null || now < retryAt) return null;
        String current = display.replace('\u00a0', ' ').replace('_', ' ').trim();
        if (!NAME.matcher(current).matches()) return null;
        boolean renamed = name != null && !current.equalsIgnoreCase(name);
        if (elsewhere && renamed) forget();
        if (code != null && (hidden || renamed)) return start(true, now);
        if (registered || hidden || elsewhere) return null;
        if (code == null)
        {
            name = current;
            code = UUID.randomUUID().toString();
        }
        return start(false, now);
    }

    private Request start(boolean remove, long now)
    {
        // Save the code and a delay before enqueueing. A lost reply or hop
        // retries with the same code, without a second entry or rapid replays.
        dirty = true;
        retryAt = now + 60000L;
        return pending = new Request(remove, name, code);
    }

    private void forget()
    {
        name = code = null;
        registered = elsewhere = false;
        retryAt = 0;
        dirty = true;
    }

    void hide(boolean value)
    {
        if (invalid || (value ? !canHide() : !canResume())) return;
        // An entry originally joined on the website may since have been removed.
        // Only an explicit retry should try to enroll that name on this device.
        if (elsewhere) forget();
        hidden = value;
        if (pending == null) retryAt = 0;
        dirty = true;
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
    boolean canHide() { return !invalid && !hidden && !elsewhere; }
    boolean canResume() { return elsewhere || (hidden && code == null); }

    String status(boolean enabled)
    {
        if (invalid) return "Check saved hiscores data";
        if (!enabled) return "Auto-publishing off";
        if (elsewhere) return "Listed elsewhere";
        if (hidden && code == null) return "Publishing paused for this character";
        if (pending != null) return pending.action.equals("remove") ? "Removing entry…" : "Joining…";
        if (hidden) return "Removal pending";
        if (retryAt > 0) return "Will retry automatically";
        return registered ? "Enrollment complete" : "Waiting for a regular world";
    }
}
