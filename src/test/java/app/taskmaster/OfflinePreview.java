package app.taskmaster;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;
import javax.swing.*;
import static app.taskmaster.TrackerArt.*;

/**
 * Test-only host for the production Swing components and roll engine.
 * No network, RuneLite client, player account or profile permissions.
 */
public final class OfflinePreview extends JPanel
{
    final TrackerPanel sidebar = new TrackerPanel();
    final TaskBook guide = new TaskBook();
    final JComboBox<String> stage = new JComboBox<>(new String[]{"Beginner","Easy","Medium","Hard","Elite","Master","Grandmaster","One slot to Easy","All requirements met","Style demo (Elite)"});
    final JComboBox<PanelStyle> layout = new JComboBox<>(PanelStyle.values());
    final StyleControls options;
    final JComboBox<String> active = new JComboBox<>();
    final JCheckBox automatic = toggle("Auto-fill",false);
    final JCheckBox capes = toggle("Capes",false);
    final JCheckBox blocked = toggle("Block Wilderness",true);
    final JCheckBox missing = toggle("Hide completed", false);
    final JCheckBox character = toggle("Tier requirements", true);
    final JButton advance = button("Simulate +1");
    final JButton reset = button("Reset");
    final JLabel status = new JLabel();
    private Snapshot player;
    private Board board;
    private final Random random = new Random();
    private boolean testing;

    private static JCheckBox toggle(String title, boolean value)
    {
        JCheckBox box = new JCheckBox(title,value);
        box.setOpaque(false); box.setForeground(PAPER); box.setFont(font(12,true));
        return box;
    }

