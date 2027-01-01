package app.taskmaster;

import com.google.gson.Gson;
import java.util.Locale;
import java.util.UUID;
import net.runelite.client.config.ConfigItem;
import app.taskmaster.HiscoresEnrollment.Request;

/** Synthetic profiles only. No game, network or real display names are needed. */
public final class HiscoresEnrollmentTest
{
    private static final Gson JSON = new Gson();
    private static int checks;

    private static void check(boolean ok, String detail)
    {
        if (!ok) throw new AssertionError(detail);
        checks++;
    }

    private static void progress()
    {
        long t = 10000000L;
        HiscoresEnrollment entry = HiscoresEnrollment.read(JSON, null);
        check(entry.poll("Oak", false, t, 3, 24) == null, "off before enrollment");
        Request join = entry.poll("Oak", true, t, 3, 24);
        check(join.action.equals("join") && join.tier == 3 && join.percent == 24, "send valid progress on join");
        join.response = 200;
        check(entry.poll("Oak", true, t + 1, 3, 25) == null, "coalesce changes after joining");
        entry = HiscoresEnrollment.read(JSON, entry.saveIfChanged(JSON));
        check(entry.poll("Oak", true, t + 59999, 3, 26) == null, "cooldown survives character switch");
        check(entry.poll("Oak", true, t + 60000, 3, 24) == null, "saved pair prevents heartbeat");
        check(entry.poll("Oak", true, t + 60001, 0, -1) == null, "no unsynced updates");
        Request change = entry.poll("Oak", true, t += 61000, 3, 27);
        check(change.action.equals("progress") && change.tier == 3 && change.percent == 27
            && change.code.equals(join.code), "latest changed pair reuses key");
        String inFlight = entry.saveIfChanged(JSON);
        check(entry.poll("Oak", true, t + 80000, 4, 5) == null, "no simultaneous updates");
        change.response = 200;
        Request promoted = entry.poll("Oak", true, t + 80001, 4, 5);
        check(promoted != null && promoted.tier == 4 && promoted.percent == 5, "late reply cannot claim a newer pair");

        entry = HiscoresEnrollment.read(JSON, inFlight);
        check(entry.poll("Oak", true, t + 59000, 3, 27) == null, "interrupted send throttled");
        Request repeated = entry.poll("Oak", true, t += 60000, 3, 27);
        check(repeated.action.equals("progress"), "lost reply never becomes a join");
        repeated.response = 429;
        check(entry.poll("Oak", true, t + 1, 3, 28) == null, "rate limited");
        check(entry.poll("Oak", true, t + 59999, 3, 28) == null, "wait at least one minute");
        Request failed = entry.poll("Oak", true, t += 60100, 3, 29);
        failed.response = 0;
        check(entry.poll("Oak", true, t, 3, 29) == null, "network error");
        entry = HiscoresEnrollment.read(JSON, entry.saveIfChanged(JSON));
        check(entry.poll("Oak", true, t + 299999, 3, 29) == null, "outage delay persists");
        Request update = entry.poll("Oak", true, t += 300000, 3, 29);
        update.response = 200;
        check(entry.poll("Oak", false, t, 3, 30) == null, "no new requests after opt-out");
        entry = HiscoresEnrollment.read(JSON, entry.saveIfChanged(JSON));
        check(entry.poll("Oak", true, t + 86400000, 3, 29) == null, "no resend after successful retry");
        Request stale = entry.poll("Oak", true, t += 86400000, 3, 31);
        stale.response = 404;
        check(entry.poll("Oak", true, ++t, 3, 31) == null && entry.canResume(), "remote removal needs explicit retry");
        entry = HiscoresEnrollment.read(JSON, entry.saveIfChanged(JSON));
        check(entry.poll("Oak", true, t += 86400000, 4, 9) == null && !entry.canHide(), "never resurrect removed entry");
        entry.hide(false);
        Request fresh = entry.poll("Oak", true, t, 4, 9);
        check(fresh.action.equals("join") && !fresh.code.equals(join.code), "explicit retry creates fresh key");
        fresh.response = 200;
        Request active = entry.poll("Oak", true, t += 60000, 4, 10);
        entry.hide(true);
        active.response = 0;
        Request remove = entry.poll("Oak", true, ++t, 4, 11);
        check(remove.action.equals("remove") && remove.tier == 0 && remove.percent == -1,
            "hide bypasses progress backoff and never sends scores");
        remove.response = 200;
        check(entry.poll("Oak", true, ++t, 5, 2) == null && entry.canResume(), "hidden after removal");
    }

