package app.taskmaster;

import net.runelite.api.Quest;
import net.runelite.api.Skill;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

/**
 * Prerequisites for diary preparation. Entries without advice are omitted.
 * Never instantiate a Goal here. See ACHIEVEMENT-NOTICES.txt for attribution.
 */
final class AchievementData
{
    private AchievementData()
    {
    }

    static void populate(AchievementBook book)
    {
        ardougne(book);
        desert(book);
        falador(book);
        fremennik(book);
        kandarin(book);
        karamja(book);
        kourend(book);
        lumbridge(book);
        morytania(book);
        varrock(book);
        western(book);
        wilderness(book);
    }

    private static void ardougne(AchievementBook book)
    {
        book.diary("ardougne:easy", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY, 0).after(Quest.RUNE_MYSTERIES);
        book.diary("ardougne:easy", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY, 1).level(Skill.THIEVING, 5);
        book.diary("ardougne:easy", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY, 6).after(Quest.BIOHAZARD);
        book.diary("ardougne:easy", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY, 9).wilderness();
        book.diary("ardougne:medium", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY, 13)
            .after(Quest.FAIRYTALE_II__CURE_A_QUEEN);
        book.diary("ardougne:medium", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY, 14).level(Skill.AGILITY, 39)
            .level(Skill.STRENGTH, 38).level(Skill.RANGED, 21);
        book.diary("ardougne:medium", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY, 15).level(Skill.FARMING, 31);
        book.diary("ardougne:medium", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY, 16).after(Quest.PLAGUE_CITY)
            .level(Skill.MAGIC, 51);
        book.diary("ardougne:medium", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY, 17)
            .after(Quest.ENLIGHTENED_JOURNEY).level(Skill.FIREMAKING, 50);
        book.diary("ardougne:medium", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY, 18)
            .after(Quest.THE_HAND_IN_THE_SAND);
        book.diary("ardougne:medium", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY, 19).after(Quest.SEA_SLUG);
        book.diary("ardougne:medium", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY, 20).level(Skill.THIEVING, 38);
        book.diary("ardougne:medium", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY, 21).after(Quest.WATCHTOWER);
        book.diary("ardougne:medium", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY, 23).after(Quest.TOWER_OF_LIFE);
        book.diary("ardougne:medium", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY, 24).after(Quest.UNDERGROUND_PASS);
        book.diary("ardougne:medium", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY, 25)
            .after(Quest.FAIRYTALE_II__CURE_A_QUEEN);
        book.diary("ardougne:hard", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY, 26).after(Quest.LEGENDS_QUEST);
        book.diary("ardougne:hard", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY, 27).level(Skill.MAGIC, 66);
        book.diary("ardougne:hard", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY, 28).level(Skill.THIEVING, 72);
        book.diary("ardougne:hard", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY, 29).after(Quest.MONKEY_MADNESS_I);
        book.diary("ardougne:hard", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY, 30).after(Quest.WATCHTOWER)
            .level(Skill.MAGIC, 58);
        book.diary("ardougne:hard", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY, 31).level(Skill.HUNTER, 59);
        book.diary("ardougne:hard", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY2, 0).level(Skill.FARMING, 68);
        book.diary("ardougne:hard", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY2, 1).level(Skill.FARMING, 70);
        book.diary("ardougne:hard", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY2, 2).level(Skill.SMITHING, 68);
        book.diary("ardougne:hard", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY2, 3).level(Skill.CONSTRUCTION, 50);
        book.diary("ardougne:hard", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY2, 4).after(Quest.PLAGUE_CITY)
            .level(Skill.SMITHING, 60);
        book.diary("ardougne:hard", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY2, 5)
            .after(Quest.MOURNINGS_END_PART_II).level(Skill.RUNECRAFT, 65);
        book.diary("ardougne:elite", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY2, 6).level(Skill.FISHING, 81)
            .level(Skill.COOKING, 91);
        book.diary("ardougne:elite", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY2, 7).level(Skill.THIEVING, 82);
        book.diary("ardougne:elite", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY2, 9).level(Skill.THIEVING, 80);
        book.diary("ardougne:elite", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY2, 8).level(Skill.CRAFTING, 10)
            .level(Skill.SMITHING, 91).level(Skill.FLETCHING, 69);
        book.diary("ardougne:elite", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY2, 10).after(Quest.HAUNTED_MINE);
        book.diary("ardougne:elite", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY2, 11).level(Skill.FARMING, 85);
        book.diary("ardougne:elite", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY2, 12).level(Skill.AGILITY, 90);
        book.diary("ardougne:elite", VarPlayerID.ARDOUNGE_ACHIEVEMENT_DIARY2, 13).after(Quest.DESERT_TREASURE_I)
            .level(Skill.MAGIC, 94);
    }

