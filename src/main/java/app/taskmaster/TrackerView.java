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

        final boolean replaceable;

        Card(Assignment a, boolean replaceable)
        {
            this.replaceable = replaceable;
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
    final int promotionMet, promotionPercent;
    final int mode;
    final int rollTier;
    final int total;
    final int combat;
    final PublicScore publicScore;
    final int rollsCompleted, rolls, rerolls, streak, bestStreak;
    final Map<Goal, String> blocked = new LinkedHashMap<>();
    final Map<Goal, String> paused = new LinkedHashMap<>();
    final Map<Goal, String> readiness = new LinkedHashMap<>();
    final TaskIndex tasks;
    final boolean showCharacter;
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
        this(s, board, hideCompleted, true);
    }

    TrackerView(Snapshot s, Board board, boolean hideCompleted, boolean showCharacter)
    {
        this.showCharacter = showCharacter;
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
        publicScore = PublicScore.earned(s);
        // Personal progression retains the player's chosen safety settings.
        List<Progress.Check> earned = logSynced ? promotionChecks() : List.of();
        int met = 0;
        for (Progress.Check check : earned) if (check.met()) met++;
        promotionMet = met;
        promotionPercent = earned.isEmpty() ? -1 : 100 * met / earned.size();
        mode = board.save.mode;
        rollTier = board.rollTier(s);
        total = s.total;
        combat = s.combat;
        members = s.members;
        stats = new LinkedHashMap<>();
        for (net.runelite.api.Skill skill : net.runelite.api.Skill.values())
        {
            String id = "level:" + skill.name();
            stats.put(id, s.value(id));
        }
        rollsCompleted = board.save.completed;
        tasks = new TaskIndex(s, capes);
        rolls = board.save.rolls;
        rerolls = board.save.rerolls;
        streak = board.save.streak;
        bestStreak = board.save.bestStreak;
        for (Assignment a : board.save.parked) pause(a, board.resumeHint(a, s));
        for (Assignment a : board.save.disabled) pause(a, board.resumeHint(a, s));
        for (int i = 0; i < Snapshot.TIERS.length; i++)
        {
            Board.Slots slots = board.save.paused.get(i);
            if (slots == null) continue;
            String resume = "Switch to " + (i == 0 ? "Progression" : "Sandbox · " + Snapshot.TIERS[i]) + ".";
            for (List<Assignment> list : List.of(slots.active, slots.parked, slots.disabled))
                for (Assignment a : list) pause(a, resume);
        }
        parked = paused.size();
        history = List.copyOf(board.save.history);
        counts = new LinkedHashMap<>(board.save.counts);
        for (Assignment a : board.save.active)
        {
            if (logSynced || QuestRoutes.onIsland(s)) active.add(new Card(a, logSynced && board.canReplace(a)));
        }
        Map<String, String> byKey = new LinkedHashMap<>();
        int count = 0;
        for (Goal g : board.pool())
        {
            String reason = board.blocked(g, null);
            if (reason == null)
            {
                groups.computeIfAbsent(g.category, k -> new ArrayList<>()).add(g);
                count++;
            }
            else blocked.put(g, reason);
            byKey.put(g.key, reason == null ? "Available in Current pool." : reason);
        }
        eligible = count;
        int caTarget = Milestones.requiredPoints(s, rollTier);
        for (Goal g : tasks.goals)
        {
            if (tasks.done(g)) continue;
            String status = byKey.get(g.key);
            if (!logSynced) status = "Sync your Collection Log to check availability.";
            else if (mode != 0 && g.tier != mode) status = "Sandbox is limited to " + Snapshot.TIERS[mode] + ".";
            else if (g.tier > rollTier && (status == null || !g.key.startsWith("quest:") && !g.key.startsWith("ca:")))
                status = "Reach " + Snapshot.TIERS[g.tier] + " or choose its sandbox board.";
            else if (status == null) status = accessHint(s, g, board.save.mediumPetRolled, caTarget);
            readiness.put(g, status);
        }
    }

    private String accessHint(Snapshot s, Goal g, boolean petRolled, int caTarget)
    {
        if (g.category.equals("Pets") && rollTier == 3 && petRolled) return "Your Medium pet roll has been used.";
        if (g.key.startsWith("quest:"))
        {
            String need = QuestRoutes.prerequisite(s, g.key);
            if (!need.isEmpty()) return "Requires " + need + ".";
            return "Quest rolls follow the remaining points target and prerequisites.";
        }
        if (!members) return "Check members access and the current tier requirements.";
        if (g.key.startsWith("ca:"))
        {
            if (s.value("ca:points") >= caTarget)
                return "Combat Achievement points target met for this tier.";
            return "Requires an accessible encounter in the current Combat Achievement difficulty.";
        }
        if (g.category.equals("Diaries")) return "Complete the earlier diaries for this region first.";
        if (g.key.startsWith("log:"))
        {
            Page page = Page.OWNER.get(g.key);
            if (mode != 0 && page != null && mode > 1 &&
                ranks[mode].allocation.credit.getOrDefault(page, 0) < ranks[mode - 1].allocation.target(page))
                return "Finish this page’s previous tier target first.";
            return "Check access to the activity and the remaining slots for this tier.";
        }
        return "Check the previous tier’s thresholds and activity requirements.";
    }

    private void pause(Assignment a, String reason)
    {
        // Two boards may hold the same objective. Keep both independent rows.
        Goal g = a.goal;
        Goal row = new Goal(g.id, g.category, g.tier, g.title, g.detail, g.key, g.amount, g.unit);
        paused.put(row, new Card(a, false).counter + " saved. " + reason);
    }

    List<Progress.Check> promotionChecks() { return promotionChecks(tier); }

    List<Progress.Check> promotionChecks(int rank)
    {
        return ranks[rank].targets(ranks[rank - 1], true);
    }

    /** The optional character block always describes the inspected tier,
     * including unchanged thresholds. It never changes the promotion rules. */
    List<Progress.Check> inspectChecks(int rank)
    {
        List<Progress.Check> checks = new ArrayList<>();
        if (showCharacter)
            for (Progress.Check c : ranks[rank].checks)
                if ("Character".equals(c.category)) checks.add(c);
        for (Progress.Check c : tierChecks(rank))
            if (!"Character".equals(c.category)) checks.add(c);
        return checks;
    }

    /** Rank gates include all lower tiers. Inspecting a tier shows only its
     * new or increased targets, independent of the player's active assignment. */
    List<Progress.Check> tierChecks(int rank)
    {
        return ranks[rank].targets(ranks[rank - 1], false);
    }

    String scoreHint()
    {
        if (!logSynced) return "Sync your Collection Log for your public score.";
        if (publicScore.tier != tier || publicScore.percent != promotionPercent)
            return "Hiscores differ because they include Wilderness goals and shared drops.";
        return "Hiscores include Wilderness goals. Sandbox changes rolls only.";
    }

    String stat(String key)
    {
        int value = stats.getOrDefault(key, -1);
        return value < 0 ? "—" : Catalog.num(value);
    }
}
