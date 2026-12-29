package app.taskmaster;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.Quest;
import net.runelite.api.Skill;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.gameval.DBTableID.SlayerArea;
import net.runelite.api.gameval.DBTableID.SlayerTask;
import net.runelite.api.gameval.DBTableID.SlayerTask.Row;
import net.runelite.api.gameval.DBTableID.SlayerTaskSublist;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

/** Access checks and personal receipt readers. Encounters never add kill-count,
 * activity, or clue completion goals to the task pool. */
final class Encounters
{
    private static final int MESSAGE_ONLY = -1;
    private static final Map<String, Entry> ENTRIES = new LinkedHashMap<>();

    private static final class Entry
    {
        final String key, alias;
        final int varp;
        final Predicate<Snapshot> gate;

        Entry(String id, String title, int varp, Predicate<Snapshot> gate)
        {
            this.key = (varp == MESSAGE_ONLY ? "chat:" : "kc:") + id;
            this.alias = clean(title);
            this.varp = varp;
            this.gate = gate;
        }
    }

    private static final Pattern MARKUP = Pattern.compile("<[^<>]{1,100}>|@[a-zA-Z0-9_=:-]{1,32}@");
    private static final Pattern SPACES = Pattern.compile("\\s+");
    private static final String TOTAL = "([0-9]{1,10}|[0-9]{1,3}(?:,[0-9]{3}){1,3})";
    private static final Pattern COUNT = Pattern.compile(
        "^your (.+?) is: *" + TOTAL + "(?:[.!]|$)");
    private static final Pattern SUFFIX = Pattern.compile(" (?:kill |success |completion |harvest |lap )?count$");
    private static final Pattern MODE = Pattern.compile(
        "^(chambers of xeric|tombs of amascut|theatre of blood)(?:[: ]+| - )[(]?(normal|story|entry|hard|challenge|expert) mode[)]?$");
    private static final Pattern CLUE = Pattern.compile(
        "^you have completed " + TOTAL + " (beginner|easy|medium|hard|elite|master) treasure trails?[.!]?$");
    private static final Pattern HUNTER = Pattern.compile(
        "^you have completed " + TOTAL + " rumours? for the hunter guild[.!]?$");
    private static final Pattern RIFT = Pattern.compile("^amount of rifts you have closed: *" + TOTAL + "[.!]?$");
    private static final Pattern FLOOR = Pattern.compile(
        "^you have completed floor ([1-5]) of the hallowed sepulchre! total completions: *" + TOTAL + "[.!]?$");

    private static void encounter(String id, String title, int varp,
        Predicate<Snapshot> gate)
    {
        ENTRIES.put(id, new Entry(id, title, varp, gate));
    }

    private static void slayer(String id, String title, int varp, int slayer,
        int monsterRow, int bossRow, int location)
    {
        encounter(id, title, varp,
            s -> s.members && s.level(Skill.SLAYER) >= slayer &&
                (monsterRow != Row.SLAYER_TARGET_GARGOYLES || s.done(Quest.PRIEST_IN_PERIL)) &&
                (monsterRow != Row.SLAYER_TARGET_ARAXYTES || s.done(Quest.PRIEST_IN_PERIL)) &&
                (monsterRow != Row.SLAYER_TARGET_CAVEKRAKEN || s.level(Skill.MAGIC) >= 50) &&
                (s.value("slayerRow") == monsterRow || s.value("slayerRow") == bossRow
                    || (monsterRow == Row.SLAYER_TARGET_ARAXYTES && s.value("slayerRow") == Row.SLAYER_TARGET_SPIDERS)) &&
                (s.value("slayerArea") <= 0 || s.value("slayerArea") == location) &&
                (monsterRow != Row.SLAYER_TARGET_GARGOYLES || s.value("roof") == 1));
    }

