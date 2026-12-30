package app.taskmaster;

import java.util.*;
import com.google.gson.Gson;
import net.runelite.api.Skill;
import net.runelite.api.Quest;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.ChatMessageType;

/** Real board and profile transitions driven by synthetic character snapshots. */
public class TrackerTest
{
    private static int checks;
    static void check(boolean ok,String desc)
    {
        if (!ok) throw new AssertionError(desc);
        checks++;
    }
    static Board setup(Snapshot s)
    {
        Board b = new Board(new Board.Save(),new Random(14));
        b.autoFill = true;
        b.tick(s,1);
        return b;
    }

    private static void ranks()
    {
        for (int tier=1;tier<=7;tier++)
        {
            Snapshot s = Fixtures.sample(tier);
            check(s.tier==tier,"wrong rank "+tier+" got "+s.tier);
            for (int i=1;i<tier;i++) check(s.ranks[i].finished(),"lower tier "+i);
            Board b=setup(s);
            check(b.save.active.size()==3,"three slots "+tier);
            for (int step=0;step<12;step++)
            {
                if (b.save.active.isEmpty()) break;
                Assignment a=b.save.active.get(0);
                for (int i=0;i<a.goal.amount;i++) Fixtures.event(s,a.goal);
                b.refreshCatalog();
                int before=b.save.completed;
                b.tick(s,step+2);
                check(b.save.completed>before,"did not complete "+a.goal.title);
            }
        }
        Snapshot s=Fixtures.max();
        check(s.complete && s.tier==7,"complete even without capes");
        check(Catalog.offers(s,new Random(),false).isEmpty(),"no tasks on complete");
        s.totals.put("level:SAILING",98); s.rank();
        check(!s.complete,"all skills required");
        check(Catalog.offers(s).stream().filter(g->g.key.startsWith("level:")).allMatch(g->g.key.equals("level:SAILING")),"no 99s");
        s=Fixtures.max();
        s.totals.put("quest:"+Quest.DADDYS_HOME.name(),0); s.rank();
        check(s.tier==6,"miniquest required");
        s=Fixtures.max();
        s.combat=125; s.rank(); check(s.tier==6,"combat required");
        s=Fixtures.max();
        s.total=2299; s.rank(); check(s.tier==6,"2300 gate");
        s=Fixtures.max();
        s.totals.put("diary:falador:easy:done",0); s.rank(); check(s.tier==2,"specific diary required");
        for(int id : new int[]{9007,11849,32090,25539,10977,13576,12954})
        {
            s=Fixtures.max();
            s.logged.remove(id); s.rank();
            int expect= id==9007 || id==11849 ? 1 : id==32090 ? 3 : id==25539 || id==12954 ? 4 : id==10977 ? 5 : 6;
            check(s.tier==expect,"named requirement "+id+" got "+s.tier);
        }
        s=Fixtures.max();
        s.logged.removeAll(LogData.BOSSES.get("Brutus")); s.rank();
        check(s.tier==1,"no substitution");
        s.logged.add(33101); s.rank(); check(s.tier==2,"instant carryover");
    }

    static void profile()
    {
        Snapshot s=Fixtures.sample(1);
        s.logged=null;
        Board b=setup(s);
        check(b.save.active.isEmpty() && b.pool().isEmpty(),"sync first");
        s.logged=new HashSet<>(); b.autoFill=false; b.refreshCatalog(); b.tick(s,2);
        check(b.save.active.isEmpty() && b.canRoll(),"manual roll");
        b.request(); b.tick(s,3); check(b.save.active.size()==1,"one roll");
        Gson gson=new Gson();
        String json=gson.toJson(b.save);
        Board.Save restore=Board.decode(gson,json);
        check(restore!=null && restore.active.size()==1,"save loaded");
        Board.Save sepa=Board.decode(gson,null);
        check(sepa.active.isEmpty() && sepa.completed==0,"isolated profile");
        Board old=new Board(Board.decode(gson,json.replace("\"version\":2","\"version\":1")),new Random());
        check(old.save.active.isEmpty(),"legacy rolls retired");
        check(Board.decode(gson,"{bad")==null && Board.decode(gson,"{\"version\":42}")==null,"do not overwrite");
        Snapshot repair=Fixtures.sample(2);
        repair.logged.remove(9007);
        Board fixing=setup(repair);
        check(fixing.save.active.stream().anyMatch(a -> a.goal.title.contains("Right skull")), "before repair");
        repair.logged.add(9007); fixing.repairedLog(repair); fixing.tick(repair,2);
        check(fixing.save.completed==0 && repair.tier==2,"corrected sync awards rank but no false completion");
        Snapshot partial = Fixtures.sample(1);
        String pool = Page.POOLS.keySet().stream().filter(key -> key.startsWith("log:")
            && Page.POOLS.get(key).size() >= 5).findFirst().orElseThrow();
        Goal goal = new Goal("test", "Clues", 1, "Test", "", pool, 3, "slots");
        Board keep = new Board(new Board.Save(), new Random(1));
        Assignment live = new Assignment(goal, partial);
        Assignment parked = new Assignment(goal, partial);
        keep.save.active.add(live);
        keep.save.parked.add(parked);
        Iterator<Integer> ids = Page.POOLS.get(pool).iterator();
        partial.logged.add(ids.next());
        live.observe(partial, List.of());
        partial.logged.add(ids.next());
        keep.repairedLog(partial);
        check(keep.save.active.contains(live) && keep.save.parked.contains(parked), "retain unfinished goals");
        check(!live.observe(partial, List.of()) && live.progress == 1 && parked.progress == 0,
            "a corrected slot cannot erase progress or advance a task");
        partial.logged.add(ids.next());
        check(live.observe(partial, List.of()) && live.progress == 2
            && parked.observe(partial, List.of()) && parked.progress == 1, "normal progress after correction");
        Snapshot m=Fixtures.sample(3);
        Board medium=new Board(new Board.Save(),new Random(1));
        for(int i=0;i<1000&&!medium.save.mediumPetRolled;i++)
        {
            medium.save.active.clear(); medium.request(); medium.tick(m,4+i);
        }
        check(medium.save.mediumPetRolled,"optional pet can roll");
        medium.save.active.clear(); medium.refreshCatalog(); medium.tick(m,1005);
        check(medium.pool().stream().noneMatch(g->g.category.equals("Pets")),"pet cap");
        check(Board.decode(gson,gson.toJson(medium.save)).mediumPetRolled,"cap saved");
    }

