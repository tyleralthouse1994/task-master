package app.taskmaster;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * OSRS build 243. Entries are canonical item IDs from collection log pages.
 * Source and refresh instructions are in docs/LOGDATA.md.
 * No label for a boss drop enters the named-item pool.
 */
final class LogData
{
    private LogData() {}

    static final Map<Integer, Integer> REPLACEMENTS = replacements();
    static final Set<Integer> PETS = items(13262, 22746, 13178, 13247, 11995, 12651, 12816, 12644, 12643, 12645, 13225, 12650, 12646,
            21748, 21291, 12647, 12653, 12655, 12649, 12652, 13181, 21273, 12648, 13177, 13179, 21992,
            20693, 12921, 20851, 22473, 19730, 12703, 13320, 13321, 13322, 13324, 20659, 20661, 20663,
            20665, 21509, 13071, 23495, 23760, 23757, 24491, 25348, 25602, 26348, 26901, 27352, 27590,
            28246, 28250, 28248, 28252, 28801, 28960, 28962, 29836, 30152, 30154, 30622, 30888, 31130,
            31283, 31285, 33124, 33642, 34040, 34042, 34646);
    static final Set<Integer> JARS = items(12007, 12885, 12936, 13245, 13277, 19701, 21745, 22106, 23064, 23525, 24495, 25521, 25524,
            29786, 32921, 34030);

    static final Map<String, Set<Integer>> BOSSES = bosses();
    static final Map<String, Set<Integer>> RAIDS = raids();
    static final Map<String, Set<Integer>> MINIGAMES = minigames();
    static final Map<String, Set<Integer>> OTHER = other();
    static final Map<Integer, String> NAMED = named();

    // The six standard clue pages exclude pets. The two overlaps are
    // assigned to Easy and Elite before calculating completion percentages.
    static final Map<String, Set<Integer>> CLUE_PAGES = cluePages();
    static final Map<String, Set<Integer>> CLUES = clueGoals();
    static final Map<String, String> ENCOUNTERS = encounterGoals();

    // Includes clue rare pages, shared rewards and scroll cases for reconciling
    // with the game's account-wide count. They never create a clue objective.
    static final Set<Integer> ALL = all();

    private static Set<Integer> items(int... ids)
    {
        Set<Integer> out = new LinkedHashSet<>();
        for (int id : ids)
        {
            out.add(id);
        }
        return Collections.unmodifiableSet(out);
    }

    private static Set<Integer> all()
    {
        Set<Integer> out = new LinkedHashSet<>(PETS);
        out.addAll(JARS);
        out.addAll(NAMED.keySet());
        BOSSES.values().forEach(out::addAll);
        RAIDS.values().forEach(out::addAll);
        MINIGAMES.values().forEach(out::addAll);
        OTHER.values().forEach(out::addAll);
        CLUE_PAGES.values().forEach(out::addAll);
        out.addAll(items(3481, 3483, 3485, 3486, 3488, 3827, 3828, 3829, 3830, 3831, 3832, 3833, 3834,
            3835, 3836, 3837, 3838, 7329, 7330, 7331, 10326, 10327, 10330, 10332, 10334, 10336,
            10338, 10340, 10342, 10344, 10346, 10348, 10350, 10352, 10476, 12371, 12389, 12391, 12402,
            12403, 12404, 12405, 12406, 12407, 12408, 12409, 12410, 12411, 12422, 12424, 12426, 12437,
            12613, 12614, 12615, 12616, 12617, 12618, 12619, 12620, 12621, 12622, 12623, 12624, 12642,
            20005, 20011, 20014, 20017, 20059, 20146, 20149, 20152, 20155, 20158, 20161, 20220, 20223,
            20226, 20229, 20232, 20235, 20238, 21387, 23242, 23258, 23261, 23264, 23267, 23276, 23279,
            23282, 23336, 23339, 23342, 23345, 30902, 30904, 30906, 30908, 30910, 30912, 30914, 30916,
            30918, 30920, 30922, 30924, 30926));
        return Collections.unmodifiableSet(out);
    }

