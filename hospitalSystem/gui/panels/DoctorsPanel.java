package gui.panels;

import design.department.Department;
import design.person.Doctor;
import event.EventType;
import facade.HospitalFacade;
import gui.FormPanel;
import gui.UiUtils;
import gui.UiUtils.Item;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.awt.BorderLayout;

// Administrator: doctors (add, edit, schedule, activate / deactivate) and departments (add, rename).
@SuppressWarnings("unchecked")
public class DoctorsPanel extends BasePanel {
    private DefaultTableModel doctorModel, departmentModel;
    private JTable doctorTable, departmentTable;
    private JButton addDoctor, editDoctor, schedule, toggle, addDepartment, renameDepartment;
    private final List<Doctor> doctors = new ArrayList<>();
    private final List<Department> departments = new ArrayList<>();

    public DoctorsPanel(HospitalFacade facade) { super(facade); }

    @Override protected void initComponents() {
        doctorModel = UiUtils.model("Name", "Department", "Specialty", "Working hours", "Slot (min)", "Fee", "Status");
        departmentModel = UiUtils.model("Department", "Doctors");
        doctorTable = UiUtils.table(doctorModel, "No doctors yet. Add the first one.");
        departmentTable = UiUtils.table(departmentModel, "No departments yet.");
        addDoctor = UiUtils.primary("+ Add Doctor");
        editDoctor = UiUtils.secondary("Edit");
        schedule = UiUtils.secondary("Schedule");
        toggle = UiUtils.secondary("Activate / Deactivate");
        addDepartment = UiUtils.primary("+ Add Department");
        renameDepartment = UiUtils.secondary("Rename");
        for (JButton b : new JButton[]{editDoctor, schedule, toggle}) b.setEnabled(false);
        renameDepartment.setEnabled(false);
    }

    @Override protected void setupLayout() {
        JPanel doctorTab = new JPanel(new BorderLayout(0, 10));
        doctorTab.setOpaque(false);
        doctorTab.add(topBar("Doctors", schedule, toggle, editDoctor, addDoctor), BorderLayout.NORTH);
        doctorTab.add(tableCard(doctorTable), BorderLayout.CENTER);

        JPanel departmentTab = new JPanel(new BorderLayout(0, 10));
        departmentTab.setOpaque(false);
        departmentTab.add(topBar("Departments", renameDepartment, addDepartment), BorderLayout.NORTH);
        departmentTab.add(tableCard(departmentTable), BorderLayout.CENTER);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Doctors", doctorTab);
        tabs.addTab("Departments", departmentTab);
        add(tabs, BorderLayout.CENTER);
    }

    @Override protected void registerListeners() {
        doctorTable.getSelectionModel().addListSelectionListener(e -> {
            boolean any = selectedDoctor() != null;
            editDoctor.setEnabled(any); schedule.setEnabled(any); toggle.setEnabled(any);
        });
        departmentTable.getSelectionModel().addListSelectionListener(e -> renameDepartment.setEnabled(selectedDepartment() != null));
        addDoctor.addActionListener(e -> doctorForm());
        editDoctor.addActionListener(e -> editSelectedDoctor());
        schedule.addActionListener(e -> scheduleForm());
        toggle.addActionListener(e -> toggleActive());
        addDepartment.addActionListener(e -> departmentForm(null));
        renameDepartment.addActionListener(e -> departmentForm(selectedDepartment()));
    }

    @Override protected Set<EventType> refreshOn() { return EnumSet.of(EventType.DOCTORS); }

    @Override protected void loadData() {
        departments.clear();
        departments.addAll(facade.getDepartments());
        doctors.clear();
        doctors.addAll(facade.getAllDoctors());

        doctorModel.setRowCount(0);
        for (Doctor d : doctors) {
            doctorModel.addRow(new Object[]{d.getName(), departmentName(d.getDepartmentId()), d.getSpecialty(),
                    d.getWorkStart().format(UiUtils.TIME) + " - " + d.getWorkEnd().format(UiUtils.TIME),
                    d.getAppointmentMinutes(), UiUtils.money(d.getConsultationFee()), d.isActive() ? "Active" : "Inactive"});
        }
        departmentModel.setRowCount(0);
        for (Department dep : departments) {
            long n = doctors.stream().filter(d -> d.getDepartmentId() == dep.getId()).count();
            departmentModel.addRow(new Object[]{dep.getName(), n});
        }
    }

    private String departmentName(int id) {
        for (Department d : departments) if (d.getId() == id) return d.getName();
        return "-";
    }
    private Doctor selectedDoctor() {
        int i = UiUtils.selectedRow(doctorTable);
        return (i < 0 || i >= doctors.size()) ? null : doctors.get(i);
    }
    private Department selectedDepartment() {
        int i = UiUtils.selectedRow(departmentTable);
        return (i < 0 || i >= departments.size()) ? null : departments.get(i);
    }
    private JComboBox<Item<Integer>> departmentCombo(int selectedId) {
        JComboBox<Item<Integer>> box = new JComboBox<>();
        for (Department d : departments) {
            Item<Integer> item = new Item<>(d.getId(), d.getName());
            box.addItem(item);
            if (d.getId() == selectedId) box.setSelectedItem(item);
        }
        return box;
    }

