package app.taskmaster;

/** An immutable objective and its per-character baseline. */
final class Assignment
{
    Goal goal;
    int start;
    int progress;
    int previous;
    boolean temporary;
    int capeTarget;

    Assignment(Goal goal, Snapshot s)
    {
        this.goal = goal;
        previous = start = reading(s);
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
