package app.taskmaster;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.runelite.api.Quest;
import net.runelite.api.Skill;
import static net.runelite.api.Quest.*;

public final class QuestRoutesTest
{
    private static int checks;

    private static void check(boolean ok, String reason)
    {
        if (!ok)
        {
            throw new AssertionError(reason);
        }
        checks++;
    }

    private static String key(Quest q)
    {
        return "quest:" + q.name();
    }

    private static List<Goal> goals(Snapshot s)
    {
        List<Goal> result = new ArrayList<>();
        QuestRoutes.offer(s, result);
        return result;
    }

    private static boolean offers(Snapshot s, Quest q)
    {
        return goals(s).stream().anyMatch(g -> g.key.equals(key(q)));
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
        s.totals.put("qp", 300);
        s.totals.put("kudos", 150);
        s.totals.put("contracts", 15);
        s.totals.put("gnomeFlight", 1);
        s.totals.put("taiBwoFavour", 100);
        for (Quest q : Quest.values())
        {
            s.totals.put(key(q), 1);
        }
        return s;
    }

    private static void fresh()
    {
        Snapshot s = new Snapshot();
        s.tier = 1;
        s.combat = 3;
        s.totals.put("qp", 1);
        check(goals(s).isEmpty(), "Unknown quest status");
        for (Quest q : Quest.values())
        {
            s.totals.put(key(q), 0);
        }
        check(offers(s, COOKS_ASSISTANT) && offers(s, SHEEP_SHEARER), "First steps");
        check(!offers(s, DRUIDIC_RITUAL), "Free world");
        check(!offers(s, DEMON_SLAYER) && !offers(s, DORICS_QUEST), "Combat and skill floors");
        check(!offers(s, LEARNING_THE_ROPES), "Do not repeat Tutorial Island");
        s.totals.put(key(COOKS_ASSISTANT), 1);
        check(!offers(s, COOKS_ASSISTANT), "Completed already");
        s.members = true;
        check(offers(s, DRUIDIC_RITUAL) && offers(s, PANDEMONIUM), "Members' introductions");
        check(!offers(s, CLIENT_OF_KOUREND), "Kourend prerequisite");
        s.totals.put(key(X_MARKS_THE_SPOT), 1);
        check(offers(s, CLIENT_OF_KOUREND), "Kourend unlocked");
        s.totals.put(key(X_MARKS_THE_SPOT), 0);
        s.totals.put("level:COOKING", 10);
        check(offers(s, RECIPE_FOR_DISASTER__ANOTHER_COOKS_QUEST), "Dinner invitation");
    }

    private static void gates()
    {
        Snapshot s = veteran();
        s.totals.put(key(DRAGON_SLAYER_I), 0);
        s.totals.put("qp", 31);
        check(!offers(s, DRAGON_SLAYER_I), "Champions' Guild locked");
        s.totals.put("qp", 32);
        check(offers(s, DRAGON_SLAYER_I), "Champions' Guild unlocked");
        check(goals(s).size() == 1, "No generic quest point target for last route");

        s = veteran();
        s.totals.put(key(SONG_OF_THE_ELVES), 0);
        s.tier = 5;
        check(!offers(s, SONG_OF_THE_ELVES), "Rank too low");
        s.tier = 6;
        s.totals.put("level:HUNTER", 69);
        check(!offers(s, SONG_OF_THE_ELVES), "One missing level");
        s.totals.put("level:HUNTER", 70);
        check(offers(s, SONG_OF_THE_ELVES), "Final level reached");
        s.totals.remove(key(MAKING_HISTORY));
        check(!offers(s, SONG_OF_THE_ELVES), "Unknown prerequisite");

        s = veteran();
        s.totals.put(key(BONE_VOYAGE), 0);
        s.totals.put("kudos", 99);
        check(!offers(s, BONE_VOYAGE), "One kudo short");
        s.totals.put("kudos", 100);
        check(offers(s, BONE_VOYAGE), "100 kudos");
        s.totals.put(key(WHILE_GUTHIX_SLEEPS), 0);
        s.totals.put("level:ATTACK", 60);
        s.totals.put("level:STRENGTH", 69);
        check(!offers(s, WHILE_GUTHIX_SLEEPS), "Warriors' Guild sum");
        s.totals.put("level:STRENGTH", 70);
        check(offers(s, WHILE_GUTHIX_SLEEPS), "130 combined");
        s.totals.put("level:ATTACK", 1);
        s.totals.put("level:STRENGTH", 99);
        check(offers(s, WHILE_GUTHIX_SLEEPS), "99 single stat");
        s.totals.put(key(THE_FROZEN_DOOR), 0);
        s.totals.put("level:AGILITY", 69);
        check(!offers(s, THE_FROZEN_DOOR), "Nex unlock below Agility threshold");
        s.totals.put("level:AGILITY", 70);
        check(offers(s, THE_FROZEN_DOOR), "Nex quest available");
    }

