package app.taskmaster;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;

@ConfigGroup(TrackerConfig.GROUP)
public interface TrackerConfig extends Config
{
    // Keep existing RuneLite settings, profile saves, and collection caches across the rename.
    String GROUP = "gnomework";

    @ConfigSection(name = "Appearance", description = "Choose each view independently.", position = 0)
    String APPEARANCE = "appearance";
    @ConfigSection(name = "Overlay", description = "Choose what appears during play.", position = 1)
    String OVERLAY = "overlaySection";
    @ConfigSection(name = "Tasks", description = "Control task selection.", position = 2)
    String TASKS = "tasks";
    @ConfigSection(name = "Notifications", description = "Choose when to receive an alert.", position = 3)
    String NOTICES = "notifications";
    @ConfigSection(name = "Community hiscores", description = "List characters on Task Master’s public board.", position = 4)
    String HISCORES = "communityHiscores";

    String PUBLISH = "publishProgress";
    String PUBLISH_WARNING = "This feature submits your IP address and various account data to a 3rd-party server not controlled or verified by Runelite developers.";

    @ConfigItem(keyName = PUBLISH, name = "Publish all characters", position = 0, section = HISCORES,
        description = "Automatically publish every character played on this RuneLite profile. Shares the active display name, earned tier, percentage and a private removal code with Task Master. Public progress includes Wilderness requirements and ignores sandbox selection. Turning off stops new requests. Right-click Community hiscores to manage entries.",
        warning = PUBLISH_WARNING)
    default boolean publishCharacters() { return false; }

    @ConfigItem(keyName = "sidebarStyle", name = "Sidebar style", position = 0, section = APPEARANCE,
        description = "Choose the look of your active task cards.")
    default DisplayStyle sidebarStyle() { return DisplayStyle.COLLECTION_LOG; }

    @ConfigItem(keyName = "overlayStyle", name = "Overlay style", position = 1, section = APPEARANCE,
        description = "Choose the look of the in-game overlay. Use Show to choose the tasks.")
    default DisplayStyle overlayStyle() { return DisplayStyle.DASHBOARD; }

    @ConfigItem(keyName = "progressionStyle", name = "Progression", position = 2, section = APPEARANCE,
        description = "Choose the design of the tier progression window.")
    default DisplayStyle progressionStyle() { return DisplayStyle.COLLECTION_LOG; }

    @ConfigItem(keyName = "style", name = "Sidebar layout", position = 3, section = APPEARANCE,
        description = "Choose Compact list, Focus or Progress rings within your sidebar style.")
    default PanelStyle style() { return PanelStyle.COMPACT; }

    @ConfigItem(keyName = "largerText", name = "Larger text", position = 4, section = APPEARANCE,
        description = "Increase text size on task cards, in the overlay and on progression pages.")
    default boolean largerText() { return false; }

    @ConfigItem(keyName = "hideCompleted", name = "Hide completed", position = 5, section = APPEARANCE,
        description = "Hide finished tasks, requirements, obtained items and maxed skills across all tiers. History stays available.")
    default boolean hideCompleted() { return false; }

    @ConfigItem(keyName = "showCharacter", name = "Show tier requirements", position = 6, section = APPEARANCE,
        description = "Show character requirements on the individual tier tabs. Next tier always includes all remaining requirements.")
    default boolean showCharacter() { return true; }

    @ConfigItem(keyName = "overlay", name = "Progress overlay", position = 0, section = OVERLAY,
        description = "Show active tasks over the game.")
    default boolean overlay() { return true; }

    @ConfigItem(keyName = "overlayMode", name = "Show", position = 1, section = OVERLAY,
        description = "Pin a card in the sidebar. With no pin, the most recently updated task is shown.")
    default OverlayMode overlayMode() { return OverlayMode.LATEST; }

    @ConfigItem(keyName = "hideCombat", name = "Hide during combat", position = 2, section = OVERLAY,
        description = "Hide the overlay during combat and for a few seconds after a hit.")
    default boolean hideCombat() { return false; }

    @ConfigItem(keyName = "hideBank", name = "Hide at bank", position = 3, section = OVERLAY,
        description = "Hide the overlay while the bank window is open.")
    default boolean hideBank() { return false; }

    @Range(min=10, max=100)
    @ConfigItem(keyName = "opacity", name = "Opacity (%)", position = 4, section = OVERLAY,
        description = "Set the overlay background opacity from 10 to 100 percent.")
    default int opacity() { return 85; }

    @ConfigItem(keyName = "autoFill", name = "Keep three tasks active", position = 0, section = TASKS,
        description = "Fill open slots automatically. Leave off to roll one task per click.")
    default boolean autoFill() { return false; }

    @ConfigItem(keyName = "blockDanger", name = "Block Wilderness and dangerous PvP", position = 1, section = TASKS,
        description = "Checked blocks Wilderness and dangerous PvP requirements and rolls. Uncheck to include them at your own risk.")
    default boolean blockDanger() { return true; }

    @ConfigItem(keyName = "capes", name = "Optional Grandmaster capes", position = 2, section = TASKS,
        description = "Include raid clears and LMS wins toward the next cape. These never affect rank.")
    default boolean capes() { return false; }

    @ConfigItem(keyName = "alerts", name = "Task completed", position = 0, section = NOTICES,
        description = "Send a RuneLite notification when you finish a task.")
    default boolean alerts() { return true; }

    @ConfigItem(keyName = "tierAlerts", name = "Tier advanced", position = 1, section = NOTICES,
        description = "Send a RuneLite notification when you advance or finish Grandmaster.")
    default boolean tierAlerts() { return true; }

    @ConfigItem(keyName = "celebrate", name = "Promotion animation", position = 3, section = NOTICES,
        description = "Show a short animated banner in the progress overlay when you advance or complete Grandmaster.")
    default boolean celebrate() { return false; }

    @ConfigItem(keyName = "sounds", name = "Sound effects", position = 2, section = NOTICES,
        description = "Play a short game sound for task completion or tier advancement.")
    default boolean sounds() { return false; }
}
