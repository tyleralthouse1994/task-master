package app.taskmaster;

import com.google.gson.Gson;
import com.google.inject.Provides;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.api.Actor;
import net.runelite.api.gameval.SoundEffectID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.SpriteManager;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ScriptPreFired;
import net.runelite.client.Notifier;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.RuneScapeProfileChanged;

import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;

@PluginDescriptor(
    name = TrackerPanel.DISPLAY_NAME,
    internalName = "task-master",
    description = "Follow your progression or roll tasks from one sandbox tier, from Beginner to Grandmaster.",
    tags = {"goals", "progress", "skills", "quests", "tasks", "collection", "diaries"}
)
public class TaskMasterPlugin extends Plugin
{
    static final String SAVE = "progress";
    @Inject private Client client;
    @Inject private Gson gson;
    @Inject private ClientThread clientThread;
    @Inject private SpriteManager spriteManager;
    @Inject private ItemManager itemManager;
    private ClientArt art;
    private static final String PIN = "overlayPin";
    private volatile String pinned;
    private volatile boolean bankOpen;
    private volatile int combatTicks;
    private volatile String status;
    @Inject private ClientToolbar toolbar;
    @Inject private OverlayManager overlays;
    @Inject private ConfigManager profiles;
    @Inject private TrackerConfig config;
    @Inject private okhttp3.OkHttpClient http;
    private static final String PROMPT_ANSWERED = "progressPromptAnswered";
    private final HiscoresPrompt prompt = new HiscoresPrompt();
    private HiscoresClient hiscores;
    private HiscoresEnrollment enrollment;
    private String publishingStatus, publishingName;
    @Inject private Notifier notifier;
    private final TrackerOverlay overlay = new TrackerOverlay(this);

    private NavigationButton button;
    private volatile TrackerPanel panel;
    private volatile TrackerView latest;
    private String profile;
    private CharacterReader reader;
    private LogReader logReader;
    private static final String LOG = "logItems";
    private Board board;
    private int sinceRefresh;
    private boolean ready;

    @Provides
    TrackerConfig provideConfig(ConfigManager manager)
    {
        return manager.getConfig(TrackerConfig.class);
    }

    @Override
    protected synchronized void startUp()
    {
        panel = new TrackerPanel();
        hiscores = new HiscoresClient(config, http, gson);
        panel.onRoll(this::roll);
        panel.onReroll(this::reroll);
        panel.onMode(this::selectTier);
        panel.onPin(this::pin);
        art = new ClientArt(itemManager, spriteManager, clientThread, () ->
        {
            TrackerPanel p = panel;
            overlay.invalidateArt();
            if (p != null) p.repaintArt();
        });
        ThemeArt.use(art);
        TrackerPanel owner = panel;
        PluginPanel sidebar = new PluginPanel(false)
        {
            @Override public void onActivate()
            {
                SwingUtilities.invokeLater(() -> offerHiscores(owner));
            }
        };
        sidebar.setLayout(new java.awt.BorderLayout());
        sidebar.add(panel, java.awt.BorderLayout.CENTER);
        button = NavigationButton.builder().tooltip(TrackerPanel.DISPLAY_NAME)
            .icon(TrackerArt.emblem(18)).priority(6).panel(sidebar).build();
        toolbar.addNavigation(button);
        overlays.add(overlay);
        clear("Log in to see your tasks.");
    }

    // Offer once on deliberate sidebar activation, never at game login or on
    // a world hop. The decision is scoped to the current RuneLite profile.
    private void offerHiscores(TrackerPanel owner)
    {
        if (panel != owner || !owner.isShowing() || profiles.getProfile() == null) return;
        if (config.publishCharacters())
        {
            rememberAnswer();
            return;
        }
        if (Boolean.parseBoolean(profiles.getConfiguration(TrackerConfig.GROUP, PROMPT_ANSWERED))) return;
        long id = profiles.getProfile().getId();
        prompt.show(owner, joined ->
        {
            if (panel != owner || profiles.getProfile() == null || profiles.getProfile().getId() != id) return;
            rememberAnswer();
            if (joined) profiles.setConfiguration(TrackerConfig.GROUP, TrackerConfig.PUBLISH, true);
        });
    }

    private void rememberAnswer()
    {
        if (!Boolean.parseBoolean(profiles.getConfiguration(TrackerConfig.GROUP, PROMPT_ANSWERED)))
            profiles.setConfiguration(TrackerConfig.GROUP, PROMPT_ANSWERED, true);
    }

