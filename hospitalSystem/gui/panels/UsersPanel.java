package gui.panels;

import design.person.Role;
import design.person.SystemUser;
import event.EventType;
import facade.HospitalFacade;
import gui.FormPanel;
import gui.UiUtils;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

// Administrator: create staff accounts, edit them, reset a forgotten password.
// (Doctors are managed on the Doctors screen.)
public class UsersPanel extends BasePanel {
    private DefaultTableModel model;
    private JTable table;
    private JButton addButton, edit, reset;
    private final List<SystemUser> staff = new ArrayList<>();

    public UsersPanel(HospitalFacade facade) { super(facade); }

    @Override protected void initComponents() {
        model = UiUtils.model("Name", "Role", "Username", "Phone");
        table = UiUtils.table(model, "No staff accounts.");
        addButton = UiUtils.primary("+ Add Staff");
        edit = UiUtils.secondary("Edit");
        reset = UiUtils.secondary("Reset password");
        edit.setEnabled(false);
        reset.setEnabled(false);
    }

    @Override protected void setupLayout() {
        add(topBar("Staff Accounts", reset, edit, addButton), java.awt.BorderLayout.NORTH);
        add(tableCard(table), java.awt.BorderLayout.CENTER);
    }

    @Override protected void registerListeners() {
        table.getSelectionModel().addListSelectionListener(e -> {
            boolean any = selected() != null;
            edit.setEnabled(any);
            reset.setEnabled(any);
        });
        addButton.addActionListener(e -> addForm());
        edit.addActionListener(e -> editForm());
        reset.addActionListener(e -> resetForm());
    }

    @Override protected Set<EventType> refreshOn() { return EnumSet.of(EventType.STAFF); }

    @Override protected void loadData() {
        staff.clear();
        staff.addAll(facade.getAllStaff());
        model.setRowCount(0);
        for (SystemUser u : staff) {
            model.addRow(new Object[]{u.getName(), UiUtils.pretty(u.getRole()), u.getUsername(), u.getPhone()});
        }
    }

    private SystemUser selected() {
        int i = UiUtils.selectedRow(table);
        return (i < 0 || i >= staff.size()) ? null : staff.get(i);
    }

    private void addForm() {
        FormPanel form = new FormPanel();
        JComboBox<Role> role = form.add("Role", new JComboBox<>(new Role[]{
                Role.ADMINISTRATOR, Role.RECEPTIONIST, Role.PHARMACIST, Role.ACCOUNTANT}));
        JTextField name = form.add("Full name", UiUtils.textField(20));
        JTextField phone = form.add("Phone", UiUtils.textField(20));
        JTextField username = form.add("Username", UiUtils.textField(20));
        JPasswordField password = form.add("Password", UiUtils.passwordField(20));
        boolean done = FormPanel.show(this, "Add staff member", "Add", form, () -> {
            facade.createStaff((Role) role.getSelectedItem(), name.getText(), phone.getText(),
                    username.getText(), new String(password.getPassword()));
            return null;
        });
        if (done) UiUtils.success(this, "Account created");
    }

    private void editForm() {
        SystemUser u = selected();
        if (u == null) return;
        FormPanel form = new FormPanel();
        JTextField name = form.add("Full name", UiUtils.textField(20));
        JTextField phone = form.add("Phone", UiUtils.textField(20));
        name.setText(u.getName());
        phone.setText(u.getPhone());
        boolean done = FormPanel.show(this, "Edit " + u.getUsername(), "Save", form, () -> {
            facade.updateStaff(u.getId(), name.getText(), phone.getText());
            return null;
        });
        if (done) UiUtils.success(this, "Account updated");
    }

    private void resetForm() {
        SystemUser u = selected();
        if (u == null) return;
        FormPanel form = new FormPanel();
        JPasswordField fresh = form.add("New password", UiUtils.passwordField(20));
        boolean done = FormPanel.show(this, "Reset password for " + u.getUsername(), "Reset", form, () -> {
            String p = new String(fresh.getPassword());
            if (p.isEmpty()) return "Enter the new password";
            facade.resetPassword(u.getUsername(), p);
            return null;
        });
        if (done) UiUtils.success(this, "Password reset");
    }
}