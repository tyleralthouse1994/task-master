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

    boolean valid()
    {
        return id != null && !id.isBlank() && category != null && title != null && detail != null
            && key != null && !key.isBlank() && amount > 0 && tier > 0 && tier < Snapshot.TIERS.length && unit != null;
    }
}
