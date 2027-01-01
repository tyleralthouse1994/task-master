package app.taskmaster;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.Quest;
import net.runelite.api.Skill;
import net.runelite.api.gameval.VarbitID;
import static net.runelite.api.Quest.*;
import static net.runelite.api.Skill.*;

/**
 * Named goals use quest status rather than point rewards, so an unrelated quest
 * can never tick one off. Tiers and combat floors are conservative suggestions.
 * The rules assume unboosted levels and completed prerequisite quests, even
 * where a temporary boost or partial completion would also allow access.
 */
final class QuestRoutes
{
    private static final List<Route> ROUTES = new ArrayList<>();
    private static final Map<String, Route> BY_KEY = new java.util.HashMap<>();
    private static final Quest[] QUESTS = Quest.values();
    private static final Set<Quest> MINIS = EnumSet.noneOf(Quest.class);
    private static final Set<Quest> CHAPTERS = EnumSet.noneOf(Quest.class);
    private static final int[] QP_TARGETS = {0, 10, 50, 100, 200, 300, 0, 0};

    private static final Set<Quest> WILDERNESS = EnumSet.of(FAMILY_CREST, DEVIOUS_MINDS,
        MAGE_ARENA_I, MAGE_ARENA_II, ENTER_THE_ABYSS, CURSE_OF_THE_EMPTY_LORD);

    private QuestRoutes() {}

    // Only unfinished dependencies matter. Someone who has already completed
    // Enter the Abyss can safely continue to Temple of the Eye and Guardians.
    static Set<Quest> blocked(Snapshot s)
    {
        Set<Quest> locked = EnumSet.copyOf(WILDERNESS);
        locked.removeIf(s::done);
        if (locked.isEmpty()) return locked;
        boolean changed;
        do
        {
            changed = false;
            for (Route r : ROUTES)
            {
                if (locked.contains(r.quest)) continue;
                for (Quest q : r.previous)
                {
                    if (locked.contains(q) && !s.done(r.quest))
                    {
                        changed |= locked.add(r.quest);
                        break;
                    }
                }
            }
            if (!s.done(RECIPE_FOR_DISASTER) && CHAPTERS.stream().anyMatch(locked::contains))
                changed |= locked.add(RECIPE_FOR_DISASTER);
        }
        while (changed);
        return locked;
    }

    static boolean capeBlocked(Set<Quest> locked)
    {
        return locked.stream().anyMatch(q -> !MINIS.contains(q));
    }

    static int qpTarget(int tier)
    {
        return QP_TARGETS[tier];
    }

    static int journalTarget(Snapshot s)
    {
        // The game lists Recipe for Disaster once, although the API also
        // exposes every chapter. Do not count the same story twice.
        int target = Math.max(QUESTS.length - CHAPTERS.size(), s.value("quests:max") + MINIS.size());
        if (s.filter != null)
            for (Quest quest : s.filter.blocked)
                if (!CHAPTERS.contains(quest)) target--;
        return target;
    }

    static int journalCount(Snapshot s)
    {
        int regular = 0;
        int mini = 0;
        boolean chapters = true;
        for (Quest quest : QUESTS)
        {
            if (CHAPTERS.contains(quest))
            {
                chapters &= s.done(quest);
            }
            else if (s.done(quest))
            {
                if (MINIS.contains(quest)) mini++;
                else regular++;
            }
        }
        if (!chapters && s.done(RECIPE_FOR_DISASTER)) regular--;
        // A game update may add regular quests before the RuneLite enum
        // catches up. Only count additional completions the journal confirms.
        int liveMax = s.value("quests:max");
        int liveCount = s.value("quests");
        int known = QUESTS.length - CHAPTERS.size() - MINIS.size();
        if (liveMax >= known && liveCount >= 0)
        {
            regular = Math.min(liveCount, regular + liveMax - known);
        }
        return regular + mini;
    }

    static boolean read(Client client, Snapshot s)
    {
        boolean changed = read(client, s, "kudos", VarbitID.VM_KUDOS);
        changed |= read(client, s, "contracts", VarbitID.FARMGUILD_CONTRACT_COUNT);
        changed |= read(client, s, "gnomeFlight", VarbitID.ZEP_MULTI_GNO);
        changed |= read(client, s, "taiBwoFavour", VarbitID.FAVOUR_PERCENTAGE);
        return changed;
    }

    private static boolean read(Client client, Snapshot s, String key, int bit)
    {
        int value = client.getVarbitValue(bit);
        Integer old = s.totals.put(key, value);
        return old == null || old != value;
    }

    static void addCapeQuests(Snapshot s, Set<Quest> needed)
    {
        for (Quest q : QUESTS)
        {
            if (!MINIS.contains(q) && !s.done(q)) needed.add(q);
        }
    }

    private static void link(Snapshot s, Map<Quest, String> needed, Quest quest, String... pages)
    {
        if (s.done(quest) || needed.containsKey(quest)) return;
        for (String name : pages)
        {
            if (LogGoals.needs(s, name))
            {
                needed.put(quest, name);
                return;
            }
        }
    }

    private static Map<Quest, String> prerequisites(Snapshot s)
    {
        Map<Quest, String> result = new EnumMap<>(Quest.class);
        for (Quest q : Milestones.prerequisites(s)) result.put(q, "an unfinished diary");
        // Never remove access to a required target when the QP goal closes.
        // Resolve only unmet page targets, even if a different route earned a slot.
        if (s.logged != null && s.tier < 6)
        {
            link(s, result, THE_IDES_OF_MILK, "Brutus");
            link(s, result, BELOW_ICE_MOUNTAIN, "Camdozaal");
            link(s, result, TOWER_OF_LIFE, "Creature Creation");
            link(s, result, BIG_CHOMPY_BIRD_HUNTING, "Chompy bird hats");
            link(s, result, PANDEMONIUM, "Barracuda Trials", "Shark paint", "Other boat paints",
                "Sea Treasures", "Lost Schematics", "Ocean Encounters");
            link(s, result, SLEEPING_GIANTS, "Giants' Foundry");
            link(s, result, TEMPLE_OF_THE_EYE, "Guardians of the Rift");
            if (s.level(CONSTRUCTION) <= 1) link(s, result, DADDYS_HOME, "Mahogany Homes");
            link(s, result, SHADES_OF_MORTTON, "Shades of Mort'ton");
            link(s, result, VALE_TOTEMS, "Vale Totems");
            link(s, result, IN_AID_OF_THE_MYREQUE, "Temple Trekking");
            link(s, result, CABIN_FEVER, "Trouble Brewing");
            link(s, result, SINS_OF_THE_FATHER, "Hallowed Sepulchre");
            link(s, result, PRIEST_IN_PERIL, "Barrows", "Theatre of Blood", "Grotesque Guardians", "Araxxor");
            link(s, result, CHILDREN_OF_THE_SUN, "Hueycoatl", "Mastering Mixology", "Hunter Guild",
                "Colossal Wyrm Agility");
            link(s, result, DRUIDIC_RITUAL, "Mastering Mixology");
            link(s, result, THE_HEART_OF_DARKNESS, "Amoxliatl");
            link(s, result, BONE_VOYAGE, "Deranged Archaeologist", "Volcanic Mine", "Fossil Island notes");
            link(s, result, TROUBLED_TORTUGANS, "Shellbane Gryphon");
            link(s, result, PERILOUS_MOONS, "Moons of Peril");
            link(s, result, REGICIDE, "Zulrah");
            link(s, result, TROLL_STRONGHOLD, "God Wars Dungeon, excluding Nex", "Nex");
            link(s, result, FALLEN_FROM_GRACE, "The Mad Angel");
            link(s, result, DRAGON_SLAYER_II, "Vorkath");
            link(s, result, SONG_OF_THE_ELVES, "The Gauntlet", "Zalcano");
            link(s, result, SECRETS_OF_THE_NORTH, "Phantom Muspah");
            link(s, result, DESERT_TREASURE_II__THE_FALLEN_EMPIRE, "Desert Treasure II bosses");
            link(s, result, A_KINGDOM_DIVIDED, "Yama");
            link(s, result, THE_FINAL_DAWN, "Doom of Mokhaiotl");
            link(s, result, THE_FROZEN_DOOR, "Nex");
            link(s, result, BENEATH_CURSED_SANDS, "Tombs of Amascut");
            link(s, result, THE_FRACTURED_ARCHIVE, "The Fractured Archive");
            link(s, result, MONKEY_MADNESS_II, "Monkey backpacks", "Demonic gorillas");
            link(s, result, WHILE_GUTHIX_SLEEPS, "Tormented Demons");
        }

        if (s.filter != null) result.keySet().removeAll(s.filter.blocked);

        // Keep the next playable link in long chains available after QP rolls
        // stop. Revisit dependencies only while adding a new prerequisite.
        boolean changed;
        do
        {
            changed = false;
            for (Route route : ROUTES)
            {
                if (!result.containsKey(route.quest)) continue;
                for (Quest q : route.previous)
                {
                    if (!s.done(q)) changed |= result.putIfAbsent(q, result.get(route.quest)) == null;
                }
            }
            if (result.containsKey(RECIPE_FOR_DISASTER))
            {
                for (Quest q : CHAPTERS)
                {
                    if (!s.done(q)) changed |= result.putIfAbsent(q, result.get(RECIPE_FOR_DISASTER)) == null;
                }
            }
        }
        while (changed);
        return result;
    }

