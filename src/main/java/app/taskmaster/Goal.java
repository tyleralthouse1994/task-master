package app.taskmaster;

/** A catalog entry, frozen at draw time. Amount is the increase required. */
final class Goal
{
    final String id;
    final String category;
    final int tier;
    final String title;
    final String detail;
    final String key;
    final int amount;
    final String unit;

    Goal(String id, String category, int tier, String title, String detail, String key, int amount, String unit)
    {
        this.id = id;
        this.category = category;
        this.tier = tier;
        this.title = title;
        this.detail = detail;
        this.key = key;
        this.amount = amount;
        this.unit = unit;
    }

    // These old captions are also part of saved objective IDs. Change the
    // visible text only, including for assignments rolled before this update.
    static String cleanTitle(String title)
    {
        if ("Aerial Fishing, excluding Angler".equals(title)) return "Aerial Fishing";
        if ("Forestry, excluding Lumberjack".equals(title)) return "Forestry";
        return title;
    }

    Goal cleanTitle()
    {
        String display = cleanTitle(title);
        return display.equals(title) ? this : new Goal(id, category, tier, display, detail, key, amount, unit);
    }

    boolean valid()
    {
        return id != null && !id.isBlank() && category != null && title != null && detail != null
            && key != null && !key.isBlank() && amount > 0 && tier > 0 && tier < Snapshot.TIERS.length && unit != null;
    }
}
