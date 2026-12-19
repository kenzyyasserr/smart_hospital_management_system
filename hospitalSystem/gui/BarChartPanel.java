package gui;

import java.awt.*;
import javax.swing.*;

// A small bar chart (no library needed): the dark bar is "all visits", the light bar is "completed".
public class BarChartPanel extends JPanel {
    private String[] labels = new String[0];
    private int[] total = new int[0];
    private int[] done = new int[0];

    public BarChartPanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(420, 230));
        getAccessibleContext().setAccessibleName("Weekly appointments chart");
    }

    public void setData(String[] labels, int[] total, int[] done) {
        this.labels = labels;
        this.total = total;
        this.done = done;
        repaint();
    }

    @Override protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int left = 30, bottom = 24, top = 10;
        int w = getWidth() - left - 10, h = getHeight() - bottom - top;
        int max = 1;
        for (int v : total) max = Math.max(max, v);

        g2.setFont(Theme.SMALL);
        for (int i = 0; i <= 4; i++) {                        // grid lines
            int y = top + h - h * i / 4;
            g2.setColor(Theme.BORDER);
            g2.drawLine(left, y, left + w, y);
            g2.setColor(Theme.MUTED);
            g2.drawString(String.valueOf(Math.round(max * i / 4.0)), 2, y + 4);
        }
        int n = labels.length;
        if (n == 0) { g2.dispose(); return; }
        int slot = w / n, barWidth = Math.min(34, slot - 14);
        for (int i = 0; i < n; i++) {
            int x = left + i * slot + (slot - barWidth) / 2;
            int th = h * total[i] / max, dh = h * done[i] / max;
            g2.setColor(Theme.PRIMARY);
            g2.fillRoundRect(x, top + h - th, barWidth, Math.max(th, 0), 8, 8);
            g2.setColor(new Color(0x66B5D8));
            g2.fillRoundRect(x, top + h - dh, barWidth, Math.max(dh, 0), 8, 8);
            g2.setColor(Theme.MUTED);
            g2.drawString(labels[i], x + (barWidth - g2.getFontMetrics().stringWidth(labels[i])) / 2, getHeight() - 8);
        }
        g2.dispose();
    }
}