    @Override
    protected synchronized void shutDown()
    {
        TrackerPanel old = panel;
        panel = null;
        hiscores = null;
        if (old != null) SwingUtilities.invokeLater(() ->
        {
            prompt.dismiss();
            old.close();
        });
        overlays.remove(overlay);
        overlay.reset();
        ThemeArt.use(null);
        if (art != null) art.dispose();
        art = null;
        if (button != null)
        {
            toolbar.removeNavigation(button);
            button = null;
        }
        clear(null);
    }

    TrackerView overlayView()
    {
        return panel != null && config.overlay() && !(config.hideCombat() && combatTicks > 0)
            && !(config.hideBank() && bankOpen) ? latest : null;
    }

    TrackerConfig options() { return config; }
    String pinned() { return pinned; }

    private void pin(String id)
    {
        TrackerView shown = latest;
        clientThread.invokeLater(() ->
        {
            if (panel == null || shown == null || shown != latest || profile == null
                || !profile.equals(profiles.getRSProfileKey())) return;
            if (id != null && shown.active.stream().noneMatch(a -> a.goal.id.equals(id))) return;
            setPin(id);
            display(shown, status);
        });
    }

    private String pinKey()
    {
        return board.save.mode == 0 ? PIN : PIN + "Sandbox" + board.save.mode;
    }

    private void setPin(String id)
    {
        pinned = id;
        if (id == null) profiles.unsetRSProfileConfiguration(TrackerConfig.GROUP, pinKey());
        else profiles.setRSProfileConfiguration(TrackerConfig.GROUP, pinKey(), id);
    }

    @Subscribe
    public void onHitsplatApplied(HitsplatApplied event)
    {
        Player player = client.getLocalPlayer();
        if (player != null && (event.getActor() == player ||
            (event.getActor() == player.getInteracting() && event.getHitsplat().isMine())))
        {
            combatTicks = 9;
        }
    }

    // The button only queues a request for the next client tick. Never access
    // Client from Swing, or carry a click across character/profile changes.
    private synchronized void roll(TrackerView view)
    {
        if (view != null && view == latest && board != null && ready) board.request();
    }

    private synchronized void reroll(TrackerView view, String id)
    {
        if (view != null && view == latest && view.logSynced && board != null && ready)
            board.requestReroll(id);
    }

    private synchronized void selectTier(TrackerView view, int mode)
    {
        if (view != null && view == latest && view.logSynced && board != null && ready)
            board.selectTier(mode);
    }

    private void clear(String message)
    {
        ready = false;
        overlay.reset();
        profile = null;
        enrollment = null;
        publishingStatus = publishingName = null;
        bankOpen = false;
        combatTicks = 0;
        pinned = null;
        status = message;
        reader = null;
        logReader = null;
        board = null;
        sinceRefresh = 0;
        latest = null;
        if (message != null)
        {
            display(null, message);
        }
    }

    // Menu actions are queued from Swing. Reject a stale click after any profile change.
    private synchronized void manageEntry(HiscoresEnrollment source, String player, boolean hide, String linkCode)
    {
        if (panel == null || enrollment != source || !config.publishCharacters()
            || client.getGameState() != GameState.LOGGED_IN || client.getLocalPlayer() == null
            || !Objects.equals(player, client.getLocalPlayer().getName())
            || !profile.equals(profiles.getRSProfileKey())) return;
        if (linkCode == null) source.hide(hide);
        else source.link(linkCode);
        syncHiscores(player);
    }

    private void syncHiscores(String player)
    {
        HiscoresEnrollment entry = enrollment;
        boolean enabled = config.publishCharacters();
        TrackerView view = latest;
        HiscoresEnrollment.Request request = entry.poll(player, enabled, System.currentTimeMillis(), view);
        String saved = entry.saveIfChanged(gson);
        if (saved != null) profiles.setRSProfileConfiguration(TrackerConfig.GROUP, HiscoresEnrollment.KEY, saved);
        if (request != null && !hiscores.send(request.action, request.name, request.code,
            request.tier, request.percent, result -> request.response = result))
            request.response = 0;

        String label = entry.status(enabled);
        if (saved == null && label.equals(publishingStatus) && player.equals(publishingName)) return;
        publishingStatus = label;
        publishingName = player;
        String name = entry.name() == null ? player : entry.name();
        String code = entry.code();
        TrackerPanel target = panel;
        Runnable hide = enabled && entry.canHide()
            ? () -> clientThread.invokeLater(() -> manageEntry(entry, player, true, null)) : null;
        Runnable resume = enabled && entry.canResume()
            ? () -> clientThread.invokeLater(() -> manageEntry(entry, player, false, null)) : null;
        java.util.function.Consumer<String> link = enabled && entry.canLink()
            ? value -> clientThread.invokeLater(() -> manageEntry(entry, player, false, value)) : null;
        SwingUtilities.invokeLater(() ->
        {
            if (panel == target && latest != null && player.equals(latest.name))
                target.hiscores(player, label, name, code, hide, resume, link);
        });
    }

