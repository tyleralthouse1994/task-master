package app.taskmaster;

import com.google.gson.Gson;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Arrays;
import javax.swing.JButton;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.plugins.PluginDescriptor;

public final class StyleTest
{
    private static int count;
    private static void check(boolean ok, String label)
    {
        if (!ok) throw new AssertionError(label);
        count++;
    }

    private static void artwork()
    {
        List<Integer> requests = new java.util.ArrayList<>();
        ThemeArt.use(new ThemeArt.Source()
        {
            public BufferedImage item(int id) { requests.add(id); return null; }
            public BufferedImage sprite(int id) { requests.add(-id); return null; }
            public java.awt.Font font(boolean bold) { return null; }
            public String name(int id) { return null; }
        });
        for (int tier=1; tier<=7; tier++) ThemeArt.tier(tier);
        check(requests.equals(List.of(9703, -3393, -3394, -3395, -3396, -3397, -3398)),
            "starter blade and six distinct CA swords");
        requests.clear();
        ThemeArt.icon("Bosses","Bosses");
        ThemeArt.icon("Raids","Raids");
        check(requests.equals(List.of(7980,20997)), "KBD heads and Twisted bow");
        ThemeArt.use(null);
        for (int size : new int[]{18,26,30,32,48})
        {
            BufferedImage die = TrackerArt.emblem(size);
            check(die.getRGB(0,0)==0 && die.getRGB(size/2,size/2)!=0,"transparent die outline");
        }
    }

