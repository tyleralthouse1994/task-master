package app.taskmaster;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;

public final class CapeProgressTest
{
    private static int checks;
    private static final Random RANDOM = new Random(379);

    private static void check(boolean pass, String message)
    {
        if (!pass) throw new AssertionError(message);
        checks++;
    }

    private static Snapshot veteran()
    {
        Snapshot s = new Snapshot();
        s.tier = 7;
        s.members = true;
        s.logged = new HashSet<>();
        Encounters.readTotals(id -> 0, s);
        return s;
    }

    private static List<Goal> offers(Snapshot s)
    {
        List<Goal> list = new ArrayList<>();
        CapeProgress.offer(s, list, RANDOM);
        return list;
    }

    private static Goal goal(Snapshot s, String key)
    {
        return offers(s).stream().filter(g -> key.equals(g.key)).findFirst().orElse(null);
    }

    private static void eligibility()
    {
        Snapshot s = veteran();
        for (int i = 1; i <= 6; ++i)
        {
            s.tier = i;
            check(offers(s).isEmpty(), "no capes before Grandmaster");
        }
        s.tier = 7;
        s.members = false;
        check(offers(s).isEmpty(), "no competitive or raid rolls on a free world");
        s.members = true;
        s.logged = null;
        check(offers(s).isEmpty(), "collection baseline required");
        check(CapeProgress.threshold(s, "kc:toa") == 0 && CapeProgress.total(s, "kc:toa-expert") == -1, "unknown collection");
        check(CapeProgress.threshold(s, "kc:nex") == 0 && CapeProgress.total(s, "kc:nex") == -1, "unrelated counter");
        s.logged = new HashSet<>();
        check(goal(s, "kc:lms") == null, "unknown personal wins");
        check(goal(s, "kc:tob-hard") == null, "first Theatre completion must be normal");
        s.totals.put("kc:tob", 1);
        s.totals.put("kc:lms", 100);
        Set<Integer> amounts = new HashSet<>();
        Set<String> keys = Set.of("kc:cox-cm", "kc:tob", "kc:tob-hard", "kc:toa", "kc:toa-expert", "kc:archive", "kc:lms");
        for (int draw = 0; draw < 20; ++draw)
        {
            Set<String> seen = new HashSet<>();
            for (Goal g : offers(s))
            {
                check(g.valid() && "Capes".equals(g.category) && g.tier == 7 && g.id.startsWith("cape-"),
                    "valid optional cape goal");
                check(seen.add(g.key) && !CapeProgress.series(g.key).isEmpty(), "non-overlapping mode keys");
                amounts.add(g.amount);
            }
            check(seen.equals(keys), "only six raid modes and competitive wins");
        }
        check(amounts.equals(Set.of(5, 6, 7, 8, 9, 10)), "full 5–10 roll range");
        check(CapeProgress.series("kc:toa-expert").equals(CapeProgress.series("kc:toa")), "shared shroud");
        check(CapeProgress.series("kc:cox").isEmpty() && CapeProgress.series("kc:toa-entry").isEmpty(),
            "no entry or regular Chambers cape");
    }

    private static void milestones()
    {
        Snapshot s = veteran();
        int[] wins = {1, 10, 50, 100, 500, 1000};
        int[] raid = {100, 500, 1000, 1500, 2000};
        for (int target : wins)
        {
            int left = Math.min(target, 2);
            s.totals.put("kc:lms", target - left);
            check(CapeProgress.threshold(s, "kc:lms") == target, "next LMS milestone");
            check(CapeProgress.total(s, "kc:lms") == target - left, "LMS lifetime total");
            Goal roll = goal(s, "kc:lms");
            check(roll.amount == left, "wins remaining to " + target);
            check(roll.unit.equals(left == 1 ? "win" : "wins"), "unit for " + target);
            s.totals.put("kc:lms", target);
            check(target == 1000 ? goal(s, "kc:lms") == null : goal(s, "kc:lms").amount >= 5,
                "next cape after " + target);
        }
        s.totals.put("kc:cox", 3000);
        s.totals.put("entry:toa", 1501);
        s.totals.put("entry:tob", 2600);
        for (int target : raid)
        {
            s.totals.put("kc:cox-cm", target - 1);
            s.totals.put("kc:archive", target - 2);
            s.totals.put("kc:tob-hard", 10);
            s.totals.put("kc:tob", target - 13);
            s.totals.put("kc:toa-expert", 20);
            s.totals.put("kc:toa", target - 24);
            check(CapeProgress.threshold(s, "kc:cox-cm") == target && CapeProgress.total(s, "kc:cox-cm") == target - 1,
                "normal clears cannot inflate Xeric cape progress");
            check(CapeProgress.threshold(s, "kc:tob") == target && CapeProgress.total(s, "kc:tob-hard") == target - 3,
                "Theatre lifetime total merges qualified clears");
            check(CapeProgress.threshold(s, "kc:toa-expert") == target && CapeProgress.total(s, "kc:toa") == target - 4,
                "Tombs lifetime total merges qualified clears");
            check(goal(s, "kc:cox-cm").amount == 1, "only challenge mode counts");
            check(goal(s, "kc:archive").amount == 2, "Archive next cape " + target);
            check(goal(s, "kc:tob").amount == 3 && goal(s, "kc:tob-hard").amount == 3, "both Theatre modes " + target);
            check(goal(s, "kc:toa").amount == 4 && goal(s, "kc:toa-expert").amount == 4, "both Tombs modes " + target);
            s.totals.put("kc:cox-cm", target);
            s.totals.put("kc:archive", target);
            s.totals.put("kc:tob-hard", 13);
            s.totals.put("kc:toa-expert", 24);
            check(target == 2000 ? offers(s).isEmpty() : offers(s).size() == 6, "series stop at last milestone");
        }
        s.totals.put("kc:toa", 5000);
        check(CapeProgress.threshold(s, "kc:toa") == 0 && CapeProgress.total(s, "kc:toa") == 5024,
            "retire at full completion while preserving the actual lifetime total");
        s = veteran();
        s.totals.put("kc:lms", 998);
        s.logged.addAll(List.of(22396, 22502, 27265, 34667, 24520));
        check(offers(s).isEmpty(), "logged final capes suppress stale counters");
        s.logged.clear();
        s.totals.remove("kc:tob-hard");
        check(CapeProgress.threshold(s, "kc:tob") == 0 && CapeProgress.total(s, "kc:tob") == -1, "partial sync");
        check(goal(s, "kc:tob") == null && goal(s, "kc:tob-hard") == null, "both lifetime counters required");
        Set<Integer> capes = Set.of(22388, 22390, 22392, 22394, 22396, 22494, 22496, 22498, 22500, 22502,
            27257, 27259, 27261, 27263, 27265, 34659, 34661, 34663, 34665, 34667, 24207, 24209, 24211,
            24213, 24215, 24520);
        for (int item : capes) check(CapeProgress.isCape(item), "cape ID " + item);
        for (int item : List.of(22386, 24204, 27255, 34669, 24217))
        {
            check(!CapeProgress.isCape(item), "other items stay in the regular pool");
        }
    }