    private static JPanel strip()
    {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEADING,10,8));
        bar.setBackground(SURFACE);
        return bar;
    }

    OfflinePreview()
    {
        super(new BorderLayout(0,1));
        setBackground(TRACK);
        JPanel head = strip();
        JLabel title = new JLabel("OFFLINE TEST");
        title.setForeground(GOLD); title.setFont(font(12,true));
        head.add(title);
        head.add(stage); head.add(automatic); head.add(capes); head.add(blocked); head.add(missing); head.add(character);
        reset.setBackground(TRACK);reset.setForeground(PAPER);
        head.add(reset);
        add(head,BorderLayout.NORTH);
        JPanel body = new JPanel(new BorderLayout(1,0));
        body.setBackground(TRACK);
        sidebar.setPreferredSize(new Dimension(242,610));
        body.add(sidebar,BorderLayout.WEST);
        body.add(guide);
        sidebar.guide(guide);
        options=new StyleControls(sidebar,layout);
        JScrollPane switches=new JScrollPane(options,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        switches.setBorder(null);
        switches.setPreferredSize(new Dimension(333,610));
        switches.getVerticalScrollBar().setUnitIncrement(24);
        body.add(switches,BorderLayout.EAST);
        add(body);
        JPanel foot = new JPanel(new BorderLayout());
        JPanel events = strip();
        active.setPreferredSize(new Dimension(266,28));
        events.add(active);events.add(advance);
        foot.setBackground(SURFACE);
        foot.add(events,BorderLayout.WEST);
        status.setFont(font(12,false));status.setForeground(MINT);
        foot.add(status);
        add(foot,BorderLayout.SOUTH);
        sidebar.onReroll((v, id) -> { board.requestReroll(id); tick("Reroll requested."); });
        sidebar.onMode((v, mode) -> { board.selectTier(mode); tick("Roll mode changed."); });
        sidebar.onRoll(v -> { board.request(); tick("Task rolled. Simulate an in-game event below."); });
        capes.setSelected(false);
        stage.setSelectedIndex(9);
        stage.addActionListener(e -> load());
        reset.addActionListener(e -> load());
        layout.addActionListener(e -> sidebar.style((PanelStyle) layout.getSelectedItem()));
        automatic.addActionListener(e -> tick("Board preference updated."));
        missing.addActionListener(e -> tick("Changed visibility of completed goals."));
        character.addActionListener(e -> tick("Changed visibility of character requirements."));
        blocked.addActionListener(e -> tick("Wilderness task preference updated."));
        capes.addActionListener(e -> tick("Optional cape tasks only appear in Grandmaster."));
        advance.addActionListener(e ->
        {
            int index=active.getSelectedIndex();
            if (index < 0 || index >= board.save.active.size()) return;
            Assignment a=board.save.active.get(index);
            Fixtures.event(player,a.goal);
            tick("Simulated one new " + a.goal.unit.replaceAll("s$","") + " of progress.");
        });
        load();
        guide.select(1);
    }

    private void load()
    {
        int i=stage.getSelectedIndex();
        options.pin(null);
        sidebar.present(null,"Loading sample");
        player = i==8 ? Fixtures.max() : Fixtures.sample(i==9 ? 5 : i==7 ? 1 : i+1, !blocked.isSelected());
        if (i==7)
        {
            player = Fixtures.sample(2, !blocked.isSelected());
            player.logged.remove(9007);
            for (net.runelite.api.Quest q : net.runelite.api.Quest.values()) player.totals.put("quest:"+q.name(),1);
        }
        board = new Board(new Board.Save(),testing ? new Random(35+i) : random);
        guide.filter("");
        if (i==9)
        {
            java.util.List<Integer> pool=new java.util.ArrayList<>(Page.POOLS.get("log:Clues:Hard"));
            player.logged.removeAll(pool);
            pool.removeAll(java.util.List.of(2581,2615));
            java.util.Collections.shuffle(pool,new Random(85));
            player.logged.addAll(pool.subList(0,65));
            player.totals.put("collection",player.logged.size());
            player.totals.merge("ca:points",15,Integer::sum);
            board.save.completed=board.save.rolls=board.save.streak=board.save.bestStreak=47;
            boolean auto=automatic.isSelected();
            automatic.setSelected(false);
            tick("Style demo");
            for (String key:new String[]{"log:Clues:Hard","log:Bosses:Dagannoth Kings"})
            {
                board.pool().stream().filter(o->o.key.equals(key)).findFirst()
                    .ifPresent(goal->board.save.active.add(new Assignment(goal,player)));
            }
            tick("Style demo");
            player.logged.add(2581);player.logged.add(2615);
            player.totals.put("collection",player.logged.size());
            automatic.setSelected(auto);
        }
        tick(i==9?"Style demo. Change any view on the right. Right-click a task to pin it.":"Sample character only. Roll a task or browse the tier checklist.");
        guide.inspect(player.tier);
    }

    private void tick(String text)
    {
        player.risk=!blocked.isSelected();
        board.capes=capes.isSelected();
        board.autoFill=automatic.isSelected();
        int previous=player.tier;
        board.refreshCatalog();
        java.util.List<Goal> done=board.tick(player,System.currentTimeMillis());
        TrackerView next=new TrackerView(player,board,missing.isSelected(),character.isSelected());
        sidebar.present(next,null);
        guide.present(next);
        options.present(next);
        Object selected=active.getSelectedItem();
        active.removeAllItems();
        for (TrackerView.Card a:next.active) active.addItem(a.goal.title);
        if (selected!=null) active.setSelectedItem(selected);
        advance.setEnabled(!next.active.isEmpty());
        if (!done.isEmpty()) text="Completed " + done.get(0).title + ".";
        if (previous!=player.tier) text="Welcome to "+ Snapshot.TIERS[player.tier] + "! Your tier has advanced.";
        status.setText(text);
    }

    private static void arrange(Component c)
    {
        if (c instanceof Container)
        {
            ((Container)c).doLayout();
            for (Component item:((Container)c).getComponents()) arrange(item);
        }
    }

    static void capture(Component c,int w,int h,File file) throws Exception
    {
        c.setSize(w,h);
        for(int i=0;i<4;i++) arrange(c);
        BufferedImage image=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
        Graphics2D g=image.createGraphics();
        c.printAll(g);g.dispose();
        ImageIO.write(image,"png",file);
    }

    private void test(File dir) throws Exception
    {
        testing=true;
        stage.setSelectedIndex(7);
        sidebar.roll.doClick(0);
        if (board.save.active.size()!=1 || !board.save.active.get(0).goal.title.contains("Right skull")) throw new AssertionError("roll");
        advance.doClick(0);
        if (player.tier!=2 || board.save.completed!=1) throw new AssertionError("promotion");
        for(int i=0;i<7;i++)
        {
            stage.setSelectedIndex(i);
            if (player.tier!=i+1) throw new AssertionError("tier "+i);
            sidebar.roll.doClick(0);
            if (board.save.active.size()!=1) throw new AssertionError("single click "+i);
            advance.doClick(0);
        }
        stage.setSelectedIndex(8);
        if (!player.complete || sidebar.roll.isEnabled()) throw new AssertionError("win condition");
        capes.doClick(0);sidebar.roll.doClick(0);
        if (!board.save.active.get(0).goal.category.equals("Capes")) throw new AssertionError("optional capes");
        capes.setSelected(false);
        stage.setSelectedIndex(9);
        if (board.save.active.size()!=2 || board.save.active.get(0).progress!=2) throw new AssertionError("style sample");
        String before = new com.google.gson.Gson().toJson(board.save);
        options.mode.setSelectedItem(OverlayMode.ALL);
        for (DisplayStyle side : DisplayStyle.values())
            for (DisplayStyle hud : DisplayStyle.values())
                for (DisplayStyle progress : DisplayStyle.values())
                {
                    options.sidebar.setSelectedItem(side);
                    options.overlay.setSelectedItem(hud);
                    options.progression.setSelectedItem(progress);
                    if (!new com.google.gson.Gson().toJson(board.save).equals(before)) throw new AssertionError("style changed task");
                }
        if (dir==null) return;
        dir.mkdirs();
        guide.select(1);
        for (DisplayStyle style : DisplayStyle.values())
        {
            options.sidebar.setSelectedItem(style);options.overlay.setSelectedItem(style);options.progression.setSelectedItem(style);
            capture(this,1380,810,new File(dir,style.name()+".png"));
        }
        options.sidebar.setSelectedItem(DisplayStyle.COLLECTION_LOG);
        options.overlay.setSelectedItem(DisplayStyle.DASHBOARD);
        options.progression.setSelectedItem(DisplayStyle.COLLECTION_LOG);
        capture(this,1380,810,new File(dir,"Custom.png"));
        options.mode.setSelectedItem(OverlayMode.LATEST);
        stage.setSelectedIndex(0); capes.setSelected(false);
        sidebar.roll.doClick(0);
        guide.select(1);
        capture(this,1380,810,new File(dir,"Windows-preview.png"));
        stage.setSelectedIndex(4);
        // Fixed examples for deterministic visual review, drawn only from the real eligible pool.
        for (String category : new String[]{"Raids","Clues","Combat tasks"})
        {
            Goal g=board.pool().stream().filter(o->o.category.equals(category))
                .filter(o->!category.equals("Clues")||o.title.contains("Hard clue"))
                .filter(o->!category.equals("Raids")||o.title.contains("Chambers")).findFirst().orElseThrow();
            Assignment a=new Assignment(g,player);board.save.active.add(a);
        }
        Fixtures.event(player,board.save.active.get(1).goal);
        tick("Simulated a new Hard clue unique.");
        guide.select(0);guide.category("Raids");
        capture(this,1380,810,new File(dir,"Elite-tasks.png"));
        guide.select(1);
        capture(this,1380,810,new File(dir,"Elite-checklist.png"));
        guide.select(2);
        capture(this,1380,810,new File(dir,"Skills.png"));
        stage.setSelectedIndex(6);
        capes.doClick(0);
        automatic.doClick(0);
        guide.select(1);
        capture(this,1380,810,new File(dir,"Grandmaster.png"));
        automatic.doClick(0);
        stage.setSelectedIndex(7);
        sidebar.roll.doClick(0);
        advance.doClick(0);
        guide.select(3);
        capture(this,1380,810,new File(dir,"History.png"));
    }

    public static void main(String[] args) throws Exception
    {
        System.setProperty("awt.useSystemAAFontSettings","on");
        System.setProperty("swing.aatext","true");
        UIManager.put("ComboBox.background",SURFACE);
        UIManager.put("ComboBox.foreground",PAPER);
        UIManager.put("ComboBox.selectionBackground",TRACK);
        UIManager.put("ComboBox.selectionForeground",PAPER);
        UIManager.put("ComboBox.font",font(12,true));
        SwingUtilities.invokeAndWait(() ->
        {
            ThemeArt.use(new PreviewArt());
            OfflinePreview preview=new OfflinePreview();
            if(args.length>0)
            {
                try { preview.test(args.length==2?new File(args[1]):null); }
                catch(Exception e) { throw new RuntimeException(e); }
                System.out.println("Offline panel passed. All seven tiers, roll, simulated credit, promotion and final capes.");
                return;
            }
            JFrame frame=new JFrame(TrackerPanel.DISPLAY_NAME+" 5.3.0  /  Offline test character");
            frame.setIconImage(TrackerArt.emblem(32));
            frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
            frame.setContentPane(preview);
            frame.setMinimumSize(new Dimension(1180,570));
            Rectangle area=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            frame.setSize(Math.min(1400,area.width),Math.min(860,area.height));
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