    static String prerequisite(Snapshot s, String key)
    {
        Route route = BY_KEY.get(key);
        return route == null ? "" : route.blocker(s);
    }

    static String nextHint(Snapshot s)
    {
        if (onIsland(s)) return "Finish Learning the Ropes on Tutorial Island.";
        Map<Quest, String> required = prerequisites(s);
        String fallback = "";
        for (Route r : ROUTES)
        {
            if (s.filter != null && s.filter.blocked.contains(r.quest)) continue;
            if (s.value("quest:" + r.quest.name()) != 0) continue;
            if (!required.containsKey(r.quest) && (s.tier < r.tier || (s.tier < 6 &&
                (r.mini || s.value("qp") >= qpTarget(s.tier))))) continue;
            String missing = r.blocker(s);
            if (missing.isEmpty()) return r.quest.getName() + ". " + r.detail;
            if (fallback.isEmpty()) fallback = r.quest.getName() + " needs " + missing + ".";
        }
        if (fallback.isEmpty() && journalCount(s) < journalTarget(s) && (s.tier >= 6 || s.value("qp") < qpTarget(s.tier))
            && s.value("quests:max") > s.value("quests"))
        {
            return "Check the quest journal for an unfinished quest.";
        }
        return fallback;
    }

    /** Stable catalogue tiers, even if a prerequisite can be offered early.
     * The Culinaromancer chapter already represents the end of Recipe for Disaster. */
    static List<Goal> allQuests(Snapshot s)
    {
        List<Goal> goals = new ArrayList<>();
        for (Route r : ROUTES)
        {
            if (r.quest == RECIPE_FOR_DISASTER || s.filter != null && s.filter.blocked.contains(r.quest)) continue;
            String key = "quest:" + r.quest.name();
            goals.add(new Goal(key, r.mini ? "Miniquests" : "Quests", r.tier, r.quest.getName(),
                r.detail, key, 1, r.mini ? "miniquest" : "quest"));
        }
        return goals;
    }

    static void offer(Snapshot s, List<Goal> out)
    {
        offer(s, out, false);
    }

    static void offer(Snapshot s, List<Goal> out, boolean exact)
    {
        if (onIsland(s))
        {
            out.add(new Goal("quest:LEARNING_THE_ROPES", "Quests", 1, LEARNING_THE_ROPES.getName(),
                "Finish the Tutorial Island introduction.", "quest:LEARNING_THE_ROPES", 1, "quest"));
            return;
        }
        int qp = s.value("qp");
        int remaining = qpTarget(s.tier) - qp;
        boolean points = qp >= 0 && remaining > 0;
        Map<Quest, String> required = prerequisites(s);
        int choices = 0;
        for (Route r : ROUTES)
        {
            // Auto can pull a prerequisite forward. Sandbox uses the
            // permanent catalogue tier, including the final RFD chapter.
            if (exact && (r.tier != s.tier || r.quest == RECIPE_FOR_DISASTER)) continue;
            if (s.filter != null && s.filter.blocked.contains(r.quest)) continue;
            boolean needed = required.containsKey(r.quest);
            if (s.value("quest:" + r.quest.name()) != 0 ||
                (!needed && (s.tier < r.tier || (!r.mini && !points && s.tier < 6))) ||
                !r.blocker(s).isEmpty())
            {
                continue;
            }
            String key = "quest:" + r.quest.name();
            String detail = needed ? "Helps unlock " + required.get(r.quest) + ". " + r.detail : r.detail;
            out.add(new Goal(key, r.mini ? "Miniquests" : "Quests", Math.min(r.tier, s.tier),
                r.quest.getName(), detail, key, 1, r.mini ? "miniquest" : "quest"));
            if (!r.mini && r.quest != RECIPE_FOR_DISASTER) choices++;
        }
        // Every eligible regular quest or chapter awards at least one QP.
        // Count chapters only once and exclude all zero-QP miniquests.
        if (points && choices > 0)
        {
            int amount = Math.min(remaining, Math.min(choices, 1 + s.tier / 2));
            out.add(new Goal("quest-points", "Quests", s.tier,
                "Earn " + amount + (amount == 1 ? " quest point" : " quest points"),
                "Any unfinished quest that awards points counts.", "qp", amount, "QP"));
        }
    }

    static boolean onIsland(Snapshot s)
    {
        int tutorial = s.value("tutorial");
        return tutorial >= 0 && tutorial < 1000 && s.value("quest:LEARNING_THE_ROPES") == 0
            && s.total < 90 && s.value("qp") <= 0;
    }

    private static final class Route
    {
        final Quest quest;
        final boolean free;
        final int tier;
        final int combat;
        final Quest[] previous;
        final Map<Skill, Integer> levels = new EnumMap<>(Skill.class);
        boolean mini;
        int points;
        String detail = "Finish this quest. Your quest log tracks the remaining steps.";

        Route(Quest quest, boolean free, int tier, int combat, Quest[] previous)
        {
            this.quest = quest;
            this.free = free;
            this.tier = tier;
            this.combat = combat;
            this.previous = previous;
        }

        Route at(Skill skill, int level)
        {
            levels.put(skill, level);
            return this;
        }

        Route qp(int total)
        {
            points = total;
            return this;
        }

        Route hint(String text)
        {
            detail = text;
            return this;
        }