    private static void progress()
    {
        int[] targets = {0, 10, 50, 100, 200, 300, 0, 0};
        for (int tier = 1; tier <= 7; tier++)
        {
            Snapshot s = veteran();
            s.tier = tier;
            check(QuestRoutes.qpTarget(tier) == targets[tier], "Quest points target");
            s.totals.put(key(COOKS_ASSISTANT), 0);
            s.totals.put(key(SHEEP_SHEARER), 0);
            s.totals.put(key(BEAR_YOUR_SOUL), 0);
            s.totals.put("qp", Math.max(0, targets[tier] - 1));
            if (tier <= 5)
            {
                check(goals(s).stream().anyMatch(g -> g.key.equals("qp") && g.amount == 1), "Last QP capped");
                s.totals.put("qp", targets[tier]);
                check(goals(s).stream().noneMatch(g -> g.category.equals("Quests")), "Retire regular quests");
            }
            else
            {
                check(offers(s, COOKS_ASSISTANT) && goals(s).stream().noneMatch(g -> g.key.equals("qp")),
                    "All named quests only, no QP rolls");
            }
            check(goals(s).stream().anyMatch(g -> g.key.equals(key(BEAR_YOUR_SOUL))
                && g.category.equals("Miniquests")), "Separate occasional miniquest pool");
        }
        Snapshot s = veteran();
        check(QuestRoutes.journalTarget(s) == 211 && QuestRoutes.journalCount(s) == 211,
            "192 whole quests plus 19 miniquests");
        s.totals.put(key(RECIPE_FOR_DISASTER__KING_AWOWOGEI), 0);
        check(QuestRoutes.journalCount(s) == 210, "A missing chapter blocks the parent");
        s.totals.put(key(RECIPE_FOR_DISASTER), 0);
        check(QuestRoutes.journalCount(s) == 210, "No double debit for the parent");
        s.totals.put(key(THE_FROZEN_DOOR), 0);
        check(QuestRoutes.journalCount(s) == 209, "Miniquest required independently");
        s = veteran();
        s.totals.put("quests:max", 193);
        s.totals.put("quests", 192);
        check(QuestRoutes.journalCount(s) < QuestRoutes.journalTarget(s), "Future quest still missing");
        s.totals.put("quests", 193);
        check(QuestRoutes.journalCount(s) == QuestRoutes.journalTarget(s), "Future quest credited by journal");
    }

