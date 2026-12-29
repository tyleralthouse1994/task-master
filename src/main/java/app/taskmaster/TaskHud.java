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
    static final int MAX_HEIGHT=72*Board.SIZE+14;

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
        g.setColor(Color.BLACK);
        g.drawString(label,x+1,y+1);
        g.setColor(color);
        g.drawString(label,x,y);
    }

    static Dimension paint(Graphics2D original,TrackerView view,DisplayStyle style,OverlayMode mode,
                           String pinned,boolean larger,int opacity)
    {
        List<TrackerView.Card> rows=choose(view,mode,pinned);
        if (rows.isEmpty()) return null;
        Graphics2D g=(Graphics2D)original.create();
        boolean diary=style==DisplayStyle.DIARY, compact=style==DisplayStyle.DASHBOARD;
        int width=larger ? MAX_WIDTH : 239;
        int height=(diary ? 66 : compact ? 35 : 50)+(larger ? 6 : 0);
        int pad=diary ? 7 : 1;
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
        int size=larger?19:16;
        int x=diary?11:6, start=x+40;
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
            int line=top+(compact?height/2:diary?21:18);
            if (icon!=null) g.drawImage(icon,x+(36-icon.getWidth())/2,line-icon.getHeight()/2,null);
            String count=Catalog.num(row.progress)+" / "+Catalog.num(row.goal.amount);
            g.setFont(ThemeArt.font(size,!compact));
            int right=width-x-4;
            if (diary)
            {
                text(g,shortTitle(row.goal),start,line-1,new Color(0xff981f),right-start);
                g.setFont(ThemeArt.font(size,false));
                text(g,row.counter,start,line+size,Color.WHITE,right-start);
                ThemeArt.meter(g,x,top+height-18,width-2*x,12,row.fraction,false);
            }
            else
            {
                int left=right-g.getFontMetrics().stringWidth(count);
                text(g,shortTitle(row.goal),start,line+5,Color.WHITE,left-start-6);
                text(g,count,left,line+5,Color.YELLOW,right-left);
                if (!compact) ThemeArt.meter(g,x,top+height-13,width-2*x,8,row.fraction,false);
            }
        }
        g.dispose();
        return new Dimension(width,total);
    }
    private TaskHud() {}
}
