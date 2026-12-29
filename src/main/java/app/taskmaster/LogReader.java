package app.taskmaster;

import java.util.Base64;
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.IntFunction;
import java.util.function.IntUnaryOperator;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.ItemComposition;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.ScriptPreFired;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;

/**
 * One reader per RuneScape profile. No writes to the client and no simulated clicks.
 * A partial inventory is not evidence that any particular slot is still missing.
 */
final class LogReader
{
    // [clientscript,notification_display_init], collection_toggle_search,
    // collection_delayed_transmit and collection_draw in RuneLite's cs2 scripts.
    private static final int NOTIFICATION = 3343;
    private static final int TOGGLE_SEARCH = 4084;
    private static final int SLOT_TRANSMIT = 4100;
    private static final int DRAW_LOG = 7797;
    // Cache enum 2108 changes the displayed outfit according to body type.
    // The log still owns only one slot per piece.
    private static final Map<Integer, Integer> OUTFIT = Map.of(
        ItemID.TITHE_REWARD_HAT_FEMALE, ItemID.TITHE_REWARD_HAT_MALE,
        ItemID.TITHE_REWARD_TORSO_FEMALE, ItemID.TITHE_REWARD_TORSO_MALE,
        ItemID.TITHE_REWARD_LEGS_FEMALE, ItemID.TITHE_REWARD_LEGS_MALE,
        ItemID.TITHE_REWARD_FEET_FEMALE, ItemID.TITHE_REWARD_FEET_MALE);
    private static final int[] RECENT = {
        VarPlayerID.COLLECTION_OVERVIEW_LAST_ITEM0, VarPlayerID.COLLECTION_OVERVIEW_LAST_ITEM1,
        VarPlayerID.COLLECTION_OVERVIEW_LAST_ITEM2, VarPlayerID.COLLECTION_OVERVIEW_LAST_ITEM3,
        VarPlayerID.COLLECTION_OVERVIEW_LAST_ITEM4, VarPlayerID.COLLECTION_OVERVIEW_LAST_ITEM5,
        VarPlayerID.COLLECTION_OVERVIEW_LAST_ITEM6, VarPlayerID.COLLECTION_OVERVIEW_LAST_ITEM7,
        VarPlayerID.COLLECTION_OVERVIEW_LAST_ITEM8, VarPlayerID.COLLECTION_OVERVIEW_LAST_ITEM9,
        VarPlayerID.COLLECTION_OVERVIEW_LAST_ITEM10, VarPlayerID.COLLECTION_OVERVIEW_LAST_ITEM11
    };
    private static final Pattern TAGS = Pattern.compile("<[^<>]{1,90}>");
    private static final String CHAT = "new collection log item:";
    private static final String CHAT_ALT = "new item added to your collection log:";
    private static final String POPUP = "new item:";
    // Keep a Search response separate from the cached baseline. A rescan must
    // be able to *replace* a stale set, even with exactly the same item count.
    private final Set<Integer> search = new HashSet<>();
    private final Set<Integer> unconfirmed = new HashSet<>();
    private int searchAge;
    // A redraw isn't a new request. Keep late chunks of a large book together
    // until a new Search, a change of owner, or a long period of inactivity.
    private static final int SETTLE = 3;
    private static final int EXPIRE = 30;
    private int reported = -1;
    private int savedCount = -1;
    private int stableSearch;
    private boolean settled;
    private boolean opened;
    private int received;
    private int unknown;
    private boolean foreign;

    int reportedCount() { return reported; }

    String guidance()
    {
        if (foreign) return "Open your own Collection Log outside a house.";
        if (reported < 0) return "Waiting for the game total. Reopen your own Collection Log.";
        if (!opened && received == 0)
            return "Game total: " + reported + ". Open your own log and click Search. If it says Back, click Back then Search.";
        String progress = "Read " + received + (received == 1 ? " item ID for " : " item IDs for ")
            + reported + (reported == 1 ? " slot. " : " slots. ");
        if (searchAge < SETTLE && received > 0) return progress + "Checking the scan...";
        if (received == 0 && unknown != 0)
            return progress + "Unrecognized item: " + unknown + ". Click Back, then Search to retry.";
        if (received == 0 && searchAge < 8) return "Waiting for " + reported + " slots from Search...";
        if (received == 0) return "No items received. Reopen your own log and use the native Search option.";
        return progress + (unknown == 0 ? "" : "Unrecognized item: " + unknown + ". ")
            + "Click Back, then Search to retry.";
    }
    private boolean verifyEmpty;
    private final Set<Integer> staleRecent = new HashSet<>();
    private final Set<Integer> seen = new HashSet<>();
    private final Set<String> messages = new HashSet<>();
    private final Map<String, Integer> names = new HashMap<>();
    private final Iterator<Integer> pendingNames = Stream.of(
        LogData.ALL, OUTFIT.keySet(), LogData.REPLACEMENTS.keySet()).flatMap(Set::stream).iterator();
    private Set<Integer> verified;
    private boolean synced;
    private boolean repaired;
    boolean takeRepair()
    {
        boolean result = repaired;
        repaired = false;
        return result;
    }
    private int stableZero;
    private String pendingSave;
    private int messageAge;