    private static void desert(AchievementBook book)
    {
        book.diary("desert:easy", VarPlayerID.DESERT_ACHIEVEMENT_DIARY, 1).level(Skill.HUNTER, 5);
        book.diary("desert:easy", VarPlayerID.DESERT_ACHIEVEMENT_DIARY, 8).after(Quest.ICTHLARINS_LITTLE_HELPER);
        book.diary("desert:easy", VarPlayerID.DESERT_ACHIEVEMENT_DIARY, 9).after(Quest.ICTHLARINS_LITTLE_HELPER)
            .level(Skill.THIEVING, 21);
        book.diary("desert:medium", VarPlayerID.DESERT_ACHIEVEMENT_DIARY, 12).level(Skill.AGILITY, 30);
        book.diary("desert:medium", VarPlayerID.DESERT_ACHIEVEMENT_DIARY, 13).level(Skill.SLAYER, 22);
        book.diary("desert:medium", VarPlayerID.DESERT_ACHIEVEMENT_DIARY, 14).level(Skill.HUNTER, 47);
        book.diary("desert:medium", VarPlayerID.DESERT_ACHIEVEMENT_DIARY, 15).level(Skill.THIEVING, 25);
        book.diary("desert:medium", VarPlayerID.DESERT_ACHIEVEMENT_DIARY, 16).after(Quest.THE_GOLEM);
        book.diary("desert:medium", VarPlayerID.DESERT_ACHIEVEMENT_DIARY, 17).after(Quest.EAGLES_PEAK);
        book.diary("desert:medium", VarPlayerID.DESERT_ACHIEVEMENT_DIARY, 18).after(Quest.SPIRITS_OF_THE_ELID);
        book.diary("desert:medium", VarPlayerID.DESERT_ACHIEVEMENT_DIARY, 19).level(Skill.HERBLORE, 36);
        book.diary("desert:medium", VarPlayerID.DESERT_ACHIEVEMENT_DIARY, 20).after(Quest.ENAKHRAS_LAMENT);
        book.diary("desert:medium", VarPlayerID.DESERT_ACHIEVEMENT_DIARY, 21).after(Quest.SPIRITS_OF_THE_ELID);
        book.diary("desert:medium", VarPlayerID.DESERT_ACHIEVEMENT_DIARY, 22).level(Skill.CONSTRUCTION, 20);
        book.diary("desert:medium", VarPlayerID.DESERT_ACHIEVEMENT_DIARY, 23).level(Skill.WOODCUTTING, 35);
        book.diary("desert:hard", VarPlayerID.DESERT_ACHIEVEMENT_DIARY, 24).after(Quest.THE_FEUD)
            .level(Skill.THIEVING, 65);
        book.diary("desert:hard", VarPlayerID.DESERT_ACHIEVEMENT_DIARY, 25).level(Skill.MINING, 45);
        book.diary("desert:hard", VarPlayerID.DESERT_ACHIEVEMENT_DIARY, 26).after(Quest.DREAM_MENTOR)
            .level(Skill.MAGIC, 68);
        book.diary("desert:hard", VarPlayerID.DESERT_ACHIEVEMENT_DIARY, 28).level(Skill.AGILITY, 70);
        book.diary("desert:hard", VarPlayerID.DESERT_ACHIEVEMENT_DIARY, 29).after(Quest.DESERT_TREASURE_I)
            .after(Quest.CABIN_FEVER).level(Skill.SLAYER, 65).level(Skill.DEFENCE, 10).level(Skill.CRAFTING, 55);
        book.diary("desert:hard", VarPlayerID.DESERT_ACHIEVEMENT_DIARY, 30).after(Quest.DESERT_TREASURE_I);
        book.diary("desert:hard", VarPlayerID.DESERT_ACHIEVEMENT_DIARY, 31).after(Quest.CONTACT)
            .level(Skill.ATTACK, 50);
        book.diary("desert:hard", VarPlayerID.DESERT_ACHIEVEMENT_DIARY2, 0).level(Skill.FIREMAKING, 60);
        book.diary("desert:hard", VarPlayerID.DESERT_ACHIEVEMENT_DIARY2, 1).level(Skill.SMITHING, 68);
        book.diary("desert:elite", VarPlayerID.DESERT_ACHIEVEMENT_DIARY2, 2).level(Skill.COOKING, 85);
        book.diary("desert:elite", VarPlayerID.DESERT_ACHIEVEMENT_DIARY2, 4).after(Quest.DESERT_TREASURE_I)
            .level(Skill.MAGIC, 94);
        book.diary("desert:elite", VarPlayerID.DESERT_ACHIEVEMENT_DIARY2, 5).level(Skill.FLETCHING, 95);
        book.diary("desert:elite", VarPlayerID.DESERT_ACHIEVEMENT_DIARY2, 6).after(Quest.PRIEST_IN_PERIL)
            .level(Skill.CONSTRUCTION, 78);
        book.diary("desert:elite", VarPlayerID.DESERT_ACHIEVEMENT_DIARY2, 7)
            .after(Quest.ICTHLARINS_LITTLE_HELPER).level(Skill.THIEVING, 91);
        book.diary("desert:elite", VarPlayerID.DESERT_ACHIEVEMENT_DIARY2, 8)
            .after(Quest.ICTHLARINS_LITTLE_HELPER).level(Skill.PRAYER, 85);
    }

    private static void falador(AchievementBook book)
    {
        book.diary("falador:easy", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY, 0).level(Skill.CONSTRUCTION, 16);
        book.diary("falador:easy", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY, 1).level(Skill.AGILITY, 5);
        book.diary("falador:easy", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY, 10).after(Quest.THE_KNIGHTS_SWORD)
            .after(Quest.DORICS_QUEST).level(Skill.MINING, 10).level(Skill.SMITHING, 13);
        book.diary("falador:medium", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY, 11).level(Skill.FIREMAKING, 49);
        book.diary("falador:medium", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY, 12).level(Skill.MAGIC, 33);
        book.diary("falador:medium", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY, 14).level(Skill.FARMING, 47);
        book.diary("falador:medium", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY, 15)
            .after(Quest.SKIPPY_AND_THE_MOGRES).level(Skill.SLAYER, 32);
        book.diary("falador:medium", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY, 16).after(Quest.RATCATCHERS);
        book.diary("falador:medium", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY, 17).level(Skill.AGILITY, 11)
            .level(Skill.STRENGTH, 37).level(Skill.RANGED, 19);
        book.diary("falador:medium", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY, 18).level(Skill.THIEVING, 40);
        book.diary("falador:medium", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY, 20).after(Quest.RECRUITMENT_DRIVE)
            .level(Skill.PRAYER, 10).level(Skill.DEFENCE, 20);
        book.diary("falador:medium", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY, 21).level(Skill.CRAFTING, 40)
            .level(Skill.MINING, 40);
        book.diary("falador:medium", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY, 22).level(Skill.AGILITY, 42);
        book.diary("falador:medium", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY, 23).level(Skill.WOODCUTTING, 30)
            .level(Skill.FIREMAKING, 30);
        book.diary("falador:medium", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY, 24).level(Skill.CRAFTING, 36)
            .level(Skill.FARMING, 30);
        book.diary("falador:medium", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY, 25).level(Skill.MAGIC, 37);
        book.diary("falador:hard", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY, 26).level(Skill.RUNECRAFT, 56);
        book.diary("falador:hard", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY, 27).level(Skill.PRAYER, 70)
            .level(Skill.CONSTRUCTION, 16);
        book.diary("falador:hard", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY, 29).level(Skill.SLAYER, 72);
        book.diary("falador:hard", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY, 30).level(Skill.AGILITY, 50);
        book.diary("falador:hard", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY, 31).level(Skill.MINING, 60);
        book.diary("falador:hard", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY2, 0).after(Quest.HEROES_QUEST);
        book.diary("falador:hard", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY2, 1).level(Skill.THIEVING, 50);
        book.diary("falador:hard", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY2, 2).after(Quest.THE_SLUG_MENACE)
            .level(Skill.DEFENCE, 30).level(Skill.PRAYER, 20);
        book.diary("falador:hard", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY2, 3)
            .note("Warriors' Guild access");
        book.diary("falador:hard", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY2, 4).after(Quest.GRIM_TALES)
            .level(Skill.DEFENCE, 50);
        book.diary("falador:elite", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY2, 5).level(Skill.RUNECRAFT, 88);
        book.diary("falador:elite", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY2, 6).after(Quest.WANTED);
        book.diary("falador:elite", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY2, 7).level(Skill.FARMING, 91)
            .level(Skill.WOODCUTTING, 75);
        book.diary("falador:elite", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY2, 8).note("a skillcape or quest cape");
        book.diary("falador:elite", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY2, 9).level(Skill.AGILITY, 80);
        book.diary("falador:elite", VarPlayerID.FALADOR_ACHIEVEMENT_DIARY2, 10).level(Skill.HERBLORE, 81);
    }

