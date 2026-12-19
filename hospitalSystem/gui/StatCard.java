package gui;

import java.awt.*;
import javax.swing.*;

// One dashboard number: a coloured square, a title, a big value and a small note.
public class StatCard extends UiUtils.Card {
    private final JLabel value = UiUtils.label("0", Theme.BIG_NUMBER, Theme.TEXT);
    private final JLabel note  = UiUtils.muted(" ");

    public StatCard(String title, Color accent) {
        super(new BorderLayout(12, 0));
        JPanel icon = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(accent);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                g2.dispose();
            }
        };
        icon.setOpaque(false);
        icon.setPreferredSize(new Dimension(8, 8));
        JPanel text = new JPanel(new GridLayout(3, 1));
        text.setOpaque(false);
        text.add(UiUtils.label(title, Theme.BOLD, Theme.MUTED));
        text.add(value);
        text.add(note);
        add(icon, BorderLayout.WEST);
        add(text, BorderLayout.CENTER);
        getAccessibleContext().setAccessibleName(title);
    }

    public void setValue(String v) { value.setText(v); }
    public void setNote(String n)  { note.setText(n.isEmpty() ? " " : n); }
}