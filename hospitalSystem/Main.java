import gui.LoginFrame;
import gui.Theme;

import javax.swing.*;

// Entry point: sets the look, then opens the login screen on the Swing thread.
public class Main {
    public static void main(String[] args) {
        Theme.install();
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}