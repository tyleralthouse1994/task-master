package app.taskmaster;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import net.runelite.client.ui.laf.RuneLiteLAF;

/** Exercise the real opt-in controls without a game window, account or network. */
public final class HiscoresPromptTest
{
    private static int checks;
    private static void check(boolean ok, String detail)
    {
        if (!ok) throw new AssertionError(detail);
        checks++;
    }

    private static JButton button(JPanel card, int index)
    {
        JPanel row = (JPanel) ((BorderLayout) card.getLayout()).getLayoutComponent(BorderLayout.SOUTH);
        return (JButton) row.getComponent(index);
    }

    private static void verify()
    {
        HiscoresPrompt prompt = new HiscoresPrompt();
        List<Boolean> answers = new ArrayList<>();
        JPanel card = prompt.begin(answers::add);
        JRootPane root = new JRootPane();
        root.setContentPane(card);
        Dimension size = card.getPreferredSize();
        check(size.width < 540 && size.height < 520, "compact prompt " + size);
        JLabel details = (JLabel) ((BorderLayout) card.getLayout()).getLayoutComponent(BorderLayout.CENTER);
        String copy = details.getText();
        for (String phrase : List.of("Every character", "RuneLite profile", "display name", "earned tier",
            "progress percentage", "private removal code", "No game password", "website login",
            TrackerConfig.PUBLISH_WARNING, "Publish all characters"))
            check(copy.contains(phrase), "disclose " + phrase);
        JButton no = button(card, 0), join = button(card, 1);
        check("No thanks".equals(no.getText()) && "Join hiscores".equals(join.getText()), "explicit choice");
        check(root.getDefaultButton() == null && !join.isDefaultCapable(), "no default consent");
        check(prompt.begin(answers::add) == null && answers.isEmpty(), "one offer at a time");
        no.doClick(0);
        join.doClick(0);
        check(answers.equals(List.of(false)), "decline once");
        card = prompt.begin(answers::add);
        card.getActionForKeyStroke(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0)).actionPerformed(null);
        check(answers.equals(List.of(false, false)), "Escape declines");
        card = prompt.begin(answers::add);
        prompt.dismiss();
        prompt.dismiss();
        JPanel next = prompt.begin(answers::add);
        button(card, 1).doClick(0);
        check(answers.size() == 2, "dismissal and stale events do not change consent");
        button(next, 1).doClick(0);
        button(next, 0).doClick(0);
        check(answers.equals(List.of(false, false, true)), "only the live Join button opts in");
        System.out.println("Hiscores prompt passed (" + checks + " checks).");
    }

    public static void main(String[] args) throws Exception
    {
        RuneLiteLAF.setup();
        SwingUtilities.invokeAndWait(HiscoresPromptTest::verify);
    }
}
