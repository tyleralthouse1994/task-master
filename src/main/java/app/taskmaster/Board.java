package app.taskmaster;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.HashSet;
import java.util.Set;
import net.runelite.api.events.ChatMessage;

/** Client-thread model. Changes are driven by game observations alone. */
final class Board
{
    static final int SIZE = 3;
    static final int KEEP = 14;
    static final class Finish
    {
        final String id;
        String title;
        final String category;
        final String unit;
        final int amount;
        final long time;
        int sandbox;

        Finish(Goal goal, long time)
        {
            id = goal.id;
            title = goal.title;
            category = goal.category;
            amount = goal.amount;
            unit = goal.unit;
            this.time = time;
        }
    }

    // Mode 0 follows the earned rank. Each fixed tier has its own set of
    // assignments, including those suspended on F2P worlds or by PvP settings.
    static class Slots
    {
        List<Assignment> active = new ArrayList<>();
        List<Assignment> parked = new ArrayList<>();
        List<Assignment> disabled = new ArrayList<>();

        int size() { return active.size() + parked.size() + disabled.size(); }

        void copyFrom(Slots from)
        {
            active = from.active;
            parked = from.parked;
            disabled = from.disabled;
        }

        boolean validSlots(int mode, boolean legacy)
        {
            if (active == null || active.size() > SIZE || parked == null || parked.size() > SIZE
                || disabled == null || disabled.size() > 2 * SIZE) return false;
            // A single event must never award two copies of a restored assignment.
            Set<String> keys = new HashSet<>();
            Set<String> ids = new HashSet<>();
            for (List<Assignment> assignments : List.of(active, parked, disabled))
            {
                for (Assignment a : assignments)
                {
                    if (a == null || !a.valid() || mode != 0 && a.goal.tier != mode) return false;
                    if (legacy) continue;
                    if (!keys.add(a.goal.key) || !ids.add(a.goal.id)
                        || a.start < 0 || a.previous < a.start || a.progress != a.previous - a.start)
                    {
                        return false;
                    }
                }
            }
            return true;
        }
    }

    static final class Save extends Slots
    {
        int version = 2;
        int mode;
        Map<Integer,Slots> paused = new HashMap<>();
        boolean mediumPetRolled;
        int lms = -1;
        Map<String,Integer> clears = new HashMap<>();
        int completed;
        int rolls;
        int rerolls, streak, bestStreak;
        Map<String, List<String>> pending = new HashMap<>();
        List<Finish> history = new ArrayList<>();
        Map<String, Integer> counts = new LinkedHashMap<>();

        boolean valid()
        {
            return lms >= -1 && clears != null && clears.size() <= 7 && clears.entrySet().stream()
                .allMatch(e -> !CapeProgress.series(e.getKey()).isEmpty() && e.getValue() != null && e.getValue() >= 0)
                && version >= 1 && version <= 3 && completed >= 0
                && rolls >= 0 && rerolls >= 0 && streak >= 0 && bestStreak >= streak
                && mode >= 0 && mode < Snapshot.TIERS.length && paused != null
                && (version == 3 || mode == 0 && paused.isEmpty())
                && validSlots(mode, version == 1)
                && paused.size() <= 7 && paused.entrySet().stream().allMatch(e -> e.getKey() != null
                    && e.getKey() >= 0 && e.getKey() < Snapshot.TIERS.length && e.getKey() != mode
                    && e.getValue() != null && e.getValue().validSlots(e.getKey(), false))
                && pending != null && pending.size() <= SIZE
                && pending.values().stream().allMatch(ids -> ids != null && ids.size() <= 16
                    && ids.stream().allMatch(id -> id != null && id.length() <= 100))
                && history != null && history.size() <= KEEP && history.stream().allMatch(
                    h -> h != null && h.sandbox >= 0 && h.sandbox < Snapshot.TIERS.length && h.id != null && h.title != null && h.unit != null && h.category != null)
                && counts != null && counts.size() <= 32
                && counts.values().stream().allMatch(n -> n != null && n >= 0)
                && (version == 1 || validPending());
        }

