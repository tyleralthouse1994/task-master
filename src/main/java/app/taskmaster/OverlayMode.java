package app.taskmaster;

public enum OverlayMode
{
    LATEST("Latest progress"), PINNED("Pinned task"), ALL("All active");
    private final String label;
    OverlayMode(String label) { this.label = label; }
    @Override public String toString() { return label; }
}