    private static void fremennik(AchievementBook book)
    {
        book.diary("fremennik:easy", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY, 1).level(Skill.HUNTER, 11);
        book.diary("fremennik:easy", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY, 2)
            .after(Quest.THE_FREMENNIK_TRIALS);
        book.diary("fremennik:easy", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY, 4)
            .after(Quest.THE_FREMENNIK_TRIALS).level(Skill.CRAFTING, 23).level(Skill.MINING, 20)
            .level(Skill.SMITHING, 20);
        book.diary("fremennik:easy", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY, 5).after(Quest.THE_GIANT_DWARF);
        book.diary("fremennik:easy", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY, 6)
            .after(Quest.THE_FREMENNIK_TRIALS);
        book.diary("fremennik:easy", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY, 7).after(Quest.THE_GIANT_DWARF)
            .level(Skill.THIEVING, 5);
        book.diary("fremennik:easy", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY, 9).after(Quest.TROLL_STRONGHOLD);
        book.diary("fremennik:easy", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY, 10).level(Skill.WOODCUTTING, 15)
            .level(Skill.FIREMAKING, 15);
        book.diary("fremennik:medium", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY, 11).after(Quest.OLAFS_QUEST)
            .level(Skill.SLAYER, 47);
        book.diary("fremennik:medium", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY, 12).after(Quest.EAGLES_PEAK);
        book.diary("fremennik:medium", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY, 13)
            .after(Quest.THE_FREMENNIK_TRIALS).level(Skill.MINING, 30);
        book.diary("fremennik:medium", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY, 14)
            .after(Quest.THE_FREMENNIK_TRIALS).level(Skill.THIEVING, 42);
        book.diary("fremennik:medium", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY, 15)
            .after(Quest.THE_FREMENNIK_TRIALS).after(Quest.FAIRYTALE_II__CURE_A_QUEEN);
        book.diary("fremennik:medium", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY, 17).level(Skill.HUNTER, 45);
        book.diary("fremennik:medium", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY, 18)
            .after(Quest.THE_FREMENNIK_TRIALS).level(Skill.CONSTRUCTION, 37);
        book.diary("fremennik:medium", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY, 19)
            .after(Quest.HORROR_FROM_THE_DEEP).level(Skill.PRAYER, 43).level(Skill.AGILITY, 85);
        book.diary("fremennik:medium", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY, 20).after(Quest.BETWEEN_A_ROCK)
            .level(Skill.MINING, 40).level(Skill.DEFENCE, 30);
        book.diary("fremennik:hard", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY, 21).after(Quest.EADGARS_RUSE)
            .level(Skill.MAGIC, 61);
        book.diary("fremennik:hard", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY, 23).level(Skill.HUNTER, 55);
        book.diary("fremennik:hard", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY, 24).level(Skill.HERBLORE, 66);
        book.diary("fremennik:hard", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY, 25).after(Quest.THE_GIANT_DWARF)
            .level(Skill.THIEVING, 75);
        book.diary("fremennik:hard", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY, 26)
            .after(Quest.THE_FREMENNIK_ISLES).level(Skill.WOODCUTTING, 56);
        book.diary("fremennik:hard", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY, 27)
            .after(Quest.THE_FREMENNIK_ISLES).level(Skill.MINING, 70);
        book.diary("fremennik:hard", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY, 28)
            .after(Quest.THRONE_OF_MISCELLANIA);
        book.diary("fremennik:hard", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY, 29).after(Quest.LUNAR_DIPLOMACY)
            .level(Skill.MAGIC, 72);
        book.diary("fremennik:hard", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY, 30).after(Quest.THE_GIANT_DWARF)
            .level(Skill.SMITHING, 60);
        book.diary("fremennik:elite", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY, 31).level(Skill.AGILITY, 85);
        book.diary("fremennik:elite", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY2, 0).after(Quest.LUNAR_DIPLOMACY)
            .level(Skill.RUNECRAFT, 82);
        book.diary("fremennik:elite", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY2, 1)
            .after(Quest.THE_FREMENNIK_ISLES).level(Skill.CRAFTING, 80);
        book.diary("fremennik:elite", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY2, 2).level(Skill.AGILITY, 80);
        book.diary("fremennik:elite", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY2, 3).after(Quest.TROLL_STRONGHOLD)
            .level(Skill.AGILITY, 70).level(Skill.STRENGTH, 70).level(Skill.HITPOINTS, 70)
            .level(Skill.RANGED, 70);
        book.diary("fremennik:elite", VarPlayerID.FREMENNIK_ACHIEVEMENT_DIARY2, 4).after(Quest.TROLL_STRONGHOLD)
            .level(Skill.SLAYER, 83);
    }

    private static void kandarin(AchievementBook book)
    {
        book.diary("kandarin:easy", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY, 1).level(Skill.FISHING, 16);
        book.diary("kandarin:easy", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY, 5).level(Skill.FARMING, 13);
        book.diary("kandarin:easy", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY, 7).after(Quest.ELEMENTAL_WORKSHOP_I);
        book.diary("kandarin:easy", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY, 11).level(Skill.AGILITY, 20);
        book.diary("kandarin:medium", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY, 12)
            .after(Quest.ALFRED_GRIMHANDS_BARCRAWL).level(Skill.AGILITY, 35);
        book.diary("kandarin:medium", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY, 13).level(Skill.HERBLORE, 48);
        book.diary("kandarin:medium", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY, 14).level(Skill.RANGED, 40);
        book.diary("kandarin:medium", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY, 15).level(Skill.AGILITY, 70)
            .level(Skill.STRENGTH, 22).level(Skill.RANGED, 39);
        book.diary("kandarin:medium", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY, 16).level(Skill.FISHING, 46)
            .level(Skill.COOKING, 43);
        book.diary("kandarin:medium", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY, 17).level(Skill.MAGIC, 45);
        book.diary("kandarin:medium", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY, 18).level(Skill.FLETCHING, 50);
        book.diary("kandarin:medium", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY, 19).level(Skill.FARMING, 26);
        book.diary("kandarin:medium", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY, 20)
            .after(Quest.ELEMENTAL_WORKSHOP_II);
        book.diary("kandarin:medium", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY, 21).after(Quest.WATERFALL_QUEST);
        book.diary("kandarin:medium", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY, 23).level(Skill.THIEVING, 47);
        book.diary("kandarin:medium", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY, 24)
            .after(Quest.FAIRYTALE_II__CURE_A_QUEEN);
        book.diary("kandarin:medium", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY, 25).level(Skill.MINING, 30);
        book.diary("kandarin:hard", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY, 26).level(Skill.FISHING, 70)
            .level(Skill.AGILITY, 45).level(Skill.STRENGTH, 45);
        book.diary("kandarin:hard", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY, 27).level(Skill.AGILITY, 60);
        book.diary("kandarin:hard", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY, 28).level(Skill.FLETCHING, 70)
            .level(Skill.WOODCUTTING, 60);
        book.diary("kandarin:hard", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY, 29).after(Quest.KINGS_RANSOM)
            .level(Skill.PRAYER, 70).level(Skill.DEFENCE, 70);
        book.diary("kandarin:hard", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY, 30).level(Skill.MAGIC, 56)
            .level(Skill.AGILITY, 70);
        book.diary("kandarin:hard", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY, 31).level(Skill.FIREMAKING, 65);
        book.diary("kandarin:hard", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY2, 0).after(Quest.DESERT_TREASURE_I)
            .level(Skill.THIEVING, 53);
        book.diary("kandarin:hard", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY2, 2).level(Skill.STRENGTH, 50)
            .level(Skill.DEFENCE, 50);
        book.diary("kandarin:hard", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY2, 3).level(Skill.CONSTRUCTION, 50);
        book.diary("kandarin:hard", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY2, 4).level(Skill.SMITHING, 75);
        book.diary("kandarin:elite", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY2, 6).level(Skill.FARMING, 79);
        book.diary("kandarin:elite", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY2, 7).after(Quest.FAMILY_CREST)
            .after(Quest.BARBARIAN_TRAINING).level(Skill.FISHING, 76).level(Skill.COOKING, 80);
        book.diary("kandarin:elite", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY2, 8).level(Skill.HERBLORE, 86)
            .level(Skill.AGILITY, 60);
        book.diary("kandarin:elite", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY2, 9).level(Skill.SMITHING, 90);
        book.diary("kandarin:elite", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY2, 10).level(Skill.FIREMAKING, 85)
            .level(Skill.CRAFTING, 85);
        book.diary("kandarin:elite", VarPlayerID.KANDARIN_ACHIEVEMENT_DIARY2, 11).after(Quest.LUNAR_DIPLOMACY)
            .level(Skill.MAGIC, 87);
    }