    private static Map<String, Set<Integer>> clueGoals()
    {
        Map<String, Set<Integer>> out = new LinkedHashMap<>();
        for (Map.Entry<String, Set<Integer>> page : CLUE_PAGES.entrySet())
        {
            Set<Integer> unique = new LinkedHashSet<>(page.getValue());
            // Black pickaxe appears on Beginner and Easy. Ring of 3rd age
            // appears on Elite and Master. Assign once per Collection Log Master.
            if (!page.getKey().equals("Easy")) unique.remove(12297);
            if (!page.getKey().equals("Elite")) unique.remove(23185);
            unique.removeAll(PETS);
            unique.removeAll(JARS);
            out.put(page.getKey(), Collections.unmodifiableSet(unique));
        }
        return Collections.unmodifiableMap(out);
    }

    private static Map<Integer, Integer> replacements()
    {
        Map<Integer, Integer> out = new LinkedHashMap<>();
        out.put(10859, 25617);
        out.put(10877, 25618);
        out.put(10878, 25619);
        out.put(10879, 25620);
        out.put(10880, 25621);
        out.put(10881, 25622);
        out.put(10882, 25623);
        out.put(13273, 25624);
        out.put(24882, 25629);
        out.put(12020, 25628);
        out.put(12019, 25627);
        out.put(12854, 25630);
        out.put(29990, 29992);
        out.put(30803, 30805);
        return Collections.unmodifiableMap(out);
    }

