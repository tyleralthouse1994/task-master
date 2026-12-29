package app.taskmaster;

import java.lang.reflect.Proxy;
import java.util.Set;
import java.util.function.IntFunction;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.ScriptEvent;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.ScriptPreFired;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;

/** Replay official counts, log search transmissions and local game messages. */
public final class LogReaderTest
{
    private static int checks;
    private static final int A = 6737; // Berserker ring
    private static final int B = 6733; // Archers ring
    private static final int C = 6731; // Seers ring

    private static void check(boolean ok, String reason)
    {
        if (!ok) throw new AssertionError(reason);
        checks++;
    }

    private static boolean sample(LogReader reader, int count, int... recent)
    {
        return reader.sample(i ->
        {
            if (i == VarPlayerID.COLLECTION_COUNT_MAX) return LogData.ALL.size();
            if (i == VarPlayerID.COLLECTION_COUNT) return count;
            int n = (i - VarPlayerID.COLLECTION_OVERVIEW_LAST_ITEM0) / 2;
            return n >= 0 && n < recent.length ? recent[n] : -1;
        }, id -> { throw new AssertionError("unexpected name lookup"); });
    }

    private static boolean settle(LogReader reader, int count, int... recent)
    {
        sample(reader, count, recent);
        sample(reader, count, recent);
        return sample(reader, count, recent);
    }

    private static void initial()
    {
        LogReader r = new LogReader(null);
        check(!r.sample(i -> 0, id -> null) && r.known() == null, "no global counter baseline");
        check(!sample(r, 0) && !sample(r, 0) && r.known() == null, "unstable empty log");
        check(sample(r, 0) && r.known().isEmpty(), "confirmed empty log");
        String empty = r.takeSave();
        check(empty != null && r.takeSave() == null && !sample(r, 0), "persist only once");
        check(sample(r, 1, A) && r.known().equals(Set.of(A)), "first observed slot");
        Set<Integer> first = r.known();
        check(!sample(r, 1, A, A) && r.known() == first, "duplicate item");
        check(sample(r, 2) && r.known() == null, "global count cannot identify an item");
        check(sample(r, 2, B, A) && r.known().equals(Set.of(A, B)), "delayed item data");
        check(first.equals(Set.of(A)), "published values are stable");
        String encoded = r.takeSave();
        check(encoded != null && r.takeSave() == null, "save once after change");
        LogReader back = new LogReader(encoded);
        check(back.known() == null && sample(back, 2) && back.known().equals(Set.of(A, B)), "verify restored character");
        check(back.takeSave() == null && !sample(back, 2, B), "no resave at login");
        check(sample(back, 0) && !sample(back, 0) && !sample(back, 0) && back.known() == null, "transient zero");
        check(sample(back, 3, C) && back.known().equals(Set.of(A, B, C)), "one slot gained offline");
        LogReader other = new LogReader(empty);
        check(sample(other, 1, C) && other.known().equals(Set.of(C)), "independent character");
        for (String broken : new String[]{"1:4:xx!", "2:0:", "1:1:AQ==", "1:15:", "1:bad:"})
        {
            LogReader safe = new LogReader(broken);
            check(!sample(safe, 2) && safe.known() == null, "ignore invalid cache");
        }
    }