    LogReader(String stored)
    {
        verified = decode(stored);
        if (verified != null) seen.addAll(verified);
    }

    /** Unknown is distinct from a confirmed empty log. Never publish a partial set. */
    Set<Integer> known()
    {
        return synced ? verified : null;
    }

    String takeSave()
    {
        String update = pendingSave;
        pendingSave = null;
        return update;
    }

    private static int canonical(int item)
    {
        return OUTFIT.getOrDefault(item, LogData.REPLACEMENTS.getOrDefault(item, item));
    }

    static boolean handles(int id)
    {
        return id == SLOT_TRANSMIT || id == TOGGLE_SEARCH || id == DRAW_LOG || id == NOTIFICATION;
    }

    private static boolean visiting(Client client)
    {
        return client.getVarbitValue(VarbitID.COLLECTION_POH_HOST_BOOK_OPEN) != 0
            || client.getServerVarbitValue(VarbitID.COLLECTION_POH_HOST_BOOK_OPEN) != 0;
    }

    private void resetSearch()
    {
        search.clear();
        searchAge = 0;
        stableSearch = 0;
        settled = false;
        opened = false;
        received = 0;
        unknown = 0;
        verifyEmpty = false;
    }

    void script(Client client, ScriptPreFired event)
    {
        int id = event.getScriptId();
        if (!handles(id)) return;
        if (visiting(client))
        {
            resetSearch();
            return;
        }
        // The game may redraw the same book mid-transmission, including
        // during a resize. Only the next actual toggle starts a new scan.
        if (id == DRAW_LOG)
        {
            if (settled) resetSearch();
            return;
        }
        if (id == TOGGLE_SEARCH)
        {
            resetSearch();
            // The toggle also handles closing Search. Its argument 1 forces
            // closure. Argument 0 toggles in either direction, so check the
            // resulting widget state on GameTick before accepting zero.
            if (event.getScriptEvent() != null)
            {
                Object[] args = event.getScriptEvent().getArguments();
                verifyEmpty = args != null && args.length > 1 && Integer.valueOf(0).equals(args[1]);
                opened = verifyEmpty;
            }
            if (!seen.isEmpty()) stableZero = 0;
            return;
        }
        if (event.getScriptEvent() == null) return;
        Object[] args = event.getScriptEvent().getArguments();
        if (id == SLOT_TRANSMIT) transmit(args);
        else if (args != null && args.length >= 3 && args[1] instanceof String && args[2] instanceof String
            && ((String) args[1]).length() <= 128 && ((String) args[2]).length() <= 512
            && clean((String) args[1]).equals("collection log"))
        {
            notice(clean((String) args[2]), POPUP);
        }
    }

    // Only script 4100 transmits Search results. A bank withdrawal, trade
    // or item sitting in an inventory is never a collection unlock.
    void transmit(Object[] args)
    {
        if (args != null && args.length >= 3 && args[1] instanceof Integer
            && args[2] instanceof Integer && (int) args[2] > 0)
        {
            int item = canonical((int) args[1]);
            // A positive quantity contradicts an empty log even if this
            // client build does not recognize a newly released item.
            verifyEmpty = false;
            if (item <= 0) return;
            searchAge = 0;
            stableSearch = 0;
            opened = true;
            if (!LogData.ALL.contains(item))
            {
                unknown = item;
                return;
            }
            if (search.add(item)) settled = false;
            received = search.size();
            if (!seen.contains(item)) unconfirmed.add(item);
        }
    }

    private static String clean(String name)
    {
        return TAGS.matcher(name).replaceAll("").replace('\u00a0', ' ').trim().toLowerCase(Locale.ROOT);
    }