    private static Map<String, Set<Integer>> bosses()
    {
        Map<String, Set<Integer>> out = new LinkedHashMap<>();
        out.put("Abyssal Sire", items(25624, 7979, 13274, 13275, 13276, 13265, 4151));
        out.put("Alchemical Hydra", items(22966, 22988, 22983, 22971, 22973, 22969, 22804, 20849, 23077));
        out.put("Amoxliatl", items(29889, 29892, 29895));
        out.put("Araxxor", items(29784, 29782, 29799, 29790, 29792, 29794, 29788, 29781));
        out.put("Barrows Chests",
            items(4732, 4708, 4716, 4724, 4745, 4753, 4736, 4712, 4720, 4728, 4749, 4757, 4738,
            4714, 4722, 4730, 4751, 4759, 4734, 4710, 4718, 4726, 4747, 4755, 4740));
        out.put("Brutus", items(33101, 33091, 33093));
        out.put("Bryophyta", items(22372));
        out.put("Callisto and Artio", items(12603, 11920, 7158, 27667, 27681));
        out.put("Cerberus", items(13227, 13229, 13231, 13233, 13249));
        out.put("Chaos Elemental", items(11920, 7158));
        out.put("Chaos Fanatic", items(11928, 11931));
        out.put("Commander Zilyana", items(11785, 11814, 11838, 13256, 11818, 11820, 11822));
        out.put("Corporeal Beast", items(12819, 12823, 12827, 12833, 12829));
        out.put("Crazy Archaeologist", items(11929, 11932, 11990));
        out.put("Dagannoth Kings", items(6737, 6733, 6731, 6735, 6739, 6724, 6562));
        out.put("Deranged Archaeologist", items(30895));
        out.put("Doom of Mokhaiotl", items(31088, 31115, 31109, 31099, 31111));
        out.put("Duke Sucellus", items(28321, 26241, 26243, 26245, 28281, 28270, 28333, 28276, 28334));
        out.put("The Fight Caves", items(6570));
        out.put("Fortis Colosseum", items(28947, 28936, 28939, 28933, 28942, 28919, 28924, 6571));
        out.put("The Gauntlet", items(23956, 4207, 25859, 23859));
        out.put("General Graardor", items(11832, 11834, 11836, 11812, 11818, 11820, 11822));
        out.put("Giant Mole", items(7418, 7416, 33382));
        out.put("Grotesque Guardians", items(21730, 21736, 21739, 21742, 21726));
        out.put("Hespori", items(22994, 22883, 22885, 22881));
        out.put("The Hueycoatl", items(30070, 30066, 30068, 30085, 30088));
        out.put("The Inferno", items(21295));
        out.put("Kalphite Queen", items(7981, 7158, 3140, 11920));
        out.put("King Black Dragon", items(7980, 11920, 11286));
        out.put("Kraken", items(12004, 11905));
        out.put("Kree'arra", items(11826, 11828, 11830, 11810, 11818, 11820, 11822));
        out.put("K'ril Tsutsaroth", items(11791, 11824, 11787, 11816, 11818, 11820, 11822));
        out.put("The Leviathan", items(28325, 26241, 26243, 26245, 28283, 28274, 28332, 28276, 28334));
        out.put("The Mad Angel", items(34027, 34033, 21726));
        out.put("Maggot King", items(33631, 33634));
        out.put("Moons of Peril",
            items(29004, 29007, 29010, 29000, 29013, 29016, 29019, 28988, 29022, 29025, 29028, 28997, 28991));
        out.put("Nex", items(26370, 26372, 26235, 26376, 26378, 26380, 26231));
        out.put("The Nightmare",
            items(24417, 24419, 24420, 24421, 24422, 24514, 24511, 24517, 25837, 25838));
        out.put("Obor", items(20756));
        out.put("Phantom Muspah", items(27614, 27627, 27643, 27622, 27616));
        out.put("Royal Titans", items(30626, 30627, 30637, 30628, 30631, 30640));
        out.put("Sarachnis", items(23517, 23528, 33133));
        out.put("Scorpia", items(11930, 11933, 7158));
        out.put("Scurrius", items(28798));
        out.put("Shellbane Gryphon", items(31245, 31235));
        out.put("Skotizo", items(21275, 19685, 6571, 19677));
        out.put("Tempoross",
            items(25559, 25592, 25594, 25596, 25598, 25576, 25578, 25580, 25582, 21028, 25588));
        out.put("Thermonuclear Smoke Devil", items(12002, 11998, 3140));
        out.put("Vardorvis", items(28319, 26241, 26243, 26245, 28285, 28268, 28330, 28276, 28334));
        out.put("Venenatis and Spindel", items(12605, 11920, 7158, 27670, 27687));
        out.put("Vet'ion and Calvar'ion", items(12601, 11920, 7158, 27673, 27684));
        out.put("Vorkath", items(21907, 11286, 22006, 22111));
        out.put("The Whisperer", items(28323, 26241, 26243, 26245, 28279, 28272, 28331, 28276, 28334));
        out.put("Wintertodt", items(20716, 20718, 20704, 20708, 20706, 20710, 20712, 20720, 6739));
        out.put("Yama",
            items(30775, 30765, 30750, 30753, 30756, 30759, 30806, 30763, 30805, 30795));
        out.put("Zalcano", items(23953, 23908, 6571));
        out.put("Zulrah", items(13200, 13201, 12932, 12927, 12922, 12938, 6571, 12934));
        return Collections.unmodifiableMap(out);
    }

    private static Map<String, Set<Integer>> raids()
    {
        Map<String, Set<Integer>> out = new LinkedHashMap<>();
        out.put("Chambers of Xeric",
            items(22386, 20997, 21003, 21043, 13652, 21018, 21021, 21024, 21015, 21034, 21079, 21012, 21000,
            21047, 21027, 6573, 24670, 22388, 22390, 22392, 22394, 22396));
        out.put("The Fractured Archive",
            items(34717, 34681, 34727, 34719, 34679, 34675, 34677, 34673, 34671, 34669, 34722, 34659, 34661,
            34663, 34665, 34667));
        out.put("Theatre of Blood",
            items(22486, 22324, 22481, 22326, 22327, 22328, 22477, 22446, 22494, 22496, 22498, 22500, 22502,
            25746, 25742, 25744));
        out.put("Tombs of Amascut",
            items(27277, 25985, 27226, 27229, 27232, 25975, 26219, 27279, 27283, 27285, 27289, 30893, 27255,
            27248, 27372, 27293, 27257, 27259, 27261, 27263, 27265, 27377, 27378, 27379, 27380, 27381));
        return Collections.unmodifiableMap(out);
    }

