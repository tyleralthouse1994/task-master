package app.taskmaster;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

/** Pure rendering shared by the RuneLite overlay and the Windows preview. */
final class TaskHud
{
    static final int MAX_WIDTH=292;
    private static final int FRAME_PAD=22;
    private static final int LARGE_DIARY_ROW=64;
    static final int MAX_HEIGHT=LARGE_DIARY_ROW*Board.SIZE+2*FRAME_PAD;

    static List<TrackerView.Card> choose(TrackerView view,OverlayMode mode,String pinned)
    {
        if (view==null || view.active.isEmpty()) return List.of();
        if (mode==OverlayMode.ALL) return view.active;
        if (mode==OverlayMode.PINNED && pinned!=null)
        {
            for (TrackerView.Card c:view.active) if (c.goal.id.equals(pinned)) return List.of(c);
        }
        return List.of(view.active.get(0));
    }

    static String shortTitle(Goal goal)
    {
        Page source=Page.OWNER.get(goal.key);
        if (source!=null && "Clues".equals(source.category))
            return source.name+" clue "+(goal.amount==1?"unique":"uniques");
        return goal.title;
    }

    private static void text(Graphics2D g,String label,int x,int y,Color color,int max)
    {
        if (g.getFontMetrics().stringWidth(label)>max)
        {
            int end=label.length();
            while (end>0 && g.getFontMetrics().stringWidth(label.substring(0,end)+"...")>max) end--;
            label=label.substring(0,end)+"...";
        }
        SidebarCanvas.label(g,label,x,y,color,g.getFont());
    }

    // Replace the task row briefly, including after the last active task
    // completes. No background timer, extra window or input interception.
    static Dimension promotion(Graphics2D original, int tier, boolean complete, long ms, boolean larger, int opacity)
    {
        if (ms < 0 || ms >= 3600) return null;
        int width = larger ? MAX_WIDTH : 239, height = larger ? 62 : 56;
        Graphics2D g = (Graphics2D)original.create();
        float alpha = Math.min(1f, Math.min(ms / 250f, (3600 - ms) / 550f));
        g.setComposite(AlphaComposite.SrcOver.derive(alpha));
        g.setColor(new Color(25, 25, 25, Math.round(255 * Math.max(10, Math.min(100, opacity)) / 100f)));
        g.fillRoundRect(0, 0, width, height, 8, 8);
        TrackerArt.smooth(g);
        int rise = Math.round(9 * (1 - Math.min(1f, ms / 350f)));
        SidebarCanvas.fitImage(g, ThemeArt.tier(tier), 27, height / 2 + rise, 34);
        SidebarCanvas.label(g, complete ? "All tiers complete" : "Tier advanced", 53, height / 2 - 10,
            TrackerArt.GOLD, ThemeArt.font(larger ? 18 : 16, true, larger));
        SidebarCanvas.label(g, Snapshot.TIERS[tier], 53, height / 2 + 10,
            Color.WHITE, ThemeArt.font(larger ? 20 : 18, true, larger));
        g.setColor(TrackerArt.GOLD);
        g.fillRect(3, height - 3, Math.round((width - 6) * Math.min(1f, ms / 600f)), 2);
        g.dispose();
        return new Dimension(width,height);
    }

    static Dimension paint(Graphics2D original,TrackerView view,DisplayStyle style,OverlayMode mode,
                           String pinned,boolean larger,int opacity)
    {
        List<TrackerView.Card> rows=choose(view,mode,pinned);
        if (rows.isEmpty()) return null;
        Graphics2D g=(Graphics2D)original.create();
        boolean diary=style==DisplayStyle.DIARY, compact=style==DisplayStyle.DASHBOARD;
        int width=larger ? MAX_WIDTH : 239;
        int height=diary ? (larger ? LARGE_DIARY_ROW : 56) : (compact ? 36 : 50)+(larger ? 5 : 0);
        int pad=diary ? FRAME_PAD : 1;
        int total=rows.size()*height+pad*2;
        Graphics2D bg=(Graphics2D)g.create();
        float alpha=Math.max(10,Math.min(100,opacity))/100f;
        if (diary)
        {
            BufferedImage frame=new BufferedImage(width,total,BufferedImage.TYPE_INT_ARGB);
            Graphics2D p=frame.createGraphics();
            ThemeArt.frame(p,0,0,width,total);
            p.dispose();
            bg.setComposite(AlphaComposite.SrcOver.derive(alpha));
            bg.drawImage(frame,0,0,null);
        }
        else
        {
            bg.setColor(new Color(25,25,25,Math.round(alpha*255)));
            bg.fillRect(0,0,width,total);
            if (!compact)
            {
                bg.setColor(new Color(105,101,90,Math.round(alpha*255)));
                bg.drawRect(0,0,width-1,total-1);
            }
        }
        bg.dispose();
        int size=larger?18:16;
        int x=diary?FRAME_PAD:7, start=x+38;
        for (int i=0;i<rows.size();i++)
        {
            TrackerView.Card row=rows.get(i);
            int top=pad+i*height;
            if (i>0)
            {
                g.setColor(new Color(255,255,255,38));
                g.drawLine(x,top,width-x-1,top);
            }
            BufferedImage icon=ThemeArt.icon(row.goal);
            int center=top+(compact ? height : height-14)/2;
            SidebarCanvas.fitImage(g,icon,x+16,center,compact?30:32);
            String count=Catalog.num(row.progress)+" / "+Catalog.num(row.goal.amount);
            g.setFont(ThemeArt.font(size,!compact,larger));
            int right=width-x-4;
            if (diary)
            {
                int offset=larger ? 11 : 9;
                text(g,shortTitle(row.goal),start,center-offset,SidebarCanvas.ORANGE,right-start);
                g.setFont(ThemeArt.font(size,false,larger));
                text(g,row.counter,start,center+offset,Color.WHITE,right-start);
                ThemeArt.meter(g,x,top+height-14,width-2*x,10,row.fraction,false);
            }
            else
            {
                int left=Math.max(start+30,right-g.getFontMetrics().stringWidth(count));
                text(g,shortTitle(row.goal),start,center,Color.WHITE,left-start-6);
                text(g,count,left,center,Color.YELLOW,right-left);
                if (!compact) ThemeArt.meter(g,x,top+height-13,width-2*x,8,row.fraction,false);
            }
        }
        g.dispose();
        return new Dimension(width,total);
    }
    private TaskHud() {}
}