    static
    {
        Predicate<Snapshot> members = s -> s.members;
        Predicate<Snapshot> varlamore = s -> s.members && s.done(Quest.CHILDREN_OF_THE_SUN);
        Predicate<Snapshot> elves = s -> s.members && s.done(Quest.SONG_OF_THE_ELVES);
        Predicate<Snapshot> desert = s -> s.members && s.done(Quest.DESERT_TREASURE_II__THE_FALLEN_EMPIRE);
        Predicate<Snapshot> gwd = s -> s.members
            && (s.level(Skill.STRENGTH) >= 60 || s.level(Skill.AGILITY) >= 60);

        // These three bosses and beginner clues are available on free worlds too.
        encounter("brutus", "Brutus", VarPlayerID.TOTAL_COWBOSS_KILLS, s -> s.done(Quest.THE_IDES_OF_MILK));
        encounter("obor", "Obor", VarPlayerID.TOTAL_HILLGIANT_BOSS_KILLS, s -> true);
        encounter("bryophyta", "Bryophyta", VarPlayerID.TOTAL_BRYOPHYTA_KILLS, s -> true);
        encounter("scurrius", "Scurrius", VarPlayerID.TOTAL_RAT_BOSS_KILLS, members);
        encounter("mole", "Giant Mole", VarPlayerID.TOTAL_MOLE_KILLS, members);
        encounter("sarachnis", "Sarachnis", VarPlayerID.TOTAL_SARACHNIS_KILLS, members);
        encounter("hespori", "Hespori", VarPlayerID.TOTAL_HESPORI_KILLS,
            s -> s.members && s.level(Skill.FARMING) >= 65);
        encounter("titans", "Royal Titans", VarPlayerID.TOTAL_ROYAL_TITAN_KILLS, members);
        encounter("amoxliatl", "Amoxliatl", VarPlayerID.TOTAL_AMOXLIATL_KILLS,
            s -> s.members && s.done(Quest.THE_HEART_OF_DARKNESS));
        encounter("huey", "The Hueycoatl", VarPlayerID.TOTAL_HUEY_KILLS, varlamore);
        encounter("rex", "Dagannoth Rex", VarPlayerID.TOTAL_REX_KILLS, members);
        encounter("prime", "Dagannoth Prime", VarPlayerID.TOTAL_PRIME_KILLS, members);
        encounter("supreme", "Dagannoth Supreme", VarPlayerID.TOTAL_SUPREME_KILLS, members);
        encounter("kq", "Kalphite Queen", VarPlayerID.TOTAL_KALPHITE_KILLS, members);
        encounter("jad", "TzTok-Jad", VarPlayerID.TOTAL_JAD_KILLS, members);
        encounter("zulrah", "Zulrah", VarPlayerID.TOTAL_SNAKEBOSS_KILLS,
            s -> s.members && (s.done(Quest.REGICIDE) || s.value("regicide") >= 10));
        encounter("vorkath", "Vorkath", VarPlayerID.TOTAL_VORKATH_KILLS,
            s -> s.members && s.done(Quest.DRAGON_SLAYER_II));
        encounter("muspah", "Phantom Muspah", VarPlayerID.TOTAL_MUSPAH_KILLS,
            s -> s.members && s.done(Quest.SECRETS_OF_THE_NORTH));

        encounter("bandos", "General Graardor", VarPlayerID.TOTAL_BANDOS_KILLS,
            gwd.and(s -> s.level(Skill.STRENGTH) >= 70));
        encounter("zamorak", "K'ril Tsutsaroth", VarPlayerID.TOTAL_ZAMORAK_KILLS,
            gwd.and(s -> s.level(Skill.HITPOINTS) >= 70));
        encounter("saradomin", "Commander Zilyana", VarPlayerID.TOTAL_SARADOMIN_KILLS,
            gwd.and(s -> s.level(Skill.AGILITY) >= 70));
        encounter("armadyl", "Kree'arra", VarPlayerID.TOTAL_ARMADYL_KILLS,
            gwd.and(s -> s.level(Skill.RANGED) >= 70));
        encounter("nex", "Nex", VarPlayerID.TOTAL_NEX_KILLS,
            s -> s.members && s.done(Quest.THE_FROZEN_DOOR));
        encounter("duke", "Duke Sucellus", VarPlayerID.TOTAL_DUKE_SUCELLUS_KILLS, desert);
        encounter("vardorvis", "Vardorvis", VarPlayerID.TOTAL_VARDORVIS_KILLS, desert);
        encounter("leviathan", "The Leviathan", VarPlayerID.TOTAL_LEVIATHAN_KILLS, desert);
        encounter("whisperer", "The Whisperer", VarPlayerID.TOTAL_WHISPERER_KILLS, desert);
        encounter("corp", "Corporeal Beast", VarPlayerID.TOTAL_CORP_KILLS, members);
        encounter("nightmare", "The Nightmare", VarPlayerID.TOTAL_NIGHTMARE_KILLS,
            s -> s.members && s.done(Quest.PRIEST_IN_PERIL));
        encounter("phosani", "Phosani's Nightmare", VarPlayerID.TOTAL_NIGHTMARE_CHALLENGE_KILLS,
            s -> s.members && s.done(Quest.PRIEST_IN_PERIL) && s.value("kc:nightmare") > 0);
        encounter("yama", "Yama", VarPlayerID.TOTAL_YAMA_KILLS,
            s -> s.members && s.done(Quest.A_KINGDOM_DIVIDED));
        encounter("sol", "Sol Heredit", VarPlayerID.TOTAL_SOL_KILLS, varlamore);
        encounter("zuk", "TzKal-Zuk", VarPlayerID.TOTAL_ZUK_KILLS,
            s -> s.members && s.value("kc:jad") > 0);

        encounter("crab", "Gemstone Crab", VarPlayerID.TOTAL_GEMSTONE_CRAB_KILLS, varlamore);
        encounter("deranged", "Deranged Archaeologist", VarPlayerID.TOTAL_DERANGEDARCHAEOLOGIST_KILLS,
            s -> s.members && s.done(Quest.BONE_VOYAGE));
        encounter("skotizo", "Skotizo", VarPlayerID.TOTAL_CATA_BOSS_KILLS, members);
        encounter("mimic", "The Mimic", VarPlayerID.TOTAL_MIMIC_KILLS, members);
        encounter("maggot", "Maggot King", VarPlayerID.TOTAL_MAGGOT_KING_KILLS,
            s -> s.members && s.done(Quest.THE_BLOOD_MOON_RISES));
        encounter("angel", "Mad Angel", VarPlayerID.TOTAL_MAD_ANGEL_KILLS,
            s -> s.members && s.done(Quest.FALLEN_FROM_GRACE));
        encounter("demonic", "Demonic Brutus", VarPlayerID.TOTAL_COWBOSS_HARDMODE_KILLS,
            desert.and(s -> s.done(Quest.THE_IDES_OF_MILK)));
        Predicate<Snapshot> dawn = s -> s.members && s.done(Quest.THE_FINAL_DAWN);
        encounter("doom", "Doom of Mokhaiotl", VarPlayerID.DOM_LEVEL_1_COMPLETIONS, dawn);
        int[] delves = {VarPlayerID.DOM_LEVEL_2_COMPLETIONS, VarPlayerID.DOM_LEVEL_3_COMPLETIONS,
            VarPlayerID.DOM_LEVEL_4_COMPLETIONS, VarPlayerID.DOM_LEVEL_5_COMPLETIONS,
            VarPlayerID.DOM_LEVEL_6_COMPLETIONS, VarPlayerID.DOM_LEVEL_7_COMPLETIONS,
            VarPlayerID.DOM_LEVEL_8_COMPLETIONS, VarPlayerID.DOM_LEVEL_8_PLUS_COMPLETIONS};
        for (int i = 0; i < delves.length; i++)
        {
            String label = i == 7 ? "Deep delve" : "Delve " + (i + 2);
            String previous = i == 0 ? "kc:doom" : "kc:doom-" + (i + 1);
            encounter("doom-" + (i + 2), "Doom • " + label, delves[i],
                dawn.and(s -> s.value(previous) > 0));
        }
        String[] awakened = {"Duke Sucellus", "The Leviathan", "The Whisperer", "Vardorvis"};
        String[] names = {"duke", "leviathan", "whisperer", "vardorvis"};
        int[] totals = {VarPlayerID.TOTAL_DUKE_SUCELLUS_AWAKENED_KILLS, VarPlayerID.TOTAL_LEVIATHAN_AWAKENED_KILLS,
            VarPlayerID.TOTAL_WHISPERER_AWAKENED_KILLS, VarPlayerID.TOTAL_VARDORVIS_AWAKENED_KILLS};
        for (int i = 0; i < awakened.length; i++)
        {
            String base = names[i];
            encounter(base + "-awakened", awakened[i] + " (Awakened)", totals[i],
                desert.and(s -> s.value("kc:" + base) > 0));
        }
        Predicate<Snapshot> moons = s -> s.members && s.done(Quest.PERILOUS_MOONS);
        encounter("moon-blue", "Blue Moon", VarPlayerID.PMOON_BLUE_KILLS, moons);
        encounter("moon-blood", "Blood Moon", VarPlayerID.PMOON_BLOOD_KILLS, moons);
        encounter("moon-eclipse", "Eclipse Moon", VarPlayerID.PMOON_ECLIPSE_KILLS, moons);

        Predicate<Snapshot> wild = s -> s.members && s.risk;
        encounter("kbd", "King Black Dragon", VarPlayerID.TOTAL_KBD_KILLS, wild);
        encounter("chaos-ele", "Chaos Elemental", VarPlayerID.TOTAL_CHAOSELE_KILLS, wild);
        encounter("crazy", "Crazy archaeologist", VarPlayerID.TOTAL_CRAZYARCHAEOLOGIST_KILLS, wild);
        encounter("fanatic", "Chaos Fanatic", VarPlayerID.TOTAL_CHAOSFANATIC_KILLS, wild);
        encounter("scorpia", "Scorpia", VarPlayerID.TOTAL_SCORPIA_KILLS, wild);
        encounter("calvarion", "Calvar'ion", VarPlayerID.TOTAL_CALVARION_KILLS, wild);
        encounter("spindel", "Spindel", VarPlayerID.TOTAL_SPINDEL_KILLS, wild);
        encounter("artio", "Artio", VarPlayerID.TOTAL_ARTIO_KILLS, wild);
        encounter("vetion", "Vet'ion", VarPlayerID.TOTAL_VETION_KILLS, wild);
        encounter("venenatis", "Venenatis", VarPlayerID.TOTAL_VENENATIS_KILLS, wild);
        encounter("callisto", "Callisto", VarPlayerID.TOTAL_CALLISTO_KILLS, wild);
        encounter("gryphon", "Shellbane gryphon", VarPlayerID.TOTAL_GRYPHON_BOSS_KILLS,
            s -> s.members && s.done(Quest.TROUBLED_TORTUGANS) && s.level(Skill.SLAYER) >= 51
                && (s.value("slayerRow") == Row.SLAYER_TARGET_GRYPHONS || s.value("slayerRow") == Row.SLAYER_TASK_GRYPHONBOSS)
                && (s.value("slayerArea") <= 0 || s.value("slayerArea") == SlayerArea.Row.SLAYERAREA_GREATCONCH));

        // Only assign a Slayer boss while the corresponding task is active.
        slayer("guardians", "Grotesque Guardians", VarPlayerID.TOTAL_GARGBOSS_KILLS, 75,
            Row.SLAYER_TARGET_GARGOYLES, Row.SLAYER_TASK_GROTESQUEGUARDIANS, SlayerArea.Row.SLAYERAREA_SLAYERTOWER);
        slayer("sire", "Abyssal Sire", VarPlayerID.TOTAL_ABYSSALSIRE_KILLS, 85,
            Row.SLAYER_TARGET_ABYSSALDEMONS, Row.SLAYER_TASK_ABYSSALSIRE, SlayerArea.Row.SLAYERAREA_ABYSS);
        slayer("kraken", "Kraken", VarPlayerID.TOTAL_KRAKEN_BOSS_KILLS, 87,
            Row.SLAYER_TARGET_CAVEKRAKEN, Row.SLAYER_TASK_CAVEKRAKENBOSS, SlayerArea.Row.SLAYERAREA_KRAKENCOVE);
        slayer("cerberus", "Cerberus", VarPlayerID.TOTAL_CERBERUS_KILLS, 91,
            Row.SLAYER_TARGET_HELLHOUNDS, Row.SLAYER_TASK_CERBERUS, SlayerArea.Row.SLAYERAREA_TAVERLEYDUNGEON);
        slayer("thermy", "Thermonuclear smoke devil", VarPlayerID.TOTAL_THERMY_KILLS, 93,
            Row.SLAYER_TARGET_SMOKEDEVIL, Row.SLAYER_TASK_SMOKEDEVILBOSS, SlayerArea.Row.SLAYERAREA_SMOKEDEVILDUNGEON);
        slayer("araxxor", "Araxxor", VarPlayerID.TOTAL_ARAXXOR_KILLS, 92,
            Row.SLAYER_TARGET_ARAXYTES, Row.SLAYER_TASK_ARAXXOR, 0);
        slayer("hydra", "Alchemical Hydra", VarPlayerID.TOTAL_HYDRABOSS_KILLS, 95,
            Row.SLAYER_TARGET_HYDRAS, Row.SLAYER_TASK_HYDRABOSS, SlayerArea.Row.SLAYERAREA_BRIMSTONEDUNGEON);

        // Mode-specific totals stay distinct even for the same raid.
        Predicate<Snapshot> tob = s -> s.members && s.done(Quest.PRIEST_IN_PERIL);
        Predicate<Snapshot> toa = s -> s.members && s.done(Quest.BENEATH_CURSED_SANDS);
        encounter("cox", "Chambers of Xeric", VarPlayerID.TOTAL_COMPLETED_XERICCHAMBERS, members);
        encounter("cox-cm", "Chambers of Xeric: Challenge Mode", VarPlayerID.TOTAL_COMPLETED_XERICCHAMBERS_CHALLENGE, members);
        encounter("tob", "Theatre of Blood", VarPlayerID.TOTAL_COMPLETED_THEATREOFBLOOD, tob);
        encounter("tob-hard", "Theatre of Blood: Hard Mode", VarPlayerID.TOTAL_COMPLETED_THEATREOFBLOOD_HARD,
            tob.and(s -> s.value("kc:tob") > 0 || s.value("kc:tob-hard") > 0));
        encounter("toa", "Tombs of Amascut", VarPlayerID.TOTAL_COMPLETED_TOMBSOFAMASCUT, toa);
        encounter("toa-expert", "Tombs of Amascut: Expert Mode", VarPlayerID.TOTAL_COMPLETED_TOMBSOFAMASCUT_EXPERT, toa);

        encounter("archive", "The Fractured Archive", VarPlayerID.TOTAL_COMPLETED_THEFRACTUREDARCHIVE,
            s -> s.members && s.done(Quest.THE_FRACTURED_ARCHIVE));

        encounter("barrows", "Barrows", VarPlayerID.TOTAL_BARROWS_CHESTS,
            s -> s.members && s.done(Quest.PRIEST_IN_PERIL));
        encounter("moons", "Moons of Peril", VarPlayerID.TOTAL_PMOON_CHESTS,
            s -> s.members && s.done(Quest.PERILOUS_MOONS));
        encounter("gauntlet", "The Gauntlet", VarPlayerID.TOTAL_COMPLETED_GAUNTLET, elves);
        encounter("cg", "Corrupted Gauntlet", VarPlayerID.TOTAL_COMPLETED_GAUNTLET_HM,
            elves.and(s -> s.value("kc:gauntlet") > 0));
        encounter("tempoross", "Tempoross", VarPlayerID.TOTAL_TEMPOROSS_KILLS,
            s -> s.members && s.level(Skill.FISHING) >= 35);
        encounter("wintertodt", "Wintertodt", VarPlayerID.TOTAL_WINTERTODT_KILLS,
            s -> s.members && s.level(Skill.FIREMAKING) >= 50);
        encounter("gotr", "Guardians of the Rift", VarPlayerID.TOTAL_GOTR_KILLS,
            s -> s.members && s.done(Quest.TEMPLE_OF_THE_EYE));
        encounter("zalcano", "Zalcano", VarPlayerID.TOTAL_ZALCANO_KILLS, elves);
        encounter("rumours", "Hunter rumours", MESSAGE_ONLY, varlamore.and(s -> s.level(Skill.HUNTER) >= 46));
        encounter("herbiboar", "Herbiboar", MESSAGE_ONLY,
            s -> s.members && s.level(Skill.HUNTER) >= 80 && s.level(Skill.HERBLORE) >= 31 && s.done(Quest.BONE_VOYAGE));

        for (int floor = 1; floor <= 5; floor++)
        {
            int level = 42 + floor * 10;
            encounter("sepulchre-" + floor, "Hallowed Sepulchre " + floor, MESSAGE_ONLY,
                s -> s.members && s.done(Quest.SINS_OF_THE_FATHER) && s.level(Skill.AGILITY) >= level);
        }
        for (int i = 1; i <= 6; i++)
        {
            String label = Snapshot.TIERS[i];
            String name = label.toLowerCase(Locale.ROOT);
            encounter("clue-" + name, label + " clues", MESSAGE_ONLY, i == 1 ? s -> true : members);
        }
    }

