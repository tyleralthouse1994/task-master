package app.taskmaster;

import java.util.*;
import net.runelite.api.Quest;
import net.runelite.api.Skill;

/** Synthetic character inputs for tests and offline UI. Never compiled into the plugin. */
final class Fixtures
{
    static Snapshot sample(int tier)
    {
        return sample(tier, true);
    }

    static Snapshot sample(int tier, boolean allowDanger)
    {
        Snapshot s = new Snapshot();
        s.name = "Oakleaf";
        s.members = true;
        s.risk = allowDanger;
        s.logged = new LinkedHashSet<>();
        s.total = new int[]{0,87,354,802,1352,1832,2211,2340}[tier];
        s.combat = new int[]{0,13,38,65,88,112,123,126}[tier];
        s.totals.put("tutorial",1000);
        s.totals.put("qp",new int[]{0,5,35,74,155,265,325,350}[tier]);
        combat(s, new int[]{0,0,21,103,305,843,1620,2401}[tier]);
        s.totals.put("roof",1);
        s.totals.put("kc:jad",1);
        for (String key : new String[]{"cox-cm","tob","tob-hard","toa","toa-expert","archive","lms"})
            s.totals.put("kc:"+key,key.equals("lms") ? 98 : 32);
        int i = 0;
        for (Skill skill : Snapshot.SKILLS)
        {
            int level = s.total/Snapshot.SKILLS.size() + (i++ < s.total%Snapshot.SKILLS.size()?1:0);
            s.totals.put("level:"+skill.name(),level);
        }
        if (tier == 1)
        {
            for (Skill k : Snapshot.SKILLS) s.totals.put("level:"+k.name(),1);
            s.totals.put("level:HITPOINTS",12);
            s.totals.put("level:AGILITY",10);
            s.totals.put("level:ATTACK",10);
            s.totals.put("level:STRENGTH",10);
            s.totals.put("level:DEFENCE",10);
            s.totals.put("level:WOODCUTTING",17);
        }
        i = 0;
        for (Quest q : Quest.values())
        {
            boolean done = q == Quest.LEARNING_THE_ROPES || q == Quest.THE_IDES_OF_MILK || tier>=7
                || tier > 1 && i++ % 7 < tier-1;
            s.totals.put("quest:"+q.name(),done ? 1 : 0);
        }
        if (tier==7)
        {
            int index=0;
            for (Skill k : Snapshot.SKILLS) s.totals.put("level:"+k.name(),index++ < 15 ? 99 : 95);
        }
        diaries(s,tier-1);
        // A complete higher-tier character can have many excess items. Give early
        // tier fixtures exactly the previous tier's matched set of distinct rewards.
        if (tier > 1)
        {
            s.logged.addAll(new Page.Allocation(Page.ELIGIBLE, tier-1, Wilderness.forPlayer(s)).used.keySet());
        }
        s.totals.put("collection",s.logged.size());
        s.rank();
        return s;
    }

    static void combat(Snapshot s, int points)
    {
        s.totals.put("ca:points", points);
        int difficulty = 1;
        while (difficulty < 6 && Milestones.caMinimum(difficulty + 1) < points) difficulty++;
        // Reserve a few easy ones so each fixture has the exact point total.
        int skip = (difficulty - (points - Milestones.caMinimum(difficulty)) % difficulty) % difficulty;
        for (CombatAchievements.Task t : CombatAchievements.JOURNAL)
        {
            int award = t.goal.tier - 1;
            boolean done = skip-- <= 0 && points >= award;
            s.totals.put(t.goal.key, done ? 1 : 0);
            if (done) points -= award;
        }
        if (points != 0) throw new AssertionError("Inexact CA fixture " + points);
    }

    static void diaries(Snapshot s,int tier)
    {
        for (String area : "lumbridge varrock falador ardougne kandarin desert karamja kourend morytania fremennik western wilderness".split(" "))
            for (int i=2; i<=5; i++)
                s.totals.put("diary:"+area+":"+Snapshot.TIERS[i].toLowerCase(Locale.ROOT)+":done",i<=tier ? 1 : 0);
    }

    static Snapshot max()
    {
        Snapshot s = sample(7);
        s.total = 2376;
        for (Skill k : Snapshot.SKILLS) s.totals.put("level:"+k.name(),99);
        combat(s, Milestones.caMinimum(7));
        s.logged.addAll(Page.ELIGIBLE);
        s.totals.put("collection",s.logged.size());
        s.rank();
        return s;
    }

    static void event(Snapshot s, Goal g)
    {
        String key = g.key;
        if (key.startsWith("log:"))
        {
            Page p = Page.OWNER.get(key);
            for (Integer id : s.ranks[s.tier].allocation.pool(key))
            {
                if (s.tier == 7 && !s.ranks[s.tier].allocation.ids(p).contains(id)) continue;
                if (s.logged.add(id)) break;
            }
        }
        else if (key.startsWith("item:")) s.logged.add(Integer.valueOf(key.substring(5)));
        else if (key.startsWith("ca:task:"))
        {
            if (s.value(key) == 0) s.totals.merge("ca:points",g.tier - 1,Integer::sum);
            s.totals.put(key,1);
        }
        else if (key.equals("combat")) s.combat++;
        else if (key.equals("total"))
        {
            for (Skill k : Snapshot.SKILLS)
                if (s.level(k)<99) { s.totals.merge("level:"+k.name(),1,Integer::sum); s.total++; break; }
        }
        else
        {
            s.totals.merge(key,1,Integer::sum);
            if (key.startsWith("level:")) s.total++;
            if (g.category.equals("Quests") && key.startsWith("quest:")) s.totals.merge("qp",1,Integer::sum);
        }
        s.totals.put("collection",s.logged.size());
    }
}