        private boolean validPending()
        {
            // Only personal count messages for the current assignment may survive a hop.
            for (Map.Entry<String, List<String>> entry : pending.entrySet())
            {
                String key = entry.getKey();
                if (CapeProgress.series(key).isEmpty() || active.stream().noneMatch(a -> a.goal.key.equals(key)))
                    return false;
                for (String receipt : entry.getValue())
                {
                    if (Assignment.receiptCount(key, receipt) < 1) return false;
                }
            }
            return true;
        }
    }

    final Save save;
    private final Random random;
    private final List<Goal> finished = new ArrayList<>();
    private List<Goal> pool = List.of();
    private boolean dirty;
    private boolean catalogDirty = true;

    Board(Save save, Random random)
    {
        this.save = save;
        this.random = random;
        for (List<Assignment> list : List.of(save.active, save.parked, save.disabled))
        {
            for (Assignment a : list)
            {
                Goal clean = a.goal.cleanTitle();
                dirty |= clean != a.goal;
                a.goal = clean;
            }
        }
        for (Finish f : save.history)
        {
            String clean = Goal.cleanTitle(f.title);
            dirty |= !clean.equals(f.title);
            f.title = clean;
        }
        if (save.version == 1)
        {
            // Old boards could contain XP, boss counts and partial diary objectives.
            // Preserve the history and collection cache, then draw from the new rules.
            save.active.clear();
            save.parked.clear();
            save.disabled.clear();
            save.pending.clear();
            save.version = 2;
            dirty = true;
        }
    }

    static Save decode(Gson gson, String json)
    {
        if (json == null)
        {
            return new Save();
        }
        try
        {
            // Gson runs Save's field initializers for absent fields. Check the
            // envelope first so a damaged object cannot become a fresh board.
            JsonObject root = gson.fromJson(json, JsonObject.class);
            if (root == null || !root.has("version") || !root.get("version").isJsonPrimitive()
                || !root.getAsJsonPrimitive("version").isNumber()) return null;
            if (!List.of("1","2","3").contains(root.get("version").getAsString())) return null;
            Save data = gson.fromJson(json, Save.class);
            if (data != null && data.version >= 2 && (!root.has("completed") || !root.has("active")
                || !root.has("history") || !root.has("parked"))) return null;
            if (data != null && data.version == 3 && (!root.has("mode") || !root.has("paused")
                || !root.get("mode").isJsonPrimitive() || !root.getAsJsonPrimitive("mode").isNumber()
                || !root.get("mode").getAsString().matches("[0-7]"))) return null;
            if (data != null && data.valid())
            {
                // Older saves have no rerolls or lifetime draw count. Preserve
                // their completed and currently saved rolls as a known minimum.
                if (!root.has("rolls"))
                {
                    long known = (long)data.completed + data.size() + data.paused.values().stream().mapToInt(Slots::size).sum();
                    if (known > Integer.MAX_VALUE) return null;
                    data.rolls = (int) known;
                    data.streak = data.bestStreak = data.completed;
                }
                return data;
            }
        }
        catch (JsonParseException | IllegalStateException ignored)
        {
            // Never replace a damaged or newer save with a blank board.
        }
        return null;
    }

    List<Goal> pool()
    {
        return pool;
    }

    boolean chat(ChatMessage event)
    {
        boolean accepted = false;
        for (Assignment a : save.active)
        {
            String key = a.goal.key;
            if (key.startsWith("kc:") || key.startsWith("chat:"))
            {
                String id = Encounters.match(event, key);
                if (id != null)
                {
                    List<String> ids = save.pending.computeIfAbsent(key, ignored -> new ArrayList<>());
                    if (ids.size() < 16 && !ids.contains(id))
                    {
                        ids.add(id);
                        accepted = true;
                    }
                }
            }
        }
        return accepted;
    }

    void refreshCatalog()
    {
        catalogDirty = true;
    }

    boolean autoFill;
    boolean capes;
    boolean requested;

