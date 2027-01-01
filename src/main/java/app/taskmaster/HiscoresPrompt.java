package app.taskmaster;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import static app.taskmaster.TrackerArt.*;

/** EDT only. The plugin owns when to offer enrollment and where to save the answer. */
final class HiscoresPrompt
{
    private JPanel current;
    private JDialog dialog;

    void show(TrackerPanel parent, Consumer<Boolean> answer)
    {
        JPanel card = begin(answer);
        if (card == null) return;
        dialog = new JDialog(SwingUtilities.getWindowAncestor(parent), "Task Master");
        dialog.setAutoRequestFocus(false);
        dialog.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        dialog.addWindowListener(new WindowAdapter()
        {
            @Override public void windowClosing(WindowEvent event) { finish(card, answer, false); }
        });
        dialog.setContentPane(card);
        dialog.setResizable(false);
        dialog.pack();
        dialog.setLocationRelativeTo(parent);
        dialog.setVisible(true);
    }

    // Keep the actual controls independent of a native window for offline checks.
    JPanel begin(Consumer<Boolean> answer)
    {
        if (current != null) return null;
        JPanel card = new JPanel(new BorderLayout(0, 14));
        current = card;
        card.setBackground(SURFACE);
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        JLabel title = new JLabel("Join the community hiscores?", new ImageIcon(emblem(25)), JLabel.LEFT);
        title.setIconTextGap(10);
        title.setForeground(GOLD);
        title.setFont(font(17, true));
        card.add(title, BorderLayout.NORTH);

        JLabel details = new JLabel("<html><body style='width: 270px'>"
            + "<b>Every character you play on this RuneLite profile</b> will join automatically. "
            + "Anyone can see each character’s display name, earned tier and progress percentage. "
            + "All tiers use the full requirements, including Wilderness goals. Sandbox choices never affect rank."
            + "<p style='margin-top:8px'>Task Master also sends a separate private removal code "
            + "for each character when syncing. No game password or website login is needed.</p>"
            + "<p style='margin-top:8px;color:#ffbf72'>" + TrackerConfig.PUBLISH_WARNING + "</p>"
            + "<p style='margin-top:8px'>You can change this later in Task Master settings under "
            + "<b>Publish all characters</b>.</p></body></html>");
        details.setFont(font(13, false));
        details.setForeground(PAPER);
        card.add(details, BorderLayout.CENTER);

        JPanel actions = new JPanel(new GridLayout(1, 2, 10, 0));
        actions.setOpaque(false);
        JButton no = button("No thanks");
        no.setBackground(TRACK);
        no.setForeground(PAPER);
        no.addActionListener(e -> finish(card, answer, false));
        JButton yes = button("Join hiscores");
        yes.setDefaultCapable(false);
        yes.addActionListener(e -> finish(card, answer, true));
        actions.add(no);
        actions.add(yes);
        card.add(actions, BorderLayout.SOUTH);
        card.registerKeyboardAction(e -> finish(card, answer, false), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
            JComponent.WHEN_IN_FOCUSED_WINDOW);
        return card;
    }

    private void finish(JPanel card, Consumer<Boolean> answer, boolean accepted)
    {
        if (current != card) return;
        dismiss();
        answer.accept(accepted);
    }

    void dismiss()
    {
        current = null;
        if (dialog != null) dialog.dispose();
        dialog = null;
    }
}