    // ---------- forms ----------
    private void doctorForm() {
        FormPanel form = new FormPanel();
        JTextField name = form.add("Full name", UiUtils.textField(20));
        JTextField phone = form.add("Phone", UiUtils.textField(20));
        JTextField username = form.add("Username", UiUtils.textField(20));
        JPasswordField password = form.add("Password", UiUtils.passwordField(20));
        JComboBox<Item<Integer>> dept = form.add("Department", departmentCombo(-1));
        JTextField specialty = form.add("Specialty", UiUtils.textField(20));
        JTextField start = form.add("Work starts (HH:mm)", UiUtils.textField(20));
        JTextField end = form.add("Work ends (HH:mm)", UiUtils.textField(20));
        JTextField minutes = form.add("Appointment length (min)", UiUtils.textField(20));
        JTextField fee = form.add("Consultation fee (EGP)", UiUtils.textField(20));
        start.setText("09:00"); end.setText("17:00"); minutes.setText("30");
        boolean done = FormPanel.show(this, "Add doctor", "Add", form, () -> {
            Item<Integer> chosen = (Item<Integer>) dept.getSelectedItem();
            if (chosen == null) return "Add a department first";
            String problem = checkSchedule(start.getText(), end.getText(), minutes.getText());
            Double f = UiUtils.parseDouble(fee.getText());
            if (problem != null) return problem;
            if (f == null) return "The fee must be a number";
            facade.addDoctor(name.getText(), phone.getText(), username.getText(), new String(password.getPassword()),
                    chosen.value(), specialty.getText(), UiUtils.parseTime(start.getText()),
                    UiUtils.parseTime(end.getText()), UiUtils.parseInt(minutes.getText()), f);
            return null;
        });
        if (done) UiUtils.success(this, "Doctor added");
    }

    private void editSelectedDoctor() {
        Doctor d = selectedDoctor();
        if (d == null) return;
        FormPanel form = new FormPanel();
        JTextField name = form.add("Full name", UiUtils.textField(20));
        JTextField phone = form.add("Phone", UiUtils.textField(20));
        JComboBox<Item<Integer>> dept = form.add("Department", departmentCombo(d.getDepartmentId()));
        JTextField specialty = form.add("Specialty", UiUtils.textField(20));
        JTextField fee = form.add("Consultation fee (EGP)", UiUtils.textField(20));
        name.setText(d.getName()); phone.setText(d.getPhone());
        specialty.setText(d.getSpecialty()); fee.setText(String.valueOf(d.getConsultationFee()));
        boolean done = FormPanel.show(this, "Edit doctor", "Save", form, () -> {
            Double f = UiUtils.parseDouble(fee.getText());
            if (f == null) return "The fee must be a number";
            Item<Integer> chosen = (Item<Integer>) dept.getSelectedItem();
            if (chosen == null) return "Choose a department";
            facade.updateDoctor(d.getId(), name.getText(), phone.getText(), chosen.value(), specialty.getText(), f);
            return null;
        });
        if (done) UiUtils.success(this, "Doctor updated");
    }

    private void scheduleForm() {
        Doctor d = selectedDoctor();
        if (d == null) return;
        FormPanel form = new FormPanel();
        JTextField start = form.add("Work starts (HH:mm)", UiUtils.textField(12));
        JTextField end = form.add("Work ends (HH:mm)", UiUtils.textField(12));
        JTextField minutes = form.add("Appointment length (min)", UiUtils.textField(12));
        start.setText(d.getWorkStart().format(UiUtils.TIME));
        end.setText(d.getWorkEnd().format(UiUtils.TIME));
        minutes.setText(String.valueOf(d.getAppointmentMinutes()));
        boolean done = FormPanel.show(this, "Working schedule - " + d.getName(), "Save", form, () -> {
            String problem = checkSchedule(start.getText(), end.getText(), minutes.getText());
            if (problem != null) return problem;
            facade.updateDoctorSchedule(d.getId(), UiUtils.parseTime(start.getText()),
                    UiUtils.parseTime(end.getText()), UiUtils.parseInt(minutes.getText()));
            return null;
        });
        if (done) UiUtils.success(this, "Schedule updated");
    }

    private String checkSchedule(String start, String end, String minutes) {
        LocalTime s = UiUtils.parseTime(start), e = UiUtils.parseTime(end);
        Integer m = UiUtils.parseInt(minutes);
        if (s == null || e == null) return "Write the times like 09:00";
        if (!s.isBefore(e)) return "Work must start before it ends";
        if (m == null || m <= 0) return "The appointment length must be a positive number of minutes";
        return null;
    }

    private void toggleActive() {
        Doctor d = selectedDoctor();
        if (d == null) return;
        String action = d.isActive() ? "Deactivate" : "Activate";
        if (!UiUtils.confirm(this, action + " " + d.getName() + "?")) return;
        attempt(() -> { if (d.isActive()) facade.deactivateDoctor(d.getId()); else facade.activateDoctor(d.getId()); },
                "Doctor " + (d.isActive() ? "deactivated" : "activated"));
    }

    private void departmentForm(Department existing) {
        FormPanel form = new FormPanel();
        JTextField name = form.add("Department name", UiUtils.textField(20));
        if (existing != null) name.setText(existing.getName());
        boolean done = FormPanel.show(this, existing == null ? "Add department" : "Rename department",
                existing == null ? "Add" : "Save", form, () -> {
            if (existing == null) facade.addDepartment(name.getText());
            else facade.renameDepartment(existing.getId(), name.getText());
            return null;
        });
        if (done) UiUtils.success(this, existing == null ? "Department added" : "Department renamed");
    }
}