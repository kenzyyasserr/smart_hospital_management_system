package gui;

import design.person.Role;
import facade.HospitalFacade;
import gui.panels.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

// The main window: sidebar (only the screens the user's role may open) + header + the open screen.
// A screen is created the first time it is opened.
public class MainFrame extends JFrame {
    private final HospitalFacade facade;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JLabel title = UiUtils.label("", Theme.TITLE, Theme.TEXT);
    private final JLabel subtitle = UiUtils.muted("");
    private final List<NavItem> items = new ArrayList<>();
    private final Map<String, BasePanel> opened = new HashMap<>();

    // one sidebar entry: its name, the roles allowed to see it, and how to create its screen
    private static class NavItem {
        final String name, subtitle;
        final Role[] roles;
        final Supplier<BasePanel> factory;
        NavButton button;
        NavItem(String name, String subtitle, Supplier<BasePanel> factory, Role... roles) {
            this.name = name; this.subtitle = subtitle; this.factory = factory; this.roles = roles;
        }
    }

    public MainFrame(HospitalFacade facade) {
        super("CareFlow - Smart Hospital Management");
        this.facade = facade;
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        Role admin = Role.ADMINISTRATOR, rec = Role.RECEPTIONIST, doc = Role.DOCTOR,
             pharm = Role.PHARMACIST, acc = Role.ACCOUNTANT;
        items.add(new NavItem("Overview", "Hospital operations at a glance", () -> new DashboardPanel(facade), admin));
        items.add(new NavItem("Patients", "Patient directory", () -> new PatientsPanel(facade), rec, admin));
        items.add(new NavItem("Doctors", "Doctors, schedules and departments", () -> new DoctorsPanel(facade), admin));
        items.add(new NavItem("Staff", "User accounts", () -> new UsersPanel(facade), admin));
        items.add(new NavItem("Appointments", "Schedule", () -> new AppointmentsPanel(facade), rec, admin, doc));
        items.add(new NavItem("Patient Queue", "Live queue", () -> new QueuePanel(facade), rec, doc, admin));
        items.add(new NavItem("Consultations", "Examine patients", () -> new ConsultationPanel(facade), doc));
        items.add(new NavItem("Pharmacy", "Prescriptions and inventory", () -> new PharmacyPanel(facade), pharm, admin));
        items.add(new NavItem("Billing", "Invoices and payments", () -> new BillingPanel(facade), acc, admin));
        items.add(new NavItem("Reports", "Revenue and balances", () -> new ReportsPanel(facade), admin, acc));

        JPanel root = new JPanel(new BorderLayout());
        root.add(buildSidebar(), BorderLayout.WEST);
        JPanel right = new JPanel(new BorderLayout());
        right.add(buildHeader(), BorderLayout.NORTH);
        content.setBackground(Theme.BACKGROUND);
        right.add(content, BorderLayout.CENTER);
        root.add(right, BorderLayout.CENTER);
        setContentPane(root);

        setSize(1280, 800);
        setMinimumSize(new Dimension(1050, 680));
        setLocationRelativeTo(null);

        for (NavItem item : items) {
            if (facade.can(item.roles)) { open(item); break; }   // start on the first allowed screen
        }
    }

    private JPanel buildSidebar() {
        JPanel side = new JPanel(new BorderLayout());
        side.setBackground(Theme.SIDEBAR);
        side.setPreferredSize(new Dimension(220, 0));

        JPanel brand = new JPanel(new GridLayout(2, 1));
        brand.setOpaque(false);
        brand.setBorder(new EmptyBorder(20, 20, 16, 20));
        brand.add(UiUtils.label("CareFlow", new Font("SansSerif", Font.BOLD, 20), Color.WHITE));
        brand.add(UiUtils.label("HOSPITAL SYSTEM", new Font("SansSerif", Font.PLAIN, 9), new Color(0x8FB4D6)));
        side.add(brand, BorderLayout.NORTH);

        JPanel nav = new JPanel();
        nav.setOpaque(false);
        nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS));
        nav.setBorder(new EmptyBorder(4, 10, 4, 10));
        for (NavItem item : items) {
            if (!facade.can(item.roles)) continue;            // role-based navigation
            item.button = new NavButton(item.name);
            item.button.addActionListener(e -> open(item));
            nav.add(item.button);
            nav.add(Box.createVerticalStrut(4));
        }
        side.add(nav, BorderLayout.CENTER);

        UiUtils.Card user = new UiUtils.Card(new GridLayout(2, 1));
        user.setBorder(new EmptyBorder(8, 12, 8, 12));
        user.add(UiUtils.label(facade.getUser().getName(), Theme.BOLD, Theme.TEXT));
        user.add(UiUtils.muted(UiUtils.pretty(facade.getUser().getRole())));
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.setBorder(new EmptyBorder(10, 10, 14, 10));
        wrap.add(user);
        side.add(wrap, BorderLayout.SOUTH);
        return side;
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(new EmptyBorder(12, 22, 12, 22));
        JPanel text = new JPanel(new GridLayout(2, 1));
        text.setOpaque(false);
        text.add(title);
        text.add(subtitle);
        header.add(text, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        right.setOpaque(false);
        right.add(UiUtils.label("\u25CF Online", Theme.BOLD, Theme.GREEN));
        JButton password = UiUtils.secondary("Change password");
        JButton logout = UiUtils.danger("Log out");
        password.addActionListener(e -> changePassword());
        logout.addActionListener(e -> logout());
        right.add(password);
        right.add(logout);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private void open(NavItem item) {
        if (!opened.containsKey(item.name)) {
            BasePanel panel = item.factory.get().build();
            opened.put(item.name, panel);
            content.add(panel, item.name);
        }
        cards.show(content, item.name);
        title.setText(item.name);
        subtitle.setText(item.subtitle);
        for (NavItem other : items) {
            if (other.button != null) other.button.setSelected(other == item);
        }
    }

    private void changePassword() {
        FormPanel form = new FormPanel();
        JPasswordField old = form.add("Current password", UiUtils.passwordField(18));
        JPasswordField fresh = form.add("New password", UiUtils.passwordField(18));
        JPasswordField again = form.add("Repeat new password", UiUtils.passwordField(18));
        boolean done = FormPanel.show(this, "Change password", "Change", form, () -> {
            String n = new String(fresh.getPassword());
            if (n.isEmpty()) return "Enter the new password";
            if (!n.equals(new String(again.getPassword()))) return "The two new passwords are not the same";
            facade.changeMyPassword(new String(old.getPassword()), n);
            return null;
        });
        if (done) UiUtils.success(this, "Password changed");
    }

    private void logout() {
        if (!UiUtils.confirm(this, "Log out of CareFlow?")) return;
        dispose();                                            // every screen unsubscribes itself (removeNotify)
        new LoginFrame().setVisible(true);
    }

    // a sidebar button that paints its own highlight
    private static class NavButton extends JToggleButton {
        NavButton(String text) {
            super(text);
            setFont(Theme.BOLD);
            setForeground(Color.WHITE);
            setHorizontalAlignment(SwingConstants.LEFT);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setBorder(new EmptyBorder(11, 16, 11, 16));
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            getAccessibleContext().setAccessibleName(text);
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (isSelected() || getModel().isRollover()) {
                g2.setColor(isSelected() ? Theme.SIDEBAR_ACTIVE : Theme.SIDEBAR_HOVER);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            }
            if (isSelected()) {
                g2.setColor(Theme.TEAL);
                g2.fillRoundRect(0, 6, 4, getHeight() - 12, 4, 4);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}