    void chat(ChatMessage event)
    {
        if ((event.getType() != ChatMessageType.GAMEMESSAGE && event.getType() != ChatMessageType.SPAM)
            || event.getMessage() == null || event.getMessage().length() > 512) return;
        String line = clean(event.getMessage());
        notice(line, line.startsWith(CHAT) ? CHAT : CHAT_ALT);
    }

    private void notice(String line, String prefix)
    {
        if (messages.size() >= 32 || !line.startsWith(prefix)) return;
        String item = line.substring(prefix.length()).trim();
        if (item.endsWith(".")) item = item.substring(0, item.length() - 1).trim();
        if (!item.isEmpty() && messages.add(item)) messageAge = 0;
    }

    boolean tick(Client client)
    {
        foreign = visiting(client);
        if (foreign)
        {
            resetSearch();
            messages.clear();
            stableZero = 0;
            return false;
        }
        if (verifyEmpty)
        {
            Widget searchPane = client.getWidget(InterfaceID.Collection.CONTENT_SEARCH);
            if (searchPane == null || searchPane.isHidden()) verifyEmpty = false;
        }
        // Use the same values that the game uses to draw its title. A
        // server-only read can still be zero when the client has the book.
        int live = client.getVarpValue(VarPlayerID.COLLECTION_COUNT);
        int maximum = client.getVarpValue(VarPlayerID.COLLECTION_COUNT_MAX);
        return sample(key ->
        {
            if (key == VarPlayerID.COLLECTION_COUNT && live > 0) return live;
            if (key == VarPlayerID.COLLECTION_COUNT_MAX && maximum > 0) return maximum;
            return client.getServerVarpValue(key);
        }, id ->
        {
            ItemComposition item = client.getItemDefinition(id);
            if (item == null) return null;
            String name = item.getMembersName();
            return name == null ? item.getName() : name;
        });
    }

    /**
     * Prefer game item IDs. A game message can fill a gap in the recent-items
     * display, but only after checking the complete name index for collisions.
     */
    private void resolve(IntFunction<String> lookup)
    {
        int budget = 96;
        while (pendingNames.hasNext() && budget-- > 0)
        {
            int id = pendingNames.next();
            String raw = lookup.apply(id);
            if (raw != null && !raw.isBlank())
            {
                names.merge(clean(raw), canonical(id), (left, right) -> left.equals(right) ? left : -1);
            }
        }
        if (pendingNames.hasNext()) return;
        for (String message : messages)
        {
            int id = names.getOrDefault(message, -1);
            if (id > 0) seen.add(id);
        }
        messages.clear();
    }

