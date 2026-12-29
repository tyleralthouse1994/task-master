package app.taskmaster;

import java.awt.*;
import javax.swing.*;
import static app.taskmaster.TrackerArt.*;

/** Offline host for the same three preferences and HUD painter used in RuneLite. */
final class StyleControls extends JPanel
{
    final JComboBox<DisplayStyle> sidebar=styles(DisplayStyle.COLLECTION_LOG);
    final JComboBox<DisplayStyle> overlay=styles(DisplayStyle.DASHBOARD);
    final JComboBox<DisplayStyle> progression=styles(DisplayStyle.COLLECTION_LOG);
    final JComboBox<OverlayMode> mode=new JComboBox<>(OverlayMode.values());
    final JCheckBox larger=check("Larger text",false),show=check("Progress overlay",true);
    final JSlider opacity=new JSlider(10,100,85);
    final JLabel percent=new JLabel("85%");
    final TrackerPanel target;
    private TrackerView model;
    private String pinned;
    private final JPanel hud=new JPanel()
    {
        @Override protected void paintComponent(Graphics graphics)
        {
            super.paintComponent(graphics);
            Graphics2D g=(Graphics2D)graphics.create();
            if (!show.isSelected() || model==null || model.active.isEmpty())
            {
                g.setFont(ThemeArt.font(16,false));
                g.setColor(Color.WHITE);
                g.drawString(show.isSelected()?"Roll a task to preview the overlay.":"Overlay hidden",21,37);
            }
            else
            {
                g.translate(larger.isSelected()?5:31,10);
                TaskHud.paint(g,model,(DisplayStyle)overlay.getSelectedItem(),
                    (OverlayMode)mode.getSelectedItem(),pinned,larger.isSelected(),opacity.getValue());
            }
            g.dispose();
        }
    };
    private static JComboBox<DisplayStyle> styles(DisplayStyle selected)
    {
        JComboBox<DisplayStyle> box=new JComboBox<>(DisplayStyle.values());
        box.setSelectedItem(selected);
        return box;
    }
    private static JCheckBox check(String text,boolean enabled)
    {
        JCheckBox box=new JCheckBox(text,enabled);
        box.setFont(font(12,false)); box.setForeground(PAPER);box.setOpaque(false);
        return box;
    }
    private JPanel line(String title,JComponent control)
    {
        JPanel row=new JPanel(new BorderLayout(6,0));
        row.setOpaque(false);
        if (title!=null)
        {
            JLabel label=new JLabel(title);
            label.setFont(font(12,false));label.setForeground(PAPER);label.setLabelFor(control);
            row.add(label,BorderLayout.WEST);
            control.setPreferredSize(new Dimension(153,27));
        }
        row.add(control,title==null?BorderLayout.CENTER:BorderLayout.EAST);
        row.setMaximumSize(new Dimension(320,29));
        row.setPreferredSize(new Dimension(280,29));
        row.setAlignmentX(0);
        add(row);add(Box.createVerticalStrut(5));
        return row;
    }

    private void heading(String title)
    {
        JLabel label=new JLabel(title);
        label.setForeground(GOLD);label.setFont(ThemeArt.font(16,true));
        label.setMaximumSize(new Dimension(315,31));label.setPreferredSize(new Dimension(287,31));
        label.setBorder(BorderFactory.createMatteBorder(1,0,0,0,new Color(0x494949)));
        label.setAlignmentX(0);add(label);
    }

    StyleControls(TrackerPanel target,JComboBox<PanelStyle> layout)
    {
        this.target=target;
        setLayout(new BoxLayout(this,BoxLayout.Y_AXIS));
        setBackground(new Color(0x272727));setBorder(BorderFactory.createEmptyBorder(12,11,10,11));
        heading("Appearance");
        line("Sidebar style",sidebar);line("Overlay style",overlay);line("Progression",progression);
        line("Sidebar layout",layout);line(null,larger);
        heading("Overlay");
        line(null,show);line("Show",mode);
        opacity.setOpaque(false);
        percent.setFont(font(12,false));percent.setForeground(PAPER);
        JPanel op=new JPanel(new BorderLayout());op.setOpaque(false);op.add(opacity);op.add(percent,BorderLayout.EAST);
        line("Opacity",op);
        heading("Overlay preview");
        hud.setBackground(new Color(0x51493a));
        hud.setAlignmentX(0);hud.setPreferredSize(new Dimension(302,255));
        hud.setMaximumSize(new Dimension(315,255));hud.setMinimumSize(new Dimension(302,255));
        add(hud);add(Box.createVerticalStrut(12));
        JButton reset=button("Reset appearance");
        reset.setAlignmentX(0);reset.setMaximumSize(new Dimension(320,33));reset.setBackground(TRACK);reset.setForeground(PAPER);
        reset.addActionListener(e ->
        {
            sidebar.setSelectedItem(DisplayStyle.COLLECTION_LOG);
            overlay.setSelectedItem(DisplayStyle.DASHBOARD);
            progression.setSelectedItem(DisplayStyle.COLLECTION_LOG);
            layout.setSelectedItem(PanelStyle.COMPACT);
            larger.setSelected(false);show.setSelected(true);
            mode.setSelectedItem(OverlayMode.LATEST);opacity.setValue(85);apply();
        });
        add(reset);
        add(Box.createVerticalGlue());
        sidebar.addActionListener(e -> apply());overlay.addActionListener(e -> apply());
        progression.addActionListener(e -> apply());larger.addActionListener(e -> apply());
        mode.addActionListener(e -> apply());show.addActionListener(e -> apply());
        opacity.addChangeListener(e -> { percent.setText(opacity.getValue()+"%");hud.repaint(); });
        target.onPin(this::pin);apply();
    }

    void pin(String id)
    {
        pinned=id;target.pinned(id);hud.repaint();
    }

    void present(TrackerView next)
    {
        model=next;
        if (pinned!=null && next.active.stream().noneMatch(c -> c.goal.id.equals(pinned))) pin(null);
        hud.repaint();
    }

    private void apply()
    {
        target.appearance((DisplayStyle)sidebar.getSelectedItem(),(DisplayStyle)progression.getSelectedItem(),larger.isSelected());
        int count=show.isSelected() && mode.getSelectedItem()==OverlayMode.ALL ? 3 : 1;
        int height=(overlay.getSelectedItem()==DisplayStyle.DIARY?72:overlay.getSelectedItem()==DisplayStyle.DASHBOARD?41:56)*count+36;
        Dimension size=new Dimension(302,Math.max(84,height));
        hud.setMinimumSize(size);hud.setMaximumSize(size);hud.setPreferredSize(size);
        revalidate();repaint();
    }
}