    static boolean read(Client client, Snapshot s)
    {
        boolean changed = readTotals(client::getServerVarpValue, s);
        changed |= CapeProgress.readWins(client, s);
        int target = client.getServerVarpValue(VarPlayerID.SLAYER_COUNT) > 0
            ? client.getServerVarpValue(VarPlayerID.SLAYER_TARGET) : 0;
        int boss = client.getServerVarbitValue(VarbitID.SLAYER_TARGET_BOSSID);
        int area = client.getServerVarpValue(VarPlayerID.SLAYER_AREA);
        if (target != s.value("slayerTarget") || boss != s.value("slayerBoss") || area != s.value("slayerLocation"))
        {
            changed = true;
            // Resolve game database rows only when the assignment changes.
            s.totals.put("slayerTarget", target);
            s.totals.put("slayerBoss", boss);
            s.totals.put("slayerLocation", area);
            s.totals.put("slayerRow", target > 0 ? slayerRow(client, target, boss) : -1);
            int location = 0;
            if (area > 0)
            {
                List<Integer> rows = client.getDBRowsByValue(SlayerArea.ID, SlayerArea.COL_AREA_ID, 0, area);
                location = rows == null || rows.isEmpty() ? Integer.MAX_VALUE : rows.get(0);
            }
            s.totals.put("slayerArea", location);
        }
        // Port Tyras can be reached before the final Regicide hand-in.
        int regicide = client.getServerVarpValue(VarPlayerID.REGICIDE_QUEST);
        changed |= s.value("regicide") != regicide;
        s.totals.put("regicide", regicide);
        int roof = client.getServerVarbitValue(VarbitID.GARGBOSS_UNLOCKED_ROOF);
        changed |= s.value("roof") != roof;
        s.totals.put("roof", roof);
        return changed;
    }

