package app.taskmaster;

import java.util.*;
import net.runelite.api.Quest;
import net.runelite.api.Skill;

/** Draw only from unsatisfied page targets. Assignment progress uses the raw
 * page delta, never changes to the allocation of previously logged items. */
final class LogGoals
{
    static int quota(String page, int have, int size, int remaining, int tier)
    {
        if (have < 0 || size <= have || remaining <= 0) return 0;
        if (page.equals("Elite") || page.equals("Master")) return 1;
        int cap = page.equals("Beginner") || tier >= 6 ? 3 : 5;
        int number = 4 * have < size ? 5 : 2 * have < size ? 4 :
            4 * have < 3 * size ? 3 : 10 * have < 9 * size ? 2 : 1;
        return Math.min(Math.min(cap, number), Math.min(remaining, size - have));
    }

    static int count(Set<Integer> logged, Set<Integer> ids)
    {
        if (logged == null || ids == null) return -1;
        int n = 0;
        for (int id : ids) if (logged.contains(id)) n++;
        return n;
    }

    static Set<Integer> pool(Snapshot s, String key)
    {
        return s.filter == null ? Page.pool(key, s.risk) : s.filter.pool(key);
    }

    static int value(Snapshot s, String key) { return count(s.logged, pool(s, key)); }

    static boolean needs(Snapshot s, String pageName)
    {
        if (s.logged == null) return false;
        Progress progress = s.ranks[s.tier];
        Page.Allocation a = progress == null ? new Page.Allocation(s.logged, s.tier, s.filter) : progress.allocation;
        for (Page p : a.opportunities)
            if (p.name.equals(pageName) || p.sources.containsKey(pageName)) return true;
        return false;
    }

    static void offer(Snapshot s, List<Goal> out)
    {
        offer(s, out, false);
    }

    static void offer(Snapshot s, List<Goal> out, boolean exact)
    {
        if (s.logged == null) return;
        Progress progress = s.ranks[s.tier];
        Page.Allocation a = progress == null ? new Page.Allocation(s.logged, s.tier, s.filter) : progress.allocation;
        for (Page p : Page.ALL)
        {
            boolean optional = s.tier == 3 && p.category.equals("Pets") && count(s.logged, p.ids) == 0;
            if (!optional && !a.opportunities.contains(p)) continue;
            if (exact && !optional)
            {
                // Only the increment belongs to this tier. For example,
                // Barrows 21–25 is Master, but the first chest is Easy.
                int previous = s.tier == 1 ? 0 : s.ranks[s.tier - 1].allocation.target(p);
                int credit = a.credit.getOrDefault(p, 0);
                if (credit < previous || credit >= a.target(p)) continue;
            }
            for (Map.Entry<String, Set<Integer>> source : p.sources.entrySet())
            {
                String src = source.getKey();
                Set<Integer> ids = pool(s, p.sourceKey(src));
                int have = count(s.logged, ids);
                if (have >= ids.size() || !access(s, p, src)) continue;
                if (s.tier == 7 && ids.stream().noneMatch(i -> a.ids(p).contains(i) && !s.logged.contains(i))) continue;
                int left = a.target(p) - a.credit.getOrDefault(p,0);
                String key = p.sourceKey(src);
                String title = p.sources.size() > 1 ? src : p.name;
                String detail = "Get 1 new unique. Choose any missing eligible reward.";
                int n = 1;
                String unit = "unique";
                switch (p.category)
                {
                    case "Clues":
                        n = quota(src, have, ids.size(), left, s.tier);
                        unit = n > 1 ? "uniques" : "unique";
                        title = n + " new " + src + " clue " + unit;
                        detail = "Fill new slots on this clue page. " + have + " of " + ids.size()
                            + " eligible slots logged at the roll.";
                        if (!s.risk && Set.of("Hard", "Elite", "Master").contains(src))
                            detail += " Skip any clue step that requires entering the Wilderness.";
                        break;
                    case "Bosses":
                        detail = "Get 1 new unique from this boss. Pets and jars count separately.";
                        break;
                    case "Raids":
                        detail = "Get 1 new unique in normal or higher difficulty. Pets and completion capes are separate.";
                        break;
                    case "Minigames":
                        if (src.equals("Last Man Standing")) detail = "Unlock 1 new point-shop reward. Win capes are separate.";
                        break;
                    case "Pets": case "Jars":
                        unit = p.category.equals("Pets") ? "pet" : "jar";
                        title = "Get 1 new " + unit;
                        detail = (optional ? "Optional in Medium. " : "") + "Choose any " + unit + " missing from your Collection Log.";
                        break;
                    case "Miscellaneous":
                        if (ids.size() == 1)
                        {
                            title = "Get " + title;
                            detail = "Unlock this specific Collection Log slot.";
                            unit = "slot";
                        }
                        else if (p.name.equals("Mining gloves") || p.name.equals("Stronghold fragments")
                            || p.name.equals("Dark totem pieces") || p.name.equals("Defenders through rune"))
                        {
                            int id = ids.stream().filter(i -> !s.logged.contains(i)).findFirst().get();
                            String name = LogData.NAMED.get(id);
                            if (name == null && id >= 8844 && id <= 8850)
                                name = new String[]{"Bronze","Iron","Steel","Black","Mithril","Adamant","Rune"}[id - 8844] + " defender";
                            if (name != null)
                            {
                                key = "item:" + id;
                                title = "Get " + name;
                                detail = "Unlock this slot in " + p.name + ".";
                                unit = "slot";
                            }
                        }
                        break;
                    default: break;
                }
                if (n > 0) out.add(new Goal(key, p.category, s.tier, title, detail, key, n, unit));
            }
        }
    }

