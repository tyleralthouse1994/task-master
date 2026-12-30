package app.taskmaster;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import net.runelite.api.Quest;
import net.runelite.api.Skill;
import net.runelite.client.util.LinkBrowser;

/** Opens only the official OSRS Wiki, only on a player's click. Resolve
 * destinations from known game keys, never from account data or chat. */
final class Wiki
{
    private static final String ROOT = "https://oldschool.runescape.wiki/w/";
    private static final Map<String, String> DIARIES = Map.ofEntries(
        Map.entry("lumbridge", "Lumbridge & Draynor"), Map.entry("varrock", "Varrock"),
        Map.entry("falador", "Falador"), Map.entry("ardougne", "Ardougne"),
        Map.entry("kandarin", "Kandarin"), Map.entry("desert", "Desert"),
        Map.entry("karamja", "Karamja"), Map.entry("kourend", "Kourend & Kebos"),
        Map.entry("morytania", "Morytania"), Map.entry("fremennik", "Fremennik"),
        Map.entry("western", "Western Provinces"), Map.entry("wilderness", "Wilderness"));
    private static final Map<String, String> ACTIVITIES = Map.ofEntries(
        Map.entry("God Wars Dungeon, excluding Nex", "God Wars Dungeon"),
        Map.entry("Desert Treasure II bosses", "Desert Treasure II - The Fallen Empire"),
        Map.entry("Wilderness trio and variants", "Wilderness bosses"),
        Map.entry("Callisto and Artio", "Callisto"), Map.entry("Venenatis and Spindel", "Venenatis"),
        Map.entry("Vet'ion and Calvar'ion", "Vet'ion"),
        Map.entry("Hueycoatl", "The Hueycoatl"), Map.entry("Fight Caves", "TzHaar Fight Cave"),
        Map.entry("The Inferno", "Inferno"), Map.entry("Nightmare and Phosani's Nightmare", "The Nightmare"),
        Map.entry("Last Man Standing shop", "Last Man Standing"),
        Map.entry("Stronghold fragments", "Skull sceptre"), Map.entry("Defenders through rune", "Defender"),
        Map.entry("Dark totem pieces", "Dark totem"), Map.entry("Other boat paints", "Boat paint"),
        Map.entry("Champion scrolls", "Champion's scroll"), Map.entry("Camdozaal", "Ruins of Camdozaal"),
        Map.entry("Chompy bird hats", "Chompy bird hunting"),
        Map.entry("Fossil Island notes", "Fossil island note"), Map.entry("Ancient pages", "My notes"),
        Map.entry("Monkey backpacks", "Monkey (item)"), Map.entry("Aerial Fishing", "Aerial fishing"),
        Map.entry("Hunter Guild", "Hunters' Guild"), Map.entry("Demonic gorillas", "Demonic gorilla"),
        Map.entry("Colossal Wyrm Agility", "Colossal Wyrm Agility Course"),
        Map.entry("Tormented Demons", "Tormented Demon"), Map.entry("Sailing Miscellaneous", "Sailing"),
        Map.entry("Shayzien Armour", "Shayzien armour"), Map.entry("Elder Chaos Druids", "Elder Chaos druid"),
        Map.entry("Pets", "Pet"), Map.entry("Jars", "Jar"));
    private Wiki() {}

    static void open(Goal goal) { LinkBrowser.browse(forKey(goal.key)); }
    static void history(Board.Finish finish) { LinkBrowser.browse(forKey(finish.id)); }
    static void skill(String name) { LinkBrowser.browse(article(name)); }
    static void character(String title) { LinkBrowser.browse(characterUrl(title)); }
    static void item(int id) { LinkBrowser.browse(itemUrl(id)); }
    static void page(Page page, String source) { LinkBrowser.browse(pageUrl(page, source)); }

    private static String article(String title)
    {
        return ROOT + URLEncoder.encode(title.replace(' ', '_'), StandardCharsets.UTF_8).replace("%2F", "/");
    }