        String blocker(Snapshot s)
        {
            if (!free && !s.members) return "a members world";
            if (s.combat < combat) return "combat level " + combat + " for this route";
            if (points > 0 && s.value("qp") < points) return points + " quest points";
            for (Quest q : previous)
            {
                if (!s.done(q)) return q.getName();
            }
            for (Map.Entry<Skill, Integer> e : levels.entrySet())
            {
                if (s.level(e.getKey()) < e.getValue()) return e.getKey().getName() + " " + e.getValue();
            }
            if (!s.risk && WILDERNESS.contains(quest)) return "Wilderness rolls enabled";
            switch (quest)
            {
                case BONE_VOYAGE:
                    return s.value("kudos") >= 100 ? "" : "100 museum kudos";
                case MONKEY_MADNESS_II:
                    return s.value("gnomeFlight") > 0 ? "" : "the Gnome Stronghold balloon route";
                case MY_ARMS_BIG_ADVENTURE:
                    return s.value("taiBwoFavour") >= 60 ? "" : "60% Tai Bwo Wannai favour";
                case A_NEW_LEAF:
                    return s.value("contracts") > 0 ? "" : "a completed Farming Guild contract";
                case WHILE_GUTHIX_SLEEPS:
                    return s.level(ATTACK) + s.level(STRENGTH) >= 130
                        || s.level(ATTACK) >= 99 || s.level(STRENGTH) >= 99 ? "" : "Warriors' Guild access";
                default:
                    return "";
            }
        }
    }

    private static Route free(Quest quest, int tier, int combat)
    {
        Route r = new Route(quest, true, tier, combat, new Quest[0]);
        ROUTES.add(r);
        return r;
    }

    private static Route member(Quest quest, int tier, int combat, Quest... previous)
    {
        Route r = new Route(quest, false, tier, combat, previous);
        ROUTES.add(r);
        return r;
    }

    private static Route mini(Quest quest, int tier, int combat, Quest... previous)
    {
        Route r = member(quest, tier, combat, previous);
        r.mini = true;
        MINIS.add(quest);
        r.detail = "Complete this entry in the miniquests section of your quest log.";
        return r;
    }

