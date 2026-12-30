package app.taskmaster;

/** An immutable objective and its per-character baseline. */
final class Assignment
{
    Goal goal;
    int start;
    int progress;
    int previous;
    boolean temporary;
    boolean restricted;
    int capeTarget;

    Assignment(Goal goal, Snapshot s)
    {
        this.goal = goal;
        previous = start = reading(s);
        restricted = restricted(s);
        if (goal.category.equals("Capes")) capeTarget = CapeProgress.threshold(s, goal.key);
    }

    static int read(Snapshot s, String key)
    {
        if (key.startsWith("log:")) return LogGoals.value(s, key);
        if (key.startsWith("item:"))
            return s.logged == null ? -1 : s.logged.contains(Integer.parseInt(key.substring(5))) ? 1 : 0;
        return s.value(key);
    }
    int reading(Snapshot s) { return read(s, goal.key); }

    private boolean restricted(Snapshot s)
    {
        if (s.filter == null || !goal.key.startsWith("log:")) return false;
        java.util.Set<Integer> pool = s.filter.pool(goal.key);
        return pool != null && pool.size() != Page.POOLS.get(goal.key).size();
    }

    // Preserve previously earned progress without treating a change in scope
    // (filter, corrected log or resumed task) as a new unlock.
    void rebase(int now)
    {
        progress = Math.min(progress, now);
        previous = now;
        start = now - progress;
    }

    boolean valid()
    {
        return goal != null && goal.valid() && progress >= 0 && progress < goal.amount
            && start >= -1 && previous >= -1 && (!goal.key.startsWith("item:") || goal.key.matches("item:[0-9]{1,7}"));
    }

    static int receiptCount(String key, String receipt)
    {
        if (receipt == null || !receipt.startsWith(key + ":")) return -1;
        try
        {
            int count = Integer.parseInt(receipt.substring(key.length() + 1));
            return count > 0 && receipt.equals(key + ":" + count) ? count : -1;
        }
        catch (NumberFormatException ignored)
        {
            return -1;
        }
    }

    boolean observe(Snapshot s, java.util.List<String> messages)
    {
        int old = progress;
        String key = goal.key;
        int now = reading(s);
        if (key.startsWith("kc:"))
        {
            for (String receipt : messages)
            {
                now = Math.max(now, receiptCount(key, receipt));
            }
        }
        if (key.startsWith("kc:") && now > s.value(key)) s.totals.put(key, now);
        if (now < 0 || start < 0) return false;
        // Toggling a mixed pool (e.g. Pets or Slayer) changes the visible
        // count. Rebase once so a setting never grants a new slot.
        boolean next = restricted(s);
        if (next != restricted)
        {
            restricted = next;
            rebase(now);
            return old != progress;
        }
        if (goal.category.equals("Raids") && now > previous &&
            Encounters.excludedRaidMode(goal.title, s))
        {
            // The item itself is permanent. An observed entry clear earns no task completion.
            start += now - previous;
        }
        previous = Math.max(previous, now);
        progress = Math.min(goal.amount, Math.max(progress, now - start));
        return old != progress;
    }
}