    private static void search()
    {
        LogReader r = new LogReader(null);
        r.transmit(null);
        r.transmit(new Object[]{4100, B});
        r.transmit(new Object[]{4100, -1, 1});
        r.transmit(new Object[]{4100, B, 0});
        r.transmit(new Object[]{4100, "bad", 1});
        r.transmit(new Object[]{4100, A, 42});
        check(!sample(r, 2) && r.known() == null && r.takeSave() == null, "partial search");
        r.transmit(new Object[]{4100, A, 43});
        check(!sample(r, 2), "quantity increase");
        r.transmit(new Object[]{4100, C, 1});
        check(settle(r, 2) && r.known().equals(Set.of(A, C)), "complete batch");
        LogReader all = new LogReader(null);
        LogData.REPLACEMENTS.keySet().forEach(id -> all.transmit(new Object[]{4100, id, 1}));
        check(settle(all, LogData.REPLACEMENTS.size())
            && all.known().equals(Set.copyOf(LogData.REPLACEMENTS.values())), "canonical variants");
        check(!sample(all, LogData.REPLACEMENTS.size()), "unchanged variants");
        LogData.ALL.forEach(id -> all.transmit(new Object[]{4100, id, 1}));
        check(settle(all, LogData.ALL.size()) && all.known().equals(LogData.ALL), "full catalog");
        LogReader reload = new LogReader(all.takeSave());
        check(sample(reload, LogData.ALL.size()) && reload.known().equals(LogData.ALL), "full cache round trip");
    }

    private static ChatMessage msg(ChatMessageType type, String name)
    {
        return new ChatMessage(null, type, "", "New item added to your collection log: <col=ff0000>" + name + "</col>", "", 0);
    }

    private static void waitForNames(LogReader reader, IntFunction<String> names)
    {
        for (int i = 0; i < 25; i++)
        {
            reader.sample(id -> id == VarPlayerID.COLLECTION_COUNT_MAX ? LogData.ALL.size()
                : id == VarPlayerID.COLLECTION_COUNT ? 2 : -1, names);
        }
    }

    private static void messages()
    {
        LogReader r = new LogReader(null);
        sample(r, 1, A);
        r.chat(msg(ChatMessageType.PUBLICCHAT, "Archers ring"));
        check(sample(r, 2) && r.known() == null, "ignore player text");
        r.chat(msg(ChatMessageType.GAMEMESSAGE, "Archers ring"));
        waitForNames(r, id -> id == B ? "Archers ring" : "Other");
        check(r.known().equals(Set.of(A, B)), "game message fallback");
        r.chat(msg(ChatMessageType.GAMEMESSAGE, "Archers ring"));
        check(!sample(r, 2, B), "two signals one slot");
        LogReader ambiguous = new LogReader(null);
        sample(ambiguous, 1, A);
        ambiguous.chat(msg(ChatMessageType.GAMEMESSAGE, "Ambiguous"));
        waitForNames(ambiguous, id -> id == B || id == C ? "Ambiguous" : "Other");
        check(ambiguous.known() == null, "ambiguous name cannot infer ID");
        check(sample(ambiguous, 2, C) && ambiguous.known().contains(C), "real ID resolves ambiguity");
    }

    private static ScriptPreFired script(int id, Object... args)
    {
        ScriptPreFired pre = new ScriptPreFired(id);
        ScriptEvent event = (ScriptEvent) Proxy.newProxyInstance(ScriptEvent.class.getClassLoader(),
            new Class<?>[]{ScriptEvent.class}, (proxy, method, params) -> args);
        pre.setScriptEvent(event);
        return pre;
    }

    // Intentionally no inventory or bank API. Ordinary banking is not evidence.
    private static Client client(int[] host, int[] counters)
    {
        return client(host, counters, new int[]{1});
    }