    static
    {
        // Mainland quests. The one-time tutorial has its own gate above.
        free(COOKS_ASSISTANT, 1, 3).hint("Help the cook in the Lumbridge Castle kitchen.");
        free(SHEEP_SHEARER, 1, 3).hint("Bring spun wool to Fred at the farm north of Lumbridge.");
        free(THE_RESTLESS_GHOST, 1, 3).hint("Ask Father Aereck in Lumbridge church about the graveyard.");
        free(RUNE_MYSTERIES, 1, 3).hint("Visit Duke Horacio upstairs in Lumbridge Castle.");
        free(X_MARKS_THE_SPOT, 1, 3).hint("Find Veos at the pub in Lumbridge and follow his clues.");
        free(MISTHALIN_MYSTERY, 1, 3).hint("Investigate the island off Lumbridge Swamp.");
        free(ROMEO__JULIET, 1, 3).hint("Look for Romeo in Varrock Square.");
        free(GOBLIN_DIPLOMACY, 1, 3).hint("Settle the armour dispute north of Falador.");
        free(WITCHS_POTION, 1, 3).hint("Visit Hetty in Rimmington.");
        free(PIRATES_TREASURE, 1, 3).hint("Meet Redbeard Frank in Port Sarim.");
        free(THE_IDES_OF_MILK, 1, 6).hint("Visit Cassius at the pond in Lumbridge.");
        free(MUDFOOTS_BIG_ADVENTURE, 1, 8);
        free(IMP_CATCHER, 1, 6).hint("Take four different beads to Wizard Mizgog.");
        free(DORICS_QUEST, 1, 3).at(MINING, 15).hint("Bring clay, copper and iron ore to Doric.");
        free(ERNEST_THE_CHICKEN, 1, 10).hint("Help Veronica outside Draynor Manor.");
        free(SHIELD_OF_ARRAV, 2, 15).hint("Find a partner from the other gang. Both halves are needed.");
        free(PRINCE_ALI_RESCUE, 2, 15)
            .hint("Help Al Kharid recover its prince from Draynor jail.");
        free(THE_KNIGHTS_SWORD, 2, 20).at(MINING, 10)
            .hint("Help the squire in Falador replace a lost sword.");
        free(BLACK_KNIGHTS_FORTRESS, 2, 20).qp(12)
            .hint("Take on Sir Amik Varze's mission in Falador.");
        free(BELOW_ICE_MOUNTAIN, 2, 20).qp(16)
            .hint("Help Willow open the ruins beneath Ice Mountain.");
        free(DEMON_SLAYER, 2, 24)
            .hint("Recover Silverlight and stop the ritual near Varrock.");
        free(VAMPYRE_SLAYER, 2, 25)
            .hint("Help Morgan with the vampyre in Draynor Manor.");
        free(THE_CORSAIR_CURSE, 2, 30)
            .hint("Investigate the sailors' troubles at Corsair Cove.");
        free(DRAGON_SLAYER_I, 3, 45).qp(32).hint("Finish the Champions' Guild quest and defeat Elvarg.");

        // First members' journeys and trades.
        member(DRUIDIC_RITUAL, 1, 3).hint("Speak to Kaqemeex north of Taverley to unlock Herblore.");
        member(GERTRUDES_CAT, 1, 3).hint("Help Gertrude just west of Varrock find her cat.");
        member(DADDYS_HOME, 1, 3).hint("Help Marlo at the estate agent in Varrock.");
        member(PLAGUE_CITY, 1, 3).hint("Look for Edmond in western East Ardougne.");
        member(MURDER_MYSTERY, 1, 3).hint("Investigate the mansion north of Seers' Village.");
        member(SHEEP_HERDER, 1, 3).hint("Help Councillor Halgrive in East Ardougne.");
        member(HAZEEL_CULT, 1, 8);
        member(MONKS_FRIEND, 1, 10);
        member(OBSERVATORY_QUEST, 1, 10);
        member(DWARF_CANNON, 1, 12)
            .hint("Help the dwarves near the Fishing Guild.");
        member(CLOCK_TOWER, 1, 15);
        member(FISHING_CONTEST, 1, 3).at(FISHING, 10)
            .hint("Win the fishing competition at Hemenster.");
        member(TOWER_OF_LIFE, 1, 3).at(CONSTRUCTION, 10)
            .hint("Investigate the tower south of Ardougne.");
        member(SLEEPING_GIANTS, 1, 3).at(SMITHING, 15)
            .hint("Help Kovac open Giants' Foundry.");
        member(THE_BIRDS_AND_THE_WASPS, 1, 3);
        member(SEA_SLUG, 2, 10).at(FIREMAKING, 30);
        member(TRIBAL_TOTEM, 2, 3).at(THIEVING, 21)
            .hint("Recover a stolen artefact for Kangai Mau.");
        member(THE_WRITINGS_ON_THE_WALL, 2, 3).at(AGILITY, 22).at(THIEVING, 20);
        member(A_RUFF_SITUATION, 2, 20).at(CRAFTING, 15);
        member(A_PORCINE_OF_INTEREST, 2, 25);
        member(DEATH_PLATEAU, 2, 15);
        member(WITCHS_HOUSE, 2, 32)
            .hint("Find the boy's ball in Taverley.");
        member(WATERFALL_QUEST, 2, 20).at(HITPOINTS, 20);
        member(FIGHT_ARENA, 2, 35);
        member(A_SOULS_BANE, 2, 30);
        member(THE_DIG_SITE, 2, 10).at(AGILITY, 10).at(HERBLORE, 10).at(THIEVING, 25)
            .hint("Earn your qualifications at the Dig Site.");
        member(BONE_VOYAGE, 3, 20, THE_DIG_SITE).hint("Visit the museum curator to sail to Fossil Island.");
        member(EAGLES_PEAK, 2, 10).at(HUNTER, 27)
            .hint("Help the keeper at Ardougne Zoo find his colleague.");
        member(GETTING_AHEAD, 2, 20).at(CRAFTING, 30).at(CONSTRUCTION, 26);
        member(THE_HAND_IN_THE_SAND, 3, 10).at(THIEVING, 17).at(CRAFTING, 49);
        member(TEARS_OF_GUTHIX, 3, 20).qp(43).at(FIREMAKING, 49).at(CRAFTING, 20).at(MINING, 20)
            .hint("Visit Juna in the Lumbridge Swamp Caves.");
        member(ENLIGHTENED_JOURNEY, 2, 10).qp(20).at(FIREMAKING, 20).at(FARMING, 30).at(CRAFTING, 36);
        member(ELEMENTAL_WORKSHOP_I, 2, 20).at(MINING, 20).at(SMITHING, 20).at(CRAFTING, 20);
        member(ELEMENTAL_WORKSHOP_II, 2, 20, ELEMENTAL_WORKSHOP_I).at(MAGIC, 20).at(SMITHING, 30);
        member(GRIM_TALES, 5, 65, WITCHS_HOUSE).at(FARMING, 45).at(HERBLORE, 52).at(THIEVING, 58)
            .at(AGILITY, 59).at(WOODCUTTING, 71);

        // Unlocks across Kourend and Varlamore.
        member(CLIENT_OF_KOUREND, 1, 3, X_MARKS_THE_SPOT).hint("Meet Veos at the Port Piscarilius docks.");
        member(THE_ASCENT_OF_ARCEUUS, 2, 20, CLIENT_OF_KOUREND).at(HUNTER, 12);
        member(THE_FORSAKEN_TOWER, 2, 10, CLIENT_OF_KOUREND);
        member(THE_QUEEN_OF_THIEVES, 2, 10, CLIENT_OF_KOUREND).at(THIEVING, 20);
        member(THE_DEPTHS_OF_DESPAIR, 2, 25, CLIENT_OF_KOUREND).at(AGILITY, 18);
        member(TALE_OF_THE_RIGHTEOUS, 2, 25, CLIENT_OF_KOUREND).at(STRENGTH, 16).at(MINING, 10);
        member(A_KINGDOM_DIVIDED, 4, 70, THE_DEPTHS_OF_DESPAIR, THE_QUEEN_OF_THIEVES, THE_ASCENT_OF_ARCEUUS,
            THE_FORSAKEN_TOWER, TALE_OF_THE_RIGHTEOUS).at(AGILITY, 54).at(THIEVING, 52).at(WOODCUTTING, 52)
            .at(HERBLORE, 50).at(MINING, 42).at(CRAFTING, 38).at(MAGIC, 35);
        member(THE_GARDEN_OF_DEATH, 2, 15).at(FARMING, 20);
        member(CHILDREN_OF_THE_SUN, 1, 3).hint("Meet the delegation in Varrock and unlock Varlamore.");
        member(THE_RIBBITING_TALE_OF_A_LILY_PAD_LABOUR_DISPUTE, 1, 10, CHILDREN_OF_THE_SUN).at(WOODCUTTING, 15);
        member(ETHICALLY_ACQUIRED_ANTIQUITIES, 2, 15, CHILDREN_OF_THE_SUN, SHIELD_OF_ARRAV).at(THIEVING, 25);
        member(DEATH_ON_THE_ISLE, 2, 15, CHILDREN_OF_THE_SUN).at(THIEVING, 34).at(AGILITY, 32);
        member(TWILIGHTS_PROMISE, 2, 30, CHILDREN_OF_THE_SUN);
        member(MEAT_AND_GREET, 4, 70, CHILDREN_OF_THE_SUN);
        member(AT_FIRST_LIGHT, 3, 25, CHILDREN_OF_THE_SUN, EAGLES_PEAK).at(HUNTER, 46).at(HERBLORE, 30)
            .at(CONSTRUCTION, 27);
        member(SCRAMBLED, 3, 50, CHILDREN_OF_THE_SUN).at(CONSTRUCTION, 38).at(COOKING, 36).at(SMITHING, 35);
        member(SHADOWS_OF_CUSTODIA, 3, 55, CHILDREN_OF_THE_SUN).at(SLAYER, 54).at(FISHING, 45)
            .at(CONSTRUCTION, 41).at(HUNTER, 36);
        member(PERILOUS_MOONS, 4, 75, TWILIGHTS_PROMISE).at(SLAYER, 48).at(HUNTER, 20).at(FISHING, 20)
            .at(RUNECRAFT, 20).at(CONSTRUCTION, 10)
            .hint("Help the expedition beneath Cam Torum.");
        member(THE_HEART_OF_DARKNESS, 4, 65, TWILIGHTS_PROMISE).at(MINING, 55).at(THIEVING, 48)
            .at(SLAYER, 48).at(AGILITY, 46);
        member(THE_FINAL_DAWN, 5, 85, THE_HEART_OF_DARKNESS, PERILOUS_MOONS).at(THIEVING, 66)
            .at(RUNECRAFT, 52).at(FLETCHING, 52)
            .hint("Complete the Varlamore finale.");

        // Morytania, the Myreque and the sea routes east.
        member(PRIEST_IN_PERIL, 2, 22)
            .hint("Help King Roald reopen the route to Morytania.");
        member(NATURE_SPIRIT, 2, 30, PRIEST_IN_PERIL, THE_RESTLESS_GHOST);
        member(GHOSTS_AHOY, 2, 25, PRIEST_IN_PERIL, THE_RESTLESS_GHOST).at(AGILITY, 25).at(COOKING, 20)
            .hint("Free the ghosts of Port Phasmatys.");
        member(MAKING_HISTORY, 2, 20, PRIEST_IN_PERIL, THE_RESTLESS_GHOST);
        member(A_SHELL_OF_A_FRIEND, 2, 32, PRIEST_IN_PERIL).at(HERBLORE, 16).at(CONSTRUCTION, 15);
        member(ANIMAL_MAGNETISM, 3, 30, PRIEST_IN_PERIL, THE_RESTLESS_GHOST, ERNEST_THE_CHICKEN)
            .at(SLAYER, 18).at(CRAFTING, 19).at(RANGED, 30).at(WOODCUTTING, 35)
            .hint("Help Ava in Draynor Manor build her device.");
        member(CREATURE_OF_FENKENSTRAIN, 2, 35, PRIEST_IN_PERIL, THE_RESTLESS_GHOST)
            .at(CRAFTING, 20).at(THIEVING, 25);
        member(GARDEN_OF_TRANQUILLITY, 3, 35, CREATURE_OF_FENKENSTRAIN).at(FARMING, 25);
        member(RAG_AND_BONE_MAN_I, 2, 25);
        member(RAG_AND_BONE_MAN_II, 3, 55, RAG_AND_BONE_MAN_I, SKIPPY_AND_THE_MOGRES, CREATURE_OF_FENKENSTRAIN)
            .at(SLAYER, 40).at(DEFENCE, 20);
        member(RAG_AND_BONE_MAN_III, 5, 80, RAG_AND_BONE_MAN_II, DRAGON_SLAYER_I, THE_GREAT_BRAIN_ROBBERY,
            DEFENDER_OF_VARROCK, TOWER_OF_LIFE, A_SOULS_BANE).at(SLAYER, 58);
        member(A_NEW_LEAF, 3, 45, PRIEST_IN_PERIL).at(FARMING, 45).at(COOKING, 35).at(HERBLORE, 32);
        member(SHADES_OF_MORTTON, 3, 40, PRIEST_IN_PERIL).at(CRAFTING, 20).at(HERBLORE, 15).at(FIREMAKING, 5);
        member(HAUNTED_MINE, 3, 55, PRIEST_IN_PERIL).at(CRAFTING, 35);
        member(IN_SEARCH_OF_THE_MYREQUE, 3, 45, NATURE_SPIRIT).at(AGILITY, 25);
        member(IN_AID_OF_THE_MYREQUE, 3, 50, IN_SEARCH_OF_THE_MYREQUE).at(AGILITY, 25).at(CRAFTING, 25)
            .at(MINING, 15).at(MAGIC, 7);
        member(DARKNESS_OF_HALLOWVALE, 3, 55, IN_AID_OF_THE_MYREQUE).at(CONSTRUCTION, 5).at(MINING, 20)
            .at(THIEVING, 22).at(AGILITY, 26).at(CRAFTING, 32).at(MAGIC, 33).at(STRENGTH, 40);
        member(A_TASTE_OF_HOPE, 4, 70, DARKNESS_OF_HALLOWVALE).at(CRAFTING, 48).at(AGILITY, 45)
            .at(ATTACK, 40).at(HERBLORE, 40).at(SLAYER, 38);
        member(SINS_OF_THE_FATHER, 5, 85, A_TASTE_OF_HOPE, VAMPYRE_SLAYER).at(WOODCUTTING, 62)
            .at(FLETCHING, 60).at(CRAFTING, 56).at(AGILITY, 52).at(ATTACK, 50).at(SLAYER, 50).at(MAGIC, 49)
            .hint("Continue the Myreque story and gain access to Darkmeyer.");
        member(A_NIGHT_AT_THE_THEATRE, 5, 90, A_TASTE_OF_HOPE).hint("Finish the quest, including a Theatre of Blood run.");
        member(THE_BLOOD_MOON_RISES, 6, 100, A_NIGHT_AT_THE_THEATRE, SINS_OF_THE_FATHER).at(SLAYER, 74)
            .at(WOODCUTTING, 74).at(SMITHING, 72).at(COOKING, 72).at(FLETCHING, 70).at(MINING, 66)
            .at(HUNTER, 65).at(CRAFTING, 64).at(HERBLORE, 64).at(MAGIC, 57)
            .hint("Finish the Myreque finale in Morytania.");
        member(RUM_DEAL, 4, 60, ZOGRE_FLESH_EATERS, PRIEST_IN_PERIL).at(CRAFTING, 42).at(FARMING, 40)
            .at(PRAYER, 47).at(SLAYER, 42).at(FISHING, 50);
        member(CABIN_FEVER, 4, 60, PIRATES_TREASURE, RUM_DEAL).at(AGILITY, 42).at(CRAFTING, 45)
            .at(SMITHING, 50).at(RANGED, 40);
        member(THE_GREAT_BRAIN_ROBBERY, 4, 70, CREATURE_OF_FENKENSTRAIN, CABIN_FEVER,
            RECIPE_FOR_DISASTER__PIRATE_PETE).at(CRAFTING, 16).at(CONSTRUCTION, 30).at(PRAYER, 50);

        // Desert, cat and ancient magic stories.
        member(THE_GOLEM, 2, 15).at(CRAFTING, 20).at(THIEVING, 25);
        member(THE_TOURIST_TRAP, 2, 30).at(FLETCHING, 10).at(SMITHING, 20);
        member(THE_FEUD, 2, 40).at(THIEVING, 30)
            .hint("Investigate Ali Morrisane's missing nephew.");
        member(SHADOW_OF_THE_STORM, 3, 50, THE_GOLEM, DEMON_SLAYER).at(CRAFTING, 30);
        member(SPIRITS_OF_THE_ELID, 3, 45).at(MAGIC, 33).at(RANGED, 37).at(MINING, 37).at(THIEVING, 37);
        member(ENAKHRAS_LAMENT, 3, 45).at(CRAFTING, 50).at(FIREMAKING, 45).at(PRAYER, 43).at(MAGIC, 39);
        member(ICTHLARINS_LITTLE_HELPER, 3, 45, GERTRUDES_CAT);
        member(A_TAIL_OF_TWO_CATS, 3, 45, ICTHLARINS_LITTLE_HELPER);
        member(RATCATCHERS, 3, 45, ICTHLARINS_LITTLE_HELPER, THE_GIANT_DWARF);
        member(CONTACT, 4, 65, PRINCE_ALI_RESCUE, ICTHLARINS_LITTLE_HELPER);
        member(BENEATH_CURSED_SANDS, 5, 80, CONTACT).at(AGILITY, 62).at(CRAFTING, 55).at(FIREMAKING, 55)
            .hint("Finish the desert quest that opens the Tombs of Amascut.");
        member(TEMPLE_OF_THE_EYE, 2, 15, ENTER_THE_ABYSS).at(RUNECRAFT, 10)
            .hint("Help Wizard Persten and unlock Guardians of the Rift.");
        member(TEMPLE_OF_IKOV, 3, 45).at(THIEVING, 42).at(RANGED, 40);
        member(DESERT_TREASURE_I, 4, 70, THE_DIG_SITE, TEMPLE_OF_IKOV, THE_TOURIST_TRAP, TROLL_STRONGHOLD,
            PRIEST_IN_PERIL, WATERFALL_QUEST, PLAGUE_CITY).at(THIEVING, 53).at(MAGIC, 50)
            .at(FIREMAKING, 50).at(SLAYER, 10)
            .hint("Recover the four diamonds and unlock Ancient Magicks.");
        member(DESERT_TREASURE_II__THE_FALLEN_EMPIRE, 6, 105, DESERT_TREASURE_I, SECRETS_OF_THE_NORTH,
            ENAKHRAS_LAMENT, TEMPLE_OF_THE_EYE, THE_GARDEN_OF_DEATH, BELOW_ICE_MOUNTAIN, HIS_FAITHFUL_SERVANTS)
            .at(FIREMAKING, 75).at(MAGIC, 75).at(THIEVING, 70).at(HERBLORE, 62).at(RUNECRAFT, 60)
            .at(CONSTRUCTION, 60)
            .hint("Uncover the secrets of the vault below the desert.");

        // Western provinces, jungle, gnomes and elves.
        member(BIOHAZARD, 2, 12, PLAGUE_CITY);
        member(UNDERGROUND_PASS, 3, 50, BIOHAZARD).at(RANGED, 25);
        member(REGICIDE, 4, 55, UNDERGROUND_PASS).at(AGILITY, 56).at(CRAFTING, 10)
            .hint("Cross the Underground Pass and continue into Tirannwn.");
        member(ROVING_ELVES, 4, 60, REGICIDE, WATERFALL_QUEST).at(AGILITY, 56);
        member(MOURNINGS_END_PART_I, 4, 60, ROVING_ELVES, BIG_CHOMPY_BIRD_HUNTING, SHEEP_HERDER)
            .at(RANGED, 60).at(THIEVING, 50);
        member(MOURNINGS_END_PART_II, 5, 70, MOURNINGS_END_PART_I);
        member(SONG_OF_THE_ELVES, 6, 90, MOURNINGS_END_PART_II, MAKING_HISTORY, DRUIDIC_RITUAL)
            .at(AGILITY, 70).at(CONSTRUCTION, 70).at(FARMING, 70).at(HERBLORE, 70).at(HUNTER, 70)
            .at(MINING, 70).at(SMITHING, 70).at(WOODCUTTING, 70)
            .hint("Finish the elven quest line to unlock Prifddinas.");
        member(JUNGLE_POTION, 2, 25, DRUIDIC_RITUAL).at(HERBLORE, 3);
        member(SHILO_VILLAGE, 3, 50, JUNGLE_POTION).at(CRAFTING, 20).at(AGILITY, 32)
            .hint("Lift the curse on Shilo Village.");
        member(TAI_BWO_WANNAI_TRIO, 3, 40, JUNGLE_POTION).at(AGILITY, 15).at(COOKING, 30).at(FISHING, 5);
        member(ONE_SMALL_FAVOUR, 3, 50, RUNE_MYSTERIES, SHILO_VILLAGE).at(AGILITY, 36)
            .at(CRAFTING, 25).at(HERBLORE, 18).at(SMITHING, 30);
        member(SWAN_SONG, 4, 70, ONE_SMALL_FAVOUR, GARDEN_OF_TRANQUILLITY).qp(100).at(MAGIC, 66)
            .at(COOKING, 62).at(FISHING, 62).at(SMITHING, 45).at(FIREMAKING, 42).at(CRAFTING, 40);
        member(BIG_CHOMPY_BIRD_HUNTING, 2, 30).at(FLETCHING, 5).at(COOKING, 30).at(RANGED, 30);
        member(ZOGRE_FLESH_EATERS, 3, 50, BIG_CHOMPY_BIRD_HUNTING, JUNGLE_POTION)
            .at(SMITHING, 4).at(HERBLORE, 8).at(RANGED, 30);
        member(WATCHTOWER, 3, 45).at(MAGIC, 14).at(THIEVING, 15).at(AGILITY, 25).at(HERBLORE, 14).at(MINING, 40);
        member(TREE_GNOME_VILLAGE, 2, 35);
        member(THE_GRAND_TREE, 3, 40).at(AGILITY, 25)
            .hint("Investigate what is making the Grand Tree ill.");
        member(THE_EYES_OF_GLOUPHRIE, 3, 40, THE_GRAND_TREE).at(CONSTRUCTION, 5).at(MAGIC, 46);
        member(THE_PATH_OF_GLOUPHRIE, 4, 65, THE_EYES_OF_GLOUPHRIE, WATERFALL_QUEST, TREE_GNOME_VILLAGE)
            .at(STRENGTH, 60).at(SLAYER, 56).at(THIEVING, 56).at(RANGED, 47).at(AGILITY, 45);
        member(MONKEY_MADNESS_I, 3, 55, THE_GRAND_TREE, TREE_GNOME_VILLAGE)
            .hint("Find the missing gnomes on Ape Atoll.");
        member(MONKEY_MADNESS_II, 5, 85, ENLIGHTENED_JOURNEY, THE_EYES_OF_GLOUPHRIE,
            RECIPE_FOR_DISASTER__KING_AWOWOGEI, TROLL_STRONGHOLD, WATCHTOWER).at(SLAYER, 69).at(CRAFTING, 70)
            .at(HUNTER, 60).at(AGILITY, 55).at(THIEVING, 55).at(FIREMAKING, 60)
            .hint("Return to King Narnode and stop Glough.");

        // Guilds, fairies, dwarves and goblins.
        member(MERLINS_CRYSTAL, 2, 25);
        member(HOLY_GRAIL, 3, 45, MERLINS_CRYSTAL).at(ATTACK, 20)
            .hint("Help King Arthur find the Grail.");
        member(KINGS_RANSOM, 4, 70, BLACK_KNIGHTS_FORTRESS, HOLY_GRAIL, MURDER_MYSTERY, ONE_SMALL_FAVOUR)
            .at(MAGIC, 45).at(DEFENCE, 65);
        member(LOST_CITY, 3, 40).at(CRAFTING, 31).at(WOODCUTTING, 36)
            .hint("Find the hidden city of Zanaris.");
        member(FAIRYTALE_I__GROWING_PAINS, 3, 55, LOST_CITY, NATURE_SPIRIT)
            .hint("Help the fairy queen recover and earn magic secateurs.");
        member(FAIRYTALE_II__CURE_A_QUEEN, 4, 60, FAIRYTALE_I__GROWING_PAINS)
            .at(THIEVING, 40).at(FARMING, 49).at(HERBLORE, 57);
        member(HEROES_QUEST, 4, 60, SHIELD_OF_ARRAV, LOST_CITY, MERLINS_CRYSTAL, DRAGON_SLAYER_I).qp(55)
            .at(COOKING, 53).at(FISHING, 53).at(HERBLORE, 25).at(MINING, 50)
            .hint("Work with someone from the opposite gang for the Heroes' Guild.");
        member(LEGENDS_QUEST, 5, 75, FAMILY_CREST, HEROES_QUEST, SHILO_VILLAGE, UNDERGROUND_PASS, WATERFALL_QUEST)
            .qp(107).at(AGILITY, 50).at(CRAFTING, 50).at(HERBLORE, 45).at(MAGIC, 56).at(MINING, 52)
            .at(PRAYER, 42).at(SMITHING, 50).at(STRENGTH, 50).at(THIEVING, 50).at(WOODCUTTING, 50)
            .hint("Explore the Kharazi Jungle for the Legends' Guild.");
        member(THE_GIANT_DWARF, 2, 20).at(CRAFTING, 12).at(FIREMAKING, 16).at(MAGIC, 33).at(THIEVING, 14);
        member(FORGETTABLE_TALE, 2, 20, THE_GIANT_DWARF, FISHING_CONTEST).at(COOKING, 22).at(FARMING, 17);
        member(BETWEEN_A_ROCK, 3, 50, DWARF_CANNON, FISHING_CONTEST).at(DEFENCE, 30).at(MINING, 40)
            .at(SMITHING, 50);
        member(THE_LOST_TRIBE, 2, 15, GOBLIN_DIPLOMACY, RUNE_MYSTERIES).at(AGILITY, 13)
            .at(THIEVING, 13).at(MINING, 17)
            .hint("Investigate the damage beneath Lumbridge Castle.");
        member(DEATH_TO_THE_DORGESHUUN, 2, 35, THE_LOST_TRIBE).at(AGILITY, 23).at(THIEVING, 23);
        member(ANOTHER_SLICE_OF_HAM, 3, 40, DEATH_TO_THE_DORGESHUUN, THE_GIANT_DWARF, THE_DIG_SITE)
            .at(ATTACK, 15).at(PRAYER, 25);
        member(LAND_OF_THE_GOBLINS, 4, 55, ANOTHER_SLICE_OF_HAM, FISHING_CONTEST)
            .at(AGILITY, 38).at(FISHING, 40).at(THIEVING, 45).at(HERBLORE, 48);

        // North of the mountains, trolls, Fremennik and the mainland mysteries.
        member(SCORPION_CATCHER, 3, 40, ALFRED_GRIMHANDS_BARCRAWL).at(PRAYER, 31);
        member(HORROR_FROM_THE_DEEP, 3, 50, ALFRED_GRIMHANDS_BARCRAWL).at(AGILITY, 35);
        member(TROLL_STRONGHOLD, 3, 45, DEATH_PLATEAU).at(AGILITY, 15);
        member(TROLL_ROMANCE, 3, 50, TROLL_STRONGHOLD).at(AGILITY, 28);
        member(EADGARS_RUSE, 3, 45, DRUIDIC_RITUAL, TROLL_STRONGHOLD).at(HERBLORE, 31);
        member(MY_ARMS_BIG_ADVENTURE, 3, 55, EADGARS_RUSE, THE_FEUD, JUNGLE_POTION)
            .at(FARMING, 29).at(WOODCUTTING, 10);
        member(COLD_WAR, 3, 25).at(HUNTER, 10).at(AGILITY, 30).at(CRAFTING, 30).at(CONSTRUCTION, 34)
            .at(THIEVING, 15);
        member(MAKING_FRIENDS_WITH_MY_ARM, 5, 75, MY_ARMS_BIG_ADVENTURE, SWAN_SONG, COLD_WAR, ROMEO__JULIET)
            .at(FIREMAKING, 66).at(MINING, 72).at(CONSTRUCTION, 35).at(AGILITY, 68);
        member(MOUNTAIN_DAUGHTER, 2, 35).at(AGILITY, 20);
        member(THE_FREMENNIK_TRIALS, 3, 50)
            .hint("Earn a Fremennik name in Rellekka.");
        member(THE_FREMENNIK_ISLES, 4, 65, THE_FREMENNIK_TRIALS).at(CONSTRUCTION, 20)
            .at(CRAFTING, 46).at(WOODCUTTING, 56);
        member(OLAFS_QUEST, 3, 50, THE_FREMENNIK_TRIALS).at(FIREMAKING, 40).at(WOODCUTTING, 50);
        member(THRONE_OF_MISCELLANIA, 4, 60, HEROES_QUEST, THE_FREMENNIK_TRIALS);
        member(ROYAL_TROUBLE, 4, 65, THRONE_OF_MISCELLANIA).at(AGILITY, 40).at(SLAYER, 40);
        member(LUNAR_DIPLOMACY, 4, 65, THE_FREMENNIK_TRIALS, LOST_CITY, RUNE_MYSTERIES, SHILO_VILLAGE)
            .at(HERBLORE, 5).at(CRAFTING, 61).at(DEFENCE, 40).at(FIREMAKING, 49).at(MAGIC, 65)
            .at(MINING, 60).at(WOODCUTTING, 55)
            .hint("Reach Lunar Isle and unlock the Lunar spellbook.");
        member(DREAM_MENTOR, 5, 85, LUNAR_DIPLOMACY, EADGARS_RUSE);
        member(THE_FREMENNIK_EXILES, 5, 80, THE_FREMENNIK_ISLES, LUNAR_DIPLOMACY, MOUNTAIN_DAUGHTER,
            HEROES_QUEST).at(CRAFTING, 65).at(SLAYER, 60).at(SMITHING, 60).at(FISHING, 60)
            .at(RUNECRAFT, 55).at(MINING, 60)
            .hint("Aid the Fremennik and unlock the Isle of Stone.");
        member(DRAGON_SLAYER_II, 6, 95, LEGENDS_QUEST, DREAM_MENTOR, A_TAIL_OF_TWO_CATS, ANIMAL_MAGNETISM,
            GHOSTS_AHOY, BONE_VOYAGE, CLIENT_OF_KOUREND, BARBARIAN_TRAINING).qp(200).at(MAGIC, 75)
            .at(SMITHING, 70).at(MINING, 68).at(CRAFTING, 62).at(AGILITY, 60).at(THIEVING, 60)
            .at(CONSTRUCTION, 50).at(HITPOINTS, 50)
            .hint("Investigate the dragons and unlock the Myths' Guild.");
        member(WHAT_LIES_BELOW, 3, 40, RUNE_MYSTERIES).at(RUNECRAFT, 35);
        member(RECRUITMENT_DRIVE, 2, 25, BLACK_KNIGHTS_FORTRESS, DRUIDIC_RITUAL);
        member(WANTED, 3, 35, RECRUITMENT_DRIVE, THE_LOST_TRIBE, PRIEST_IN_PERIL, ENTER_THE_ABYSS).qp(32);
        member(THE_SLUG_MENACE, 3, 45, WANTED, SEA_SLUG).at(CRAFTING, 30).at(RUNECRAFT, 30)
            .at(SLAYER, 30).at(THIEVING, 30);
        member(DEFENDER_OF_VARROCK, 4, 70, SHIELD_OF_ARRAV, TEMPLE_OF_IKOV, BELOW_ICE_MOUNTAIN, FAMILY_CREST,
            GARDEN_OF_TRANQUILLITY, WHAT_LIES_BELOW, ROMEO__JULIET, DEMON_SLAYER).at(SMITHING, 55).at(HUNTER, 52);
        member(THE_CURSE_OF_ARRAV, 5, 80, DEFENDER_OF_VARROCK, TROLL_ROMANCE).at(MINING, 64).at(RANGED, 62)
            .at(THIEVING, 62).at(AGILITY, 61).at(STRENGTH, 58).at(SLAYER, 37);
        member(SECRETS_OF_THE_NORTH, 5, 85, MAKING_FRIENDS_WITH_MY_ARM, THE_GENERALS_SHADOW, DESERT_TREASURE_I,
            FIGHT_ARENA, DEVIOUS_MINDS, HAZEEL_CULT).at(AGILITY, 69).at(THIEVING, 64).at(HUNTER, 56);
        member(WHILE_GUTHIX_SLEEPS, 6, 95, DEFENDER_OF_VARROCK, THE_PATH_OF_GLOUPHRIE, FIGHT_ARENA,
            DREAM_MENTOR, THE_HAND_IN_THE_SAND, WANTED, TEMPLE_OF_THE_EYE, TEARS_OF_GUTHIX, NATURE_SPIRIT,
            A_TAIL_OF_TWO_CATS).qp(180).at(THIEVING, 72).at(MAGIC, 67).at(AGILITY, 66).at(FARMING, 65)
            .at(HERBLORE, 65).at(HUNTER, 62).at(FIREMAKING, 49)
            .hint("Pursue Lucien and uncover the Stone of Jas.");

        // The umbrella route opens after the first chapter. The board
        // prevents overlapping dinner goals from producing duplicate draws.
        Quest dinner = RECIPE_FOR_DISASTER__ANOTHER_COOKS_QUEST;
        member(dinner, 1, 3, COOKS_ASSISTANT).at(COOKING, 10);
        member(RECIPE_FOR_DISASTER, 6, 80, dinner, DESERT_TREASURE_I, HORROR_FROM_THE_DEEP)
            .qp(175).at(COOKING, 70).hint("Finish the full Recipe for Disaster quest.");
        member(RECIPE_FOR_DISASTER__MOUNTAIN_DWARF, 2, 20, dinner, FISHING_CONTEST);
        member(RECIPE_FOR_DISASTER__WARTFACE__BENTNOZE, 2, 15, dinner, GOBLIN_DIPLOMACY);
        member(RECIPE_FOR_DISASTER__PIRATE_PETE, 2, 30, dinner).at(COOKING, 31);
        member(RECIPE_FOR_DISASTER__LUMBRIDGE_GUIDE, 3, 35, dinner, BIG_CHOMPY_BIRD_HUNTING, BIOHAZARD,
            DEMON_SLAYER, MURDER_MYSTERY, NATURE_SPIRIT, WITCHS_HOUSE).at(COOKING, 40);
        member(RECIPE_FOR_DISASTER__EVIL_DAVE, 3, 50, dinner, GERTRUDES_CAT, SHADOW_OF_THE_STORM);
        member(RECIPE_FOR_DISASTER__SKRACH_UGLOGWEE, 3, 35, dinner, BIG_CHOMPY_BIRD_HUNTING)
            .at(COOKING, 41).at(FIREMAKING, 20);
        member(RECIPE_FOR_DISASTER__SIR_AMIK_VARZE, 5, 75, dinner, LEGENDS_QUEST).qp(107);
        member(RECIPE_FOR_DISASTER__KING_AWOWOGEI, 4, 60, dinner, MONKEY_MADNESS_I).at(COOKING, 70).at(AGILITY, 48);
        member(RECIPE_FOR_DISASTER__CULINAROMANCER, 5, 80, dinner, RECIPE_FOR_DISASTER__MOUNTAIN_DWARF,
            RECIPE_FOR_DISASTER__WARTFACE__BENTNOZE, RECIPE_FOR_DISASTER__PIRATE_PETE,
            RECIPE_FOR_DISASTER__LUMBRIDGE_GUIDE, RECIPE_FOR_DISASTER__EVIL_DAVE,
            RECIPE_FOR_DISASTER__SKRACH_UGLOGWEE, RECIPE_FOR_DISASTER__SIR_AMIK_VARZE,
            RECIPE_FOR_DISASTER__KING_AWOWOGEI, DESERT_TREASURE_I, HORROR_FROM_THE_DEEP).qp(175);

        // Explicit risk gates apply to these six Wilderness routes.
        member(FAMILY_CREST, 3, 55).at(MINING,40).at(SMITHING,40).at(CRAFTING,40).at(MAGIC,59)
            .hint("Recover the crest. Includes a Wilderness objective.");
        member(DEVIOUS_MINDS, 4, 65, WANTED, ENTER_THE_ABYSS, TROLL_STRONGHOLD, DORICS_QUEST)
            .at(SMITHING,65).at(RUNECRAFT,50).at(FLETCHING,50).hint("Complete the quest. Includes a trip to the Abyss.");
        mini(ENTER_THE_ABYSS, 2, 18, RUNE_MYSTERIES).hint("Meet the Mage of Zamorak in the Wilderness.");
        mini(CURSE_OF_THE_EMPTY_LORD, 4, 58, THE_RESTLESS_GHOST, DESERT_TREASURE_I)
            .at(THIEVING,53).at(PRAYER,31).hint("Finish the ghostly robes story. Some routes involve Wilderness risk.");
        mini(MAGE_ARENA_I, 3, 55).at(MAGIC,60).hint("Finish the first Mage Arena miniquest in the Wilderness.");
        mini(MAGE_ARENA_II, 5, 85, MAGE_ARENA_I).at(MAGIC,75)
            .hint("Finish the second Mage Arena miniquest in the Wilderness.");

        // Sailing and miniquests.
        member(PANDEMONIUM, 1, 3).hint("Start in Port Sarim to unlock Sailing.");
        member(PRYING_TIMES, 2, 15, PANDEMONIUM, THE_KNIGHTS_SWORD).at(SMITHING, 30).at(SAILING, 12)
            .hint("Keep one port task slot free for this quest.");
        member(CURRENT_AFFAIRS, 2, 10, PANDEMONIUM).at(SAILING, 22).at(FISHING, 10);
        member(CRAB_QUEST, 3, 25, PANDEMONIUM).at(SAILING, 40).at(FISHING, 30);
        member(TROUBLED_TORTUGANS, 4, 70, PANDEMONIUM).at(SLAYER, 51).at(CONSTRUCTION, 48)
            .at(SAILING, 45).at(HUNTER, 45).at(WOODCUTTING, 40).at(CRAFTING, 34);
        member(THE_RED_REEF, 4, 70, TROUBLED_TORTUGANS).at(SAILING, 52).at(SMITHING, 48);
        member(FALLEN_FROM_GRACE, 5, 80, PANDEMONIUM).at(SAILING, 62).at(CRAFTING, 60)
            .at(RUNECRAFT, 47).at(MINING, 53);
        member(THE_GRAVEYARD, 5, 85, THE_FREMENNIK_EXILES, OLAFS_QUEST, PANDEMONIUM)
            .at(SAILING, 65).at(AGILITY, 65).at(WOODCUTTING, 56).at(FLETCHING, 54)
            .hint("Finish the sea voyage in the Fremennik quest line.");
        mini(ALFRED_GRIMHANDS_BARCRAWL, 2, 20);
        mini(SKIPPY_AND_THE_MOGRES, 2, 10).at(COOKING, 20);
        mini(VALE_TOTEMS, 2, 10, CHILDREN_OF_THE_SUN).at(FLETCHING, 20)
            .hint("Investigate the ents near Auburnvale with Ranulph.");
        mini(BEAR_YOUR_SOUL, 1, 15);
        mini(THE_ENCHANTED_KEY, 3, 30, MAKING_HISTORY);
        mini(FAMILY_PEST, 4, 55, FAMILY_CREST);
        mini(BARBARIAN_TRAINING, 4, 70, TAI_BWO_WANNAI_TRIO).at(AGILITY, 15).at(CRAFTING, 11)
            .at(FARMING, 15).at(FIREMAKING, 35).at(FISHING, 55).at(HERBLORE, 4).at(SMITHING, 5).at(STRENGTH, 35)
            .hint("Finish Otto's training at Baxtorian Falls.");
        mini(HIS_FAITHFUL_SERVANTS, 4, 70, PRIEST_IN_PERIL)
            .hint("Help the Strange Old Man at the Barrows.");
        mini(LAIR_OF_TARN_RAZORLOR, 4, 60, HAUNTED_MINE).at(SLAYER, 40);
        mini(THE_GENERALS_SHADOW, 4, 70, CURSE_OF_THE_EMPTY_LORD, DESERT_TREASURE_I, FIGHT_ARENA);
        mini(IN_SEARCH_OF_KNOWLEDGE, 4, 70);
        mini(HOPESPEARS_WILL, 4, 75, THE_RESTLESS_GHOST, LAND_OF_THE_GOBLINS, DESERT_TREASURE_I,
            FAIRYTALE_II__CURE_A_QUEEN).at(PRAYER, 50);
        mini(INTO_THE_TOMBS, 5, 90, BENEATH_CURSED_SANDS)
            .hint("Finish the miniquest at the Tombs of Amascut.");
        mini(THE_FROZEN_DOOR, 5, 95, DESERT_TREASURE_I).at(AGILITY, 70).at(RANGED, 70)
            .at(STRENGTH, 70).at(HITPOINTS, 70).hint("Unseal the door in God Wars Dungeon to unlock Nex.");
        mini(THE_FRACTURED_ARCHIVE, 6, 110, WHILE_GUTHIX_SLEEPS)
            .hint("Complete the miniquest tied to the Fractured Archive raid.");

        // New RuneLite entries participate in the journal from their first release.
        // Until a tailored route is added, defer unknown entries to Master.
        Set<Quest> known = EnumSet.of(LEARNING_THE_ROPES);
        for (Route r : ROUTES) known.add(r.quest);
        for (Quest quest : QUESTS)
        {
            if (quest.name().startsWith("RECIPE_FOR_DISASTER__")) CHAPTERS.add(quest);
            if (!known.contains(quest)) member(quest, 6, 3);
        }
        for (Route r : ROUTES) BY_KEY.put("quest:" + r.quest.name(), r);
    }
}
