package gui;

import java.awt.*;
import javax.swing.*;

// One place for every colour and font, so all screens look the same.
public final class Theme {
    private Theme() {}

    public static final Color SIDEBAR        = new Color(0x0F2A43);
    public static final Color SIDEBAR_HOVER  = new Color(0x18405F);
    public static final Color SIDEBAR_ACTIVE = new Color(0x1F5A8C);
    public static final Color BACKGROUND     = new Color(0xF3F6FB);
    public static final Color CARD           = Color.WHITE;
    public static final Color BORDER         = new Color(0xDCE4EF);
    public static final Color TEXT           = new Color(0x1B3A57);
    public static final Color MUTED          = new Color(0x7B8CA3);
    public static final Color PRIMARY        = new Color(0x2979C9);
    public static final Color TEAL           = new Color(0x17A398);
    public static final Color ORANGE         = new Color(0xF5A042);
    public static final Color PURPLE         = new Color(0x7C6BC9);
    public static final Color GREEN          = new Color(0x27AE60);
    public static final Color RED            = new Color(0xE05555);
    public static final Color ROW_ALT        = new Color(0xF7F9FC);
    public static final Color SELECTION      = new Color(0xDCEBFA);

    public static final Font TITLE      = new Font("SansSerif", Font.BOLD, 20);
    public static final Font HEADING    = new Font("SansSerif", Font.BOLD, 14);
    public static final Font BODY       = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font BOLD       = new Font("SansSerif", Font.BOLD, 13);
    public static final Font SMALL      = new Font("SansSerif", Font.PLAIN, 11);
    public static final Font BIG_NUMBER = new Font("SansSerif", Font.BOLD, 24);

    // call once, before any window is created
    public static void install() {
        try {
            // the cross-platform look looks the same on every computer
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) { /* keep the default look */ }
        for (String key : new String[]{"Label.font", "TextField.font", "PasswordField.font", "TextArea.font",
                "ComboBox.font", "Table.font", "List.font", "TabbedPane.font", "CheckBox.font",
                "RadioButton.font", "Spinner.font", "OptionPane.messageFont", "OptionPane.buttonFont",
                "ToolTip.font"}) {
            UIManager.put(key, BODY);
        }
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("OptionPane.background", Color.WHITE);
        UIManager.put("Panel.background", Color.WHITE);
    }
}