    private static Map<String, Set<Integer>> minigames()
    {
        Map<String, Set<Integer>> out = new LinkedHashMap<>();
        out.put("Barbarian Assault",
            items(10548, 10550, 10549, 10547, 10551, 10555, 10552, 10553, 10589, 10564));
        out.put("Barracuda Trials", items(31732, 31733, 31734, 31744, 31745, 31746, 31756, 31757, 31758));
        out.put("Brimhaven Agility Arena", items(2996, 29482, 2997, 21061, 21067, 21070, 21073, 21076, 21064));
        out.put("Castle Wars",
            items(4071, 25165, 4069, 4068, 4072, 4070, 11893, 25163, 4506, 25169, 4504, 4503, 4507,
            4505, 11894, 25167, 4511, 25174, 4509, 4508, 4512, 4510, 11895, 25171, 4513, 4514,
            4515, 4516, 11891, 11892, 11898, 11896, 11897, 11899, 11900, 11901, 12637, 12638, 12639));
        out.put("Fishing Trawler", items(13258, 13259, 13260, 13261));
        out.put("Giants' Foundry", items(27023, 27025, 27027, 27029, 27021, 27012, 27014, 27017, 27019));
        out.put("Gnome Restaurant", items(9469, 9470, 9472, 9475));
        out.put("Guardians of the Rift",
            items(26792, 26798, 26813, 26807, 26809, 26811, 26850, 26852, 26854, 26856, 26815, 26822, 26820,
            26908, 26912, 26910));
        out.put("Hallowed Sepulchre",
            items(24711, 24719, 24721, 24723, 24725, 24727, 24731, 24729, 24733, 24740, 24844, 24763, 24765,
            24767, 24769, 24771));
        out.put("Last Man Standing",
            items(24189, 24190, 24191, 24192, 24195, 24198, 24201, 24204, 24868, 24869, 24870, 24871, 24207,
            24209, 24211, 24213, 24215, 24520, 12849, 24229, 12798, 21202, 12800, 12802, 12759, 12761,
            12763, 12757, 12771, 12769, 24217, 24219));
        out.put("Magic Training Arena",
            items(6908, 6910, 6912, 6914, 6918, 6916, 6924, 6920, 6922, 6889, 6926));
        out.put("Mahogany Homes", items(24884, 24872, 24874, 24876, 24878, 24880, 25629, 24885));
        out.put("Mastering Mixology", items(29974, 29978, 29982, 29986, 29992, 29996, 30002));
        out.put("Pest Control",
            items(8841, 8839, 8840, 8842, 11663, 11665, 11664, 11666, 13072, 13073));
        out.put("Rogues' Den", items(5554, 5553, 5555, 5557, 5556));
        out.put("Shades of Mort'ton",
            items(12851, 25630, 3470, 25442, 25445, 25448, 25451, 25454, 25438, 25434, 25436, 25440, 25474,
            25476));
        out.put("Soul Wars", items(25346, 25340));
        out.put("Temple Trekking", items(10941, 10939, 10940, 10933));
        out.put("Tithe Farm", items(13646, 13642, 13640, 13644, 13639, 13353, 13226));
        out.put("Trouble Brewing",
            items(8952, 8959, 8991, 8953, 8960, 8992, 8954, 8961, 8993, 8955, 8962, 8994, 8956,
            8963, 8995, 8957, 8964, 8996, 8958, 8965, 8997, 8966, 8967, 8968, 8969, 8970,
            8971, 8988, 8940, 8941));
        out.put("Vale Totems", items(31043, 31052, 31032, 31034));
        out.put("Volcanic Mine", items(21697, 25615, 21541, 27695, 29472, 29474, 29476, 29478));
        return Collections.unmodifiableMap(out);
    }

