package app.taskmaster;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Quest;
import net.runelite.api.Skill;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.gameval.DBTableID.SlayerArea;
import net.runelite.api.gameval.DBTableID.SlayerTask.Row;
import net.runelite.api.gameval.VarPlayerID;

public final class EncountersTest
{
    private static int checks;

    private static void check(boolean pass, String message)
    {
        if (!pass)
        {
            throw new AssertionError(message);
        }
        checks++;
    }

    private static String match(String text, String key)
    {
        return Encounters.match(new ChatMessage(null, ChatMessageType.GAMEMESSAGE, "", text, "", 0), key);
    }

    private static void count(String key, String text, int expected)
    {
        check((key + ":" + expected).equals(match(text, key)), "Missing " + key + " in " + text);
    }

    private static Snapshot veteran()
    {
        Snapshot s = new Snapshot();
        s.tier = 7;
        s.risk = true;
        s.total = 2376;
        s.combat = 126;
        s.members = true;
        for (Skill skill : Skill.values())
        {
            s.totals.put("level:" + skill.name(), 99);
        }
        for (Quest quest : Quest.values())
        {
            s.totals.put("quest:" + quest.name(), 1);
        }
        s.totals.put("roof", 1);
        Encounters.readTotals(id -> 50, s);
        return s;
    }

    private static void access()
    {
        Snapshot fresh = new Snapshot();
        fresh.combat = 3;
        check(!Encounters.unlocked(fresh, "brutus"), "Brutus locked before the quest");
        fresh.totals.put("quest:THE_IDES_OF_MILK", 1);
        check(Encounters.unlocked(fresh, "brutus"), "Brutus available");
        Snapshot f2p = veteran();
        f2p.members = false;
        check(!Encounters.unlocked(f2p, "nex"), "Nex forbidden on free worlds");
        Snapshot s = veteran();
        check(Encounters.unlocked(s, "nex"), "Nex unlocked");
        s.totals.remove("quest:THE_FROZEN_DOOR");
        check(!Encounters.unlocked(s, "nex"), "Frozen Door required");
        s.totals.put("quest:THE_FROZEN_DOOR", 1);
        s.totals.put("level:RANGED", 70);
        s.combat = 80;
        s.tier = 1;
        check(Encounters.unlocked(s, "nex"), "the progression table owns rank and combat gates");
        s.totals.remove("quest:THE_FRACTURED_ARCHIVE");
        check(!Encounters.unlocked(s, "archive"), "Fractured Archive requires its miniquest");
        s.totals.remove("quest:REGICIDE");
        check(!Encounters.unlocked(s, "zulrah"), "locked before Port Tyras");
        s.totals.put("regicide", 10);
        check(Encounters.unlocked(s, "zulrah"), "Port Tyras access before the end of Regicide");
        s.totals.remove("quest:BENEATH_CURSED_SANDS");
        check(!Encounters.unlocked(s, "toa") && !Encounters.unlocked(s, "toa-entry"), "Tombs access");
        s.totals.put("level:FISHING", 34);
        check(!Encounters.unlocked(s, "tempoross"), "Tempoross level");
        check(!Encounters.unlocked(s, "kraken"), "Kraken without Slayer");
        s.totals.put("slayerRow", Row.SLAYER_TARGET_CAVEKRAKEN);
        check(Encounters.unlocked(s, "kraken"), "regular Kraken assignment");
        s.totals.put("slayerArea", SlayerArea.Row.SLAYERAREA_KRAKENCOVE);
        check(Encounters.unlocked(s, "kraken"), "compatible location restriction");
        s.totals.put("slayerArea", SlayerArea.Row.SLAYERAREA_ZEAHCATACOMBS);
        check(!Encounters.unlocked(s, "kraken"), "incompatible location restriction");
        s.totals.put("slayerArea", 0);
        s.totals.put("slayerRow", Row.SLAYER_TASK_CAVEKRAKENBOSS);
        check(Encounters.unlocked(s, "kraken"), "boss Kraken assignment");
        s.totals.put("level:SLAYER", 86);
        check(!Encounters.unlocked(s, "kraken"), "Kraken level");
        s.totals.put("slayerRow", Row.SLAYER_TARGET_GARGOYLES);
        s.totals.put("roof", 0);
        check(!Encounters.unlocked(s, "guardians"), "tower roof locked");
    }