    static boolean readTotals(IntUnaryOperator read, Snapshot s)
    {
        int tob = s.value("kc:tob"), hard = s.value("kc:tob-hard");
        int toa = s.value("kc:toa"), expert = s.value("kc:toa-expert");
        boolean changed = false;
        for (Entry e : ENTRIES.values())
        {
            if (e.varp >= 0)
            {
                int amount = read.applyAsInt(e.varp);
                if (amount > s.value(e.key))
                {
                    s.totals.put(e.key, amount);
                    changed = true;
                }
            }
        }
        changed |= mode(s, "tob", read.applyAsInt(VarPlayerID.TOTAL_COMPLETED_THEATREOFBLOOD_STORY),
            (tob >= 0 && s.value("kc:tob") > tob) || (hard >= 0 && s.value("kc:tob-hard") > hard));
        changed |= mode(s, "toa", read.applyAsInt(VarPlayerID.TOTAL_COMPLETED_TOMBSOFAMASCUT_ENTRY),
            (toa >= 0 && s.value("kc:toa") > toa) || (expert >= 0 && s.value("kc:toa-expert") > expert));
        return changed;
    }

    // Loot can arrive after the completion tick. Keep the observed mode through
    // looting until the next completion of the same raid. Initial lifetime totals
    // do not tell us which mode yielded items already in the log.
    private static boolean mode(Snapshot s, String raid, int entry, boolean qualified)
    {
        String key = "entry:" + raid;
        int old = s.value(key);
        if (entry > old)
        {
            s.totals.put(key, entry);
            if (old >= 0) s.totals.put("excluded:" + raid, 1);
            return true;
        }
        if (qualified) s.totals.remove("excluded:" + raid);
        return qualified;
    }