    private static void scoreboard()
    {
        check(CapeProgress.parseWins("Wins: 0") == 0, "known zero");
        check(CapeProgress.parseWins("<col=ff0000>Wins:</col> 1,005") == 1005, "formatted count");
        check(CapeProgress.parseWins("998") == 998, "counter without label");
        for (String text : List.of("Kills: 30", "Games played: 81", "Wins: -1", "Wins: 3,00", "", "Wins: 99/100"))
        {
            check(CapeProgress.parseWins(text) == -1, "ignored " + text);
        }

        Snapshot s = veteran();
        String[] display = {"Wins: 998"};
        boolean[] hidden = {true};
        Widget wins = (Widget) Proxy.newProxyInstance(Widget.class.getClassLoader(), new Class<?>[]{Widget.class},
            (p, method, args) -> {
                if ("getText".equals(method.getName())) return display[0];
                if ("isHidden".equals(method.getName())) return hidden[0];
                throw new AssertionError(method);
            });
        Client client = (Client) Proxy.newProxyInstance(Client.class.getClassLoader(), new Class<?>[]{Client.class},
            (p, method, args) -> {
                if ("getWidget".equals(method.getName()) && (int) args[0] == InterfaceID.BrScoreboard.WINS) return wins;
                throw new AssertionError(method);
            });
        check(!CapeProgress.readWins(client, s) && s.value("kc:lms") < 0, "hidden scoreboard ignored");
        hidden[0] = false;
        check(CapeProgress.readWins(client, s) && s.value("kc:lms") == 998, "personal wins captured");
        Goal roll = goal(s, "kc:lms");
        check(roll.amount == 2, "998 wins generates a two-win roll");
        Assignment a = new Assignment(roll, s);
        display[0] = "Wins: 0";
        check(!CapeProgress.readWins(client, s) && s.value("kc:lms") == 998, "refresh does not drop wins");
        display[0] = "Wins: 1,000";
        check(CapeProgress.readWins(client, s) && a.observe(s, List.of()) && a.progress == 2, "scoreboard completes task");
        check(goal(s, "kc:lms") == null, "retire LMS at 1,000");
    }

    private static void receipts()
    {
        Snapshot s = veteran();
        s.totals.put("kc:toa", 24);
        s.totals.put("kc:toa-expert", 69);
        Goal g = goal(s, "kc:toa-expert");
        Assignment a = new Assignment(g, s);
        s.totals.put("kc:toa", 25);
        check(!a.observe(s, List.of("kc:toa:25")), "normal clear cannot satisfy Expert assignment");
        for (int i = 1; i <= g.amount; ++i)
        {
            String text = "Your completed Tombs of Amascut: Expert Mode count is: " + (69 + i) + ".";
            String receipt = Encounters.match(new ChatMessage(null, ChatMessageType.GAMEMESSAGE, "", text, "", 0), g.key);
            if (i % 2 == 0) s.totals.put(g.key, 69 + i);
            a.observe(s, List.of(receipt, receipt));
            check(a.progress == i, "one credit for duplicate personal receipt");
            s.totals.put(g.key, 69 + i);
            a.observe(s, List.of(receipt));
            check(a.progress == i, "no duplicate from delayed counter");
        }
    }

    public static void main(String[] args)
    {
        eligibility();
        milestones();
        scoreboard();
        receipts();
        System.out.println("Cape fixtures passed (" + checks + " checks).");
    }
}