    private static void prerequisites()
    {
        Snapshot s = veteran();
        s.tier = 1;
        s.logged = new HashSet<>();
        s.totals.put(key(THE_IDES_OF_MILK), 0);
        s.totals.put(key(COOKS_ASSISTANT), 0);
        s.totals.put("qp", 10);
        check(offers(s, THE_IDES_OF_MILK) && !offers(s, COOKS_ASSISTANT), "Brutus unlock after 10 QP");
        check(QuestRoutes.nextHint(s).contains(THE_IDES_OF_MILK.getName()), "Unlocked route guidance");
        s.logged.add(33101);
        check(!offers(s, THE_IDES_OF_MILK), "No unlock task after the slot is credited");
        s = veteran();
        s.tier = 3;
        s.logged = new HashSet<>(Page.ELIGIBLE);
        s.logged.removeAll(LogData.BOSSES.get("Moons of Peril"));
        s.totals.put(key(PERILOUS_MOONS), 0);
        s.totals.put(key(TWILIGHTS_PROMISE), 0);
        s.totals.put(key(CHILDREN_OF_THE_SUN), 0);
        check(offers(s, CHILDREN_OF_THE_SUN) && !offers(s, TWILIGHTS_PROMISE), "Chain starts at first unlock");
        s.totals.put(key(CHILDREN_OF_THE_SUN), 1);
        check(offers(s, TWILIGHTS_PROMISE) && !offers(s, PERILOUS_MOONS), "Middle unlock");
        s.totals.put(key(TWILIGHTS_PROMISE), 1);
        check(offers(s, PERILOUS_MOONS), "Medium requirement overrides a later suggested quest tier");
        s = veteran();
        s.tier = 5;
        s.totals.put(key(SONG_OF_THE_ELVES), 0);
        for (String difficulty : List.of("easy", "medium", "hard"))
        {
            s.totals.put("diary:lumbridge:" + difficulty + ":done", 1);
        }
        s.totals.put("diary:lumbridge:elite:done", 0);
        check(offers(s, SONG_OF_THE_ELVES), "Quests for cape emote after 300 QP");
        s.totals.put("level:HUNTER", 69);
        check(QuestRoutes.nextHint(s).contains("Hunter 70"), "Missing quest skill guidance");
        s.totals.put("level:HUNTER", 70);
        s.totals.put("diary:lumbridge:elite:done", 1);
        check(!offers(s, SONG_OF_THE_ELVES), "Finished diary no longer forces this quest");
    }

    private static void fullCatalog()
    {
        Snapshot s = veteran();
        check(goals(s).isEmpty(), "All quests already done");
        Set<String> ids = new HashSet<>();
        int[] tiers = new int[8];
        int free = 0;
        int minis = 0;
        for (Quest q : Quest.values())
        {
            s.totals.put(key(q), 0);
            if (q == LEARNING_THE_ROPES)
            {
                Snapshot island = new Snapshot();
                island.combat = 3;
                island.total = 33;
                island.totals.put("tutorial", 10);
                island.totals.put("qp", 0);
                island.totals.put(key(q), 0);
                island.totals.put(key(COOKS_ASSISTANT), 0);
                List<Goal> onboarding = goals(island);
                check(onboarding.size() == 1 && onboarding.get(0).key.equals(key(q)), "tutorial first");
                ids.add(onboarding.get(0).id);
                tiers[1]++;
                free++;
            }
            else
            {
                List<Goal> list = goals(s);
                check(list.size() == 1, "Missing or duplicate route for " + q);
                Goal goal = list.get(0);
                check(goal.valid() && goal.key.equals(key(q)) && goal.amount == 1 && ids.add(goal.id),
                    "Incorrect route or duplicate ID for " + q);
                tiers[goal.tier]++;
                if (goal.unit.equals("miniquest"))
                {
                    minis++;
                }
                s.members = false;
                if (offers(s, q))
                {
                    free++;
                }
                s.members = true;
            }
            s.totals.put(key(q), 1);
        }
        check(free == 25 && minis == 19, "World or miniquest classification");
        check(Arrays.stream(tiers, 1, 7).allMatch(i -> i >= 1) && tiers[7] == 0, "All quests available before Grandmaster");
        check(ids.size() == Quest.values().length, "All RuneLite entries included");
        s.risk = false;
        s.totals.put(key(FAMILY_CREST), 0);
        check(!offers(s, FAMILY_CREST), "Wilderness opt-in");
        System.out.println("Quest routes passed (" + checks + " checks). " + ids.size() + " routes, "
            + free + " free, " + minis + " miniquests, tiers " + Arrays.toString(tiers));
    }

    public static void main(String[] args)
    {
        fresh();
        gates();
        progress();
        prerequisites();
        fullCatalog();
    }
}