    private static Client client(int[] host, int[] counters, int[] search)
    {
        Widget pane = (Widget) Proxy.newProxyInstance(Widget.class.getClassLoader(), new Class<?>[]{Widget.class},
            (proxy, method, args) ->
            {
                if (method.getName().equals("isHidden")) return search[0] == 0;
                throw new AssertionError(method.getName());
            });
        return (Client) Proxy.newProxyInstance(Client.class.getClassLoader(), new Class<?>[]{Client.class},
            (proxy, method, args) ->
            {
                int key = (int) args[0];
                if (method.getName().equals("getWidget") && key == InterfaceID.Collection.CONTENT_SEARCH)
                    return search[0] < 0 ? null : pane;
                if (key == VarbitID.COLLECTION_POH_HOST_BOOK_OPEN)
                {
                    if (method.getName().equals("getVarbitValue")) return host[0];
                    if (method.getName().equals("getServerVarbitValue")) return host[1];
                }
                if (method.getName().equals("getServerVarpValue") || method.getName().equals("getVarpValue"))
                {
                    int offset = counters.length == 4 && method.getName().equals("getVarpValue") ? 2 : 0;
                    if (key == VarPlayerID.COLLECTION_COUNT_MAX)
                        return counters.length == 4 ? counters[offset + 1] : LogData.ALL.size();
                    if (key == VarPlayerID.COLLECTION_COUNT) return counters[offset];
                    if (key == VarPlayerID.COLLECTION_COUNT_HIGHSCORES) return counters.length == 4 ? 0 : counters[1];
                    return -1;
                }
                throw new AssertionError(method.getName());
            });
    }

    private static void owner()
    {
        int[] host = {1, 0};
        Client client = client(host, new int[]{1, 0});
        ScriptPreFired pre = script(4100, 4100, A, 1, 0, 486);
        LogReader r = new LogReader(null);
        r.script(client, pre);
        check(!r.tick(client) && r.known() == null, "visitor log ignored");
        host[0] = 0;
        host[1] = 1;
        r.script(client, pre);
        check(!r.tick(client) && r.known() == null, "server state also excludes host's log");
        host[1] = 0;
        r.script(client, new ScriptPreFired(4100));
        check(!r.tick(client) && r.known() == null, "visitor ID not retained");
        r.script(client, script(42, 42, A, 1));
        check(!r.tick(client) && r.known() == null, "unrelated scripts cannot credit an item");
        r.script(client, pre);
        check(!r.tick(client) && !r.tick(client) && r.known() == null, "await stable personal log");
        check(r.tick(client) && r.known().equals(Set.of(A)), "personal log accepted");
        host[0] = 1;
        r.script(client, script(4100, 4100, B, 1));
        check(!r.tick(client) && r.known().equals(Set.of(A)), "host cannot replace existing ownership");
        host[0] = 0;
        check(!r.tick(client) && r.known().equals(Set.of(A)), "preserve personal baseline after visiting");
    }

