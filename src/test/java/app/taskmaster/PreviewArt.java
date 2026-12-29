package app.taskmaster;

import java.awt.Font;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import javax.imageio.ImageIO;

/** Standalone preview only. Uses local resources when present, never requests a network asset. */
final class PreviewArt implements ThemeArt.Source
{
    private final Properties names=new Properties();
    private final Map<String,BufferedImage> images=new HashMap<>();
    private final Font regular=loadFont("rs"),bold=loadFont("rb");

    PreviewArt()
    {
        try (InputStream stream=file("names.properties"))
        {
            if (stream!=null) names.load(new java.io.InputStreamReader(stream,java.nio.charset.StandardCharsets.UTF_8));
        }
        catch (java.io.IOException ex) { throw new IllegalStateException(ex); }
    }

    private static InputStream file(String name)
    {
        return PreviewArt.class.getResourceAsStream("offline/"+name);
    }

    private static Font loadFont(String name)
    {
        try (InputStream stream=file(name+".ttf"))
        {
            return stream==null ? null : Font.createFont(Font.TRUETYPE_FONT,stream);
        }
        catch (Exception e) { return null; }
    }

    private BufferedImage load(String name)
    {
        if (!images.containsKey(name))
        {
            try (InputStream in=file(name+".png"))
            {
                images.put(name,in==null ? null : ImageIO.read(in));
            }
            catch (java.io.IOException ex) { images.put(name,null); }
        }
        return images.get(name);
    }

    @Override public BufferedImage item(int id) { return load("items/"+id); }
    @Override public BufferedImage sprite(int id) { return load("sprites/"+id); }
    @Override public String name(int id) { return names.getProperty(Integer.toString(id)); }
    @Override public Font font(boolean heavy) { return heavy ? bold : regular; }
}