    private void display(TrackerView view, String message)
    {
        status = message;
        latest = view;
        TrackerPanel target = panel;
        if (target != null)
        {
            SwingUtilities.invokeLater(() ->
            {
                if (panel == target && latest == view)
                {
                    target.appearance(config.sidebarStyle(), config.progressionStyle(), config.largerText());
                    target.style(config.style());
                    target.pinned(pinned);
                    target.present(view, message);
                }
            });
        }
    }

    @Subscribe
    public synchronized void onConfigChanged(net.runelite.client.events.ConfigChanged event)
    {
        if (TrackerConfig.GROUP.equals(event.getGroup()) && panel != null && TrackerConfig.PUBLISH.equals(event.getKey()))
        {
            SwingUtilities.invokeLater(() ->
            {
                if (panel == null) return;
                if (config.publishCharacters()) rememberAnswer();
                prompt.dismiss();
            });
        }
        if (TrackerConfig.GROUP.equals(event.getGroup()) && panel != null &&
            List.of("sidebarStyle", "style", "progressionStyle", "largerText").contains(event.getKey()))
        {
            display(latest, status);
        }
    }

    @Subscribe
    public synchronized void onProfileChanged(net.runelite.client.events.ProfileChanged event)
    {
        clear("Syncing character…");
        SwingUtilities.invokeLater(() ->
        {
            prompt.dismiss();
            if (panel != null) offerHiscores(panel);
        });
    }

    @Subscribe
    public synchronized void onRuneScapeProfileChanged(RuneScapeProfileChanged event)
    {
        clear("Syncing character…");
    }

    @Subscribe
    public synchronized void onGameStateChanged(GameStateChanged event)
    {
        switch (event.getGameState())
        {
            case LOGIN_SCREEN:
            case LOGIN_SCREEN_AUTHENTICATOR:
            case CONNECTION_LOST:
            case HOPPING:
            case LOGGING_IN:
                clear("Waiting for your character…");
                break;
            default:
                break;
        }
    }

    @Subscribe
    public synchronized void onScriptPreFired(ScriptPreFired event)
    {
        if (LogReader.handles(event.getScriptId()) && panel != null && logReader != null
            && client.getGameState() == GameState.LOGGED_IN && profile.equals(profiles.getRSProfileKey()))
        {
            logReader.script(client, event);
        }
    }

    @Subscribe
    public synchronized void onChatMessage(ChatMessage event)
    {
        if (panel != null && board != null && profile.equals(profiles.getRSProfileKey())
            && client.getGameState() == GameState.LOGGED_IN)
        {
            logReader.chat(event);
            if (board.chat(event))
            {
                // Preserve the receipt across a hop before the next game tick.
                profiles.setRSProfileConfiguration(TrackerConfig.GROUP, SAVE, gson.toJson(board.save));
            }
        }
    }

