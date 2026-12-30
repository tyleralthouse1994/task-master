package app.taskmaster;

import java.util.*;

/** One independent finish requirement. Multi-boss groups can offer individual boss pages. */
final class Page
{
    final String category;
    final String name;
    final String key;
    final int[] targets = new int[8];
    final Set<Integer> ids;
    final Map<String, Set<Integer>> sources = new LinkedHashMap<>();
    final Set<Integer> finalIds = new LinkedHashSet<>();

    static Set<Integer> items(int... values)
    {
        Set<Integer> ids = new LinkedHashSet<>();
        for (int id : values) ids.add(id);
        return ids;
    }

    Page(String category, String name, Set<Integer> ids, int... targets)
    {
        this.category = category;
        this.name = Goal.cleanTitle(name);
        key = "log:" + category + ":" + name;
        this.ids = new LinkedHashSet<>(ids);
        this.ids.removeIf(CapeProgress::isCape);
        if (!category.equals("Pets")) this.ids.removeAll(LogData.PETS);
        if (!category.equals("Jars")) this.ids.removeAll(LogData.JARS);
        sources.put(this.name, this.ids);
        System.arraycopy(targets, 0, this.targets, 1, 6);
    }

    static Page of(String category, String name, String source, int... targets)
    {
        Map<String, Set<Integer>> data;
        switch (category)
        {
            case "Clues": data = LogData.CLUES; break;
            case "Bosses": data = LogData.BOSSES; break;
            case "Minigames": data = LogData.MINIGAMES; break;
            case "Raids": data = LogData.RAIDS; break;
            default: throw new IllegalArgumentException(category);
        }
        String[] labels = source.split("[|]");
        Set<Integer> ids = new LinkedHashSet<>();
        for (String label : labels) ids.addAll(data.get(label));
        Page page = new Page(category, name, ids, targets);
        page.sources.clear();
        for (String label : labels)
        {
            Set<Integer> parts = new LinkedHashSet<>(data.get(label));
            parts.retainAll(page.ids);
            page.sources.put(label, parts);
        }
        return page;
    }

    static final List<Page> ALL;
    static final Map<String, Set<Integer>> POOLS = new LinkedHashMap<>();
    static final Map<String, Page> OWNER = new LinkedHashMap<>();
    static final Set<Integer> ELIGIBLE = new LinkedHashSet<>();

    static
    {
        List<Page> list = new ArrayList<>();
        Targets.load(list);
        ALL = List.copyOf(list);
        // The final tier asks for the union. Attribute each shared slot once for display,
        // preferring a named singleton, then the page with the least spare capacity.
        List<Page> order = new ArrayList<>(list);
        order.sort(Comparator.comparingInt(p -> p.ids.size() == 1 ? -1 : p.name.equals("Chaos Elemental") ? 0 : p.ids.size() - p.targets[6]));
        for (Page p : order)
        {
            for (int id : p.ids) if (ELIGIBLE.add(id)) p.finalIds.add(id);
            p.targets[7] = p.finalIds.size();
            for (Map.Entry<String, Set<Integer>> entry : p.sources.entrySet())
            {
                String key = p.sourceKey(entry.getKey());
                POOLS.put(key, entry.getValue());
                OWNER.put(key, p);
            }
        }
        // Prefer exclusive items when an existing slot could fill more than one target.
        Map<Integer, Integer> frequency = new HashMap<>();
        for (Page p : list) for (int id : p.ids) frequency.merge(id, 1, Integer::sum);
        for (Page p : list)
        {
            List<Integer> sorted = new ArrayList<>(p.ids);
            sorted.sort(Comparator.comparingInt(frequency::get));
            p.ids.clear();
            p.ids.addAll(sorted);
        }
    }

    String sourceKey(String source)
    {
        return sources.size() > 1 ? key + "/" + source : key;
    }

    static Set<Integer> pool(String key, boolean risk)
    {
        return risk ? POOLS.get(key) : Wilderness.safePool(key);
    }

    static final class Allocation
    {
        final Map<Integer, Page> used = new HashMap<>();
        final Map<Page, Integer> credit = new LinkedHashMap<>();
        final Set<Integer> logged;
        final int tier;
        final Set<Page> opportunities = new LinkedHashSet<>();
        int required;

        private final Wilderness filter;

        Set<Integer> ids(Page page)
        {
            if (filter != null) return filter.ids(page, tier == 7);
            return tier == 7 ? page.finalIds : page.ids;
        }

        Set<Integer> pool(String key)
        {
            return filter == null ? POOLS.get(key) : filter.pool(key);
        }

        int target(Page page)
        {
            if (filter == null) return page.targets[tier];
            int size = ids(page).size();
            return tier == 7 ? size : Math.min(size, page.targets[tier]);
        }

        Allocation(Set<Integer> logged, int tier)
        {
            this(logged, tier, null);
        }

        Allocation(Set<Integer> logged, int tier, Wilderness filter)
        {
            this.filter = filter;
            this.logged = logged;
            this.tier = tier;
            List<Page> order = new ArrayList<>(ALL);
            order.sort(Comparator.comparingInt(p -> ids(p).size() - target(p)));
            for (Page p : order)
            {
                int target = target(p);
                if (target == 0) continue;
                required += target;
                int n = 0;
                if (logged != null)
                {
                    for (int id : ids(p))
                    {
                        if (logged.contains(id) && used.putIfAbsent(id, p) == null && ++n == target) break;
                    }
                    while (tier < 7 && n < target && claim(p, new HashSet<>())) n++;
                }
                credit.put(p, n);
            }
            for (Page p : ALL)
            {
                if (credit.getOrDefault(p, 0) < target(p)) opportunities.add(p);
            }
            // A fully logged page can be short of credits if another row needs a shared
            // item. In that case allow a new unique on the other page to free it.
            if (tier < 7 && logged != null)
                for (Page p : new ArrayList<>(opportunities)) alternatives(p, new HashSet<>());
        }

        private boolean claim(Page p, Set<Page> visited)
        {
            if (!visited.add(p)) return false;
            for (int id : ids(p))
            {
                if (logged.contains(id) && used.putIfAbsent(id, p) == null) return true;
            }
            for (int id : ids(p))
            {
                Page donor = used.get(id);
                if (donor != null && claim(donor, visited))
                {
                    used.put(id, p);
                    return true;
                }
            }
            return false;
        }

        private void alternatives(Page p, Set<Page> visited)
        {
            if (!visited.add(p) || !logged.containsAll(ids(p))) return;
            for (int id : ids(p))
            {
                Page donor = used.get(id);
                if (donor != null && donor != p)
                {
                    opportunities.add(donor);
                    alternatives(donor, visited);
                }
            }
        }
    }
}