    private int pendingMode = -1;
    private Assignment reroll;
    private int expectedProgress;

    void requestReroll(String id)
    {
        if (pendingMode >= 0 || reroll != null) return;
        for (Assignment a : save.active)
        {
            if (!a.goal.id.equals(id)) continue;
            reroll = a;
            expectedProgress = a.progress;
            refreshCatalog();
            return;
        }
    }

    void request() { if (pendingMode < 0) requested = true; }

    void selectTier(int mode)
    {
        if (mode < 0 || mode >= Snapshot.TIERS.length) throw new IllegalArgumentException("Unknown tier");
        reroll = null;
        pendingMode = mode == save.mode ? -1 : mode;
        requested = false;
        refreshCatalog();
    }

    int rollTier(Snapshot s) { return save.mode == 0 ? s.tier : save.mode; }

    private void switchMode(Snapshot s)
    {
        Slots previous = new Slots();
        previous.copyFrom(save);
        save.paused.put(save.mode, previous);
        save.mode = pendingMode;
        pendingMode = -1;
        save.version = 3;
        Slots resume = save.paused.remove(save.mode);
        save.copyFrom(resume == null ? new Slots() : resume);
        // Honor progress already earned. Changes while a board was paused
        // still count toward real rank, but cannot also complete a second roll.
        for (List<Assignment> list : List.of(save.active, save.parked))
        {
            list.removeIf(a -> !resumeAssignment(a, s));
        }
        applySafety(s);
        dirty = catalogDirty = true;
    }

    private boolean resumeAssignment(Assignment a, Snapshot s)
    {
        int now = a.reading(s);
        if (now < 0) return true;
        String key = a.goal.key;
        if (key.equals("combat") || key.equals("total") || key.startsWith("level:"))
        {
            // These cards display a fixed destination. Retire an already
            // reached one without a second completion. Keep partial totals
            // anchored to the original level, not a moving target.
            if (now >= a.start + a.goal.amount) return false;
            if (now > a.previous) a.observe(s, List.of());
            else if (now < a.previous) return false;
            return true;
        }
        a.rebase(now);
        int left = a.goal.amount - a.progress;
        if (key.equals("qp") && now + left > QuestRoutes.qpTarget(rollTier(s))) return false;
        if (a.goal.category.equals("Clues"))
        {
            Page page = Page.OWNER.get(key);
            Page.Allocation allocation = s.ranks[rollTier(s)].allocation;
            Set<Integer> ids = allocation.pool(key);
            if (page == null || ids == null || ids.size() - now < left
                || allocation.target(page) - allocation.credit.getOrDefault(page, 0) < left) return false;
        }
        return a.capeTarget <= 0 || CapeProgress.total(s, key) + left <= a.capeTarget;
    }

    // A corrected baseline is not a new unlock. Keep unrelated assignments
    // and earned progress. The regular catalogue check retires exhausted goals.
    void repairedLog(Snapshot s)
    {
        for (List<Assignment> list : List.of(save.active, save.parked))
        {
            for (Assignment a : list)
            {
                if (!a.goal.key.startsWith("log:") && !a.goal.key.startsWith("item:")) continue;
                int now = a.reading(s);
                if (now < 0 || now == a.previous) continue;
                a.rebase(now);
                dirty = true;
            }
        }
        catalogDirty = true;
    }
    boolean canRoll()
    {
        return save.active.size() < SIZE && pool.stream().anyMatch(this::available);
    }

    private boolean available(Goal g) { return blocked(g, null) == null; }

