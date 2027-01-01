package app.taskmaster;

import java.util.Random;
import java.util.List;

/** Personal progress follows the sidebar. Public progress always uses the full rules. */
public final class HiscoresProgressTest
{
    private static int checks;
    private static void check(boolean ok, String message)
    {
        if (!ok) throw new AssertionError(message);
        checks++;
    }

    private static void match(TrackerView view)
    {
        List<Progress.Check> earned = view.promotionChecks();
        long met = earned.stream().filter(Progress.Check::met).count();
        check(met == view.promotionMet, "same checks as sidebar");
        check(100 * met / earned.size() == view.promotionPercent, "exact sidebar rounding");
        check(view.promotionPercent >= 0 && (view.promotionPercent < 100 || view.complete), "unfinished tiers");
    }

    public static void main(String[] args)
    {
        for (int tier = 1; tier <= 7; ++tier)
        {
            Snapshot s = Fixtures.sample(tier, false);
            Board b = new Board(new Board.Save(), new Random(tier));
            b.tick(s, 0);
            TrackerView earned = new TrackerView(s, b);
            match(earned);
            check(earned.tier == tier, "test profile at its earned tier");
            for (int choice = 1; choice <= 7; ++choice)
            {
                b.selectTier(choice);
                b.tick(s, choice);
                TrackerView sandbox = new TrackerView(s, b, true, false);
                match(sandbox);
                check(sandbox.rollTier == choice, "sandbox selected");
                check(sandbox.publicScore.tier == earned.publicScore.tier &&
                    sandbox.publicScore.percent == earned.publicScore.percent, "same public score across all 49 board combinations");
                HiscoresEnrollment.Request request = new HiscoresEnrollment().poll(s.name, true, 0, sandbox);
                check(request.tier == earned.publicScore.tier && request.percent == earned.publicScore.percent,
                    "outbound score ignores sandbox");
                if (tier < 7) check(request.tier < 7, "no Grandmaster posting from a lower-tier account");
                check(sandbox.tier == tier && sandbox.promotionPercent == earned.promotionPercent,
                    "selecting another tier or hiding requirements never changes a public score");
            }
            s.logged = null;
            s.rank();
            TrackerView pending = new TrackerView(s,b);
            check(pending.promotionPercent == -1, "no fabricated 0% from an unread log");
            HiscoresEnrollment.Request unranked = new HiscoresEnrollment().poll(s.name, true, 0, pending);
            check(unranked.tier == 0 && unranked.percent == -1, "unranked until synced");
        }
        check(!HiscoresEnrollment.synced(6,100) && HiscoresEnrollment.synced(7,100), "automatic promotion boundary");
        Snapshot max = Fixtures.max();
        TrackerView finished = new TrackerView(max,TrackerTest.setup(max));
        match(finished);
        check(finished.tier == 7 && finished.promotionPercent == 100, "full Grandmaster completion");
        check(finished.publicScore.tier == 7 && finished.publicScore.percent == 100, "full score accepted");
        for (int id : List.of(9007, 32090, 25539, 10977, 13576))
        {
            Snapshot player = Fixtures.max();
            player.logged.remove(id);
            Board b = new Board(new Board.Save(), new Random(id));
            b.selectTier(7);
            b.tick(player, 1);
            int earned = player.tier;
            check(earned < 7, "a missing lower-tier unlock blocks Grandmaster");
            // Even a deliberately mismatched local view cannot promote the public score.
            player.tier = 7;
            TrackerView selected = new TrackerView(player, b);
            HiscoresEnrollment.Request request = new HiscoresEnrollment().poll(player.name, true, 0, selected);
            check(selected.rollTier == 7 && request.tier == earned, "recheck all lower gates on outbound request");
        }

        Snapshot alternate = Fixtures.sample(7);
        alternate.risk = false;
        TrackerView local = new TrackerView(alternate, TrackerTest.setup(alternate));
        check(local.publicScore.tier == 7 && local.tier < 7 && local.scoreHint().contains("Wilderness"),
            "shared drops can also favor the full rules and differences are explained");
        Snapshot safe = Fixtures.max();
        safe.risk = false;
        safe.rank();
        safe.logged = new java.util.HashSet<>(safe.ranks[7].allocation.used.keySet());
        Board board = TrackerTest.setup(safe);
        TrackerView filtered = new TrackerView(safe, board);
        check(filtered.complete && filtered.tier == 7 && safe.filter != null, "retain local exemptions and safety");
        check(filtered.publicScore.tier < 7 && !safe.risk, "full requirements for public board");
        safe.risk = true;
        board.tick(safe, 2);
        TrackerView standard = new TrackerView(safe, board);
        check(standard.tier == filtered.publicScore.tier && standard.promotionPercent == filtered.publicScore.percent,
            "public score equals unfiltered character score");
        check(standard.publicScore.tier == filtered.publicScore.tier &&
            standard.publicScore.percent == filtered.publicScore.percent, "no public gain from changing Wilderness preferences");
        HiscoresEnrollment registration = new HiscoresEnrollment();
        check(registration.poll(safe.name, false, 0, filtered) == null, "opt-out still prevents publication");
        HiscoresEnrollment.Request join = registration.poll(safe.name, true, 1, filtered);
        check(join.tier == standard.tier && join.percent == standard.promotionPercent, "join uses full score");
        join.response = 200;
        check(registration.poll(safe.name, true, 60002, standard) == null, "no duplicate update on preference change");
        board.selectTier(7);
        safe.logged.addAll(Page.ELIGIBLE);
        board.tick(safe, 3);
        TrackerView promoted = new TrackerView(safe,board);
        HiscoresEnrollment.Request update = registration.poll(safe.name, true, 60003, promoted);
        check(update.action.equals("progress") && update.tier == 7 && update.percent == 100,
            "genuine unlocks still promote the public score during sandbox play");
        System.out.println("Hiscores progress passed (" + checks + " checks).");
    }
}