    @Subscribe
    public synchronized void onGameTick(GameTick tick)
    {
        if (panel == null || client.getGameState() != GameState.LOGGED_IN)
        {
            return;
        }
        String key = profiles.getRSProfileKey();
        Player player = client.getLocalPlayer();
        if (player == null || key == null || key.isBlank())
        {
            if (profile != null)
            {
                clear("Waiting for your character…");
            }
            return;
        }
        if (!CharacterReader.supported(client.getWorldType()))
        {
            if (profile != null || latest != null)
            {
                clear(null);
            }
            if (sinceRefresh++ == 0)
            {
                display(null, "Tracking is paused on this special world. Return to a regular world to resume.");
            }
            return;
        }
        if (!Objects.equals(profile, key))
        {
            clear("Reading levels and quests…");
            profile = key;
            Board.Save save = Board.decode(gson, profiles.getRSProfileConfiguration(TrackerConfig.GROUP, SAVE));
            if (save == null)
            {
                display(null, "This save could not be read. It has been left untouched. Check your plugin version.");
                return;
            }
            board = new Board(save, ThreadLocalRandom.current());
            enrollment = HiscoresEnrollment.read(gson, profiles.getRSProfileConfiguration(
                TrackerConfig.GROUP, HiscoresEnrollment.KEY));
            pinned = profiles.getRSProfileConfiguration(TrackerConfig.GROUP, pinKey());
            reader = new CharacterReader();
            logReader = new LogReader(profiles.getRSProfileConfiguration(TrackerConfig.GROUP, LOG));
        }
        if (combatTicks > 0) --combatTicks;
        Actor target = player.getInteracting();
        if (player.getHealthRatio() >= 0 || (target != null && target.getHealthRatio() >= 0))
        {
            combatTicks = Math.max(1, combatTicks);
        }
        Widget bank = client.getWidget(InterfaceID.Bankmain.FRAME);
        bankOpen = bank != null && !bank.isHidden();
        boolean allowDanger = !config.blockDanger();
        if (reader != null && reader.state.risk != allowDanger)
        {
            reader.state.risk = allowDanger;
            ready = false;
        }
        if (board == null || !reader.sample(client, player, board))
        {
            return;
        }
        boolean logChanged = logReader.tick(client);
        reader.state.logged = logReader.known();
        String hint = reader.state.logged == null ? logReader.guidance() : "";
        logChanged |= !hint.equals(reader.state.logHint) || logReader.reportedCount() != reader.state.logTotal;
        reader.state.logHint = hint;
        reader.state.logTotal = logReader.reportedCount();
        if (logReader.takeRepair()) board.repairedLog(reader.state);
        if (board.autoFill != config.autoFill() || board.capes != config.capes())
        {
            board.autoFill = config.autoFill();
            board.capes = config.capes();
            ready = false;
        }
        boolean refresh = !ready || (latest != null && (latest.hideCompleted != config.hideCompleted()
            || latest.showCharacter != config.showCharacter()))
            || logChanged || board.requested || reader.changed || ++sinceRefresh >= 50;
        if (refresh)
        {
            board.refreshCatalog();
            sinceRefresh = 0;
        }
        List<Goal> done = board.tick(reader.state, System.currentTimeMillis());
        boolean changed = board.takeChange();
        if (!key.equals(profiles.getRSProfileKey()))
        {
            clear("Syncing character…");
            return;
        }
        String encoded = logReader.takeSave();
        if (encoded != null)
        {
            profiles.setRSProfileConfiguration(TrackerConfig.GROUP, LOG, encoded);
        }
        if (changed)
        {
            profiles.setRSProfileConfiguration(TrackerConfig.GROUP, SAVE, gson.toJson(board.save));
        }
        TrackerView previous = latest;
        if (refresh || changed)
        {
            if (previous != null && previous.mode != board.save.mode)
                pinned = profiles.getRSProfileConfiguration(TrackerConfig.GROUP, pinKey());
            if (pinned != null && board.save.active.stream().noneMatch(a -> a.goal.id.equals(pinned))
                && board.save.parked.stream().noneMatch(a -> a.goal.id.equals(pinned))
                && board.save.disabled.stream().noneMatch(a -> a.goal.id.equals(pinned)))
            {
                setPin(null);
            }
            display(new TrackerView(reader.state, board, config.hideCompleted(), config.showCharacter()), null);
        }
        syncHiscores(reader.state.name);
        boolean advanced = previous != null && previous.logSynced && reader.state.synced
            && previous.risk == reader.state.risk
            && (previous.tier < reader.state.tier || (!previous.complete && reader.state.complete));
        if (advanced && config.celebrate() && config.overlay())
            overlay.promote(reader.state.tier, reader.state.complete);
        if (advanced && config.tierAlerts())
        {
            notifier.notify(reader.state.complete ? "Task Master · Grandmaster complete!"
                : "Task Master · Welcome to " + Snapshot.TIERS[reader.state.tier] + "!");
        }
        if ((advanced || !done.isEmpty()) && config.sounds()) client.playSoundEffect(SoundEffectID.GE_COLLECT_COINS);
        ready = true;
        if (!done.isEmpty() && config.alerts())
        {
            notifier.notify("Task complete · " + done.get(0).title
                + (done.size() > 1 ? " and " + (done.size() - 1) + " more" : "") + ".");
        }
    }
}
