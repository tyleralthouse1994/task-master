package app.taskmaster;

import java.util.*;
import net.runelite.api.gameval.DBTableID.SlayerTask.Row;

public class LogGoalsTest
{
    private static int checks;
    static void check(boolean ok,String text)
    {
        if(!ok) throw new AssertionError(text);
        checks++;
    }

    static void replay()
    {
        Snapshot s=Fixtures.max();
        int[] rows={-1,Row.SLAYER_TARGET_GRYPHONS,Row.SLAYER_TARGET_GARGOYLES,Row.SLAYER_TARGET_ABYSSALDEMONS,
            Row.SLAYER_TARGET_CAVEKRAKEN,Row.SLAYER_TARGET_HELLHOUNDS,Row.SLAYER_TARGET_SMOKEDEVIL,
            Row.SLAYER_TARGET_ARAXYTES,Row.SLAYER_TARGET_HYDRAS};
        // Challenge each possible last eligible slot, including every shared item.
        for(int id:Page.ELIGIBLE)
        {
            s.logged.remove(id); s.ranks[7]=new Progress(s,7);
            List<Goal> offers=new ArrayList<>();
            for(int row:rows)
            {
                s.totals.put("slayerRow",row); LogGoals.offer(s,offers);
                if(!offers.isEmpty()) break;
            }
            check(!offers.isEmpty(),"unreachable "+id);
            for(Goal g:offers)
            {
                Assignment a=new Assignment(g,s);
                check(!a.observe(s,List.of()),"duplicates "+id);
                s.logged.add(id);a.observe(s,List.of());s.logged.remove(id);
                check(a.progress==g.amount,"missing credit "+id+" "+g.title);
            }
            s.logged.add(id);
        }
    }

    public static void main(String...args)
    {
        String aerial = "log:Miscellaneous:Aerial Fishing, excluding Angler";
        String forestry = "log:Miscellaneous:Forestry, excluding Lumberjack";
        check(Page.OWNER.get(aerial).name.equals("Aerial Fishing") && Page.POOLS.get(aerial).size()==5,
            "preserve Aerial Fishing key and eligible items");
        check(Page.OWNER.get(forestry).name.equals("Forestry") && Page.POOLS.get(forestry).size()==19,
            "preserve Forestry key and eligible items");
        check(Wiki.forKey(aerial).endsWith("/Aerial_fishing") && Wiki.forKey(forestry).endsWith("/Forestry"),
            "clean Wiki destinations");
        Snapshot fisher=Fixtures.sample(4);
        fisher.totals.put("level:FISHING",42);
        fisher.totals.put("level:HUNTER",35);
        List<Goal> fish=new ArrayList<>();
        LogGoals.offer(fisher,fish);
        check(fish.stream().noneMatch(g->g.key.equals(aerial)),"retain Fishing requirement");
        fisher.totals.put("level:FISHING",43);
        fish.clear(); LogGoals.offer(fisher,fish);
        check(fish.stream().anyMatch(g->g.key.equals(aerial)&&g.title.equals("Aerial Fishing")),"clean roll caption");
        check(LogGoals.quota("Hard",90,100,10,4)==1,"90 percent");
        check(LogGoals.quota("Hard",0,100,4,3)==4,"remaining");
        check(LogGoals.quota("Beginner",0,15,12,3)==3,"beginner cap");
        check(LogGoals.quota("Easy",0,131,40,6)==3,"master cap");
        check(LogGoals.quota("Master",0,49,12,5)==1 && LogGoals.quota("Elite",0,59,10,4)==1,"CLM schedule");
        Snapshot s=Fixtures.sample(1);
        List<Goal> offers=new ArrayList<>();
        LogGoals.offer(s,offers); check(offers.size()==4,"beginner quartet");
        s=Fixtures.sample(2); s.logged.add(4071); s.rank();
        offers.clear(); LogGoals.offer(s,offers);
        Goal castle=offers.stream().filter(g->g.title.equals("Castle Wars")).findFirst().orElseThrow();
        check(castle.amount==1,"one unique at a time");
        s.logged.add(25165);s.rank();offers.clear(); LogGoals.offer(s,offers);
        check(offers.stream().noneMatch(g->g.title.equals("Castle Wars")),"retire at quota");
        check(offers.stream().noneMatch(g->g.title.contains("Hard clue")),"no early hard clues");
        for(int i=1;i<=7;i++)
        {
            s=Fixtures.sample(i);
            for(Goal goal:Catalog.offers(s))
            {
                check(!goal.key.startsWith("kc:") || goal.category.equals("Capes") && i==7,"no KC");
                check(!goal.key.startsWith("xp:")&&!goal.key.startsWith("mini:")&&!goal.key.startsWith("chat:"),"retired");
                if(goal.category.equals("Minigames"))
                {
                    check(Page.OWNER.containsKey(goal.key) && goal.amount==1,"minigame collection only");
                    check(Page.OWNER.get(goal.key).sources.keySet().stream().allMatch(LogData.MINIGAMES::containsKey),"whitelist");
                }
            }
        }
        replay();
        System.out.println("Collection goals passed ("+checks+" checks).");
    }
}