    private static void karamja(AchievementBook book)
    {
        book.counter("karamja:easy", VarbitID.ATJUN_EASY_SWING, 0).level(Skill.AGILITY, 10);
        book.counter("karamja:easy", VarbitID.ATJUN_EASY_GOLD, 0).level(Skill.MINING, 40);
        book.counter("karamja:easy", VarbitID.ATJUN_EASY_CAIRN, 0).level(Skill.AGILITY, 15);
        book.counter("karamja:easy", VarbitID.ATJUN_EASY_FISHING, 0).after(Quest.BARBARIAN_TRAINING);
        book.counter("karamja:medium", VarbitID.ATJUN_MED_AGILITY, 0).level(Skill.AGILITY, 40);
        book.counter("karamja:medium", VarbitID.ATJUN_MED_VOLCANO, 0).after(Quest.DRAGON_SLAYER_I);
        book.counter("karamja:medium", VarbitID.ATJUN_MED_CRANDOR, 0).after(Quest.DRAGON_SLAYER_I);
        book.counter("karamja:medium", VarbitID.ATJUN_MED_CART, 0).after(Quest.SHILO_VILLAGE);
        book.counter("karamja:medium", VarbitID.ATJUN_MED_CLEANUP, 0).after(Quest.JUNGLE_POTION)
            .level(Skill.WOODCUTTING, 10);
        book.counter("karamja:medium", VarbitID.ATJUN_MED_SPIDER, 0).level(Skill.COOKING, 16);
        book.counter("karamja:medium", VarbitID.ATJUN_MED_KHAZARD, 0).after(Quest.SHILO_VILLAGE);
        book.counter("karamja:medium", VarbitID.ATJUN_MED_TEAK, 0).after(Quest.JUNGLE_POTION)
            .after(Quest.LEGENDS_QUEST).level(Skill.WOODCUTTING, 35).level(Skill.AGILITY, 79);
        book.counter("karamja:medium", VarbitID.ATJUN_MED_MAHOGANY, 0).after(Quest.JUNGLE_POTION)
            .after(Quest.LEGENDS_QUEST).level(Skill.WOODCUTTING, 50).level(Skill.AGILITY, 79);
        book.counter("karamja:medium", VarbitID.ATJUN_MED_KARAMBWAN, 0).after(Quest.TAI_BWO_WANNAI_TRIO)
            .level(Skill.FISHING, 65);
        book.counter("karamja:medium", VarbitID.ATJUN_MED_MACHETTE, 0).after(Quest.JUNGLE_POTION);
        book.counter("karamja:medium", VarbitID.ATJUN_MED_GLIDER, 0).after(Quest.THE_GRAND_TREE);
        book.counter("karamja:medium", VarbitID.ATJUN_MED_FARMING, 0).level(Skill.FARMING, 27);
        book.counter("karamja:medium", VarbitID.ATJUN_MED_GRAAHK, 0).level(Skill.HUNTER, 41);
        book.counter("karamja:medium", VarbitID.ATJUN_MED_SHILO_VINES, 0).level(Skill.WOODCUTTING, 10);
        book.counter("karamja:medium", VarbitID.ATJUN_MED_SHILO_LAVA, 0).level(Skill.WOODCUTTING, 10)
            .level(Skill.AGILITY, 12);
        book.counter("karamja:medium", VarbitID.ATJUN_MED_SHILO_STAIRS, 0).level(Skill.WOODCUTTING, 10);
        book.counter("karamja:medium", VarbitID.ATJUN_MED_CHARTER, 0).after(Quest.THE_GRAND_TREE);
        book.counter("karamja:medium", VarbitID.ATJUN_MED_TOPAZ, 0).after(Quest.JUNGLE_POTION)
            .after(Quest.SHILO_VILLAGE).level(Skill.MINING, 40);
        book.counter("karamja:hard", VarbitID.ATJUN_HARD_OOMLIE, 0).level(Skill.COOKING, 50);
        book.counter("karamja:hard", VarbitID.ATJUN_HARD_NATURE, 0).level(Skill.RUNECRAFT, 44);
        book.counter("karamja:hard", VarbitID.ATJUN_HARD_KARAMBWAN, 0).after(Quest.TAI_BWO_WANNAI_TRIO)
            .level(Skill.COOKING, 30);
        book.counter("karamja:hard", VarbitID.ATJUN_HARD_DEATHWING, 0).after(Quest.LEGENDS_QUEST)
            .level(Skill.AGILITY, 50).level(Skill.THIEVING, 50).level(Skill.MINING, 52).level(Skill.STRENGTH, 50);
        book.counter("karamja:hard", VarbitID.ATJUN_HARD_XBOW, 0).level(Skill.AGILITY, 53)
            .level(Skill.RANGED, 42).level(Skill.STRENGTH, 21);
        book.counter("karamja:hard", VarbitID.ATJUN_HARD_PALM, 4).after(Quest.LEGENDS_QUEST)
            .level(Skill.AGILITY, 79);
        book.counter("karamja:hard", VarbitID.ATJUN_HARD_DURADEL, 0).after(Quest.SHILO_VILLAGE)
            .level(Skill.SLAYER, 50).minimum("combat", 100, "combat level 100");
        book.counter("karamja:hard", VarbitID.ATJUN_HARD_DRAGON, 0).level(Skill.WOODCUTTING, 10);
        book.diary("karamja:elite", VarPlayerID.ATJUN_TASKS_4, 1).level(Skill.RUNECRAFT, 91);
        book.diary("karamja:elite", VarPlayerID.ATJUN_TASKS_4, 3).level(Skill.FARMING, 68);
        book.diary("karamja:elite", VarPlayerID.ATJUN_TASKS_4, 4).level(Skill.HERBLORE, 87);
        book.diary("karamja:elite", VarPlayerID.ATJUN_TASKS_4, 5).level(Skill.FARMING, 72);
    }