    // One decision for the drawer, the button and the actual draw. A replacement
    // may use its own slot but must be a different task with a fresh baseline.
    String blocked(Goal g, Assignment replace)
    {
        if (save.mode != 0 && g.tier != save.mode) return "Outside the selected sandbox tier.";
        if (g.category.equals("Pets") && g.tier == 3 && save.mediumPetRolled)
            return "The one Medium pet roll has been used.";
        for (Assignment a : save.active)
        {
            if (a == replace)
            {
                if (a.goal.key.equals(g.key)) return "Same assignment.";
            }
            else if (overlap(a.goal, g))
                return a.goal.key.equals(g.key) ? "Already active." : "Finish " + a.goal.title + " first. These tasks overlap.";
        }
        for (Assignment a : save.parked)
            if (overlap(a.goal, g)) return "Overlaps a paused task · " + a.goal.title;
        for (Assignment a : save.disabled)
            if (a.goal.key.equals(g.key)) return "This task is paused.";
        return replace == null && save.active.size() >= SIZE ? "All three slots are full." : null;
    }

    boolean canReplace(Assignment a)
    {
        return save.active.contains(a) && pool.stream().anyMatch(g -> blocked(g, a) == null);
    }

    String resumeHint(Assignment a, Snapshot s)
    {
        if (s.filter != null && s.filter.excludes(s, a.goal.key))
            return "Paused by Block Wilderness and dangerous PvP. Change it in Tasks to allow this goal.";
        if (!s.members) return "Return to a members world.";
        if (save.active.size() == SIZE) return "Finish an active task to open a slot.";
        for (Assignment other : save.active)
            if (overlap(a.goal, other.goal)) return "Wait for the overlapping task · " + other.goal.title;
        return "Waiting for access and a fresh reading.";
    }

    private static boolean overlap(Goal a, Goal b)
    {
        if (a.key.equals(b.key)) return true;
        if (a.category.equals(CombatAchievements.CATEGORY) && b.category.equals(CombatAchievements.CATEGORY)) return true;
        if (a.category.equals("Capes") && b.category.equals("Capes")) return true;
        if (a.key.startsWith("log:") && b.key.startsWith("log:"))
        {
            if (Page.OWNER.get(a.key) == Page.OWNER.get(b.key)) return true;
            Set<Integer> left = Page.POOLS.get(a.key), right = Page.POOLS.get(b.key);
            if (left != null && right != null && !Collections.disjoint(left, right)) return true;
        }
        if (a.category.equals("Quests") && b.category.equals("Quests") &&
            (a.key.equals("qp") || b.key.equals("qp"))) return true;
        if (a.category.equals("Levels") && b.category.equals("Levels") &&
            (a.key.equals("total") || b.key.equals("total"))) return true;
        return a.key.startsWith("quest:RECIPE_FOR_DISASTER") && b.key.startsWith("quest:RECIPE_FOR_DISASTER");
    }

    private void applySafety(Snapshot s)
    {
        // Suspend before observing counters, including on login or a world
        // change. Never discard a real assignment just for changing a setting.
        if (s.filter != null)
        {
            for (List<Assignment> assignments : List.of(save.active, save.parked))
            {
                for (Assignment a : new ArrayList<>(assignments))
                {
                    if (!s.filter.excludes(s, a.goal.key)) continue;
                    save.disabled.add(a);
                    assignments.remove(a);
                    dirty = true;
                }
            }
        }
        if (!s.members || save.disabled.isEmpty()) return;
        for (Assignment a : new ArrayList<>(save.disabled))
        {
            if (save.active.size() == SIZE) break;
            if (s.filter != null && s.filter.excludes(s, a.goal.key)) continue;
            // A safe replacement might track the same drop or quest points.
            // Wait for it to finish rather than credit the same event twice.
            if (save.active.stream().anyMatch(other -> overlap(a.goal, other.goal))
                || save.parked.stream().anyMatch(other -> overlap(a.goal, other.goal))) continue;
            int now = a.reading(s);
            if (now < 0) continue;
            // A quest or shared drop may already have advanced another goal
            // during the pause. Resume from today's reading, never backfill.
            a.rebase(now);
            save.disabled.remove(a);
            save.active.add(a);
            dirty = true;
        }
    }