    private static void catalog()
    {
        Snapshot s = veteran();
        Set<Integer> counters = new HashSet<>();
        Encounters.readTotals(id -> {
            check(counters.add(id), "counter reused by multiple modes");
            return id;
        }, s);
        check(s.value("kc:nex") == VarPlayerID.TOTAL_NEX_KILLS, "Nex server counter");
        check(s.value("kc:toa-expert") == VarPlayerID.TOTAL_COMPLETED_TOMBSOFAMASCUT_EXPERT, "Expert server counter");
        check(s.value("kc:cox-cm") == VarPlayerID.TOTAL_COMPLETED_XERICCHAMBERS_CHALLENGE, "Challenge server counter");
        check(s.value("kc:archive") == VarPlayerID.TOTAL_COMPLETED_THEFRACTUREDARCHIVE, "Archive counter");
        check(s.value("kc:tob-hard") == VarPlayerID.TOTAL_COMPLETED_THEATREOFBLOOD_HARD, "Theatre hard counter");
        check(s.value("kc:toa-entry") < 0 && s.value("kc:tob-entry") < 0, "entry is never a task counter");
        Set<String> unlocked = new HashSet<>();
        for (int target : new int[]{Row.SLAYER_TARGET_HELLHOUNDS, Row.SLAYER_TARGET_ARAXYTES,
            Row.SLAYER_TARGET_ABYSSALDEMONS, Row.SLAYER_TARGET_GARGOYLES, Row.SLAYER_TARGET_HYDRAS,
            Row.SLAYER_TARGET_CAVEKRAKEN, Row.SLAYER_TARGET_SMOKEDEVIL, Row.SLAYER_TARGET_GRYPHONS})
        {
            s.totals.put("slayerRow", target);
            for (String key : LogData.ENCOUNTERS.values())
            {
                if (Encounters.unlocked(s, key)) unlocked.add(key);
            }
        }
        for (String key : LogData.ENCOUNTERS.values()) check(unlocked.contains(key), "missing access check " + key);
        s.risk = false;
        check(!Encounters.unlocked(s, "scorpia") && !Encounters.unlocked(s, "fanatic"), "Wilderness off");
    }

    private static void raidLoot()
    {
        Snapshot s = new Snapshot();
        Map<Integer, Integer> totals = new HashMap<>();
        totals.put(VarPlayerID.TOTAL_COMPLETED_THEATREOFBLOOD_STORY, 50);
        totals.put(VarPlayerID.TOTAL_COMPLETED_TOMBSOFAMASCUT_ENTRY, 30);
        check(Encounters.readTotals(id -> totals.getOrDefault(id, 0), s), "initial totals");
        check(!Encounters.excludedRaidMode("toa", s) && !Encounters.excludedRaidMode("tob", s),
            "old items credited regardless of unknown original mode");
        totals.put(VarPlayerID.TOTAL_COMPLETED_THEATREOFBLOOD_STORY, 51);
        check(Encounters.readTotals(id -> totals.getOrDefault(id, 0), s), "observed Theatre entry");
        check(Encounters.excludedRaidMode("Theatre of Blood", s) && !Encounters.excludedRaidMode("toa", s),
            "entry exclusion is raid specific");
        s.logged = new HashSet<>();
        String key = "log:Raids:Tombs of Amascut";
        Goal raid = new Goal(key, "Raids", 4, "Tombs of Amascut", "Raid unique", key, 1, "unique");
        Assignment task = new Assignment(raid, s);
        totals.put(VarPlayerID.TOTAL_COMPLETED_TOMBSOFAMASCUT_ENTRY, 31);
        Encounters.readTotals(id -> totals.getOrDefault(id, 0), s);
        check(!Encounters.readTotals(id -> totals.getOrDefault(id, 0), s), "unchanged tick");
        check(Encounters.excludedRaidMode("Tombs of Amascut", s) && Encounters.excludedRaidMode("tob", s),
            "exclusions survive until chest is opened");
        s.logged.add(25985);
        check(!task.observe(s, List.of()) && task.start == 1, "entry rewards do not finish an active raid roll");
        totals.put(VarPlayerID.TOTAL_COMPLETED_TOMBSOFAMASCUT_EXPERT, 1);
        totals.put(VarPlayerID.TOTAL_COMPLETED_THEATREOFBLOOD_HARD, 1);
        Encounters.readTotals(id -> totals.getOrDefault(id, 0), s);
        check(!Encounters.excludedRaidMode("toa", s) && !Encounters.excludedRaidMode("tob", s),
            "hard and expert reset exclusion");
        check(!task.observe(s, List.of()), "changing modes cannot re-credit an entry item");
        s.logged.add(27226);
        check(task.observe(s, List.of()) && task.progress == 1, "new Expert unlock scores normally");
        totals.put(VarPlayerID.TOTAL_COMPLETED_THEATREOFBLOOD_STORY, 52);
        totals.put(VarPlayerID.TOTAL_COMPLETED_TOMBSOFAMASCUT_ENTRY, 32);
        Encounters.readTotals(id -> totals.getOrDefault(id, 0), s);
        totals.put(VarPlayerID.TOTAL_COMPLETED_THEATREOFBLOOD, 1);
        totals.put(VarPlayerID.TOTAL_COMPLETED_TOMBSOFAMASCUT, 1);
        Encounters.readTotals(id -> totals.getOrDefault(id, 0), s);
        check(!Encounters.excludedRaidMode("toa", s) && !Encounters.excludedRaidMode("tob", s),
            "normal resets exclusion");
        Encounters.readTotals(id -> 0, s);
        check(s.value("kc:tob") == 1 && s.value("kc:toa-expert") == 1, "transient zero does not roll back lifetime totals");
    }