    private static void kourend(AchievementBook book)
    {
        book.diary("kourend:easy", VarPlayerID.KOUREND_ACHIEVEMENT_DIARY, 1).level(Skill.MINING, 15);
        book.diary("kourend:easy", VarPlayerID.KOUREND_ACHIEVEMENT_DIARY, 4).level(Skill.THIEVING, 25);
        book.diary("kourend:easy", VarPlayerID.KOUREND_ACHIEVEMENT_DIARY, 9).level(Skill.CONSTRUCTION, 25);
        book.diary("kourend:easy", VarPlayerID.KOUREND_ACHIEVEMENT_DIARY, 11).after(Quest.DRUIDIC_RITUAL)
            .level(Skill.HERBLORE, 12);
        book.diary("kourend:easy", VarPlayerID.KOUREND_ACHIEVEMENT_DIARY, 12).level(Skill.FISHING, 20);
        book.diary("kourend:medium", VarPlayerID.KOUREND_ACHIEVEMENT_DIARY, 25)
            .after(Quest.FAIRYTALE_II__CURE_A_QUEEN);
        book.diary("kourend:medium", VarPlayerID.KOUREND_ACHIEVEMENT_DIARY, 14)
            .after(Quest.THE_DEPTHS_OF_DESPAIR).after(Quest.THE_QUEEN_OF_THIEVES)
            .after(Quest.TALE_OF_THE_RIGHTEOUS).after(Quest.THE_FORSAKEN_TOWER)
            .after(Quest.THE_ASCENT_OF_ARCEUUS);
        book.diary("kourend:medium", VarPlayerID.KOUREND_ACHIEVEMENT_DIARY, 15).level(Skill.MINING, 42);
        book.diary("kourend:medium", VarPlayerID.KOUREND_ACHIEVEMENT_DIARY, 21).level(Skill.FARMING, 45);
        book.diary("kourend:medium", VarPlayerID.KOUREND_ACHIEVEMENT_DIARY, 17).level(Skill.CRAFTING, 30)
            .level(Skill.CONSTRUCTION, 30);
        book.diary("kourend:medium", VarPlayerID.KOUREND_ACHIEVEMENT_DIARY, 19).level(Skill.FISHING, 43)
            .level(Skill.HUNTER, 35);
        book.diary("kourend:medium", VarPlayerID.KOUREND_ACHIEVEMENT_DIARY, 22).level(Skill.AGILITY, 49);
        book.diary("kourend:medium", VarPlayerID.KOUREND_ACHIEVEMENT_DIARY, 20).level(Skill.FIREMAKING, 50);
        book.diary("kourend:medium", VarPlayerID.KOUREND_ACHIEVEMENT_DIARY, 23).after(Quest.EAGLES_PEAK)
            .level(Skill.HUNTER, 53);
        book.diary("kourend:medium", VarPlayerID.KOUREND_ACHIEVEMENT_DIARY, 24).level(Skill.WOODCUTTING, 50);
        book.diary("kourend:hard", VarPlayerID.KOUREND_ACHIEVEMENT_DIARY, 26).level(Skill.WOODCUTTING, 60);
        book.diary("kourend:hard", VarPlayerID.KOUREND_ACHIEVEMENT_DIARY, 27).after(Quest.THE_FORSAKEN_TOWER)
            .level(Skill.SMITHING, 70);
        book.diary("kourend:hard", VarPlayerID.KOUREND_ACHIEVEMENT_DIARY, 29).level(Skill.MINING, 65);
        book.diary("kourend:hard", VarPlayerID.KOUREND_ACHIEVEMENT_DIARY, 31).level(Skill.FARMING, 74);
        book.diary("kourend:hard", VarPlayerID.KOUREND_ACHIEVEMENT_DIARY2, 1).level(Skill.THIEVING, 49);
        book.diary("kourend:hard", VarPlayerID.KOUREND_ACHIEVEMENT_DIARY2, 2).level(Skill.SLAYER, 62);
        book.diary("kourend:hard", VarPlayerID.KOUREND_ACHIEVEMENT_DIARY2, 3).after(Quest.DREAM_MENTOR)
            .level(Skill.MAGIC, 66);
        book.diary("kourend:elite", VarPlayerID.KOUREND_ACHIEVEMENT_DIARY2, 4).level(Skill.RUNECRAFT, 77)
            .level(Skill.MINING, 38).level(Skill.CRAFTING, 38);
        book.diary("kourend:elite", VarPlayerID.KOUREND_ACHIEVEMENT_DIARY2, 5).level(Skill.WOODCUTTING, 90);
        book.diary("kourend:elite", VarPlayerID.KOUREND_ACHIEVEMENT_DIARY2, 7).level(Skill.FISHING, 82)
            .level(Skill.COOKING, 84);
        book.diary("kourend:elite", VarPlayerID.KOUREND_ACHIEVEMENT_DIARY2, 8).level(Skill.SLAYER, 95);
        book.diary("kourend:elite", VarPlayerID.KOUREND_ACHIEVEMENT_DIARY2, 9).level(Skill.MAGIC, 90);
        book.diary("kourend:elite", VarPlayerID.KOUREND_ACHIEVEMENT_DIARY2, 11).level(Skill.FARMING, 85)
            .level(Skill.FLETCHING, 40);
    }

    private static void lumbridge(AchievementBook book)
    {
        book.diary("lumbridge:easy", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY, 2).level(Skill.SLAYER, 7);
        book.diary("lumbridge:easy", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY, 3).after(Quest.RUNE_MYSTERIES);
        book.diary("lumbridge:easy", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY, 4).level(Skill.RUNECRAFT, 5);
        book.diary("lumbridge:easy", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY, 7).level(Skill.WOODCUTTING, 15)
            .level(Skill.FIREMAKING, 15);
        book.diary("lumbridge:easy", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY, 9).level(Skill.FISHING, 15);
        book.diary("lumbridge:easy", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY, 10).after(Quest.COOKS_ASSISTANT);
        book.diary("lumbridge:easy", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY, 11).level(Skill.MINING, 15);
        book.diary("lumbridge:medium", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY, 13).level(Skill.AGILITY, 20);
        book.diary("lumbridge:medium", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY, 14).level(Skill.AGILITY, 8)
            .level(Skill.STRENGTH, 19).level(Skill.RANGED, 37);
        book.diary("lumbridge:medium", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY, 15).after(Quest.ANIMAL_MAGNETISM)
            .level(Skill.RANGED, 50);
        book.diary("lumbridge:medium", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY, 16)
            .after(Quest.FAIRYTALE_II__CURE_A_QUEEN);
        book.diary("lumbridge:medium", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY, 17).level(Skill.MAGIC, 31);
        book.diary("lumbridge:medium", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY, 18).level(Skill.FISHING, 30);
        book.diary("lumbridge:medium", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY, 19).level(Skill.CRAFTING, 38);
        book.diary("lumbridge:medium", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY, 20).level(Skill.WOODCUTTING, 30);
        book.diary("lumbridge:medium", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY, 21).level(Skill.THIEVING, 38);
        book.diary("lumbridge:medium", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY, 22).after(Quest.LOST_CITY)
            .minimum("combat", 70, "combat level 70");
        book.diary("lumbridge:medium", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY, 23).level(Skill.HUNTER, 42);
        book.diary("lumbridge:medium", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY, 24).level(Skill.RUNECRAFT, 23);
        book.diary("lumbridge:hard", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY, 25).level(Skill.MAGIC, 60);
        book.diary("lumbridge:hard", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY, 26).after(Quest.LOST_CITY)
            .level(Skill.AGILITY, 46);
        book.diary("lumbridge:hard", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY, 27).after(Quest.LOST_CITY)
            .level(Skill.RUNECRAFT, 59);
        book.diary("lumbridge:hard", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY, 28).level(Skill.WOODCUTTING, 57);
        book.diary("lumbridge:hard", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY, 29).after(Quest.TEARS_OF_GUTHIX);
        book.diary("lumbridge:hard", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY, 30)
            .after(Quest.ANOTHER_SLICE_OF_HAM);
        book.diary("lumbridge:hard", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY, 31)
            .after(Quest.RECIPE_FOR_DISASTER);
        book.diary("lumbridge:hard", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY2, 0).level(Skill.FARMING, 63);
        book.diary("lumbridge:hard", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY2, 1).level(Skill.FIREMAKING, 65);
        book.diary("lumbridge:hard", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY2, 2).level(Skill.PRAYER, 52);
        book.diary("lumbridge:hard", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY2, 3).level(Skill.CRAFTING, 70)
            .level(Skill.MAGIC, 57);
        book.diary("lumbridge:elite", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY2, 4)
            .after(Quest.DEATH_TO_THE_DORGESHUUN).level(Skill.THIEVING, 78);
        book.diary("lumbridge:elite", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY2, 5)
            .after(Quest.DEATH_TO_THE_DORGESHUUN).level(Skill.AGILITY, 70).level(Skill.RANGED, 70)
            .level(Skill.STRENGTH, 70);
        book.diary("lumbridge:elite", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY2, 6).level(Skill.WOODCUTTING, 75);
        book.diary("lumbridge:elite", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY2, 7).level(Skill.SMITHING, 88);
        book.diary("lumbridge:elite", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY2, 8).level(Skill.RUNECRAFT, 76);
        book.diary("lumbridge:elite", VarPlayerID.LUMB_DRAY_ACHIEVEMENT_DIARY2, 9).cape();
    }