    List<Goal> tick(Snapshot s, long time)
    {
        finished.clear();
        Assignment replacement = reroll;
        reroll = null;
        if (s.value("kc:lms") > save.lms)
        {
            save.lms = s.value("kc:lms");
            dirty = true;
        }
        else if (save.lms >= 0) s.totals.put("kc:lms", save.lms);
        save.clears.forEach((k,v) -> s.totals.merge(k, v, Math::max));
        if ((s.filter == null) != s.risk) catalogDirty = true;
        if (catalogDirty) s.rank();
        if (s.logged == null && !QuestRoutes.onIsland(s))
        {
            pool = List.of();
            catalogDirty = false;
            requested = false;
            return finished;
        }
        if (catalogDirty) applySafety(s);
        if (s.members && !save.parked.isEmpty())
        {
            dirty |= save.active.removeIf(a -> a.temporary && a.progress == 0 && a.reading(s) <= a.start);
            while (save.active.size() < SIZE && !save.parked.isEmpty())
            {
                save.active.add(save.parked.remove(0));
                dirty = catalogDirty = true;
            }
        }
        for (Assignment a : new ArrayList<>(save.active))
        {
            Goal detail = s.combatDetails.get(a.goal.key);
            if (detail != null && !detail.detail.equals(a.goal.detail))
            {
                a.goal = detail;
                dirty = true;
            }
            int last = a.previous;
            boolean restricted = a.restricted;
            boolean moved = a.observe(s, save.pending.getOrDefault(a.goal.key, List.of()));
            dirty |= moved || last != a.previous || restricted != a.restricted;
            if (a.capeTarget > 0)
            {
                int now = s.value(a.goal.key);
                if (now > save.clears.getOrDefault(a.goal.key,-1))
                {
                    save.clears.put(a.goal.key,now);
                    dirty = true;
                }
                if (a.progress < a.goal.amount && CapeProgress.total(s, a.goal.key) >= a.capeTarget)
                {
                    save.active.remove(a);
                    dirty = catalogDirty = true;
                    continue;
                }
            }
            if (a.progress >= a.goal.amount)
            {
                save.active.remove(a);
                finished.add(a.goal);
                save.completed++;
                save.bestStreak = Math.max(save.bestStreak, ++save.streak);
                save.counts.merge(a.goal.category, 1, Integer::sum);
                Finish entry = new Finish(a.goal, time);
                entry.sandbox = save.mode;
                save.history.add(0, entry);
                if (save.history.size() > KEEP) save.history.remove(KEEP);
                catalogDirty = true;
            }
            else if (moved && save.active.indexOf(a) > 0)
            {
                save.active.remove(a);
                save.active.add(0, a);
            }
        }
        dirty |= !save.pending.isEmpty();
        save.pending.clear();
        // Settle receipts and observations against the previous assignments
        // before switching. A queued manual roll never crosses this boundary.
        if (pendingMode >= 0 && s.synced) switchMode(s);
        int tier = rollTier(s);
        if (catalogDirty)
        {
            pool = save.mode == 0 ? Catalog.offers(s, random, capes)
                : Catalog.sandbox(s, random, capes, tier);
            catalogDirty = false;
            for (Assignment a : new ArrayList<>(save.active))
            {
                Goal g = a.goal;
                // Keep the progress of an existing points assignment until it
                // finishes. Replace untouched legacy rolls only once a real
                // named task is available, even with automatic rolling off.
                if (save.mode == 0 && s.members && g.key.equals("ca:points") && CombatAchievements.needed(s))
                {
                    if (a.progress > 0) continue;
                    List<Goal> replacements = new ArrayList<>();
                    for (Goal candidate : pool)
                        if (candidate.key.startsWith("ca:task:")) replacements.add(candidate);
                    if (!replacements.isEmpty())
                    {
                        int index = save.active.indexOf(a);
                        save.active.set(index, new Assignment(choose(replacements, s.tier), s));
                        dirty = true;
                        continue;
                    }
                }
                if (pool.stream().anyMatch(o -> o.key.equals(g.key))
                    && !(g.category.equals("Pets") && g.tier == 3 && tier != 3)) continue;
                if (!s.members && !a.temporary && save.parked.size() < SIZE) save.parked.add(a);
                save.active.remove(a);
                dirty = true;
            }
            if (save.mediumPetRolled && tier == 3) pool.removeIf(g -> g.category.equals("Pets"));
        }
        if (s.members && !save.parked.isEmpty() && save.active.size() < SIZE)
        {
            // Resume parked members' objectives before assigning any replacements.
            // Observe them on the next tick to catch progress during a world change.
            while (!save.parked.isEmpty() && save.active.size() < SIZE) save.active.add(save.parked.remove(0));
            dirty = catalogDirty = true;
            requested = false;
            return finished;
        }
        if (s.members && !save.disabled.isEmpty() && save.active.size() < SIZE)
        {
            int before = save.active.size();
            applySafety(s);
            if (save.active.size() != before) catalogDirty = true;
        }
        // Resolve observations first. If the card moved, earned progress or
        // became unavailable, a queued click must never erase the new reading.
        if (replacement != null && s.synced && replacement.progress == expectedProgress
            && save.active.contains(replacement))
        {
            int slot = save.active.indexOf(replacement);
            Assignment fresh = draw(s, replacement);
            if (fresh != null)
            {
                save.active.set(slot, fresh);
                save.rerolls++;
                save.streak = 0;
            }
        }
        while ((requested || autoFill) && save.active.size() < SIZE)
        {
            requested = false;
            Assignment a = draw(s, null);
            if (a == null) break;
            save.active.add(a);
        }
        requested = false;
        return finished;
    }