    private static boolean access(Snapshot s, Page p, String src)
    {
        if (!s.members && !Set.of("Beginner", "Brutus", "Obor", "Bryophyta", "Right skull half",
            "Stronghold fragments", "Giant key", "Mossy key", "Camdozaal", "Castle Wars").contains(src)) return false;
        if (!s.members && src.equals("Brutus") && s.logged.contains(33101)) return false;
        if (p.category.equals("Bosses") || p.category.equals("Raids"))
            return Encounters.unlocked(s, LogData.ENCOUNTERS.get(src));
        switch (src)
        {
            case "Mark of grace": case "Graceful outfit": return true;
            case "Prospector outfit": case "Coal bag": case "Gem bag": return s.level(Skill.MINING) >= 30;
            case "Camdozaal": return s.done(Quest.BELOW_ICE_MOUNTAIN);
            case "Creature Creation": return s.done(Quest.TOWER_OF_LIFE);
            case "Chompy bird hats": return s.done(Quest.BIG_CHOMPY_BIRD_HUNTING);
            case "Defenders through rune": case "Dragon defender":
                return (s.level(Skill.ATTACK) + s.level(Skill.STRENGTH) >= 130 || s.level(Skill.ATTACK) == 99
                    || s.level(Skill.STRENGTH) == 99) && (!src.equals("Dragon defender") || s.logged.contains(8850));
            case "Barracuda Trials": return s.done(Quest.PANDEMONIUM) && s.level(Skill.SAILING) >= 30;
            case "Shark paint": case "Other boat paints": case "Lost Schematics": case "Ocean Encounters":
            case "Sea Treasures": case "Sailing Miscellaneous": return s.done(Quest.PANDEMONIUM);
            case "Fishing Trawler": return s.level(Skill.FISHING) >= 15;
            case "Giants' Foundry": return s.done(Quest.SLEEPING_GIANTS);
            case "Gnome Restaurant": return s.level(Skill.COOKING) >= 29;
            case "Guardians of the Rift": return s.done(Quest.TEMPLE_OF_THE_EYE);
            case "Hallowed Sepulchre": return s.done(Quest.SINS_OF_THE_FATHER) && s.level(Skill.AGILITY) >= 52;
            case "Last Man Standing": return s.total >= 750;
            case "Magic Training Arena": return s.level(Skill.MAGIC) >= 33;
            case "Mahogany Homes": return s.done(Quest.DADDYS_HOME) || s.level(Skill.CONSTRUCTION) > 1;
            case "Mastering Mixology": return s.level(Skill.HERBLORE) >= 60 && s.done(Quest.CHILDREN_OF_THE_SUN);
            case "Pest Control": return s.combat >= 40;
            case "Rogues' Den": return s.level(Skill.THIEVING) >= 50 && s.level(Skill.AGILITY) >= 50;
            case "Shades of Mort'ton": return s.done(Quest.SHADES_OF_MORTTON);
            case "Soul Wars": return s.combat >= 40 && s.total >= 500;
            case "Temple Trekking": return s.done(Quest.IN_AID_OF_THE_MYREQUE);
            case "Tithe Farm": return s.level(Skill.FARMING) >= 34;
            case "Trouble Brewing": return s.done(Quest.CABIN_FEVER) && s.level(Skill.COOKING) >= 40;
            case "Vale Totems": return s.done(Quest.VALE_TOTEMS) && s.level(Skill.FLETCHING) >= 20;
            case "Volcanic Mine": return s.done(Quest.BONE_VOYAGE) && s.level(Skill.MINING) >= 50;
            case "Aerial Fishing": return s.level(Skill.FISHING) >= 43 && s.level(Skill.HUNTER) >= 35;
            case "Hunter Guild": return s.done(Quest.CHILDREN_OF_THE_SUN) && s.level(Skill.HUNTER) >= 46;
            case "Colossal Wyrm Agility": return s.done(Quest.CHILDREN_OF_THE_SUN) && s.level(Skill.AGILITY) >= 50;
            case "Tormented Demons": return s.done(Quest.WHILE_GUTHIX_SLEEPS);
            case "Demonic gorillas": case "Monkey backpacks": return s.done(Quest.MONKEY_MADNESS_II);
            case "Fossil Island notes": return s.done(Quest.BONE_VOYAGE);
            case "Elven signet": case "Crystal grail": case "Enhanced crystal teleport seed": return s.done(Quest.SONG_OF_THE_ELVES);
            case "Pharaoh's sceptre": return s.level(Skill.THIEVING) >= 21;
            default: return true;
        }
    }
}