    private static void stale()
    {
        Client player = client(new int[2], new int[]{2, 0});
        LogReader initial = new LogReader(null);
        sample(initial, 2, A, B);
        String old = initial.takeSave();
        LogReader r = new LogReader(old);
        check(r.tick(player) && r.known().equals(Set.of(A, B)), "verified cached set");
        r.script(player, new ScriptPreFired(4084));
        r.transmit(new Object[]{4100, C, 1});
        check(r.tick(player) && r.known() == null, "partial search disagrees with cache");
        for (int i = 0; i < 6; i++) r.tick(player);
        check(r.known() == null && r.takeSave() == null, "expired conflicting batch does not certify stale data");
        r.script(player, script(4084, 4084, 0));
        r.transmit(new Object[]{4100, B, 1});
        check(!r.tick(player) && r.known() == null, "separate searches cannot combine");
        r.transmit(new Object[]{4100, C, 3});
        check(!sample(r, 2, A) && !sample(r, 2, A) && r.takeSave() == null && !r.takeRepair(),
            "wait for a stable same-size replacement");
        check(sample(r, 2, A) && r.known().equals(Set.of(B, C)), "same-size repair replaces stale profile");
        check(r.takeRepair() && !r.takeRepair(), "one log repair signal");
        check(!sample(r, 2, A) && r.known().equals(Set.of(B, C)), "stale overview does not undo repair");
        LogReader saved = new LogReader(r.takeSave());
        check(saved.tick(player) && saved.known().equals(Set.of(B, C)), "same-size repair saved");
        check(!sample(r, 2, B, C) && sample(r, 3, A) && r.known().equals(Set.of(A, B, C)),
            "reacquired item after old overview entry rotated away");
        LogReader rollback = new LogReader(old);
        check(!sample(rollback, 1), "reject cache after rollback");
        rollback.transmit(new Object[]{4100, B, 1});
        check(!sample(rollback, 1) && !sample(rollback, 1) && rollback.takeSave() == null, "hold smaller replacement");
        check(sample(rollback, 1) && rollback.known().equals(Set.of(B)), "complete smaller search can repair");
        LogReader less = new LogReader(rollback.takeSave());
        less.transmit(new Object[]{4100, C, 1});
        check(!sample(less, 2) && less.known() == null, "a cached item cannot fill incomplete search");
        less.transmit(new Object[]{4100, A, 1});
        check(!sample(less, 2) && !sample(less, 2) && less.takeSave() == null, "hold larger conflicting search");
        check(sample(less, 2) && less.known().equals(Set.of(A, C)), "larger search replaces old set");

        int[] totals = {0, 2};
        Client empty = client(new int[2], totals);
        LogReader login = new LogReader(null);
        for (int i = 0; i < 5; i++) login.tick(empty);
        check(login.known() == null, "highscore evidence blocks a false zero");
        totals[1] = 0;
        check(!login.tick(empty) && !login.tick(empty) && login.tick(empty)
            && login.known().isEmpty(), "valid zero stabilizes after loading");
        LogReader stale = new LogReader(old);
        for (int i = 0; i < 5; i++) stale.tick(empty);
        check(stale.known() == null && stale.takeSave() == null, "no destructive empty update at login");
        stale.script(empty, script(4084, 4084, 0));
        check(!stale.tick(empty) && !stale.tick(empty) && stale.tick(empty)
            && stale.known().isEmpty(), "explicit personal Search repairs stale empty profile");
    }

    private static void interruptedSearch()
    {
        LogReader seed = new LogReader(null);
        sample(seed, 2, A, B);
        String stored = seed.takeSave();
        int[] pane = {1};
        Client empty = client(new int[2], new int[2], pane);
        for (int scenario = 0; scenario < 6; scenario++)
        {
            pane[0] = 1;
            LogReader r = new LogReader(stored);
            if (scenario == 0) r.script(empty, new ScriptPreFired(4084));
            else r.script(empty, script(4084, 4084, scenario == 1 ? 1 : 0));
            if (scenario == 2) pane[0] = 0;
            if (scenario == 3) pane[0] = -1;
            if (scenario == 4) r.transmit(new Object[]{4100, 999999, 1});
            r.tick(empty);
            if (scenario == 5) pane[0] = 0;
            for (int n = 0; n < 5; n++) r.tick(empty);
            check(r.known() == null && r.takeSave() == null && !r.takeRepair(),
                "ambiguous or closed search cannot erase saved ownership " + scenario);
            check(sample(r, 2) && r.known().equals(Set.of(A, B)), "recover baseline " + scenario);
        }
        LogReader split = new LogReader(stored);
        check(sample(split, 2), "established split-response baseline");
        split.transmit(new Object[]{4100, B, 1});
        split.transmit(new Object[]{4100, C, 1});
        check(sample(split, 2) && split.known() == null && !split.takeRepair() && split.takeSave() == null,
            "a misleading intermediate total cannot retire active tasks");
        split.transmit(new Object[]{4100, A, 1});
        check(settle(split, 3) && split.known().equals(Set.of(A, B, C)) && !split.takeRepair(),
            "the late packet turns a supposed replacement into one legitimate unlock");
        check(new LogReader(split.takeSave()).sample(i -> i == VarPlayerID.COLLECTION_COUNT_MAX ? LogData.ALL.size()
            : i == VarPlayerID.COLLECTION_COUNT ? 3 : -1, id -> null), "only the final set is saved");
    }

