package gui;

import design.item.billing.Invoice;
import exception.HospitalException;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

// Small helpers used by every screen: styled components, tables, dialogs and notifications.
public final class UiUtils {
    private UiUtils() {}

    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    public static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    // a combo-box entry: shows a text but carries a value (an id, an object...)
    public record Item<T>(T value, String text) {
        @Override public String toString() { return text; }
    }

    // ---------- text and number helpers ----------
    public static String money(double v)        { return String.format(Locale.ENGLISH, "EGP %,.2f", v); }
    public static String patientCode(int id)    { return String.format("P-%04d", 1000 + id); }
    public static String invoiceCode(Invoice i) {
        int year = (i.getDate() == null) ? LocalDate.now().getYear() : i.getDate().getYear();
        return String.format("INV-%d-%04d", year, i.getId());
    }
    public static String pretty(Enum<?> e) {            // IN_PROGRESS -> In progress
        String s = e.name().replace('_', ' ').toLowerCase(Locale.ENGLISH);
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
    public static String date(LocalDate d) { return d == null ? "-" : d.format(DATE); }

    // the parse helpers return null when the text is not valid (ordinary validation, no exceptions)
    public static Integer parseInt(String s) {
        if (s == null) return null;
        try { return Integer.valueOf(s.trim()); } catch (NumberFormatException e) { return null; }
    }
    public static Double parseDouble(String s) {
        if (s == null) return null;
        try { return Double.valueOf(s.trim()); } catch (NumberFormatException e) { return null; }
    }
    public static LocalDate parseDate(String s) {
        if (s == null) return null;
        try { return LocalDate.parse(s.trim()); } catch (DateTimeParseException e) { return null; }
    }
    public static LocalTime parseTime(String s) {
        if (s == null) return null;
        try { return LocalTime.parse(s.trim()); } catch (DateTimeParseException e) { return null; }
    }
    public static boolean blank(String s) { return s == null || s.isBlank(); }

    // the message the user should see for any error
    public static String messageOf(Throwable e) {
        if (e instanceof HospitalException) return e.getMessage();
        e.printStackTrace();                                  // a real bug: keep it for the developers
        return HospitalException.friendlyMessageOf(e);
    }

    // ---------- labels, fields, buttons ----------
    public static JLabel label(String text, Font font, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(color);
        return l;
    }
    public static JLabel heading(String text) { return label(text, Theme.HEADING, Theme.TEXT); }
    public static JLabel muted(String text)   { return label(text, Theme.SMALL, Theme.MUTED); }

    public static JTextField textField(int columns) {
        JTextField f = new JTextField(columns);
        styleField(f);
        return f;
    }
    public static JPasswordField passwordField(int columns) {
        JPasswordField f = new JPasswordField(columns);
        styleField(f);
        return f;
    }
    private static void styleField(JTextField f) {
        f.setFont(Theme.BODY);
        f.setBorder(BorderFactory.createCompoundBorder(new LineBorder(Theme.BORDER, 1, true), new EmptyBorder(6, 8, 6, 8)));
    }
    public static JTextArea textArea(int rows) {
        JTextArea a = new JTextArea(rows, 30);
        a.setFont(Theme.BODY);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setBorder(new EmptyBorder(6, 8, 6, 8));
        return a;
    }
    public static JScrollPane scroll(JComponent c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(new LineBorder(Theme.BORDER, 1, true));
        sp.getViewport().setBackground(Color.WHITE);
        return sp;
    }

    public static AppButton primary(String text)   { return new AppButton(text, Theme.PRIMARY, Color.WHITE); }
    public static AppButton positive(String text)  { return new AppButton(text, Theme.GREEN, Color.WHITE); }
    public static AppButton danger(String text)    { return new AppButton(text, Theme.RED, Color.WHITE); }
    public static AppButton secondary(String text) { return new AppButton(text, new Color(0xE6EDF6), Theme.TEXT); }

    // a rounded button that paints itself, so it looks the same on every look-and-feel
    public static class AppButton extends JButton {
        private final Color base;
        AppButton(String text, Color base, Color foreground) {
            super(text);
            this.base = base;
            setFont(Theme.BOLD);
            setForeground(foreground);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(8, 16, 8, 16));
            getAccessibleContext().setAccessibleName(text);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color c = base;
            if (!isEnabled())                     c = new Color(0xC9D3E0);
            else if (getModel().isPressed())      c = base.darker();
            else if (getModel().isRollover())     c = base.brighter();
            g2.setColor(c);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // a white rounded panel: the building block of every screen
    public static class Card extends JPanel {
        public Card(LayoutManager layout) {
            super(layout);
            setOpaque(false);
            setBorder(new EmptyBorder(14, 16, 14, 16));
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Theme.CARD);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g2.setColor(Theme.BORDER);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static DocumentListener onChange(Runnable r) {
        return new DocumentListener() {
            public void insertUpdate(DocumentEvent e)  { r.run(); }
            public void removeUpdate(DocumentEvent e)  { r.run(); }
            public void changedUpdate(DocumentEvent e) { r.run(); }
        };
    }

    // ---------- tables ----------
    public static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
    }

    // a styled, sortable table that shows a friendly message when it has no rows (empty state)
    public static JTable table(DefaultTableModel model, String emptyText) {
        JTable t = new JTable(model) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getRowCount() == 0) {
                    g.setColor(Theme.MUTED);
                    g.setFont(Theme.BODY);
                    FontMetrics fm = g.getFontMetrics();
                    g.drawString(emptyText, (getWidth() - fm.stringWidth(emptyText)) / 2, 50);
                }
            }
        };
        t.setRowHeight(34);
        t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0, 0));
        t.setFillsViewportHeight(true);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setAutoCreateRowSorter(true);                       // click a header to sort
        t.setDefaultRenderer(Object.class, new CellRenderer());
        t.getTableHeader().setFont(Theme.BOLD);
        t.getTableHeader().setForeground(Theme.MUTED);
        t.getTableHeader().setBackground(Color.WHITE);
        t.getTableHeader().setReorderingAllowed(false);
        t.getAccessibleContext().setAccessibleName(emptyText);
        return t;
    }

    // the selected row as an index into the model (the table may be sorted), or -1
    public static int selectedRow(JTable t) {
        int view = t.getSelectedRow();
        return view < 0 ? -1 : t.convertRowIndexToModel(view);
    }

    // zebra rows, padding, and colours for the "Status" column
    private static class CellRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                                  boolean focus, int row, int col) {
            super.getTableCellRendererComponent(table, value, selected, false, row, col);
            setBorder(new EmptyBorder(0, 10, 0, 10));
            setForeground(Theme.TEXT);
            setFont(Theme.BODY);
            setBackground(selected ? Theme.SELECTION : (row % 2 == 0 ? Color.WHITE : Theme.ROW_ALT));
            if ("Status".equals(table.getColumnName(col)) && value != null) {
                setForeground(statusColor(value.toString()));
                setFont(Theme.BOLD);
            }
            return this;
        }
    }

    public static Color statusColor(String text) {
        return switch (text.trim().toUpperCase(Locale.ENGLISH).replace(' ', '_')) {
            case "BOOKED", "CALLED", "PARTIALLY_FILLED"                 -> Theme.PRIMARY;
            case "CHECKED_IN", "IN_CONSULTATION"                        -> Theme.TEAL;
            case "IN_PROGRESS", "WAITING", "PARTIALLY_PAID", "PENDING", "LOW_STOCK" -> Theme.ORANGE;
            case "COMPLETED", "DONE", "PAID", "FILLED", "IN_STOCK", "ACTIVE", "REQUESTED" -> Theme.GREEN;
            case "CANCELLED", "NO_RESPONSE", "UNPAID", "REJECTED", "OUT_OF_STOCK", "INACTIVE" -> Theme.RED;
            case "NO_SHOW"                                              -> Theme.MUTED;
            default                                                     -> Theme.TEXT;
        };
    }

    // ---------- messages ----------
    public static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Could not complete the operation", JOptionPane.ERROR_MESSAGE);
    }
    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Information", JOptionPane.INFORMATION_MESSAGE);
    }
    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "Please confirm",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }
    public static void success(Component parent, String message) { toast(parent, message, Theme.GREEN); }

    // a small notification in the corner of the window that disappears by itself
    public static void toast(Component parent, String message, Color color) {
        Window owner = (parent == null) ? null : SwingUtilities.getWindowAncestor(parent);
        if (owner == null || !owner.isShowing()) return;
        JWindow toast = new JWindow(owner);
        toast.setFocusableWindowState(false);
        JLabel l = label("  " + message + "  ", Theme.BOLD, Color.WHITE);
        l.setOpaque(true);
        l.setBackground(color);
        l.setBorder(new EmptyBorder(12, 14, 12, 14));
        toast.add(l);
        toast.pack();
        toast.setLocation(owner.getX() + owner.getWidth() - toast.getWidth() - 28,
                          owner.getY() + owner.getHeight() - toast.getHeight() - 48);
        toast.setVisible(true);
        Timer timer = new Timer(2600, e -> toast.dispose());
        timer.setRepeats(false);
        timer.start();
    }
}