    private static Map<String, Set<Integer>> other()
    {
        Map<String, Set<Integer>> out = new LinkedHashMap<>();
        out.put("Aerial Fishing", items(22840, 22846, 22844, 22842, 22838, 13258, 13259, 13260, 13261));
        out.put("Boat Paints",
            items(32087, 32090, 32093, 32096, 32099, 32102, 32104, 32106, 32108, 32110, 32113));
        out.put("Camdozaal",
            items(25641, 25635, 25637, 25639, 25686, 25688, 25690, 25692, 25694, 25644));
        out.put("Champion's Challenge",
            items(6798, 6799, 6800, 6801, 6802, 6803, 6804, 6805, 6806, 6807, 21439));
        out.put("Chompy Bird Hunting",
            items(2978, 2979, 2980, 2981, 2982, 2983, 2984, 2985, 2986, 2987, 2988, 2989, 2990,
            2991, 2992, 2993, 2994, 2995));
        out.put("Colossal Wyrm Agility", items(30040, 30042, 30045, 30051, 30054, 30057, 30060, 30048));
        out.put("Creature Creation", items(25617, 25618, 25619, 25620, 25621, 25622, 25623));
        out.put("Cyclopes", items(8844, 8845, 8846, 8847, 8848, 8849, 8850, 12954));
        out.put("Elder Chaos Druids", items(20517, 20520, 20595));
        out.put("Forestry",
            items(28626, 28663, 10941, 10939, 10940, 10933, 28173, 28169, 28171, 28175, 28630, 28138, 28140,
            28146, 28166, 28613, 28177, 28620, 28622, 28618, 28616, 28655, 28674));
        out.put("Fossil Island Notes",
            items(21664, 21666, 21668, 21670, 21672, 21674, 21676, 21678, 21680, 21682));
        out.put("Glough's Experiments", items(19529, 19586, 19589, 19592, 19610, 19601));
        out.put("Hunter Guild", items(29309, 29263, 29265, 29267, 29269));
        out.put("Lost Schematics",
            items(32401, 32402, 32403, 32405, 32407, 32408, 32409, 32410, 32404, 32406, 33143, 33423));
        out.put("Monkey Backpacks", items(24862, 24866, 24864, 24867, 24865, 24863));
        out.put("Motherlode Mine", items(25627, 25628, 12013, 12014, 12015, 12016));
        out.put("My Notes",
            items(11341, 11342, 11343, 11344, 11345, 11346, 11347, 11348, 11349, 11350, 11351, 11352, 11353,
            11354, 11355, 11356, 11357, 11358, 11359, 11360, 11361, 11362, 11363, 11364, 11365, 11366));
        out.put("Ocean Encounters",
            items(31770, 31773, 31776, 31779, 31782, 31785, 31788, 31791, 31794, 31797, 31800));
        out.put("Prison of Ræun", items(35033, 35027, 35029));
        out.put("Random Events",
            items(6654, 6655, 6656, 6180, 6181, 6182, 7592, 7593, 7594, 7595, 7596, 3057, 3058,
            3059, 3060, 3061, 6183, 20590, 25129, 25131, 25133, 25135, 25137));
        out.put("Revenants",
            items(22542, 22547, 22552, 22557, 21817, 21804, 22305, 22302, 22299, 21813, 21810, 21807, 21802,
            21820));
        out.put("Rooftop Agility", items(11849, 11850, 11852, 11854, 11856, 11858, 11860));
        out.put("Sailing Miscellaneous",
            items(31996, 31406, 31916, 31946, 31952, 31954, 31959, 31961, 31949, 32115, 31989, 33074, 35031));
        out.put("Sea Treasures",
            items(32388, 32389, 32390, 32391, 32392, 32393, 32394, 32395, 32398, 32863, 32864, 32865, 32866,
            32867, 32868, 32869, 32870));
        out.put("Shayzien Armour",
            items(13357, 13358, 13359, 13360, 13361, 13362, 13363, 13364, 13365, 13366, 13367, 13368, 13369,
            13370, 13371, 13372, 13373, 13374, 13375, 13376, 13377, 13378, 13379, 13380, 13381));
        out.put("Shooting Stars", items(25539, 25547));
        out.put("Slayer",
            items(7975, 7976, 7977, 7978, 7979, 20724, 21270, 20736, 20730, 4151, 4153, 6665, 6666,
            11037, 11902, 34401, 20727, 8901, 21646, 21643, 21637, 6809, 10589, 11286, 4119, 4121,
            4123, 4125, 4127, 4129, 4131, 11840, 13265, 11908, 12004, 11235, 12002, 3140, 20849,
            21028, 21009, 22804, 22963, 22960, 22957, 22988, 22971, 22973, 22969, 4109, 4111, 4113,
            4115, 4117, 4099, 4101, 4103, 4105, 4107, 23047, 23050, 23053, 23056, 23059, 24268,
            32876, 24288, 24291, 24294, 24777, 26225, 26221, 26223, 26227, 26229, 28583, 29084, 29455,
            29806, 29889, 29892, 29895, 30957, 31081, 31084, 31086, 31996, 31243, 31235, 33663, 33661,
            34404, 34410, 34416, 34422));
        out.put("Tormented Demons", items(29580, 29574, 29684));
        out.put("TzHaar",
            items(6568, 6524, 6528, 6523, 6525, 6526, 6522, 21298, 21301, 21304));
        return Collections.unmodifiableMap(out);
    }

