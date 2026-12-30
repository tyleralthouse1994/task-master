package app.taskmaster;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import net.runelite.api.Quest;

import static net.runelite.api.Quest.*;

/** A read-only view of targets reachable without a Wilderness trip. Never changes the game log. */
final class Wilderness
{
    private static final Set<String> AREAS = Set.of(
        "Crazy Archaeologist", "King Black Dragon", "Wilderness trio and variants",
        "Scorpia", "Chaos Fanatic", "Chaos Elemental", "Revenants",
        "Elder Chaos Druids", "Amulet of eternal glory", "Ecumenical key");
    private static final Map<String, Quest> LOCKS = Map.of(
        "Guardians of the Rift", TEMPLE_OF_THE_EYE, "Vorkath", DRAGON_SLAYER_II,
        "Phantom Muspah", SECRETS_OF_THE_NORTH, "Desert Treasure II bosses", DESERT_TREASURE_II__THE_FALLEN_EMPIRE,
        "Tormented Demons", WHILE_GUTHIX_SLEEPS, "The Fractured Archive", THE_FRACTURED_ARCHIVE,
        "Broken zombie axe", DEFENDER_OF_VARROCK, "Broken zombie helmet", THE_CURSE_OF_ARRAV);
    // Wilderness pets, Dagon'hai robes from Larran's chest and the zombie pirate scroll.
    private static final Set<Integer> EXCLUSIVE = Set.of(
        11995, 12653, 13177, 13178, 13179, 13181, 24288, 24291, 24294, 29455);

    final Set<Quest> blocked;
    final boolean capeBlocked;
    private final Set<Integer> excluded;
    private final Map<Page, Set<Integer>> pages = new HashMap<>();
    private final Map<Page, Set<Integer>> finals = new HashMap<>();

    private Wilderness(Set<Quest> blocked)
    {
        this.blocked = blocked;
        capeBlocked = QuestRoutes.capeBlocked(blocked);
        excluded = new HashSet<>(EXCLUSIVE);
        if (blocked.contains(TEMPLE_OF_THE_EYE)) excluded.add(26901); // Abyssal protector
        if (blocked.contains(DRAGON_SLAYER_II)) Collections.addAll(excluded, 21992, 22106); // Vorki, jar of decay
        if (blocked.contains(SECRETS_OF_THE_NORTH)) excluded.add(27590);
        if (blocked.contains(DESERT_TREASURE_II__THE_FALLEN_EMPIRE))
            Collections.addAll(excluded, 28246, 28250, 28248, 28252);
        if (blocked.contains(THE_FRACTURED_ARCHIVE)) excluded.add(34646);

        // Reassign a shared drop to a safe source if its normal final owner was
        // omitted. For example, the Kalphite Queen can drop a dragon pickaxe.
        Set<Integer> claimed = new HashSet<>();
        for (Page page : Page.ALL)
        {
            if (excluded(page))
            {
                pages.put(page, Set.of());
                finals.put(page, Set.of());
                continue;
            }
            Set<Integer> eligible = filter(page.ids);
            pages.put(page, eligible);
            Set<Integer> last = new LinkedHashSet<>(page.finalIds);
            last.retainAll(eligible);
            finals.put(page, last);
            claimed.addAll(last);
        }
        for (Page page : Page.ALL)
            for (int id : pages.get(page))
                if (claimed.add(id)) finals.get(page).add(id);
    }

    private static final class Standard
    {
        static final Wilderness SAFE = new Wilderness(Set.of());
    }

    static Wilderness forPlayer(Snapshot s)
    {
        if (s.risk) return null;
        Set<Quest> blocked = QuestRoutes.blocked(s);
        if (blocked.isEmpty()) return Standard.SAFE;
        if (s.filter != null && blocked.equals(s.filter.blocked)) return s.filter;
        return new Wilderness(blocked);
    }

    private boolean excluded(Page p)
    {
        Quest prerequisite = LOCKS.get(p.name);
        return AREAS.contains(p.name) || (prerequisite != null && blocked.contains(prerequisite));
    }

    private Set<Integer> filter(Set<Integer> pool)
    {
        if (Collections.disjoint(pool, excluded)) return pool;
        Set<Integer> safe = new LinkedHashSet<>(pool);
        safe.removeAll(excluded);
        return Collections.unmodifiableSet(safe);
    }

    Set<Integer> ids(Page p, boolean last)
    {
        return (last ? finals : pages).get(p);
    }

    Set<Integer> pool(String key)
    {
        Page page = Page.OWNER.get(key);
        if (page == null) return null;
        if (excluded(page)) return Set.of();
        return page.sources.size() == 1 ? pages.get(page) : filter(Page.POOLS.get(key));
    }

    static Set<Integer> safePool(String key)
    {
        return Standard.SAFE.pool(key);
    }

    boolean excludes(Snapshot s, String key)
    {
        if (key.startsWith("ca:task:")) return CombatAchievements.excluded(s, key);
        if (key.startsWith("diary:")) return Milestones.excludedDiary(s, key);
        if (key.startsWith("log:"))
        {
            Page p = Page.OWNER.get(key);
            return p != null && excluded(p);
        }
        if (key.startsWith("quest:"))
            for (Quest quest : blocked)
                if (key.equals("quest:" + quest.name())) return true;
        return key.equals("kc:archive") && blocked.contains(THE_FRACTURED_ARCHIVE);
    }
}
