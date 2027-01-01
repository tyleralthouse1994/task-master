package app.taskmaster;

import com.google.gson.Gson;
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
        System.out.println("Hiscores enrollment passed (" + checks + " checks).");
    }
}
