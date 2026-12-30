package app.taskmaster;

import java.net.URI;
import java.util.Set;
import net.runelite.api.Quest;

/** Check destinations without opening a browser or contacting an external service. */
public final class WikiTest
{
    private static int checks;
    private static void check(boolean ok, String label)
    {
        if (!ok) throw new AssertionError(label);
        checks++;
    }

    private static void destination(String url)
    {
        URI uri = URI.create(url);
        check("https".equals(uri.getScheme()) && "oldschool.runescape.wiki".equals(uri.getAuthority())
            && uri.getPath().startsWith("/w/") && !uri.getPath().endsWith("/Collection_log"), url);
    }

    public static void main(String[] args)
    {
        for (int id : LogData.ALL) destination(Wiki.itemUrl(id));
        for (Page page : Page.ALL)
        {
            destination(Wiki.pageUrl(page, null));
            check(Wiki.forKey(page.key).equals(Wiki.pageUrl(page, null)), "Grouped page target " + page.name);
            for (String source : page.sources.keySet())
                destination(Wiki.forKey(page.sourceKey(source)));
        }
        for (Quest quest : Quest.values())
        {
            String url = Wiki.forKey("quest:" + quest.name());
            destination(url);
            if (quest.getName().endsWith("Wartface & Bentnoze"))
                check(url.endsWith("/Freeing_the_Goblin_generals"), "recipe subquest");
        }
        for (int i = 1; i <= 7; i++)
            for (Goal g : Catalog.offers(Fixtures.sample(i)))
            {
                destination(Wiki.forKey(g.key));
                destination(Wiki.forKey(g.id));
            }
        for (String k : Set.of("kc:cox-cm","kc:tob","kc:tob-hard","kc:toa","kc:toa-expert","kc:archive","kc:lms"))
        {
            destination(Wiki.forKey(k));
            check(Wiki.forKey(k).equals(Wiki.forKey("cape-" + k.substring(3))), "cape history");
        }
        check(Wiki.forKey("diary:falador:easy:done").endsWith("Falador_Diary#Easy"), "specific diary");
        check(Wiki.forKey("diary:lumbridge:medium").endsWith("Lumbridge_%26_Draynor_Diary#Medium"), "encoded ampersand");
        check(Wiki.forKey("ca:task:0").endsWith("/Noxious_Foe"), "Exact CA title");
        check(Wiki.forKey("ca:task:28").endsWith("/Defence%3F_What_Defence%3F"), "CA punctuation");
        check(Wiki.forKey("ca:task:garbage").endsWith("Combat_Achievements"), "Unknown CA fallback");
        check(Wiki.forKey("ca:points").endsWith("Combat_Achievements"), "CA points");
        check(Wiki.forKey("level:AGILITY:66").endsWith("/Agility"), "skill history");
        check(Wiki.forKey("item:13576").endsWith("Special:Lookup?type=item&id=13576"), "item by ID");
        check(Wiki.forKey("log:Bosses:God Wars Dungeon, excluding Nex/Kree'arra").endsWith("Kree%27arra"),
            "boss task goes to individual source");
        for (String invalid : Set.of("https://example.com", "quest:junk", "level:/bad", "item:-1",
            "diary:varrock:hard?token", "item:3?player", "item:99999999"))
            check(!Wiki.forKey(invalid).contains("example.com") && !Wiki.forKey(invalid).contains("?"), "untrusted key");
        System.out.println("Wiki destinations passed (" + checks + " checks).");
    }
}