    static void capes()
    {
        Snapshot s=Fixtures.max();
        for (String key : new ArrayList<>(s.totals.keySet())) if(key.startsWith("kc:"))s.totals.remove(key);
        s.totals.put("kc:cox-cm",99);
        Board b=new Board(new Board.Save(),new Random(1)); b.autoFill=true;b.capes=true;
        b.tick(s,1);
        check(b.save.active.get(0).goal.amount==1,"one to next cape");
        check(b.chat(new ChatMessage(null,ChatMessageType.GAMEMESSAGE,"","Your completed Chambers of Xeric: Challenge Mode count is: 100.","",0)),"receipt");
        b.tick(s,2);
        check(b.save.completed==1 && b.save.active.get(0).start==100,"new baseline");
        s.totals.put("kc:cox-cm",100); b.refreshCatalog(); b.tick(s,3);
        check(b.save.completed==1 && b.save.active.get(0).progress==0,"no double credit");
        s.totals.put("kc:cox-cm",99);
        Board c=new Board(Board.decode(new Gson(),new Gson().toJson(b.save)),new Random());
        c.capes=true; c.tick(s,4); check(s.value("kc:cox-cm")==100,"hop receipt");
        s.totals.put("kc:toa",95);s.totals.put("kc:toa-expert",3);
        Goal g=Catalog.offers(s).stream().filter(o->o.key.equals("kc:toa")).findFirst().orElseThrow();
        check(g.amount==2,"combined target"); c.save.active.clear(); c.save.active.add(new Assignment(g,s));
        s.totals.put("kc:toa-expert",5); c.refreshCatalog();c.tick(s,5);
        check(c.save.active.isEmpty() && c.save.completed==1,"other mode retires without false credit");
    }

    private static Board reload(Board source, String label)
    {
        Gson gson = new Gson();
        Board.Save saved = Board.decode(gson, gson.toJson(source.save));
        check(saved != null, label);
        Board restored = new Board(saved, new Random(123));
        restored.capes = source.capes;
        restored.autoFill = source.autoFill;
        return restored;
    }

    private static void damagedProfiles()
    {
        Gson gson = new Gson();
        for (String json : List.of("", "{}", "null", "[]", "{\"version\":null}", "{\"version\":2}",
            "{\"version\":4294967298}", "{\"version\":\"2\"}"))
        {
            check(Board.decode(gson,json)==null,"invalid envelope retained: "+json);
        }
        Board b=setup(Fixtures.sample(5));
        Assignment first=b.save.active.get(0);
        Assignment other=b.save.active.set(1,first);
        check(Board.decode(gson,gson.toJson(b.save))==null,"reject duplicate assignment credit");
        b.save.active.set(1,other);
        b.save.parked.add(first);
        check(Board.decode(gson,gson.toJson(b.save))==null,"reject duplicate parked task");
        b.save.parked.clear();
        first.previous++;
        check(Board.decode(gson,gson.toJson(b.save))==null,"inconsistent task baseline");
        first.previous--;
        b.save.pending.put("kc:cox-cm", List.of("kc:cox-cm:100"));
        check(Board.decode(gson,gson.toJson(b.save))==null,"unrelated completion on saved board");
    }

