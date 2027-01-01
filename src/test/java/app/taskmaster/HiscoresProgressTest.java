package app.taskmaster;

import java.util.Random;
import java.util.List;

/** Public progress must be the same earned fraction visible on the sidebar. */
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
                check(sandbox.tier == tier && sandbox.promotionPercent == earned.promotionPercent,
                    "selecting another tier or hiding requirements never changes a public score");
            }
            s.logged = null;
            s.rank();
            check(new TrackerView(s,b).promotionPercent == -1, "no fabricated 0% from an unread log");
        }
        check(!HiscoresEnrollment.synced(6,100) && HiscoresEnrollment.synced(7,100), "automatic promotion boundary");
        Snapshot max = Fixtures.max();
        TrackerView finished = new TrackerView(max,TrackerTest.setup(max));
        match(finished);
        check(finished.tier == 7 && finished.promotionPercent == 100, "full Grandmaster completion");
        System.out.println("Hiscores progress passed (" + checks + " checks).");
    }
}