    private static void linking()
    {
        long t = 10000000L;
        HiscoresEnrollment entry = HiscoresEnrollment.read(JSON, null);
        check(!entry.canLink(), "no link on a new profile");
        Request join = entry.poll("Pine", true, t, 3, 50);
        join.response = 409;
        check(entry.poll("Pine", true, ++t, 3, 50) == null && entry.canLink(), "manual membership can link");
        entry.link("bogus");
        check(entry.canLink() && entry.poll("Pine", true, t, 3, 50) == null, "reject malformed code locally");
        String bad = UUID.randomUUID().toString();
        entry.link(bad);
        check(entry.poll("Pine", true, t, 0, -1) == null, "do not verify with blank progress");
        check(entry.poll("Pine", false, t, 3, 50) == null, "verify only when enabled");
        Request verify = entry.poll("Pine", true, t, 3, 50);
        check(verify.action.equals("progress") && verify.code.equals(bad) && entry.code() == null
            && !entry.canHide() && !entry.canResume() && !entry.canLink(), "verify before claiming ownership");
        String waiting = entry.saveIfChanged(JSON);
        check(!waiting.contains(bad), "candidate code not saved");
        verify.response = 404;
        check(entry.poll("Pine", true, t, 3, 50) == null && entry.canLink() && entry.code() == null,
            "bad code cannot register, remove or replace foreign entry");
        entry = HiscoresEnrollment.read(JSON, entry.saveIfChanged(JSON));
        check(entry.poll("Pine", true, t, 3, 55) == null && !entry.canHide(), "foreign name protected across reloads");
        String valid = UUID.randomUUID().toString();
        entry.link(" " + valid.toUpperCase(Locale.ROOT) + " ");
        check(entry.poll("Pine", true, t + 59999, 3, 55) == null, "verification cooldown");
        Request confirm = entry.poll("Pine", true, t += 60000, 3, 55);
        check(confirm.action.equals("progress") && confirm.code.equals(valid), "correct code submitted for verification");
        confirm.response = 200;
        check(entry.poll("Pine", true, t, 3, 55) == null && valid.equals(entry.code()) && entry.canHide()
            && !entry.canLink(), "verified membership");
        entry = HiscoresEnrollment.read(JSON, entry.saveIfChanged(JSON));
        check(entry.poll("Pine", true, t += 60000, 3, 55) == null, "verified progress persisted");
        Request next = entry.poll("Pine", true, ++t, 3, 56);
        next.response = 200;
        Request remove = entry.poll("Spruce", true, ++t, 3, 57);
        check(remove.name.equals("Pine") && remove.code.equals(valid) && remove.action.equals("remove")
            && remove.tier == 0 && remove.percent == -1, "rename retires verified old name first");
        remove.response = 200;
        Request renamed = entry.poll("Spruce", true, ++t, 3, 57);
        check(renamed.name.equals("Spruce") && renamed.action.equals("join") && !renamed.code.equals(valid),
            "no manual key reuse on rename");
        renamed.response = 409;
        entry.poll("Spruce", true, ++t, 3, 57);
        entry.link(bad);
        Request other = entry.poll("Cedar", true, ++t, 3, 57);
        check(other.name.equals("Cedar") && other.action.equals("join") && !other.code.equals(bad),
            "never verify a previous character's code against a new name");
    }