    private static void worldChanges()
    {
        Snapshot s=Fixtures.sample(5);
        Board b=new Board(new Board.Save(),new Random(16));
        b.tick(s,1);
        Goal clue=b.pool().stream().filter(g -> g.key.equals("log:Clues:Hard")).findFirst().orElseThrow();
        b.save.active.add(new Assignment(clue,s));
        Fixtures.event(s,clue);
        b.refreshCatalog();
        b.tick(s,2);
        check(b.save.active.get(0).progress==1,"partial collection credit");
        s.members=false;
        b.refreshCatalog();
        b.tick(s,3);
        check(b.save.active.isEmpty() && b.save.parked.size()==1,"members roll parked on free world");
        b=reload(b,"parked board reload");
        s.members=true;
        b.tick(s,4);
        check(b.save.active.size()==1 && b.save.parked.isEmpty() && b.save.active.get(0).progress==1,
            "same partial assignment after returning to members");
        for (int n=1;n<clue.amount;n++) Fixtures.event(s,clue);
        b.refreshCatalog();
        b.tick(s,5);
        b=reload(b,"completed profile reload");
        b.tick(s,6);
        check(b.save.active.isEmpty() && b.save.completed==1 && b.save.history.size()==1,
            "one completion across world changes");
    }

    private static void pendingBeforeLogin()
    {
        Snapshot s=Fixtures.max();
        s.totals.put("kc:cox-cm",99);
        Board b=new Board(new Board.Save(),new Random(12));
        b.capes=true;
        b.tick(s,1);
        Goal goal=b.pool().stream().filter(g->g.key.equals("kc:cox-cm")).findFirst().orElseThrow();
        b.save.active.add(new Assignment(goal,s));
        ChatMessage chat=new ChatMessage(null,ChatMessageType.GAMEMESSAGE,"",
            "Your completed Chambers of Xeric: Challenge Mode count is: 100.","",0);
        check(b.chat(chat) && !b.chat(chat),"one pending receipt");
        Gson gson=new Gson();
        String json=gson.toJson(b.save);
        check(Board.decode(gson,json.replace("kc:cox-cm:100","kc:toa:100"))==null,
            "receipt must match active cape mode");
        check(Board.decode(gson,json.replace("kc:cox-cm:100","kc:cox-cm:3,000"))==null,
            "malformed count retained for repair");
        b=reload(b,"reload during hop");
        Set<Integer> log=s.logged;
        s.logged=null;
        b.tick(s,2);
        check(b.save.completed==0 && !b.save.pending.isEmpty(),"pending receipt preserved during sync");
        s.logged=log;
        b.refreshCatalog();
        b.tick(s,3);
        check(b.save.completed==1 && b.save.pending.isEmpty() && b.save.active.isEmpty(),"consume pending receipt once");
        s.totals.put(goal.key,99);
        b=reload(b,"reload after pending completion");
        b.tick(s,4);
        check(b.save.completed==1 && s.value(goal.key)==100,"restored receipt never credits twice");
    }

    private static void migratedAssignments()
    {
        for (int progress : List.of(0, 1))
        {
            Snapshot s = Fixtures.max();
            Fixtures.combat(s, 30);
            Board b = new Board(new Board.Save(), new Random(2));
            Goal old = new Goal("ca:points:3", "Combat tasks", 2, "Earn 3 Combat Achievement points",
                "Any difficulty counts.", "ca:points", 3, "points");
            b.save.active.add(new Assignment(old, s));
            s.totals.put("ca:points", 30 + progress);
            b.save.active.get(0).observe(s, List.of());
            b = reload(b, "Legacy CA save");
            b.tick(s, 1);
            check(b.save.active.size() == 1 && !b.canRoll(), "One CA, including during migration");
            Assignment a = b.save.active.get(0);
            check(a.progress == progress && (progress > 0 ? a.goal.key.equals("ca:points")
                : a.goal.key.startsWith("ca:task:")), "Keep earned progress and replace untouched CA");
            b = reload(b, "Migrated board persists");
            if (progress > 0) s.totals.put("ca:points", 33);
            else Fixtures.event(s, a.goal);
            b.autoFill = true;
            check(b.tick(s, 2).size() == 1 && b.save.completed == 1 && b.save.active.size() == 1
                && b.save.active.get(0).goal.key.startsWith("ca:task:"), "Legacy completion rolls a single named task");
        }

        Snapshot s = Fixtures.max();
        Board b = new Board(new Board.Save(), new Random(2));
        Goal old = new Goal("log:Miscellaneous:Forestry, excluding Lumberjack", "Miscellaneous",
            3, "Forestry, excluding Lumberjack", "Get a new slot.", "log:Miscellaneous:Forestry, excluding Lumberjack",
            1, "unique");
        b.save.active.add(new Assignment(old, s));
        b.save.history.add(new Board.Finish(old, 5));
        b = reload(b, "old captions retained on disk");
        check(b.save.active.get(0).goal.title.equals("Forestry") && b.save.active.get(0).goal.id.equals(old.id)
            && b.save.history.get(0).title.equals("Forestry"), "Clean saved labels and preserve pinned ids");
    }

    public static void main(String... args)
    {
        ranks(); profile(); capes(); damagedProfiles(); worldChanges(); pendingBeforeLogin(); migratedAssignments();
        System.out.println("Board passed ("+checks+" checks).");
    }
}