    boolean sample(IntUnaryOperator server, IntFunction<String> lookup)
    {
        Set<Integer> before = known();
        int count = server.applyAsInt(VarPlayerID.COLLECTION_COUNT);
        int max = server.applyAsInt(VarPlayerID.COLLECTION_COUNT_MAX);
        if (opened && searchAge < EXPIRE && ++searchAge == EXPIRE)
        {
            search.clear();
            stableSearch = 0;
            settled = false;
            verifyEmpty = false;
        }
        // A positive total is useful even if the maximum hasn't arrived.
        // An empty account still requires an initialized, stable game total.
        if (count < 0 || (max > 0 && count > max) || count > LogData.ALL.size()
            || (count == 0 && (max <= 0 || server.applyAsInt(VarPlayerID.COLLECTION_COUNT_HIGHSCORES) > 0)))
        {
            stableZero = 0;
            stableSearch = 0;
            reported = -1;
            synced = false;
            return before != null;
        }

        if (reported != count) stableSearch = 0;
        reported = count;
        if (settled && count != savedCount) resetSearch();
        // A single personal Search can include additional item IDs on shared
        // pages. Only count distinct, recognized IDs with positive quantities.
        // Never use the old cache or stale overview entries to fill a short scan.
        boolean fullSearch = !settled && count > 0 && search.size() >= count
            && (verified == null || count <= savedCount || !verified.containsAll(search))
            && (unknown == 0 || verified == null || search.containsAll(verified));
        if (fullSearch)
        {
            if (++stableSearch < SETTLE)
            {
                if (savedCount != count || !unconfirmed.isEmpty()) synced = false;
                return before != known();
            }
            // A shorter repeat of the same account total may just be waiting
            // for a delayed tail. Keep the stronger baseline until it arrives.
            if (savedCount == count && verified.size() > search.size() && verified.containsAll(search))
            {
                settled = true;
                return false;
            }
            seen.clear();
            seen.addAll(search);
            unconfirmed.clear();
            staleRecent.clear();
            // Keep the response briefly for a late tail. Do not reapply it
            // each tick, or use it to pay for any future count increase.
            settled = true;
            messages.clear();
        }
        boolean hasRecent = false;
        Set<Integer> stillStale = staleRecent.isEmpty() ? null : new HashSet<>();
        for (int key : RECENT)
        {
            int item = canonical(server.applyAsInt(key));
            if (!LogData.ALL.contains(item)) continue;
            hasRecent = true;
            // A newly completed Search can expose stale overview entries.
            // Never re-add those on the next tick of a successful repair.
            if (fullSearch && !seen.contains(item)) staleRecent.add(item);
            else if (stillStale != null && staleRecent.contains(item)) stillStale.add(item);
            else seen.add(item);
        }
        // Once an old entry has rotated out, a subsequent appearance is
        // fresh evidence and can advance the user's task normally.
        if (stillStale != null) staleRecent.retainAll(stillStale);

        // Count changes need new evidence, even if an earlier Search supplied
        // more item IDs than slots. An old extra ID can never pay for a new slot.
        int expected = count + (verified == null ? 0 : verified.size() - savedCount);

        // Match names only against a real increase over an established set.
        // A delayed duplicate popup cannot manufacture another unlock.
        if (!messages.isEmpty() && verified != null && count > savedCount && seen.size() < expected)
        {
            resolve(lookup);
        }
        else if (!messages.isEmpty() && (++messageAge > 5 || verified != null && count > savedCount))
        {
            messages.clear();
        }

        stableZero = count == 0 && !hasRecent && unknown == 0 && search.isEmpty() ? Math.min(3, stableZero + 1) : 0;
        if (verifyEmpty && stableZero == 3)
        {
            seen.clear();
            staleRecent.clear();
            unconfirmed.clear();
            messages.clear();
            resetSearch();
        }
        if (count > 0) verifyEmpty = false;
        // Partial searches are never merged with a cached list just to make
        // the counts agree. A later fresh Search can always repair the set.
        // Contradictory item evidence survives the timeout of the original
        // response. Require matching item IDs or a complete replacement.
        if (!unconfirmed.isEmpty()) unconfirmed.removeAll(seen);
        synced = unconfirmed.isEmpty() && (fullSearch ||
            (count > 0 ? seen.size() == expected : stableZero == 3 && seen.isEmpty()));
        if (synced && (verified == null || savedCount != count || (fullSearch && !verified.equals(seen))))
        {
            // More IDs at an unchanged game total are a correction, not
            // newly earned slots. Rebase live tasks without awarding credit.
            repaired |= verified != null && (!seen.containsAll(verified) || savedCount == count);
            verified = Set.copyOf(seen);
            savedCount = count;
            pendingSave = encode(verified, count);
        }
        return before != known();
    }

    // The bit position is the absolute game item ID. Reordering pages or
    // category lists between plugin releases cannot shift ownership.
    private static String encode(Set<Integer> ids, int count)
    {
        BitSet items = new BitSet();
        ids.forEach(items::set);
        // Retain v1 for ordinary profiles. Store both numbers if the account
        // total and ID count differ, including across world hops and restarts.
        String prefix = count == ids.size() ? "1:" : "2:" + count + ":";
        return prefix + ids.size() + ":" + Base64.getEncoder().encodeToString(items.toByteArray());
    }

    private Set<Integer> decode(String value)
    {
        if (value == null || value.length() > 16384) return null;
        boolean extra = value.startsWith("2:");
        if (!extra && !value.startsWith("1:")) return null;
        int start = extra ? value.indexOf(':', 2) + 1 : 2;
        if (extra && start < 4) return null;
        int sep = value.indexOf(':', start);
        if (sep <= start) return null;
        try
        {
            int expected = Integer.parseInt(value.substring(start, sep));
            int total = extra ? Integer.parseInt(value.substring(2, start - 1)) : expected;
            if (extra && (total <= 0 || total >= expected)) return null;
            BitSet bits = BitSet.valueOf(Base64.getDecoder().decode(value.substring(sep + 1)));
            if (expected != bits.cardinality()) return null;
            Set<Integer> result = new HashSet<>();
            for (int bit = bits.nextSetBit(0); bit >= 0; bit = bits.nextSetBit(bit + 1))
            {
                int id = canonical(bit);
                if (!LogData.ALL.contains(id)) return null;
                result.add(id);
            }
            if (result.size() != expected) return null;
            savedCount = total;
            return Set.copyOf(result);
        }
        catch (IllegalArgumentException invalid)
        {
            return null;
        }
    }
}
