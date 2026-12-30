package app.taskmaster;

import java.util.EnumSet;
import net.runelite.api.Client;
import net.runelite.api.Player;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;
import net.runelite.api.WorldType;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;

/** Client-thread only. Quest.getState runs a client script, so spread a scan across ticks. */
final class CharacterReader
{
    private static final Quest[] QUESTS = Quest.values();
    private static final EnumSet<WorldType> EXCLUDED = EnumSet.of(WorldType.QUEST_SPEEDRUNNING,
        WorldType.BETA_WORLD, WorldType.NOSAVE_MODE, WorldType.TOURNAMENT_WORLD,
        WorldType.PVP_ARENA, WorldType.SEASONAL, WorldType.DEADMAN);

    final Snapshot state = new Snapshot();
    private int cursor;
    private int combatCursor;
    private boolean initial = true;
    private int remaining;
    boolean changed;

    static boolean supported(EnumSet<WorldType> worlds)
    {
        return worlds.stream().noneMatch(EXCLUDED::contains);
    }

    boolean sample(Client client, Player player, Board board)
    {
        Snapshot s = state;
        changed = initial;
        // LMS worlds also host the scoreboard at Ferox. Only a live match
        // temporarily replaces player stats, which must never score a level.
        if (client.getVarbitValue(VarbitID.BR_INGAME) != 0) return false;
        String name = player.getName();
        int total = client.getTotalLevel();
        int combat = player.getCombatLevel();
        if (name == null || name.isBlank() || total <= 0 || combat < 3
            || client.getRealSkillLevel(Skill.HITPOINTS) < 10)
        {
            return false;
        }
        boolean members = client.getWorldType().contains(WorldType.MEMBERS);
        int points = client.getVarpValue(VarPlayerID.QP);
        int count = client.getVarbitValue(VarbitID.QUESTS_COMPLETED_COUNT);
        int questMax = client.getVarbitValue(VarbitID.QUESTS_TOTAL_COUNT);
        int miniquests = client.getVarbitValue(VarbitID.MINIQUESTS_COMPLETED_COUNT);
        int chapters = client.getVarbitValue(VarbitID.SUBQUESTS_COMPLETED_COUNT);
        if (points != s.value("qp") || count != s.value("quests") || questMax != s.value("quests:max")
            || miniquests != s.value("miniquests") || chapters != s.value("chapters"))
        {
            remaining = QUESTS.length;
            changed = true;
        }
        changed |= s.total != total || s.combat != combat || s.members != members || !name.equals(s.name);
        s.total = total;
        s.combat = combat;
        s.members = members;
        s.name = name;
        s.totals.put("total", total);
        s.totals.put("combat", combat);
        s.totals.put("quests", count);
        s.totals.put("quests:max", questMax);
        s.totals.put("miniquests", miniquests);
        s.totals.put("chapters", chapters);
        s.totals.put("qp", points);
        for (Skill skill : Snapshot.SKILLS)
        {
            int level = client.getRealSkillLevel(skill);
            if (level <= 0)
            {
                continue;
            }
            String key = "level:" + skill.name();
            changed |= s.value(key) != level;
            s.totals.put(key, level);
        }
        // Capture session counters even during a journal rescan. A scoreboard
        // or raid-end interface might already be closed on the next tick.
        changed |= Encounters.read(client, s);
        for (Assignment a : board.save.active)
        {
            if (a.goal.key.startsWith("ca:task:")) CombatAchievements.describe(client, s, a.goal.key);
            if (a.goal.key.startsWith("quest:"))
            {
                String id = a.goal.key.substring("quest:".length());
                for (Quest q : QUESTS)
                {
                    if (q.name().equals(id))
                    {
                        readQuest(client, q);
                        break;
                    }
                }
            }
        }
        // Read eight local journal descriptions per tick just once. Refresh
        // the published list in batches, avoiding per-tick Swing rebuilds.
        if (combatCursor < CombatAchievements.COUNT)
        {
            int end = Math.min(combatCursor + 8, CombatAchievements.COUNT);
            while (combatCursor < end)
                CombatAchievements.describe(client, s, CombatAchievements.JOURNAL.get(combatCursor++).goal.key);
            changed |= combatCursor == CombatAchievements.COUNT || combatCursor % 160 == 0;
        }
        int budget = remaining > 0 ? 32 : 3;
        for (int i = 0; i < budget; i++)
        {
            readQuest(client, QUESTS[cursor]);
            cursor = (cursor + 1) % QUESTS.length;
            if (remaining > 0 && --remaining == 0)
            {
                changed = true;
                initial = false;
                break;
            }
        }
        if (initial || remaining > 0)
        {
            return false;
        }
        changed |= QuestRoutes.read(client, s);
        int tutorial = client.getVarpValue(VarPlayerID.TUTORIAL);
        changed |= s.value("tutorial") != tutorial;
        s.totals.put("tutorial", tutorial);
        changed |= Milestones.read(client, s);
        // Character and Collection Log data must describe the same tick.
        // The plugin ranks only after the item snapshot has been attached.
        return true;
    }

    private void readQuest(Client client, Quest quest)
    {
        int next = quest.getState(client) == QuestState.FINISHED ? 1 : 0;
        String key = "quest:" + quest.name();
        changed |= state.value(key) != next;
        state.totals.put(key, next);
    }
}