    private static Map<String, Set<Integer>> cluePages()
    {
        Map<String, Set<Integer>> out = new LinkedHashMap<>();
        out.put("Beginner",
            items(23285, 23288, 23291, 23294, 23297, 23300, 23303, 23306, 23309, 23312, 23315, 23318, 23321,
            23324, 23327, 12297));
        out.put("Easy",
            items(20211, 20217, 20214, 23351, 20205, 20208, 20166, 2587, 2583, 2585, 3472, 2589, 2595,
            2591, 2593, 3473, 2597, 7332, 7338, 7344, 7350, 7356, 10306, 10308, 10310, 10312,
            10314, 23366, 23369, 23372, 23375, 23378, 20193, 20184, 20187, 20190, 20196, 20178, 20169,
            20172, 20175, 20181, 12225, 12227, 12229, 12233, 12231, 12235, 12237, 12239, 12243, 12241,
            12215, 12217, 12219, 12223, 12221, 12205, 12207, 12209, 12213, 12211, 7362, 7366, 7364,
            7368, 23381, 23384, 7394, 7390, 7386, 7396, 7392, 7388, 12453, 12449, 12445, 12455,
            12451, 12447, 20199, 20202, 10458, 10464, 10462, 10466, 10460, 10468, 12193, 12195, 12253,
            12255, 12265, 12267, 10316, 10320, 10318, 10322, 10324, 2631, 2633, 2635, 2637, 12247,
            10392, 12245, 12249, 12251, 10398, 10394, 10396, 12375, 23363, 10404, 10424, 10406, 10426,
            10412, 10432, 10414, 10434, 10408, 10428, 10410, 10430, 10366, 23354, 12297, 23360, 23357,
            10280));
        out.put("Medium",
            items(2577, 2579, 12598, 23413, 23389, 2605, 2599, 2601, 3474, 2603, 2613, 2607, 2609,
            3475, 2611, 7334, 7340, 7346, 7352, 7358, 10296, 10298, 10300, 10302, 10304, 23392,
            23395, 23398, 23401, 23404, 12283, 12277, 12279, 12285, 12281, 12293, 12287, 12289, 12295,
            12291, 7370, 7372, 7378, 7380, 10452, 10446, 10454, 10448, 10456, 10450, 12203, 12197,
            12201, 12199, 12259, 12261, 12257, 12263, 12271, 12273, 12269, 12275, 7319, 7323, 7321,
            7327, 7325, 12309, 12311, 12313, 2645, 2647, 2649, 12299, 12301, 12303, 12305, 12307,
            12319, 20240, 20243, 12377, 20251, 20260, 20254, 20263, 20257, 20272, 20266, 20269, 12361,
            12428, 12359, 20246, 23407, 23410, 10416, 10436, 10418, 10438, 10400, 10420, 10402, 10422,
            12315, 12339, 12317, 12341, 12347, 12343, 12349, 12345, 20275, 10364, 10282));
        out.put("Hard",
            items(2581, 22231, 23227, 23232, 23237, 2627, 2623, 2625, 3477, 2629, 2619, 2615, 2617,
            3476, 2621, 2657, 2653, 2655, 3478, 2659, 2673, 2669, 2671, 3480, 2675, 2665,
            2661, 2663, 3479, 2667, 12466, 12460, 12462, 12464, 12468, 12476, 12470, 12472, 12474,
            12478, 12486, 12480, 12482, 12484, 12488, 7336, 7342, 7348, 7354, 7360, 10286, 10288,
            10290, 10292, 10294, 23209, 23212, 23215, 23218, 23221, 10390, 10386, 10388, 10384, 19933,
            23191, 10382, 10378, 10380, 10376, 19927, 23188, 10374, 10370, 10372, 10368, 19936, 23194,
            12504, 12500, 12502, 12498, 19924, 23203, 12512, 12508, 12510, 12506, 19930, 23200, 12496,
            12492, 12494, 12490, 19921, 23197, 12331, 12333, 12327, 12329, 7376, 7384, 7374, 7382,
            7400, 7399, 7398, 10470, 10440, 10472, 10442, 10474, 10444, 19912, 19915, 2651, 12323,
            12321, 12325, 2639, 2641, 2643, 12516, 12514, 23224, 12518, 12520, 12522, 12524, 19918,
            23206, 12379, 10354, 10284));
        out.put("Elite",
            items(23185, 12526, 12534, 12536, 12532, 12538, 20002, 12530, 12528, 19997, 19994, 12596, 23249,
            12381, 12383, 12385, 12387, 12397, 12439, 12393, 12395, 12351, 12441, 12443, 19958, 19964,
            19967, 19961, 19970, 19973, 19979, 19982, 19976, 19985, 19943, 19946, 19952, 19955, 19949,
            12363, 12365, 12367, 12369, 23270, 23273, 12357, 12373, 12335, 19991, 19988, 12540, 12430,
            12355, 12432, 12353, 12337, 23246, 23252, 23255));
        out.put("Master",
            items(19730, 23185, 20068, 20071, 20074, 20077, 20065, 20062, 22246, 20143, 22239, 22236, 23348,
            20128, 20131, 20137, 20134, 20140, 20035, 20038, 20044, 20047, 20041, 20095, 20098, 20101,
            20107, 20104, 20080, 20092, 20086, 20089, 20083, 20125, 20116, 20113, 20122, 20119, 20020,
            20023, 20026, 20032, 20029, 19724, 20110, 20056, 20050, 20053, 20008));
        return Collections.unmodifiableMap(out);
    }

