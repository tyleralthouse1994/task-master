package app.taskmaster;

import java.awt.Font;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.SwingUtilities;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.ui.FontManager;
import net.runelite.client.util.AsyncBufferedImage;

/** Resolve sprites only through the client's cache. Never query game state on Swing's thread. */
final class ClientArt implements ThemeArt.Source
{
    private final ItemManager items;
    private final SpriteManager sprites;
    private final ClientThread thread;
    private final Runnable redraw;
    private final Map<Integer,BufferedImage> icons=new ConcurrentHashMap<>();
    private final Map<Integer,BufferedImage> textures=new ConcurrentHashMap<>();
    private final Map<Integer,String> names=new ConcurrentHashMap<>();
    private final Set<Integer> requested=ConcurrentHashMap.newKeySet();
    private final AtomicBoolean queued=new AtomicBoolean();
    private volatile boolean disposed;

    ClientArt(ItemManager items, SpriteManager sprites, ClientThread thread, Runnable redraw)
    {
        this.items=items;
        this.sprites=sprites;
        this.thread=thread;
        this.redraw=redraw;
    }

    private void refresh()
    {
        if (!disposed && queued.compareAndSet(false,true))
        {
            SwingUtilities.invokeLater(() ->
            {
                queued.set(false);
                if (!disposed) redraw.run();
            });
        }
    }

    @Override public BufferedImage item(int id)
    {
        if (!disposed && requested.add(id))
        {
            thread.invokeLater(() ->
            {
                if (disposed) return;
                String name=items.getItemComposition(id).getName();
                if (name!=null) names.put(id,name);
                AsyncBufferedImage img=items.getImage(id);
                icons.put(id,img);
                img.onLoaded(this::refresh);
            });
        }
        return icons.get(id);
    }

    @Override public BufferedImage sprite(int id)
    {
        if (!disposed && requested.add(-id))
        {
            sprites.getSpriteAsync(id,0,img ->
            {
                if (!disposed && img!=null)
                {
                    textures.put(id,img);
                    refresh();
                }
            });
        }
        return textures.get(id);
    }

    @Override public String name(int id)
    {
        item(id);
        return names.get(id);
    }

    @Override public Font font(boolean bold)
    {
        return bold ? FontManager.getRunescapeBoldFont() : FontManager.getRunescapeFont();
    }

    void dispose()
    {
        disposed=true;
        icons.clear();
        textures.clear();
        names.clear();
        requested.clear();
    }
}