    private static void morytania(AchievementBook book)
    {
        book.diary("morytania:easy", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 1).after(Quest.PRIEST_IN_PERIL)
            .level(Skill.CRAFTING, 15);
        book.diary("morytania:easy", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 2).after(Quest.GHOSTS_AHOY)
            .after(Quest.PRIEST_IN_PERIL).level(Skill.COOKING, 12);
        book.diary("morytania:easy", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 3).after(Quest.PRIEST_IN_PERIL)
            .minimum("combat", 20, "combat level 20");
        book.diary("morytania:easy", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 4).after(Quest.PRIEST_IN_PERIL)
            .level(Skill.SLAYER, 15);
        book.diary("morytania:easy", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 5).after(Quest.PRIEST_IN_PERIL);
        book.diary("morytania:easy", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 6).after(Quest.PRIEST_IN_PERIL);
        book.diary("morytania:easy", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 7).after(Quest.PRIEST_IN_PERIL);
        book.diary("morytania:easy", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 8).after(Quest.PRIEST_IN_PERIL)
            .level(Skill.FARMING, 47);
        book.diary("morytania:easy", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 9).after(Quest.PRIEST_IN_PERIL);
        book.diary("morytania:easy", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 10).after(Quest.PRIEST_IN_PERIL);
        book.diary("morytania:easy", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 11).after(Quest.NATURE_SPIRIT)
            .after(Quest.PRIEST_IN_PERIL);
        book.diary("morytania:medium", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 12).after(Quest.PRIEST_IN_PERIL)
            .level(Skill.HUNTER, 29);
        book.diary("morytania:medium", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 13).after(Quest.PRIEST_IN_PERIL)
            .level(Skill.AGILITY, 40);
        book.diary("morytania:medium", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 14).after(Quest.PRIEST_IN_PERIL)
            .level(Skill.WOODCUTTING, 45);
        book.diary("morytania:medium", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 15).after(Quest.PRIEST_IN_PERIL);
        book.diary("morytania:medium", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 16)
            .after(Quest.LAIR_OF_TARN_RAZORLOR).after(Quest.PRIEST_IN_PERIL).level(Skill.SLAYER, 40);
        book.diary("morytania:medium", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 17).after(Quest.CABIN_FEVER)
            .after(Quest.PRIEST_IN_PERIL).level(Skill.COOKING, 40);
        book.diary("morytania:medium", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 18).after(Quest.NATURE_SPIRIT)
            .after(Quest.PRIEST_IN_PERIL);
        book.diary("morytania:medium", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 19).after(Quest.DWARF_CANNON)
            .after(Quest.PRIEST_IN_PERIL).level(Skill.SMITHING, 35);
        book.diary("morytania:medium", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 20).after(Quest.RUM_DEAL)
            .after(Quest.PRIEST_IN_PERIL).level(Skill.SLAYER, 42);
        book.diary("morytania:medium", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 21).after(Quest.GHOSTS_AHOY)
            .after(Quest.PRIEST_IN_PERIL);
        book.diary("morytania:medium", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 22)
            .after(Quest.IN_AID_OF_THE_MYREQUE).after(Quest.PRIEST_IN_PERIL).level(Skill.HERBLORE, 22);
        book.diary("morytania:hard", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 23).after(Quest.DESERT_TREASURE_I)
            .after(Quest.PRIEST_IN_PERIL).level(Skill.MAGIC, 66).level(Skill.CONSTRUCTION, 50);
        book.diary("morytania:hard", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 24).after(Quest.PRIEST_IN_PERIL)
            .level(Skill.AGILITY, 71);
        book.diary("morytania:hard", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 25)
            .after(Quest.THE_GREAT_BRAIN_ROBBERY).after(Quest.PRIEST_IN_PERIL).level(Skill.FARMING, 47);
        book.diary("morytania:hard", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 26).after(Quest.CABIN_FEVER)
            .after(Quest.PRIEST_IN_PERIL).level(Skill.WOODCUTTING, 50).level(Skill.FIREMAKING, 50);
        book.diary("morytania:hard", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 27)
            .after(Quest.IN_AID_OF_THE_MYREQUE).after(Quest.PRIEST_IN_PERIL);
        book.diary("morytania:hard", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 28).after(Quest.CABIN_FEVER)
            .after(Quest.PRIEST_IN_PERIL).level(Skill.SLAYER, 58);
        book.diary("morytania:hard", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 29).after(Quest.PRIEST_IN_PERIL)
            .level(Skill.FARMING, 53);
        book.diary("morytania:hard", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY, 30).after(Quest.NATURE_SPIRIT)
            .after(Quest.KINGS_RANSOM).after(Quest.PRIEST_IN_PERIL).level(Skill.PRAYER, 70)
            .level(Skill.DEFENCE, 70);
        book.diary("morytania:hard", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY2, 1).after(Quest.PRIEST_IN_PERIL)
            .level(Skill.AGILITY, 65);
        book.diary("morytania:hard", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY2, 2).after(Quest.HAUNTED_MINE)
            .after(Quest.PRIEST_IN_PERIL).level(Skill.MINING, 55);
        book.diary("morytania:elite", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY2, 3)
            .after(Quest.IN_AID_OF_THE_MYREQUE).after(Quest.PRIEST_IN_PERIL).level(Skill.FISHING, 96)
            .level(Skill.STRENGTH, 76);
        book.diary("morytania:elite", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY2, 4).after(Quest.SHADES_OF_MORTTON)
            .after(Quest.PRIEST_IN_PERIL).level(Skill.FIREMAKING, 80);
        book.diary("morytania:elite", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY2, 5).after(Quest.LUNAR_DIPLOMACY)
            .after(Quest.PRIEST_IN_PERIL).level(Skill.MAGIC, 83);
        book.diary("morytania:elite", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY2, 6).after(Quest.PRIEST_IN_PERIL)
            .level(Skill.CRAFTING, 84);
        book.diary("morytania:elite", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY2, 7).after(Quest.PRIEST_IN_PERIL)
            .level(Skill.SLAYER, 85);
        book.diary("morytania:elite", VarPlayerID.MORYTANIA_ACHIEVEMENT_DIARY2, 8).after(Quest.PRIEST_IN_PERIL)
            .level(Skill.DEFENCE, 70).level(Skill.ATTACK, 70).level(Skill.MAGIC, 70).level(Skill.STRENGTH, 70)
            .level(Skill.RANGED, 70);
    }