    static boolean excludedRaidMode(String raidId, Snapshot s)
    {
        if ("toa".equals(raidId) || "Tombs of Amascut".equals(raidId)) return s.value("excluded:toa") == 1;
        if ("tob".equals(raidId) || "Theatre of Blood".equals(raidId)) return s.value("excluded:tob") == 1;
        return false;
    }

    private static int slayerRow(Client client, int target, int boss)
    {
        List<Integer> rows = client.getDBRowsByValue(SlayerTask.ID, SlayerTask.COL_ID, 0, target);
        if (rows == null || rows.isEmpty())
        {
            return -1;
        }
        int row = rows.get(0);
        if (row != Row.SLAYER_TARGET_BOSS)
        {
            return row;
        }
        List<Integer> tasks = client.getDBRowsByValue(SlayerTaskSublist.ID,
            SlayerTaskSublist.COL_TASK_SUBTABLE_ID, 0, boss);
        if (tasks == null || tasks.isEmpty())
        {
            return -1;
        }
        Object[] task = client.getDBTableField(tasks.get(0), SlayerTaskSublist.COL_TASK, 0);
        return task != null && task.length > 0 && task[0] instanceof Integer ? (int) task[0] : -1;
    }

    static boolean unlocked(Snapshot s, String id)
    {
        Entry e = ENTRIES.get(id);
        return e != null && e.gate.test(s);
    }

