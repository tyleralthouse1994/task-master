package app.taskmaster;

import java.util.*;

public class LogDataTest
{
    static int checks;
    static void verify(boolean ok,String label)
    {
        if (!ok) throw new AssertionError(label);
        checks++;
    }
    public static void main(String... args)
    {
        verify(LogData.ALL.size()==1742, "source ids");
        verify(Page.ELIGIBLE.size()==1584,"distinct eligible ids");
        verify(LogData.BOSSES.size()==57 && LogData.RAIDS.size()==4 && LogData.MINIGAMES.size()==22,"source pages");
        verify(LogData.CLUES.get("Beginner").size()==15,"Beginner clues");
        verify(!LogData.CLUES.get("Beginner").contains(12297) && LogData.CLUES.get("Easy").contains(12297),"pickaxe");
        verify(LogData.CLUES.get("Elite").contains(23185) && !LogData.CLUES.get("Master").contains(23185),"ring");
        verify(Collections.disjoint(Page.ELIGIBLE,LogData.OTHER.get("Random Events")),"random events");
        verify(Page.ELIGIBLE.stream().noneMatch(CapeProgress::isCape), "separate cape progression");
        verify(LogData.ALL.containsAll(Page.ELIGIBLE),"canonical");
        String[] labels = {"Clues","Bosses","Minigames","Miscellaneous","Raids","Pets","Jars"};
        int[][] expected = {{1,56,142,239,352,403},{1,15,35,75,152,200},{0,17,62,130,190,225},
            {2,18,65,125,203,275},{0,0,0,3,15,30},{0,0,0,1,3,8},{0,0,0,0,1,3}};
        for (int t=1; t<=7; t++)
        {
            Page.Allocation a = new Page.Allocation(LogData.ALL,t);
            verify(a.required==new int[]{0,4,106,304,573,916,1144,1584}[t],"totals "+t);
            verify(a.used.size()==a.required && a.opportunities.isEmpty(),"feasible "+t);
            for (Page p : Page.ALL)
            {
                verify(p.targets[t] <= p.ids.size() && p.targets[t] >= 0,p.name);
                if (t==7) verify(p.targets[t]>0,"final row "+p.name);
                verify(p.targets[t]>=p.targets[t-1],"monotone "+p.name);
                if (!p.category.equals("Pets")) verify(Collections.disjoint(LogData.PETS,p.ids),"pet");
                if (!p.category.equals("Jars")) verify(Collections.disjoint(LogData.JARS,p.ids),"jar");
            }
            for(int j=0;j<labels.length && t<=6;j++)
            {
                int sum=0;
                for (Page p : Page.ALL) if (p.category.equals(labels[j])) sum+=p.targets[t];
                verify(sum==expected[j][t-1],labels[j]+" "+t+" = "+sum);
            }
        }
        // The axe must be available to either page while never receiving two credits.
        Set<Integer> winter = new HashSet<>(LogData.BOSSES.get("Wintertodt"));
        Set<Integer> kings = LogData.BOSSES.get("Dagannoth Kings");
        winter.addAll(kings);
        winter.remove(20704);
        Page.Allocation oneShort = new Page.Allocation(winter,6);
        verify(oneShort.used.size()==14, "one axe cannot satisfy two pages");
        winter.add(20704);
        Page.Allocation both = new Page.Allocation(winter,6);
        verify(both.used.size()==15 && both.used.get(6739).name.equals("Dagannoth Kings"), "reallocate axe");
        for (int t = 1; t <= 7; t++)
        {
            List<Integer> ids=new ArrayList<>(Page.ELIGIBLE);
            Collections.shuffle(ids,new Random(t));
            Set<Integer> partial=new HashSet<>();
            int last=0;
            for (int i=0; i<ids.size();i++)
            {
                partial.add(ids.get(i));
                if (i%23!=0) continue;
                Page.Allocation a=new Page.Allocation(partial,t);
                int sum=0;
                for (int n:a.credit.values()) sum+=n;
                verify(sum==a.used.size() && sum>=last && sum<=partial.size(),"shared item allocation");
                last=sum;
            }
        }
        System.out.println("Catalog passed ("+checks+" checks, "+Page.ELIGIBLE.size()+" eligible slots).");
    }
}