    private static void varrock(AchievementBook book)
    {
        book.diary("varrock:easy", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY, 2).after(Quest.RUNE_MYSTERIES);
        book.diary("varrock:easy", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY, 3).level(Skill.MINING, 15);
        book.diary("varrock:easy", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY, 6).level(Skill.AGILITY, 13);
        book.diary("varrock:easy", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY, 10).level(Skill.CRAFTING, 8);
        book.diary("varrock:easy", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY, 11)
            .minimum("kudos", 50, "50 museum kudos");
        book.diary("varrock:easy", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY, 12).level(Skill.RUNECRAFT, 9);
        book.diary("varrock:easy", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY, 13).level(Skill.FISHING, 20);
        book.diary("varrock:easy", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY, 14).level(Skill.THIEVING, 5);
        book.diary("varrock:medium", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY, 16)
            .minimum("qp", 32, "32 quest points");
        book.diary("varrock:medium", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY, 18).after(Quest.GERTRUDES_CAT)
            .after(Quest.GARDEN_OF_TRANQUILLITY);
        book.diary("varrock:medium", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY, 19).after(Quest.TREE_GNOME_VILLAGE);
        book.diary("varrock:medium", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY, 21).after(Quest.A_SOULS_BANE);
        book.diary("varrock:medium", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY, 22).after(Quest.THE_DIG_SITE)
            .level(Skill.MAGIC, 49);
        book.diary("varrock:medium", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY, 23).level(Skill.MAGIC, 25);
        book.diary("varrock:medium", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY, 24)
            .minimum("combat", 40, "combat level 40");
        book.diary("varrock:medium", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY, 26)
            .after(Quest.GARDEN_OF_TRANQUILLITY).level(Skill.FARMING, 25);
        book.diary("varrock:medium", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY, 27).after(Quest.ENLIGHTENED_JOURNEY)
            .level(Skill.FARMING, 30).level(Skill.FIREMAKING, 40);
        book.diary("varrock:medium", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY, 28).level(Skill.AGILITY, 30);
        book.diary("varrock:hard", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY, 29).level(Skill.HUNTER, 69);
        book.diary("varrock:hard", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY, 30)
            .minimum("kudos", 153, "153 museum kudos");
        book.diary("varrock:hard", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY, 31).level(Skill.WOODCUTTING, 57);
        book.diary("varrock:hard", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY2, 0).after(Quest.DESERT_TREASURE_I)
            .level(Skill.MAGIC, 54);
        book.diary("varrock:hard", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY2, 2).level(Skill.WOODCUTTING, 60)
            .level(Skill.FIREMAKING, 60);
        book.diary("varrock:hard", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY2, 3).level(Skill.CONSTRUCTION, 50);
        book.diary("varrock:hard", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY2, 4).level(Skill.FARMING, 68)
            .level(Skill.WOODCUTTING, 60);
        book.diary("varrock:hard", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY2, 5).level(Skill.PRAYER, 52);
        book.diary("varrock:hard", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY2, 6).level(Skill.AGILITY, 51);
        book.diary("varrock:elite", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY2, 7).after(Quest.DRUIDIC_RITUAL)
            .level(Skill.HERBLORE, 90);
        book.diary("varrock:elite", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY2, 8).after(Quest.DREAM_MENTOR)
            .level(Skill.MAGIC, 86);
        book.diary("varrock:elite", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY2, 9).level(Skill.COOKING, 95);
        book.diary("varrock:elite", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY2, 10).after(Quest.THE_TOURIST_TRAP)
            .level(Skill.SMITHING, 89).level(Skill.FLETCHING, 81);
        book.diary("varrock:elite", VarPlayerID.VARROCK_ACHIEVEMENT_DIARY2, 11).level(Skill.RUNECRAFT, 78);
    }

    private static void western(AchievementBook book)
    {
        book.diary("western:easy", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY, 1).level(Skill.HUNTER, 9);
        book.diary("western:easy", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY, 2)
            .minimum("combat", 40, "combat level 40");
        book.diary("western:easy", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY, 3).level(Skill.MINING, 15);
        book.diary("western:easy", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY, 6).after(Quest.BIG_CHOMPY_BIRD_HUNTING);
        book.diary("western:easy", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY, 7)
            .minimum("combat", 40, "combat level 40");
        book.diary("western:easy", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY, 9).after(Quest.RUNE_MYSTERIES);
        book.diary("western:easy", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY, 10).level(Skill.FLETCHING, 20);
        book.diary("western:medium", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY, 12).after(Quest.TREE_GNOME_VILLAGE)
            .after(Quest.THE_GRAND_TREE).level(Skill.AGILITY, 37);
        book.diary("western:medium", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY, 13).after(Quest.TREE_GNOME_VILLAGE);
        book.diary("western:medium", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY, 14).level(Skill.HUNTER, 31);
        book.diary("western:medium", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY, 15).after(Quest.MONKEY_MADNESS_I)
            .level(Skill.FISHING, 46);
        book.diary("western:medium", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY, 16).after(Quest.MONKEY_MADNESS_I)
            .level(Skill.WOODCUTTING, 35).level(Skill.FIREMAKING, 35);
        book.diary("western:medium", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY, 17)
            .minimum("combat", 70, "combat level 70");
        book.diary("western:medium", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY, 18).after(Quest.THE_GRAND_TREE)
            .after(Quest.ONE_SMALL_FAVOUR);
        book.diary("western:medium", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY, 19)
            .after(Quest.BIG_CHOMPY_BIRD_HUNTING);
        book.diary("western:medium", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY, 20).after(Quest.EAGLES_PEAK);
        book.diary("western:medium", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY, 21).level(Skill.COOKING, 42);
        book.diary("western:medium", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY, 23)
            .after(Quest.THE_EYES_OF_GLOUPHRIE);
        book.diary("western:medium", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY, 24).after(Quest.THE_GRAND_TREE)
            .level(Skill.MINING, 40);
        book.diary("western:hard", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY, 25).after(Quest.ROVING_ELVES)
            .level(Skill.RANGED, 70);
        book.diary("western:hard", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY, 26).after(Quest.SWAN_SONG)
            .level(Skill.FISHING, 62).level(Skill.COOKING, 62);
        book.diary("western:hard", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY, 27)
            .minimum("combat", 100, "combat level 100");
        book.diary("western:hard", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY, 28).level(Skill.HUNTER, 69);
        book.diary("western:hard", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY, 29).after(Quest.MONKEY_MADNESS_I)
            .level(Skill.AGILITY, 48);
        book.diary("western:hard", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY, 30).after(Quest.MONKEY_MADNESS_I)
            .level(Skill.WOODCUTTING, 50).level(Skill.FIREMAKING, 50);
        book.diary("western:hard", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY, 31).after(Quest.REGICIDE)
            .level(Skill.MINING, 70);
        book.diary("western:hard", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY2, 0).after(Quest.MOURNINGS_END_PART_I)
            .level(Skill.FARMING, 68);
        book.diary("western:hard", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY2, 1)
            .after(Quest.BIG_CHOMPY_BIRD_HUNTING);
        book.diary("western:hard", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY2, 2).after(Quest.ROVING_ELVES)
            .level(Skill.CONSTRUCTION, 65);
        book.diary("western:hard", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY2, 3).after(Quest.REGICIDE);
        book.diary("western:hard", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY2, 4).after(Quest.RECIPE_FOR_DISASTER)
            .level(Skill.MAGIC, 64);
        book.diary("western:hard", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY2, 5).level(Skill.THIEVING, 75);
        book.diary("western:elite", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY2, 6).after(Quest.REGICIDE)
            .level(Skill.FLETCHING, 85);
        book.diary("western:elite", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY2, 7).level(Skill.SLAYER, 93);
        book.diary("western:elite", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY2, 8).level(Skill.FARMING, 75);
        book.diary("western:elite", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY2, 9).after(Quest.UNDERGROUND_PASS)
            .level(Skill.AGILITY, 85);
        book.diary("western:elite", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY2, 12).level(Skill.PRAYER, 22)
            .level(Skill.ATTACK, 42).level(Skill.STRENGTH, 42).level(Skill.DEFENCE, 42)
            .level(Skill.HITPOINTS, 42).level(Skill.RANGED, 42).level(Skill.MAGIC, 42)
            .minimum("combat", 40, "combat level 40");
        book.diary("western:elite", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY2, 13)
            .after(Quest.BIG_CHOMPY_BIRD_HUNTING);
        book.diary("western:elite", VarPlayerID.WESTERN_ACHIEVEMENT_DIARY2, 14).after(Quest.MOURNINGS_END_PART_I)
            .level(Skill.THIEVING, 85);
    }