    private static Map<Integer, String> named()
    {
        Map<Integer, String> out = new LinkedHashMap<>();
        out.put(13576, "Dragon warhammer");
        out.put(7991, "Big swordfish");
        out.put(7993, "Big shark");
        out.put(7989, "Big bass");
        out.put(31408, "Giant blue krill");
        out.put(31412, "Golden haddock");
        out.put(31416, "Orangefin");
        out.put(31420, "Huge halibut");
        out.put(31424, "Purplefin");
        out.put(31428, "Swift marlin");
        out.put(10976, "Long bone");
        out.put(10977, "Curved bone");
        out.put(11942, "Ecumenical key");
        out.put(26945, "Pharaoh's sceptre (uncharged)");
        out.put(19679, "Dark totem base");
        out.put(19681, "Dark totem middle");
        out.put(19683, "Dark totem top");
        out.put(11338, "Chewed bones");
        out.put(11335, "Dragon full helm");
        out.put(2366, "Shield left half");
        out.put(22100, "Dragon metal slice");
        out.put(22103, "Dragon metal lump");
        out.put(21918, "Dragon limbs");
        out.put(1249, "Dragon spear");
        out.put(19707, "Amulet of eternal glory");
        out.put(21838, "Shaman mask");
        out.put(20439, "Evil chicken head");
        out.put(20436, "Evil chicken wings");
        out.put(20442, "Evil chicken legs");
        out.put(20433, "Evil chicken feet");
        out.put(21343, "Mining gloves");
        out.put(21345, "Superior mining gloves");
        out.put(21392, "Expert mining gloves");
        out.put(9007, "Right skull half");
        out.put(9008, "Left skull half");
        out.put(9010, "Top of sceptre");
        out.put(9011, "Bottom of sceptre");
        out.put(22374, "Mossy key");
        out.put(20754, "Giant key");
        out.put(22875, "Hespori seed");
        out.put(7536, "Fresh crab claw");
        out.put(7538, "Fresh crab shell");
        out.put(13392, "Xeric's talisman (inert)");
        out.put(23522, "Mask of Ranul");
        out.put(23943, "Elven signet");
        out.put(24000, "Crystal grail");
        out.put(23959, "Enhanced crystal teleport seed");
        out.put(24034, "Dragonstone full helm");
        out.put(24037, "Dragonstone platebody");
        out.put(24040, "Dragonstone platelegs");
        out.put(24046, "Dragonstone gauntlets");
        out.put(24043, "Dragonstone boots");
        out.put(21649, "Merfolk trident");
        out.put(25844, "Orange egg sac");
        out.put(25846, "Blue egg sac");
        out.put(28813, "Broken zombie axe");
        out.put(30324, "Broken zombie helmet");
        out.put(30111, "Helmet of the moon");
        out.put(31572, "Squid beak");
        out.put(34024, "Jeweller's chisel");
        return Collections.unmodifiableMap(out);
    }