    static String itemUrl(int id)
    {
        // RuneLite's Wiki plugin uses this same ID lookup, so similarly named
        // drops resolve even before the item name and artwork have loaded.
        return LogData.ALL.contains(id) ? ROOT + "Special:Lookup?type=item&id=" + id : article("Collection log");
    }

    static String pageUrl(Page page, String source)
    {
        if (page.category.equals("Clues"))
            return article("Clue scroll (" + page.name.toLowerCase(Locale.ROOT) + ")");
        if (page.category.equals("Miscellaneous") && page.ids.size() == 1)
            return itemUrl(page.ids.iterator().next());
        String name = page.sources.size() > 1 && source != null && page.sources.containsKey(source)
            ? source : page.name;
        return article(ACTIVITIES.getOrDefault(name, name));
    }

    static String characterUrl(String title)
    {
        switch (title)
        {
            case "Total level": case "Combat level": case "Quest points": return article(title);
            case "Skills at level 99": return article("Skills");
            case "Combat Achievement points": return article("Combat Achievements");
            case "Quests and miniquests": return article("Quests");
            default: return article("Achievement Diary");
        }
    }

    static String forKey(String key)
    {
        if (key == null) return article("Collection log");
        Page page = Page.OWNER.get(key);
        if (page != null)
        {
            for (String name : page.sources.keySet())
                if (key.equals(page.sourceKey(name))) return pageUrl(page, name);
            return pageUrl(page, null);
        }
        if (key.startsWith("log:"))
            for (Page group : Page.ALL)
                if (key.equals(group.key)) return pageUrl(group, null);
        String[] parts = key.split(":", 4);
        if (parts.length >= 2)
        {
            switch (parts[0])
            {
                case "item":
                    try { return itemUrl(Integer.parseInt(parts[1])); }
                    catch (NumberFormatException invalid) { return article("Collection log"); }
                case "level":
                    for (Skill skill : Snapshot.SKILLS)
                        if (skill.name().equals(parts[1])) return article(skill.getName());
                    return article("Skills");
                case "quest":
                    for (Quest quest : Quest.values())
                        if (quest.name().equals(parts[1])) return questUrl(quest);
                    return article("Quests");
                case "diary":
                    String region = DIARIES.get(parts[1]);
                    if (region == null) return article("Achievement Diary");
                    String suffix = "";
                    if (parts.length >= 3 && parts[2].matches("easy|medium|hard|elite"))
                        suffix = "#" + Character.toUpperCase(parts[2].charAt(0)) + parts[2].substring(1);
                    return article(region + " Diary") + suffix;
            }
        }
        switch (parts[0])
        {
            case "total": return article("Total level");
            case "combat": return article("Combat level");
            case "ca": return article(CombatAchievements.article(key));
            case "qp": case "quest-points": return article("Quest points");
        }
        switch (key)
        {
            case "kc:cox-cm": case "cape-cox-cm": return article("Chambers of Xeric/Challenge Mode");
            case "kc:tob": case "cape-tob": case "kc:tob-hard": case "cape-tob-hard": return article("Theatre of Blood");
            case "kc:toa": case "cape-toa": case "kc:toa-expert": case "cape-toa-expert": return article("Tombs of Amascut");
            case "kc:archive": case "cape-archive": return article("The Fractured Archive");
            case "kc:lms": case "cape-lms": return article("Last Man Standing");
            default: return article("Collection log");
        }
    }

    private static String questUrl(Quest quest)
    {
        if (quest == Quest.LEARNING_THE_ROPES) return article("Tutorial Island");
        // The game journal shortens the names of four subquests.
        switch (quest.getName())
        {
            case "Recipe for Disaster - Evil Dave": return article("Recipe for Disaster/Freeing Evil Dave");
            case "Recipe for Disaster - King Awowogei": return article("Recipe for Disaster/Freeing King Awowogei");
            case "Recipe for Disaster - Mountain Dwarf": return article("Recipe for Disaster/Freeing the Mountain Dwarf");
            case "Recipe for Disaster - Wartface & Bentnoze": return article("Recipe for Disaster/Freeing the Goblin generals");
            default: return article(quest.getName());
        }
    }
}