    private static void messages()
    {
        String nex = "Your <col=ff0000>Nex</col> kill count is: @mes_hl_red@1,206</col>.";
        count("kc:nex", nex, 1206);
        count("kc:nex", "Your Nex kill count is:<col=ABCDEF>1206</col>", 1206);
        count("kc:phosani", "Your Phosani’s Nightmare kill count is: 41.", 41);
        count("kc:barrows", "Your Barrows chest count is: 9.", 9);
        count("kc:moons", "Your Lunar Chest count is: 22.", 22);
        count("kc:gauntlet", "Your completion count for The Gauntlet is: 8.", 8);
        count("kc:cg", "Your Corrupted Gauntlet completion count is: 98.", 98);
        count("kc:wintertodt", "Your subdued Wintertodt count is: 91.", 91);
        count("kc:gotr", "Amount of Rifts you have closed: <col=ff0000>1,245</col>.", 1245);
        count("kc:archive", "Your completed The Fractured Archive: Standard Mode count is: 91.", 91);
        count("kc:yama", "Your Yama success count is: 2.", 2);
        count("chat:herbiboar", "Your herbiboar harvest count is: 12.", 12);
        count("chat:rumours", "You have completed @mes_hl_red@12</col> rumours for the Hunter Guild.", 12);
        for (int i = 1; i <= 5; i++)
        {
            count("chat:sepulchre-" + i, "You have completed Floor " + i
                + " of the Hallowed Sepulchre! Total completions: <col=ff0000>23</col>.", 23);
        }
        for (int i = 1; i <= 6; i++)
        {
            String tier = Snapshot.TIERS[i].toLowerCase(Locale.ROOT);
            count("chat:clue-" + tier, "You have completed 1 " + tier + " Treasure Trail.", 1);
            count("chat:clue-" + tier, "You have completed 1,001 " + tier + " Treasure Trails.", 1001);
        }
        Map<String, String> raids = Map.of(
            "cox", "Chambers of Xeric", "cox-cm", "Chambers of Xeric Challenge Mode",
            "tob", "Theatre of Blood", "tob-hard", "Theatre of Blood: Hard Mode",
            "archive", "The Fractured Archive",
            "toa", "Tombs of Amascut", "toa-expert", "Tombs of Amascut: Expert Mode");
        for (String mode : List.of("Entry", "Learner", "Easy", "Story", "Practice"))
        {
            for (String name : List.of("Theatre of Blood", "Tombs of Amascut", "The Fractured Archive"))
            {
                for (String id : raids.keySet())
                {
                    check(match("Your completed " + name + ": " + mode + " Mode count is: 7.", "kc:" + id) == null,
                        "Forbidden mode " + mode);
                }
            }
        }
        for (Map.Entry<String, String> raid : raids.entrySet())
        {
            String text = "Your completed " + raid.getValue() + " count is: 7.";
            for (String id : raids.keySet())
            {
                String key = "kc:" + id;
                if (id.equals(raid.getKey()))
                {
                    count(key, text, 7);
                }
                else
                {
                    check(match(text, key) == null, "cross-mode credit " + text + " / " + key);
                }
            }
        }
        check(match("Your completed Theatre of Blood: Story Mode count is: 7.", "kc:tob-entry") == null, "No story goals");
        for (String text : List.of("Your Nex kill count is: 0.", "Your Nex kill count is: 4,01.",
            "Your Nexling kill count is: 5.", "Your Nex kill count is: 3,000,000,000.",
            "Alice: " + nex, "Your Nex kill count is: 5x.", "Your Nex points total is: 8."))
        {
            check(match(text, "kc:nex") == null, "spurious KC: " + text);
        }
        check(Encounters.match(new ChatMessage(null, ChatMessageType.PUBLICCHAT, "Alice", nex, "", 0),
            "kc:nex") == null, "player spoofed KC");
    }

    public static void main(String[] args)
    {
        access();
        catalog();
        messages();
        raidLoot();
        CapeProgressTest.main(args);
        System.out.println("Encounter fixtures passed (" + checks + " checks).");
    }
}
