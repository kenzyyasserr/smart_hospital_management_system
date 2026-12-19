package gui;

import java.awt.*;
import java.util.function.Supplier;
import javax.swing.*;

// A simple "label + field" form that is shown inside a dialog.
// show() keeps the dialog open and the typed values intact until the operation succeeds or the user cancels.
public class FormPanel extends JPanel {
    private int row = 0;

    public FormPanel() {
        super(new GridBagLayout());
        setBackground(Color.WHITE);
    }

    public <T extends JComponent> T add(String label, T field) {
        JLabel l = UiUtils.label(label, Theme.BOLD, Theme.TEXT);
        l.setLabelFor(field);                                     // accessible label
        field.getAccessibleContext().setAccessibleName(label);
        field.setToolTipText(label);
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row++;
        c.insets = new Insets(5, 4, 5, 10);
        c.anchor = GridBagConstraints.NORTHWEST;
        c.gridx = 0;
        add(l, c);
        c.gridx = 1; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.insets = new Insets(5, 0, 5, 4);
        add(field instanceof JTextArea ? UiUtils.scroll(field) : field, c);
        return field;
    }

    // submit returns null when everything worked, or the message to show the user.
    // Business errors thrown by the system are turned into messages here.
    public static boolean show(Component parent, String title, String okText, FormPanel form, Supplier<String> submit) {
        while (true) {
            int choice = JOptionPane.showOptionDialog(parent, form, title, JOptionPane.DEFAULT_OPTION,
                    JOptionPane.PLAIN_MESSAGE, null, new Object[]{okText, "Cancel"}, okText);
            if (choice != 0) return false;
            String problem;
            try {
                problem = submit.get();
            } catch (RuntimeException e) {
                problem = UiUtils.messageOf(e);
            }
            if (problem == null) return true;
            UiUtils.error(parent, problem);
        }
    }
}