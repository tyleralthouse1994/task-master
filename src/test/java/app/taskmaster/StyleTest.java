package app.taskmaster;

import com.google.gson.Gson;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Arrays;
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
        check(keys.size()==17,"all controls");
        check(keys.contains("hideCompleted") && !config.hideCompleted(), "include completed by default");
        check(ThemeArt.font(18, false, true).getSize() == 15, "large face measured in device-independent pixels");
        check(keys.containsAll(List.of("autoFill","style","overlay","alerts","blockDanger","capes")),"existing settings retained");
        check(config.sidebarStyle()==DisplayStyle.COLLECTION_LOG && config.overlayStyle()==DisplayStyle.DASHBOARD
            && config.progressionStyle()==DisplayStyle.COLLECTION_LOG, "defaults");
        check(config.style()==PanelStyle.COMPACT && config.overlayMode()==OverlayMode.LATEST && config.opacity()==85,"control defaults");
        check(config.blockDanger() && !config.capes() && !config.autoFill(),"opt in only");
        ThemeArt.use(new PreviewArt());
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
