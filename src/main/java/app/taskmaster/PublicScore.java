package app.taskmaster;

import java.util.List;

/** Hiscores use full requirements. Local task rules and board selections are never inputs. */
final class PublicScore
{
    static final PublicScore UNKNOWN = new PublicScore(0, -1);
    final int tier, percent;

    private PublicScore(int tier, int percent)
    {
        this.tier = tier;
        this.percent = percent;
    }

    static PublicScore earned(Snapshot s)
    {
        if (s.logged == null || !s.synced) return UNKNOWN;
        // Only game observations cross this boundary. Keep the game's own account
        // exemptions, with no personal Wilderness filter or sandbox overrides.
        Snapshot facts = new Snapshot();
        facts.total = s.total;
        facts.combat = s.combat;
        facts.totals.putAll(s.totals);
        facts.logged = s.logged;
        facts.risk = true;
        Progress previous = null;
        for (int i = 1; i < Snapshot.TIERS.length; i++)
        {
            Progress current = new Progress(facts, i);
            if (!current.finished())
            {
                List<Progress.Check> checks = current.targets(previous, true);
                int met = (int) checks.stream().filter(Progress.Check::met).count();
                return new PublicScore(i, 100 * met / checks.size());
            }
            previous = current;
        }
        return new PublicScore(7, 100);
    }

    String label()
    {
        return tier == 0 ? "Awaiting sync" : Snapshot.TIERS[tier] + " " + percent + "%";
    }
}
