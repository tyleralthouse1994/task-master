package app.taskmaster;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Published to Swing and the overlay. No mutable board objects cross threads. */
final class TrackerView
{
    static final class Card
    {
        final Goal goal;
        final int progress;
        final String counter;
        final double fraction;

        Card(Assignment a)
        {
            goal = a.goal;
            progress = a.progress;
            counter = Catalog.num(progress) + " / " + Catalog.num(goal.amount) + " " + goal.unit;
            fraction = (double) progress / goal.amount;
        }
    }

    final java.util.Set<Integer> logged;
    final List<Card> active = new ArrayList<>();
    final List<Board.Finish> history;
    final Map<String, Integer> counts;
    final Map<String, List<Goal>> groups = new LinkedHashMap<>();
    final Map<String, Integer> stats;
    final int tier;
    final int total;
    final int combat;
    final int completed;
    final int eligible;
    final int parked;
    final String name;
    final boolean members;
    final Progress[] ranks;
    final boolean canRoll, complete, autoFill, capes;
    final String guidance;
    final int slots;
    final int wins;
    final boolean risk;
    final boolean logSynced;
    final boolean hideCompleted;

    TrackerView(Snapshot s, Board board)
    {
        this(s, board, false);
    }

    TrackerView(Snapshot s, Board board, boolean hideCompleted)
    {
        this.hideCompleted = hideCompleted;
        name = s.name;
        logged = s.logged == null ? java.util.Set.of() : java.util.Set.copyOf(s.logged);
        ranks = s.ranks.clone();
        canRoll = board.canRoll();
        complete = s.complete;
        autoFill = board.autoFill;
        capes = board.capes;
        wins = s.value("kc:lms");
        slots = s.logged == null ? -1 : s.logTotal >= 0 ? s.logTotal : s.logged.size();
        String quest = QuestRoutes.nextHint(s);
        if (s.logged == null) quest = s.logHint.isEmpty()
            ? "Open your Collection Log and click Search. If it says Back, click Back then Search." : s.logHint;
        else if (!s.members) quest = "Join a members world for the full set of goals.";
        String diary = s.logged != null && s.members ? Milestones.diaryHint(s, s.tier) : "";
        guidance = (diary + " " + quest).trim();
        risk = s.risk;
        logSynced = s.logged != null;
        tier = s.tier;
        total = s.total;
        combat = s.combat;
        members = s.members;
        stats = new LinkedHashMap<>();
        for (net.runelite.api.Skill skill : net.runelite.api.Skill.values())
        {
            String id = "level:" + skill.name();
            stats.put(id, s.value(id));
        }
        completed = board.save.completed;
        parked = board.save.parked.size();
        eligible = board.pool().size();
        history = List.copyOf(board.save.history);
        counts = new LinkedHashMap<>(board.save.counts);
        for (Assignment a : board.save.active)
        {
            if (logSynced || QuestRoutes.onIsland(s)) active.add(new Card(a));
        }
        for (Goal g : board.pool())
        {
            groups.computeIfAbsent(g.category, k -> new ArrayList<>()).add(g);
        }
    }

    /** Rank gates include all lower tiers. Inspecting a tier shows only its
     * new or increased targets, independent of the player's active assignment. */
    List<Progress.Check> tierChecks(int rank)
    {
        Map<String, Integer> previous = new LinkedHashMap<>();
        if (rank > 1)
        {
            for (Progress.Check c : ranks[rank - 1].checks)
                previous.put(c.category + "/" + c.title, c.need);
        }
        List<Progress.Check> current = new ArrayList<>();
        for (Progress.Check c : ranks[rank].checks)
            if (c.need > previous.getOrDefault(c.category + "/" + c.title, 0)) current.add(c);
        return current;
    }

    String stat(String key)
    {
        int value = stats.getOrDefault(key, -1);
        return value < 0 ? "—" : Catalog.num(value);
    }
}