    private static void frame()
    {
        Rectangle initial = new Rectangle(32, 40, 834, 604);
        Dimension min = new Dimension(650, 514);
        check(BookFrame.bounds(initial,min,0,0,-10,20).equals(new Rectangle(22,60,834,604)), "drag title");
        check(BookFrame.bounds(initial,min,-1,-1,400,400).equals(new Rectangle(216,130,650,514)),
            "minimum size and anchored opposite corner");
        check(BookFrame.bounds(initial,min,1,1,50,20).equals(new Rectangle(32,40,884,624)), "expand book");
        TaskBook book = new TaskBook();
        DisplayStyle[] style = {DisplayStyle.DASHBOARD};
        BookFrame frame = new BookFrame(book, () -> style[0]);
        frame.setSize(min);
        frame.doLayout();
        check(frame.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE,0)) != null, "escape binding");
        JButton close = (JButton) frame.getComponent(1);
        check(!book.getBounds().intersects(close.getBounds()) && book.getWidth()==640 && book.getHeight()==480,
            "title controls outside the book");
        BufferedImage image = new BufferedImage(min.width,min.height,BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        frame.paint(graphics);
        int background = image.getRGB(10,13);
        style[0] = DisplayStyle.DIARY;
        frame.paint(graphics);
        check(background != image.getRGB(10,13),"title changes with selected theme");
        graphics.dispose();
    }

    private static void styles()
    {
        TrackerConfig config=new TrackerConfig() {};
        PluginDescriptor plugin = TaskMasterPlugin.class.getAnnotation(PluginDescriptor.class);
        check("task-master".equals(plugin.internalName()), "Hub filename matches the plugin descriptor");
        check("Task Master".equals(plugin.name()), "display name");
        check("gnomework".equals(TrackerConfig.GROUP), "preserve earlier profile keys");
        Set<String> keys=new HashSet<>();
        for (java.lang.reflect.Method method:TrackerConfig.class.getDeclaredMethods())
        {
            ConfigItem meta=method.getAnnotation(ConfigItem.class);
            if (meta!=null) check(keys.add(meta.keyName()),"unique config key");
        }
        check(keys.size()==20,"all controls");
        check(keys.contains("celebrate") && !config.celebrate() && config.tierAlerts(), "optional animation and independent alerts");
        check(keys.contains("publishProgress") && !config.publishCharacters(), "publishing starts disabled");
        check(keys.contains("showCharacter") && config.showCharacter(), "display character requirements by default");
        check(keys.contains("hideCompleted") && !config.hideCompleted(), "include completed by default");
        check(ThemeArt.font(18, false, true).getSize() == 15, "large face measured in device-independent pixels");
        check(keys.containsAll(List.of("autoFill","style","overlay","alerts","blockDanger","capes")),"existing settings retained");
        check(config.sidebarStyle()==DisplayStyle.COLLECTION_LOG && config.overlayStyle()==DisplayStyle.DASHBOARD
            && config.progressionStyle()==DisplayStyle.COLLECTION_LOG, "defaults");
        check(config.style()==PanelStyle.COMPACT && config.overlayMode()==OverlayMode.LATEST && config.opacity()==85,"control defaults");
        check(config.blockDanger() && !config.capes() && !config.autoFill(),"opt in only");
        artwork();
        ThemeArt.use(new PreviewArt());
        frame();
        BufferedImage banner = new BufferedImage(TaskHud.MAX_WIDTH, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D pen = banner.createGraphics();
        for (int tier = 1; tier <= 7; tier++)
        {
            for (boolean large : new boolean[]{false,true})
            {
                Dimension d = TaskHud.promotion(pen, tier, tier == 7, 900, large, 85);
                check(d.width <= banner.getWidth() && d.height <= banner.getHeight(), "announcement bounds");
                check(banner.getRGB(9,9) != 0 && TaskHud.promotion(pen, tier, false, 3600, large, 85) == null,
                    "visible and automatically dismissed");
            }
        }
        pen.dispose();
        Gson gson=new Gson();
        for (int tier=1;tier<=7;tier++)
        {
            Snapshot s=Fixtures.sample(tier);
            Board b=TrackerTest.setup(s);
            TrackerView v=new TrackerView(s,b);
            String save=gson.toJson(b.save);
            String pin=v.active.get(2).goal.id;
            check(TaskHud.choose(v,OverlayMode.PINNED,pin).get(0)==v.active.get(2),"pin follows id");
            check(TaskHud.choose(v,OverlayMode.PINNED,"stale").get(0)==v.active.get(0),"expired pin");
            check(TaskHud.choose(v,OverlayMode.ALL,pin).size()==3,"show all");
            check(TaskHud.choose(v,OverlayMode.LATEST,pin).size()==1,"latest");
            Set<Integer> copy=v.logged;
            s.logged.clear();
            check(!copy.isEmpty() || tier==1,"published view owns an item snapshot");
            for (OverlayMode mode:OverlayMode.values())
            {
                for (boolean large:new boolean[]{false,true})
                {
                    Set<Integer> samples=new HashSet<>();
                    for (DisplayStyle style:DisplayStyle.values())
                    {
                        BufferedImage img=new BufferedImage(TaskHud.MAX_WIDTH,TaskHud.MAX_HEIGHT,BufferedImage.TYPE_INT_ARGB);
                        Graphics2D g=img.createGraphics();
                        Dimension d=TaskHud.paint(g,v,style,mode,pin,large,85);
                        g.dispose();
                        check(d.width<=img.getWidth() && d.height<=img.getHeight(),"fits overlay");
                        check(d.height>0 && d.width>0 && img.getRGB(1,1)!=0,"overlay drawn");
                        samples.add(Arrays.hashCode(img.getRGB(0,0,d.width,d.height,null,0,d.width)));
                    }
                    check(samples.size()==3,"visually distinct overlays");
                }
            }
            check(gson.toJson(b.save).equals(save),"HUD is read-only");
        }
        check(TaskHud.choose(null,OverlayMode.ALL,null).isEmpty(),"no stale tasks after logout");
        System.out.println("Styles passed ("+count+" checks).");
    }
    public static void main(String[] args) throws Exception
    {
        SwingUtilities.invokeAndWait(StyleTest::styles);
    }
}