    private static void scanBoundaries()
    {
        LogReader r = new LogReader(null);
        Client player = client(new int[2], new int[]{2, 0});
        r.script(player, script(4084, 4084, 0));
        for (int i = 0; i < 9; i++) r.tick(player);
        check(r.guidance().contains("No items received"), "report missing search event");
        r.transmit(new Object[]{4100, A, 1});
        for (int i = 0; i < 32; i++) r.tick(player);
        check(r.guidance().contains("1 item ID for 2 slots"), "keep diagnostics after timeout");
        r.transmit(new Object[]{4100, B, 1});
        settle(r, 2);
        check(r.known() == null && r.takeSave() == null, "expired scan cannot contribute");
        r.transmit(new Object[]{4100, A, 1});
        check(settle(r, 2) && r.known().equals(Set.of(A,B)), "complete retry");
        r.transmit(new Object[]{4100, C, 1});
        settle(r, 2);
        check(r.known().equals(Set.of(A,B,C)) && r.takeRepair(), "late tail corrects without unlocking");
        String large = r.takeSave();
        check(large.startsWith("2:2:3:"), "persist distinct counters");
        r.transmit(new Object[]{4100, A, 1});
        settle(r, 3);
        check(r.known() == null && r.takeSave() == null, "duplicate cannot pay for future slot");
        r.script(player, script(4084, 4084, 0));
        for (int item : new int[]{A,B,C}) r.transmit(new Object[]{4100, item, 1});
        settle(r, 3);
        check(r.known() == null && r.takeSave() == null, "repeat without evidence of a new slot");
        LogReader reloaded = new LogReader(large);
        reloaded.tick(player);
        for (int item : new int[]{A,B}) reloaded.transmit(new Object[]{4100, item, 1});
        settle(reloaded, 2);
        check(reloaded.known().size() == 3 && !reloaded.takeRepair() && reloaded.takeSave() == null,
            "delayed subset cannot trim stronger verified baseline");
        LogReader fresh = new LogReader(null);
        fresh.transmit(new Object[]{4100, 999999, 1});
        settle(fresh, 0);
        check(fresh.known() == null && fresh.takeSave() == null && fresh.guidance().contains("999999"),
            "unknown positive item blocks a false empty profile");
        for (String broken : new String[]{"2:0:3:", "2:4:3:", "2:3:3:", "2:2:4:"})
        {
            LogReader invalid = new LogReader(large.replace("2:2:3:", broken));
            settle(invalid, 2);
            check(invalid.known() == null, "invalid extended cache");
        }
    }

    private static void largeLog()
    {
        // Match the reported size, without using a real character's items.
        int[] slots = LogData.ALL.stream().mapToInt(Integer::intValue).sorted().toArray();
        for (int scenario = 0; scenario < 6; scenario++)
        {
            int[] counters = scenario == 4 ? new int[]{0, 0, 1451, 1742}
                : scenario == 5 ? new int[]{1451, 1742, 0, 0} : new int[]{1451, 1451};
            Client player = client(new int[2], counters);
            LogReader r = new LogReader(null);
            r.script(player, script(4084, 4084, 0));
            int n = scenario == 1 ? 1452 : 1451;
            for (int i = 0; i < n; i++)
            {
                if (i == 739)
                {
                    if (scenario == 0) r.script(player, script(7797, 7797));
                    if (scenario == 2) for (int t = 0; t < 6; t++) r.tick(player);
                    check(r.known() == null && r.takeSave() == null, "no partial writes");
                }
                r.script(player, script(4100, 4100, slots[i], 1, 0, 486));
            }
            for (int t = 0; t < 6; t++) r.tick(player);
            check(r.known() != null && r.known().size() == n, "1451-slot sync, scenario " + scenario);
            Snapshot s = Fixtures.sample(7);
            s.logged = r.known();
            s.logTotal = r.reportedCount();
            Board b = new Board(new Board.Save(), new java.util.Random(1));
            b.autoFill = false;
            b.refreshCatalog();
            b.tick(s, 1);
            TrackerView view = new TrackerView(s, b);
            check(view.logSynced && view.slots == 1451 && view.canRoll && !view.complete,
                "board shows official number and enables rolling");
            b.request();
            b.tick(s, 2);
            check(b.save.active.size() == 1, "draw after sync");
            String saved = r.takeSave();
            LogReader reload = new LogReader(saved);
            check(reload.tick(player) && reload.known().equals(r.known()), "restart keeps verified IDs");
            check(reload.takeSave() == null, "no repeat saves at login");
            check(sample(reload, 1452) && reload.known() == null, "old extras cannot pay for a new slot");
            check(sample(reload, 1452, slots[n]) && reload.known().contains(slots[n]),
                "a fresh item resolves one additional slot");
        }
    }