    private static Map<String, String> encounterGoals()
    {
        Map<String, String> out = new LinkedHashMap<>();
        out.put("Abyssal Sire", "sire");
        out.put("Alchemical Hydra", "hydra");
        out.put("Amoxliatl", "amoxliatl");
        out.put("Araxxor", "araxxor");
        out.put("Barrows Chests", "barrows");
        out.put("Brutus", "brutus");
        out.put("Bryophyta", "bryophyta");
        out.put("Callisto and Artio", "artio");
        out.put("Cerberus", "cerberus");
        out.put("Chaos Elemental", "chaos-ele");
        out.put("Chaos Fanatic", "fanatic");
        out.put("Commander Zilyana", "saradomin");
        out.put("Corporeal Beast", "corp");
        out.put("Crazy Archaeologist", "crazy");
        out.put("Dagannoth Kings", "rex");
        out.put("Deranged Archaeologist", "deranged");
        out.put("Doom of Mokhaiotl", "doom");
        out.put("Duke Sucellus", "duke");
        out.put("The Fight Caves", "jad");
        out.put("Fortis Colosseum", "sol");
        out.put("The Gauntlet", "gauntlet");
        out.put("General Graardor", "bandos");
        out.put("Giant Mole", "mole");
        out.put("Grotesque Guardians", "guardians");
        out.put("Hespori", "hespori");
        out.put("The Hueycoatl", "huey");
        out.put("The Inferno", "zuk");
        out.put("Kalphite Queen", "kq");
        out.put("King Black Dragon", "kbd");
        out.put("Kraken", "kraken");
        out.put("Kree'arra", "armadyl");
        out.put("K'ril Tsutsaroth", "zamorak");
        out.put("The Leviathan", "leviathan");
        out.put("The Mad Angel", "angel");
        out.put("Maggot King", "maggot");
        out.put("Moons of Peril", "moons");
        out.put("Nex", "nex");
        out.put("The Nightmare", "nightmare");
        out.put("Obor", "obor");
        out.put("Phantom Muspah", "muspah");
        out.put("Royal Titans", "titans");
        out.put("Sarachnis", "sarachnis");
        out.put("Scorpia", "scorpia");
        out.put("Scurrius", "scurrius");
        out.put("Shellbane Gryphon", "gryphon");
        out.put("Skotizo", "skotizo");
        out.put("Tempoross", "tempoross");
        out.put("Thermonuclear Smoke Devil", "thermy");
        out.put("Vardorvis", "vardorvis");
        out.put("Venenatis and Spindel", "spindel");
        out.put("Vet'ion and Calvar'ion", "calvarion");
        out.put("Vorkath", "vorkath");
        out.put("The Whisperer", "whisperer");
        out.put("Wintertodt", "wintertodt");
        out.put("Yama", "yama");
        out.put("Zalcano", "zalcano");
        out.put("Zulrah", "zulrah");
        out.put("Chambers of Xeric", "cox");
        out.put("The Fractured Archive", "archive");
        out.put("Theatre of Blood", "tob");
        out.put("Tombs of Amascut", "toa");
        return Collections.unmodifiableMap(out);
    }

}