    static String clean(String value)
    {
        String text = MARKUP.matcher(value).replaceAll("").replace('\u00a0', ' ').replace('\u2019', '\'');
        return SPACES.matcher(text).replaceAll(" ").toLowerCase(Locale.ROOT).trim();
    }

    private static String source(String phrase)
    {
        if (phrase.startsWith("completion count for "))
        {
            phrase = phrase.substring("completion count for ".length());
        }
        else if (phrase.endsWith(" count"))
        {
            if (phrase.startsWith("completed ") || phrase.startsWith("subdued "))
            {
                phrase = phrase.substring(phrase.indexOf(' ') + 1);
            }
            phrase = SUFFIX.matcher(phrase).replaceFirst("");
        }
        else
        {
            return "";
        }
        switch (phrase)
        {
            case "fractured archive":
            case "fractured archive: standard mode":
            case "the fractured archive: standard mode": return "the fractured archive";
            case "mimic": return "the mimic";
            case "barrows chest": return "barrows";
            case "lunar chest": return "moons of peril";
            case "the royal titans": return "royal titans";
            case "the wintertodt": return "wintertodt";
            case "gauntlet": return "the gauntlet";
            case "the corrupted gauntlet": return "corrupted gauntlet";
            case "hueycoatl": return "the hueycoatl";
            case "leviathan": return "the leviathan";
            case "whisperer": return "the whisperer";
            case "nightmare": return "the nightmare";
            case "phosani nightmare": return "phosani's nightmare";
            case "fortis colosseum": return "sol heredit";
            case "fight caves": return "tztok-jad";
            case "inferno": return "tzkal-zuk";
            default:
                Matcher mode = MODE.matcher(phrase);
                if (mode.matches())
                {
                    String variant = mode.group(2);
                    return "normal".equals(variant) ? mode.group(1)
                        : mode.group(1) + ": " + ("story".equals(variant) ? "entry" : variant) + " mode";
                }
                return phrase;
        }
    }

