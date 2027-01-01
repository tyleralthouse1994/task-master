package app.taskmaster;

import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Objects;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

final class TrackerOverlay extends Overlay
{
    private final TaskMasterPlugin plugin;
    private volatile boolean dirty=true;
    private TrackerView last;
    private DisplayStyle style;
    private OverlayMode mode;
    private boolean larger;
    private int opacity;
    private String pin;
    private BufferedImage image;
    private Dimension size;
    private long promotionStart;
    private int promotionTier;
    private boolean completed;

    TrackerOverlay(TaskMasterPlugin plugin)
    {
        super(plugin);
        this.plugin = plugin;
        setPosition(OverlayPosition.TOP_LEFT);
        setLayer(OverlayLayer.UNDER_WIDGETS);
    }

    void invalidateArt() { dirty=true; }

    synchronized void promote(int tier, boolean complete)
    {
        promotionStart = System.nanoTime();
        promotionTier = tier;
        completed = complete;
    }
    synchronized void reset()
    {
        promotionTier=0;
        last=null;
        image=null;
        pin=null;
        dirty=true;
    }

    // Repaint the cached image only on a new snapshot, configuration change or arriving sprite.
    @Override public synchronized Dimension render(Graphics2D graphics)
    {
        TrackerView view=plugin.overlayView();
        if (view==null)
        {
            if (last!=null || promotionTier!=0) reset();
            return null;
        }
        TrackerConfig config=plugin.options();
        if (promotionTier!=0)
        {
            if (config.celebrate() && view.tier==promotionTier && view.complete==completed)
            {
                Dimension banner = TaskHud.promotion(graphics, promotionTier, completed,
                    (System.nanoTime()-promotionStart)/1_000_000L, config.largerText(), config.opacity());
                if (banner!=null) return banner;
            }
            promotionTier=0;
        }
        if (view.active.isEmpty()) return null;
        String selected=plugin.pinned();
        if (dirty || view!=last || config.overlayStyle()!=style || config.overlayMode()!=mode
            || config.largerText()!=larger || config.opacity()!=opacity || !Objects.equals(pin,selected))
        {
            dirty=false;
            last=view;
            style=config.overlayStyle();
            mode=config.overlayMode();
            larger=config.largerText();
            opacity=config.opacity();
            pin=selected;
            image=new BufferedImage(TaskHud.MAX_WIDTH,TaskHud.MAX_HEIGHT,BufferedImage.TYPE_INT_ARGB);
            Graphics2D g=image.createGraphics();
            size=TaskHud.paint(g,view,style,mode,pin,larger,opacity);
            g.dispose();
        }
        graphics.drawImage(image,0,0,size.width,size.height,0,0,size.width,size.height,null);
        return new Dimension(size);
    }
}