    public static void main(String[] args) throws Exception
    {
        TrackerConfig defaults = new TrackerConfig() {};
        ConfigItem toggle = TrackerConfig.class.getMethod("publishCharacters").getAnnotation(ConfigItem.class);
        check(!defaults.publishCharacters(), "off on existing and new installations");
        check(toggle.warning().equals("This feature submits your IP address and various account data to a 3rd-party server not controlled or verified by Runelite developers."), "review warning");
        check(toggle.description().contains("every character"), "clearly disclose scope");

        long t = 10000000L;
        HiscoresEnrollment a = HiscoresEnrollment.read(JSON, null);
        for (String invalid : new String[]{null, "", "    ", "--", "bad/name", "too long for a player"})
            check(a.poll(invalid, true, t) == null, "invalid display");
        check(a.poll("Oak Leaf", false, t) == null && a.saveIfChanged(JSON) == null, "disabled");
        Request first = a.poll("Oak\u00a0Leaf", true, t);
        check(first.action.equals("join") && first.name.equals("Oak Leaf"), "enroll automatically");
        String saved = a.saveIfChanged(JSON);
        check(saved.contains(first.code) && !saved.contains("pending"), "recovery code saved before dispatch");
        check(a.poll("Oak Leaf", true, t + 1) == null, "no overlapping requests");
        HiscoresEnrollment b = HiscoresEnrollment.read(JSON, null);
        Request second = b.poll("Pine", true, t);
        check(second.name.equals("Pine") && !first.code.equals(second.code), "independent characters");
        first.response = 200;
        check(b.poll("Pine", true, t + 2) == null && b.status(true).equals("Joining…"), "late reply isolated");
        second.response = 409;
        check(b.poll("Pine", true, t + 3) == null && b.code() == null && !b.canHide(), "no claim over manual entry");
        b = HiscoresEnrollment.read(JSON, b.saveIfChanged(JSON));
        check(b.poll("Pine", true, t + 999999) == null, "no duplicate attempt");
        check(b.canResume(), "can explicitly retry a name listed elsewhere");
        b.hide(false);
        Request manual = b.poll("Pine", true, t + 999999);
        check(manual.action.equals("join") && !manual.code.equals(second.code), "retry manual enrollment");
        manual.response = 409;
        check(b.poll("Renamed", true, t + 999999).action.equals("join"), "rename after a manual join");

        a = HiscoresEnrollment.read(JSON, saved);
        check(a.poll("Oak Leaf",true,t + 1000) == null, "hop backoff");
        Request retry = a.poll("Oak_Leaf",true,t += 60000);
        check(retry.code.equals(first.code), "same removal key on retry");
        retry.response = 200;
        check(a.poll("Oak Leaf",true,t) == null && a.status(true).equals("Enrollment complete"), "confirmed");
        a = HiscoresEnrollment.read(JSON, a.saveIfChanged(JSON));
        check(a.poll("OAK LEAF", true, t += 86400000L) == null, "no heartbeat or case-only edits");
        check(a.poll("Birch",false,t) == null && a.name().equals("Oak Leaf"), "disabled rename is local only");
        Request remove = a.poll("Birch",true,t);
        check(remove.action.equals("remove") && remove.code.equals(first.code) && remove.name.equals("Oak Leaf"), "retire old name first");
        remove.response = 200;
        Request renamed = a.poll("Birch",true,++t);
        check(renamed.name.equals("Birch") && !renamed.code.equals(first.code), "fresh unlinked key");
        renamed.response = 404;
        check(a.poll("Birch", true, ++t) == null, "unranked");
        a = HiscoresEnrollment.read(JSON, a.saveIfChanged(JSON));
        check(a.poll("Birch", true, t + 3599000) == null, "unranked backoff survives relog");
        Request later = a.poll("Birch", true, t += 3600000);
        check(later.code.equals(renamed.code), "retry once Jagex lists character");
        later.response = 429;
        check(a.poll("Birch",true,t) == null && a.poll("Birch",true,t+29999) == null,"rate limit");
        later = a.poll("Birch",true,t += 30000);
        later.response = 0;
        check(a.poll("Birch",true,t) == null && a.poll("Birch",true,t+299999) == null,"outage");
        later = a.poll("Birch",true,t += 300000);
        a.hide(true);
        check(a.poll("Birch",true,t) == null, "wait for join before removal");
        later.response = 200;
        check(a.poll("Birch",false,t) == null, "no network after opt-out");
        remove = a.poll("Birch",true,t);
        check(remove.action.equals("remove") && remove.code.equals(renamed.code), "remove with correct key");
        remove.response = 404;
        check(a.poll("Birch",true,t) == null && a.canResume() && a.code() == null, "already removed");
        a = HiscoresEnrollment.read(JSON,a.saveIfChanged(JSON));
        check(a.poll("Cedar",true,t+1000000) == null && a.canResume(), "suppression persists after rename");
        a.hide(false);
        Request resumed = a.poll("Cedar",true,t+1000000);
        check(resumed.name.equals("Cedar") && !resumed.code.equals(renamed.code),"resume explicitly");
        resumed.response = 200;
        Request clearing = a.poll("Maple",true,t + 1001000);
        check(clearing.action.equals("remove"), "rename cleanup");
        clearing.response = 200;
        check(a.poll("Maple",false,t + 1001100) == null, "disable while clearing");
        a = HiscoresEnrollment.read(JSON,a.saveIfChanged(JSON));
        Request reenabled = a.poll("Maple",true,t + 1001200);
        check(reenabled.action.equals("join") && reenabled.name.equals("Maple"), "idle state after cleanup");
        a.hide(true);
        reenabled.response = 409;
        check(a.poll("Maple",true,t + 1001300) == null && a.status(true).equals("Listed elsewhere")
            && a.canResume(), "manual registration cannot be called private");
        for (String bad : new String[]{"not JSON","null","{}","{\"name\":\"Bad\"}","{\"code\":\"broken\"}"})
        {
            HiscoresEnrollment damaged = HiscoresEnrollment.read(JSON,bad);
            check(damaged.poll("Pine",true,t) == null && damaged.saveIfChanged(JSON) == null && !damaged.canHide(),
                "invalid removal data is never overwritten");
        }
        progress();
        linking();
        System.out.println("Hiscores enrollment passed (" + checks + " checks).");
    }
}
