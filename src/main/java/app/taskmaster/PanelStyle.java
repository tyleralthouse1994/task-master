package app.taskmaster;

/** These affect only the display, never eligibility or a character's saved rolls. */
public enum PanelStyle
{
    COMPACT("Compact list"),
    FOCUS("Focus"),
    RINGS("Progress rings");

    private final String label;
    PanelStyle(String label) { this.label = label; }
    @Override public String toString() { return label; }
}