    private Assignment draw(Snapshot s, Assignment replace)
    {
        List<Goal> eligible = new ArrayList<>();
        for (Goal g : pool) if (blocked(g, replace) == null) eligible.add(g);
        int tier = rollTier(s);
        Goal next = choose(eligible, tier);
        if (next == null) return null;
        Assignment a = new Assignment(next, s);
        if (tier == 3 && next.category.equals("Pets"))
        {
            save.mediumPetRolled = true;
            pool.removeIf(g -> g.category.equals("Pets"));
        }
        a.temporary = !s.members && !save.parked.isEmpty();
        save.rolls++;
        dirty = true;
        return a;
    }

    Goal choose(List<Goal> eligible, int tier)
    {
        if (eligible.isEmpty()) return null;
        RollVariety variety = new RollVariety(save);
        int best = eligible.stream().mapToInt(variety::penalty).min().getAsInt();
        Map<String, List<Goal>> groups = new LinkedHashMap<>();
        for (Goal g : eligible)
            if (variety.penalty(g) == best) groups.computeIfAbsent(g.category, k -> new ArrayList<>()).add(g);

        // First choose a category, then a task. A large journal cannot
        // crowd out a single requirement. Reduce a category's weight only
        // when all its remaining options are recent.
        List<String> weighted = new ArrayList<>();
        for (Map.Entry<String, List<Goal>> group : groups.entrySet())
        {
            String category = group.getKey();
            int weight = 20;
            if (category.equals("Miniquests")) weight = new int[]{0,1,2,4,6,10,16,20}[tier];
            if (category.equals("Pets") && tier == 3 || category.equals("Capes")) weight = 2;
            if (!save.history.isEmpty()) weight *= group.getValue().stream().mapToInt(variety::weight).max().getAsInt();
            for (int i = 0; i < weight; i++) weighted.add(category);
        }
        List<Goal> choices = groups.get(weighted.get(random.nextInt(weighted.size())));
        if (choices.stream().anyMatch(g -> g.key.equals("qp") && variety.weight(g) == RollVariety.FULL) && random.nextBoolean())
            choices.removeIf(g -> !g.key.equals("qp"));
        if (save.history.isEmpty()) return choices.get(random.nextInt(choices.size()));
        int ticket = random.nextInt(choices.stream().mapToInt(variety::weight).sum());
        for (Goal g : choices)
            if ((ticket -= variety.weight(g)) < 0) return g;
        throw new IllegalStateException("Empty task draw");
    }

    boolean takeChange()
    {
        boolean value = dirty;
        dirty = false;
        return value;
    }
}