    private static void wilderness(AchievementBook book)
    {
        book.diary("wilderness:easy", VarPlayerID.WILDERNESS_ACHIEVEMENT_DIARY, 1).level(Skill.MAGIC, 21);
        book.diary("wilderness:easy", VarPlayerID.WILDERNESS_ACHIEVEMENT_DIARY, 6).level(Skill.AGILITY, 15);
        book.diary("wilderness:easy", VarPlayerID.WILDERNESS_ACHIEVEMENT_DIARY, 10).level(Skill.MINING, 15);
        book.diary("wilderness:easy", VarPlayerID.WILDERNESS_ACHIEVEMENT_DIARY, 11).after(Quest.ENTER_THE_ABYSS);
        book.diary("wilderness:medium", VarPlayerID.WILDERNESS_ACHIEVEMENT_DIARY, 13).level(Skill.MINING, 55);
        book.diary("wilderness:medium", VarPlayerID.WILDERNESS_ACHIEVEMENT_DIARY, 14)
            .level(Skill.WOODCUTTING, 61);
        book.diary("wilderness:medium", VarPlayerID.WILDERNESS_ACHIEVEMENT_DIARY, 15).level(Skill.AGILITY, 60)
            .level(Skill.STRENGTH, 60);
        book.diary("wilderness:medium", VarPlayerID.WILDERNESS_ACHIEVEMENT_DIARY, 16).level(Skill.AGILITY, 52);
        book.diary("wilderness:medium", VarPlayerID.WILDERNESS_ACHIEVEMENT_DIARY, 20).level(Skill.MAGIC, 60);
        book.diary("wilderness:medium", VarPlayerID.WILDERNESS_ACHIEVEMENT_DIARY, 21).level(Skill.AGILITY, 60)
            .level(Skill.STRENGTH, 60).level(Skill.SLAYER, 50);
        book.diary("wilderness:medium", VarPlayerID.WILDERNESS_ACHIEVEMENT_DIARY, 23).after(Quest.BETWEEN_A_ROCK)
            .level(Skill.SMITHING, 50);
        book.diary("wilderness:medium", VarPlayerID.WILDERNESS_ACHIEVEMENT_DIARY, 24).level(Skill.AGILITY, 82);
        book.diary("wilderness:hard", VarPlayerID.WILDERNESS_ACHIEVEMENT_DIARY, 25).after(Quest.MAGE_ARENA_I)
            .level(Skill.MAGIC, 60);
        book.diary("wilderness:hard", VarPlayerID.WILDERNESS_ACHIEVEMENT_DIARY, 26).level(Skill.MAGIC, 66);
        book.diary("wilderness:hard", VarPlayerID.WILDERNESS_ACHIEVEMENT_DIARY, 27).level(Skill.HUNTER, 67);
        book.diary("wilderness:hard", VarPlayerID.WILDERNESS_ACHIEVEMENT_DIARY, 28).level(Skill.SMITHING, 75);
        book.diary("wilderness:hard", VarPlayerID.WILDERNESS_ACHIEVEMENT_DIARY2, 0).after(Quest.TROLL_STRONGHOLD)
            .level(Skill.AGILITY, 64);
        book.diary("wilderness:hard", VarPlayerID.WILDERNESS_ACHIEVEMENT_DIARY2, 1).level(Skill.AGILITY, 60)
            .level(Skill.STRENGTH, 60).level(Skill.SLAYER, 68);
        book.diary("wilderness:hard", VarPlayerID.WILDERNESS_ACHIEVEMENT_DIARY2, 2).level(Skill.FISHING, 53)
            .level(Skill.HERBLORE, 25);
        book.diary("wilderness:elite", VarPlayerID.WILDERNESS_ACHIEVEMENT_DIARY2, 5)
            .after(Quest.DESERT_TREASURE_I).level(Skill.MAGIC, 96);
        book.diary("wilderness:elite", VarPlayerID.WILDERNESS_ACHIEVEMENT_DIARY2, 7).level(Skill.FISHING, 85)
            .level(Skill.COOKING, 90);
        book.diary("wilderness:elite", VarPlayerID.WILDERNESS_ACHIEVEMENT_DIARY2, 8).level(Skill.MINING, 85)
            .level(Skill.SMITHING, 90);
        book.diary("wilderness:elite", VarPlayerID.WILDERNESS_ACHIEVEMENT_DIARY2, 9).level(Skill.THIEVING, 84);
        book.diary("wilderness:elite", VarPlayerID.WILDERNESS_ACHIEVEMENT_DIARY2, 10).level(Skill.AGILITY, 60)
            .level(Skill.STRENGTH, 60).level(Skill.SLAYER, 83);
        book.diary("wilderness:elite", VarPlayerID.WILDERNESS_ACHIEVEMENT_DIARY2, 11)
            .level(Skill.WOODCUTTING, 75).level(Skill.FIREMAKING, 75);
    }
}