    private static String receipt(String key, String digits)
    {
        try
        {
            int count = Integer.parseInt(digits.replace(",", ""));
            return count > 0 ? key + ":" + count : null;
        }
        catch (NumberFormatException invalid)
        {
            return null;
        }
    }

    /** Game messages only. A chat command or player saying the same words must not count. */
    static String match(ChatMessage event, String key)
    {
        if (key == null || event == null || event.getMessage() == null || event.getMessage().length() > 1024
            || (!key.startsWith("kc:") && !key.startsWith("chat:")))
        {
            return null;
        }
        ChatMessageType type = event.getType();
        if (type != ChatMessageType.GAMEMESSAGE && type != ChatMessageType.SPAM
            && type != ChatMessageType.FRIENDSCHATNOTIFICATION && type != ChatMessageType.TRADE)
        {
            return null;
        }
        String text = clean(event.getMessage());
        Matcher m = CLUE.matcher(text);
        if (m.matches() && key.equals("chat:clue-" + m.group(2)))
        {
            return receipt(key, m.group(1));
        }
        m = HUNTER.matcher(text);
        if ("chat:rumours".equals(key) && m.matches())
        {
            return receipt(key, m.group(1));
        }
        m = RIFT.matcher(text);
        if ("kc:gotr".equals(key) && m.matches())
        {
            return receipt(key, m.group(1));
        }
        m = FLOOR.matcher(text);
        if (m.matches() && key.equals("chat:sepulchre-" + m.group(1)))
        {
            return receipt(key, m.group(2));
        }
        m = COUNT.matcher(text);
        if (m.find())
        {
            if (text.contains("entry mode") || text.contains("story mode") || text.contains("learner")
                || text.contains("practice") || text.contains("easy mode"))
            {
                return null;
            }
            String name = source(m.group(1));
            Entry entry = ENTRIES.get(key.substring(key.indexOf(':') + 1));
            if (entry != null && entry.key.equals(key) && entry.alias.equals(name))
            {
                return receipt(key, m.group(2));
            }
        }
        return null;
    }
}
