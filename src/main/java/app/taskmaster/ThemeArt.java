package app.taskmaster;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Rectangle;
import java.awt.TexturePaint;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.HashMap;

/** Shared painter for the client, overlay and standalone test host. */
final class ThemeArt
{
    interface Source
    {
        BufferedImage item(int id);
        BufferedImage sprite(int id);
        String name(int id);
        Font font(boolean bold);
    }

    private static volatile Source source;
    static void use(Source next) { source = next; }
    private static final Map<String,Integer> PICTURES = pictures();

    private static Map<String,Integer> pictures()
    {
        Map<String,Integer> m = new HashMap<>();
        for (Page p : Page.ALL)
        {
            if (!p.ids.isEmpty()) m.put(p.name,p.ids.iterator().next());
            p.sources.forEach((k,v) -> { if (!v.isEmpty()) m.put(k,v.iterator().next()); });
        }
        String[] clues={"Beginner","Easy","Medium","Hard","Elite","Master"};
        int[] chests={23245,20546,20545,20544,20543,19836};
        for (int i=0;i<clues.length;i++) m.put(clues[i]+" clues",chests[i]);
        m.put("Brutus",33101); m.put("Giant Mole",7416); m.put("Barrows",4716);
        m.put("Wintertodt",20720); m.put("Tempoross",25582); m.put("Scurrius",28798);
        m.put("Sarachnis",23528); m.put("Dagannoth Kings",13492); m.put("Zulrah",12932);
        m.put("Chambers of Xeric",20997); m.put("Theatre of Blood",22486);
        m.put("Tombs of Amascut",25985); m.put("Moons of Peril",29004);
        m.put("Bosses",7980); m.put("Clues",20544); m.put("Minigames",11663);
        m.put("Raids",20997); m.put("Pets",12646); m.put("Jars",12885);
        m.put("Miscellaneous",11849); m.put("Capes",6570);
        m.put("Combat Achievement points",25956); m.put("Combat tasks",25956);
        m.put("Skills at level 99",13280);
        return m;
    }

    static BufferedImage item(int id)
    {
        Source s=source;
        return s==null || id<=0 ? null : s.item(id);
    }

    static String itemName(int id)
    {
        Source s=source;
        String name=s==null ? null : s.name(id);
        return name!=null ? name : LogData.NAMED.getOrDefault(id,"Item "+id);
    }

    static BufferedImage sprite(int id)
    {
        Source s=source;
        return s==null ? null : s.sprite(id);
    }

    // Training shortsword, then the six Combat Achievement sword sprites in order.
    static BufferedImage tier(int tier)
    {
        return tier == 1 ? item(9703) : sprite(3391 + tier);
    }

    static Font font(int size, boolean bold)
    {
        Source s=source;
        Font f=s==null ? null : s.font(bold);
        return f==null ? TrackerArt.font(Math.max(10,size-3),bold) : f.deriveFont((float)size);
    }

    // The game font is drawn for a fixed pixel grid. At larger sizes use a
    // scalable face measured at the actual layout size, never a scaled bitmap.
    static Font font(int size, boolean bold, boolean large)
    {
        return large ? TrackerArt.font(Math.max(13, size - 3), bold) : font(size, bold);
    }

    static BufferedImage icon(Goal g)
    {
        if (g.key.startsWith("item:"))
        {
            try { return item(Integer.parseInt(g.key.substring(5))); }
            catch (NumberFormatException ignored) { return icon(g.category,g.title); }
        }
        Page page=Page.OWNER.get(g.key);
        if (page!=null && "Clues".equals(page.category)) return icon(g.category,page.name+" clues");
        if (page!=null && page.ids.size()==1) return item(page.ids.iterator().next());
        return icon(g.category,g.title);
    }

    static BufferedImage icon(String category,String title)
    {
        if (title==null) title="";
        if (category==null) category="";
        if (title.startsWith("Diaries") || category.equals("Diaries")) return sprite(836);
        if (title.startsWith("Quest") || category.endsWith("quests") || category.equals("Quests")) return sprite(835);
        if (title.equals("Combat level") || category.equals("Combat")) return sprite(774);
        if (title.equals("Total level") || category.equals("Levels")) return sprite(775);
        if (category.equals("Character") && !PICTURES.containsKey(title)) return sprite(2276);
        return item(PICTURES.getOrDefault(title,PICTURES.getOrDefault(category,22711)));
    }

    static void tile(Graphics2D g,int spriteId,int x,int y,int w,int h)
    {
        if (w<=0 || h<=0) return;
        BufferedImage img=sprite(spriteId);
        if (img==null) return;
        Paint before=g.getPaint();
        g.setPaint(new TexturePaint(img,new Rectangle(x,y,img.getWidth(),img.getHeight())));
        g.fillRect(x,y,w,h);
        g.setPaint(before);
    }

    private static void base(Graphics2D g,int x,int y,int w,int h,boolean dark)
    {
        g.setColor(dark ? new Color(0x393027) : new Color(0x4b4034));
        g.fillRect(x,y,w,h);
        tile(g,dark?897:297,x,y,w,h);
        g.setColor(new Color(0x201c17));
        g.drawRect(x,y,w-1,h-1);
    }

    private static void corners(Graphics2D g,int id,int x,int y,int w,int h,int size)
    {
        g.drawImage(sprite(id),x,y,null);
        g.drawImage(sprite(id+1),x+w-size,y,null);
        g.drawImage(sprite(id+2),x,y+h-size,null);
        g.drawImage(sprite(id+3),x+w-size,y+h-size,null);
    }

    static void frame(Graphics2D g,int x,int y,int w,int h)
    {
        Graphics2D c=(Graphics2D)g.create(x,y,w,h);
        base(c,0,0,w,h,false);
        tile(c,820,0,-13,w,32); tile(c,822,0,h-20,w,32);
        tile(c,821,-13,0,32,h); tile(c,823,w-20,0,32,h);
        corners(c,824,0,0,w,h,32);
        c.dispose();
    }

    static void etch(Graphics2D g,int x,int y,int w,int h)
    {
        base(g,x,y,w,h,true);
        tile(g,2835,x,y,w,4); tile(g,2836,x,y+h-4,w,4);
        tile(g,2837,x,y,4,h); tile(g,2838,x+w-4,y,4,h);
        corners(g,3382,x,y,w,h,8);
    }

    static void stone(Graphics2D g,int x,int y,int w,int h,boolean pressed)
    {
        base(g,x,y,w,h,pressed);
        int id=pressed?921:929;
        tile(g,id+4,x,y,9,h); tile(g,id+5,x,y,w,9);
        tile(g,id+6,x+w-9,y,9,h); tile(g,id+7,x,y+h-9,w,9);
        corners(g,id,x,y,w,h,9);
    }

    static void meter(Graphics2D g,int x,int y,int w,int h,double fraction,boolean dark)
    {
        if (w<3 || h<3) return;
        int n=(int)Math.round((w-2)*Math.min(1,Math.max(0,fraction)));
        g.setColor(new Color(0x1a1713)); g.fillRect(x,y,w,h);
        g.setColor(new Color(0x424242)); g.fillRect(x+1,y+1,w-2,h-2);
        g.setColor(new Color(0x509d4b)); g.fillRect(x+1,y+1,n,h-2);
        if (!dark)
        {
            g.drawImage(sprite(3392),x+1,y+1,w-2,h-2,null);
            if (n>0) g.drawImage(sprite(3391),x+1,y+1,n,h-2,null);
        }
    }

    private ThemeArt() {}
}