    private static void events()
    {
        check(LogReader.handles(4100) && LogReader.handles(4084)
            && LogReader.handles(7797) && LogReader.handles(3343) && !LogReader.handles(1), "event routing");
        LogReader outfit = new LogReader(null);
        for (int id = 13640; id <= 13647; id++) outfit.transmit(new Object[]{4100, id, 1});
        check(settle(outfit, 4) && outfit.known().equals(Set.of(13640, 13642, 13644, 13646)),
            "Tithe Farm outfit variants share four underlying slots");

        LogReader spam = new LogReader(null);
        sample(spam, 1, A);
        spam.chat(new ChatMessage(null, ChatMessageType.SPAM, "",
            "<col=ff0000>New collection log item:</col> Archers\u00a0ring.", "", 0));
        check(!sample(spam, 1, A), "wait for count even after a local announcement");
        waitForNames(spam, id -> id == B ? "Archers ring" : "Other");
        check(spam.known().equals(Set.of(A, B)), "filtered chat with tags and punctuation");
        LogReader variant = new LogReader(null);
        sample(variant, 1, A);
        variant.chat(msg(ChatMessageType.GAMEMESSAGE, "Farmer's boots"));
        waitForNames(variant, id -> id == 13644 || id == 13645 ? "Farmer's boots" : "Other");
        check(variant.known().equals(Set.of(A, 13644)), "aliases of one slot are not ambiguous names");
        LogReader popup = new LogReader(null);
        Client player = client(new int[2], new int[]{1, 0});
        sample(popup, 1, A);
        popup.script(player, script(3343, 3343, "<col=ffffff>Collection log</col>", "New item: Archers ring", 1));
        waitForNames(popup, id -> id == B ? "Archers ring" : "Other");
        check(popup.known().equals(Set.of(A, B)), "notification popup without chat");
        LogReader noise = new LogReader(null);
        sample(noise, 1, A);
        noise.script(player, script(3343, 3343, "Achievement diary", "New item: Archers ring", 1));
        noise.chat(new ChatMessage(null, ChatMessageType.BROADCAST, "", "New collection log item: Archers ring.", "", 0));
        noise.chat(new ChatMessage(null, ChatMessageType.GAMEMESSAGE, "",
            "Someone else received a new collection log item: Archers ring.", "", 0));
        check(sample(noise, 2) && noise.known() == null, "unrelated popups and broadcasts ignored");
        LogReader stale = new LogReader(null);
        sample(stale, 1, A);
        stale.chat(msg(ChatMessageType.GAMEMESSAGE, "Archers ring"));
        for (int i = 0; i < 7; i++) sample(stale, 1);
        check(sample(stale, 2) && stale.known() == null, "old popup cannot fill a later unrelated count gap");
    }

    public static void main(String[] args)
    {
        initial();
        search();
        messages();
        owner();
        stale();
        interruptedSearch();
        events();
        scanBoundaries();
        largeLog();
        System.out.println("Character collection sync passed (" + checks + " checks, " + LogData.ALL.size() + " IDs).");
    }
}
