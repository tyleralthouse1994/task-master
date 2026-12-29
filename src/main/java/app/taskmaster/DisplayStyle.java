package app.taskmaster;

/** Shared choices for three independent, purely visual preferences. */
public enum DisplayStyle
{
    DIARY("Diary"),
    COLLECTION_LOG("Collection Log"),
    DASHBOARD("Dashboard");

    private final String label;
    DisplayStyle(String label) { this.label = label; }
    @Override public String toString() { return label; }
}
