package app.taskmaster;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.plaf.basic.BasicButtonUI;

final class TrackerArt
{
    static final Color INK = new Color(0x1a1c20);
    static final Color SURFACE = new Color(0x25282e);
    static final Color BORDER = new Color(0x383c43);
    static final Color GOLD = new Color(0xffaa45);
    static final Color PAPER = new Color(0xf5f6f8);
    static final Color ASH = new Color(0xc3c7cf);
    static final Color MINT = new Color(0x92e2a2);
    static final Color FAINT = new Color(0xa4acb8);
    static final Color TRACK = new Color(0x41464f);
    static final Color[] RANKS = {ASH, new Color(0xc6d6bc), MINT, new Color(0x80ccfc),
        GOLD, new Color(0xcab3ff), new Color(0xffd56a), new Color(0xff8880)};

    static Font font(int size, boolean bold)
    {
        return new Font(Font.SANS_SERIF, bold ? Font.BOLD : Font.PLAIN, size);
    }

    static Font face(int size) { return font(size, true); }

    static void smooth(Graphics2D g)
    {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }

    static Color accent(String category)
    {
        switch (category)
        {
            case "Bosses": case "Combat tasks": return new Color(0xff8976);
            case "Raids": return new Color(0xf5a5dc);
            case "Pets": case "Jars": case "Miscellaneous": case "Minigames": return new Color(0xbbabff);
            case "Levels": case "Combat": return MINT;
            case "Diaries": case "Clues": return new Color(0x85cfff);
            default: return GOLD;
        }
    }

    static JButton button(String text)
    {
        JButton b = new JButton(text);
        b.setUI(new BasicButtonUI());
        b.setFocusPainted(true);
        b.setOpaque(true);
        b.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        b.setFont(font(12, true));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBackground(GOLD);
        b.setForeground(INK);
        return b;
    }

    static void star(Graphics2D g, int x, int y, int r, Color color)
    {
        g.setColor(color);
        int a = Math.max(1, r / 3);
        g.fillPolygon(new int[]{x, x+a, x+r, x+a, x, x-a, x-r, x-a},
            new int[]{y-r, y-a, y, y+a, y+r, y+a, y, y-a}, 8);
    }

    // An original rolled quest scroll with a green check. Draw at integer
    // boundaries so the small toolbar icon retains its outline on dark themes.
    static BufferedImage emblem(int size)
    {
        String[] pixels = {
            "   ###########    ",
            "  #LLLLLLLWWLL#   ",
            " #LWWWWWWWLLLGS#  ",
            " #GGGGGGGGG#S#S#  ",
            "  #SGGGGGGG#S##   ",
            "   #LWWWWWLG#     ",
            "   #LSDDDWLG#  ## ",
            "   #LWWWWWLG# #vg#",
            "   #LSDWL##G##vgg#",
            "   #LWWL#vg##vgg# ",
            "   #LWL#vvgSvgg#  ",
            "   #LLLG#vgggg#   ",
            "  #######G#gg#    ",
            " #LWWWWWW#G##     ",
            " #GLLLLLG#SG#     ",
            " #SGGGGGS#GS#     ",
            "  #SSSSSSSS#      ",
            "   ########       "
        };
        int[] colors = {0, 0xff211913, 0xff805022, 0xffcf903e, 0xffffcc67, 0xffffe6a6,
            0xff896534, 0xffb2ff85, 0xff49c864};
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < size; y++)
        {
            String row = pixels[(2*y + 1) * pixels.length / (2*size)];
            for (int x = 0; x < size; x++)
            {
                char c = row.charAt((2*x + 1) * pixels.length / (2*size));
                img.setRGB(x, y, colors[" #SGLWDvg".indexOf(c)]);
            }
        }
        return img;
    }

    static void symbol(Graphics2D original, int x, int y, int size, String category)
    {
        Graphics2D g = (Graphics2D) original.create();
        g.translate(x, y);
        g.scale(size/24.0, size/24.0);
        smooth(g);
        g.setColor(accent(category));
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (category)
        {
            case "Combat tasks": case "Bosses":
                for (int i = 0; i < 2; i++)
                {
                    g.fillPolygon(new int[]{2,7,16,13,3},new int[]{2,3,13,16,7},5);
                    g.drawLine(13,18,18,13);
                    g.drawLine(16,16,21,21);
                    g.translate(24, 0); g.scale(-1,1);
                }
                break;
            case "Levels": case "Combat":
                g.fillPolygon(new int[]{12,22,16,16,8,8,2},new int[]{1,11,11,17,17,11,11},7);
                g.drawLine(8,21,16,21);
                break;
            case "Quests": case "Miniquests": case "Diaries": case "Clues":
                g.drawRoundRect(5,3,14,18,3,3);
                g.drawLine(9,8,15,8); g.drawLine(9,12,14,12); g.drawLine(9,16,12,16);
                break;
            case "Raids":
                g.fillPolygon(new int[]{2,2,6,6,10,10,14,14,18,18,22,22},new int[]{21,4,4,8,8,3,3,8,8,4,4,21},12);
                g.setColor(INK); g.fillRoundRect(9,13,6,9,6,6);
                break;
            case "Pets": case "Jars": case "Miscellaneous": case "Minigames":
                g.drawPolygon(new int[]{2,7,17,22,12},new int[]{9,3,3,9,21},5);
                g.drawLine(3,9,21,9); g.drawLine(8,9,12,20); g.drawLine(16,9,12,20);
                break;
            default: star(g,12,12,11,GOLD);
        }
        g.dispose();
    }

    private TrackerArt() {}
}
