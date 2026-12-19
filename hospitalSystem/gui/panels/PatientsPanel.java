package gui.panels;

import design.item.appointments.Appointment;
import design.item.billing.Invoice;
import design.item.consultations.Consultation;
import design.person.Patient;
import design.person.Role;
import event.EventType;
import facade.HospitalFacade;
import facade.PatientRow;
import gui.FormPanel;
import gui.UiUtils;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

// Patient directory: search, register, edit and view one patient's details.
public class PatientsPanel extends BasePanel {
    private JTextField search;
    private DefaultTableModel model;
    private JTable table;
    private JButton addButton, editButton, detailsButton;
    private JLabel count;
    private final List<PatientRow> rows = new ArrayList<>();    // rows.get(i) is the patient shown in table row i

    public PatientsPanel(HospitalFacade facade) { super(facade); }

    @Override protected void initComponents() {
        search = UiUtils.textField(24);
        search.setToolTipText("Search by name, ID or phone");
        model = UiUtils.model("Patient ID", "Name", "Phone", "Age", "Last Visit");
        table = UiUtils.table(model, "No patients match your search.");
        addButton = UiUtils.primary("+ Add Patient");
        editButton = UiUtils.secondary("Edit");
        detailsButton = UiUtils.secondary("Details");
        count = UiUtils.muted(" ");
        boolean receptionist = facade.can(Role.RECEPTIONIST);   // the administrator only views
        addButton.setVisible(receptionist);
        editButton.setVisible(receptionist);
        editButton.setEnabled(false);
        detailsButton.setEnabled(false);
    }

    @Override protected void setupLayout() {
        JPanel searchBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        searchBox.setOpaque(false);
        searchBox.add(UiUtils.label("Search", gui.Theme.BOLD, gui.Theme.MUTED));
        searchBox.add(search);
        UiUtils.Card bar = new UiUtils.Card(new BorderLayout(12, 0));
        bar.add(UiUtils.heading("Patient Directory"), BorderLayout.WEST);
        bar.add(searchBox, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(detailsButton); buttons.add(editButton); buttons.add(addButton);
        bar.add(buttons, BorderLayout.EAST);
        add(bar, BorderLayout.NORTH);
        add(tableCard(table), BorderLayout.CENTER);
        add(count, BorderLayout.SOUTH);
    }

    @Override protected void registerListeners() {
        search.getDocument().addDocumentListener(UiUtils.onChange(this::refresh));
        addButton.addActionListener(e -> patientForm(null));
        editButton.addActionListener(e -> { PatientRow r = selected(); if (r != null) patientForm(facade.findPatient(r.id)); });
        detailsButton.addActionListener(e -> showDetails());
        table.getSelectionModel().addListSelectionListener(e -> {
            boolean any = selected() != null;
            editButton.setEnabled(any);
            detailsButton.setEnabled(any);
        });
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) { if (e.getClickCount() == 2) showDetails(); }
        });
    }

    @Override protected Set<EventType> refreshOn() { return EnumSet.of(EventType.PATIENTS, EventType.CONSULTATIONS); }

    @Override protected void loadData() {
        rows.clear();
        rows.addAll(facade.getPatientDirectory(search.getText()));
        model.setRowCount(0);
        for (PatientRow r : rows) {
            model.addRow(new Object[]{UiUtils.patientCode(r.id), r.name, r.phone, r.age,
                    r.lastVisit == null ? "-" : UiUtils.date(r.lastVisit)});
        }
        count.setText(rows.size() + (rows.size() == 1 ? " patient" : " patients"));
    }

    private PatientRow selected() {
        int i = UiUtils.selectedRow(table);
        return (i < 0 || i >= rows.size()) ? null : rows.get(i);
    }

    // one form for both "add" (existing == null) and "edit"
    private void patientForm(Patient existing) {
        FormPanel form = new FormPanel();
        JTextField name = form.add("Full name", UiUtils.textField(22));
        JTextField phone = form.add("Phone", UiUtils.textField(22));
        JTextField address = form.add("Address", UiUtils.textField(22));
        JTextField dob = form.add("Date of birth (yyyy-MM-dd)", UiUtils.textField(22));
        JTextField emergency = form.add("Emergency contact", UiUtils.textField(22));
        JTextField allergies = form.add("Allergies", UiUtils.textField(22));
        if (existing != null) {
            name.setText(existing.getName());
            phone.setText(existing.getPhone());
            address.setText(existing.getAddress());
            dob.setText(existing.getDateOfBirth().toString());
            emergency.setText(existing.getEmergencyContact());
            allergies.setText(existing.getAllergies());
        }
        boolean done = FormPanel.show(this, existing == null ? "Register patient" : "Edit patient",
                existing == null ? "Register" : "Save", form, () -> {
            LocalDate birth = UiUtils.parseDate(dob.getText());
            if (birth == null) return "Write the date of birth like 1990-04-27";
            if (existing == null) {
                facade.registerPatient(name.getText(), phone.getText(), address.getText(), birth,
                        emergency.getText(), allergies.getText());
            } else {
                facade.updatePatient(existing.getId(), name.getText(), phone.getText(), address.getText(), birth,
                        emergency.getText(), allergies.getText());
            }
            return null;
        });
        if (done) UiUtils.success(this, existing == null ? "Patient registered" : "Patient updated");
    }

    private void showDetails() {
        PatientRow row = selected();
        if (row == null) return;
        Patient p = facade.findPatient(row.id);
        JTabbedPane tabs = new JTabbedPane();

        FormPanel info = new FormPanel();
        info.add("Patient ID", UiUtils.label(UiUtils.patientCode(p.getId()), gui.Theme.BODY, gui.Theme.TEXT));
        info.add("Name", UiUtils.label(p.getName(), gui.Theme.BODY, gui.Theme.TEXT));
        info.add("Phone", UiUtils.label(p.getPhone(), gui.Theme.BODY, gui.Theme.TEXT));
        info.add("Address", UiUtils.label(p.getAddress(), gui.Theme.BODY, gui.Theme.TEXT));
        info.add("Date of birth", UiUtils.label(UiUtils.date(p.getDateOfBirth()) + " (" + p.getAge() + " years)", gui.Theme.BODY, gui.Theme.TEXT));
        info.add("Emergency contact", UiUtils.label(p.getEmergencyContact(), gui.Theme.BODY, gui.Theme.TEXT));
        info.add("Allergies", UiUtils.label(p.getAllergies().isEmpty() ? "None recorded" : p.getAllergies(), gui.Theme.BODY, gui.Theme.RED));
        tabs.addTab("Information", info);

        DefaultTableModel appointments = UiUtils.model("Date", "Time", "Doctor", "Status");
        for (Appointment a : facade.getPatientAppointments(p.getId())) {
            appointments.addRow(new Object[]{UiUtils.date(a.getDate()), a.getTime().format(UiUtils.TIME),
                    facade.doctorName(a.getDoctorId()), UiUtils.pretty(a.getStatus())});
        }
        tabs.addTab("Appointments", sized(UiUtils.table(appointments, "No appointments yet.")));

        if (facade.can(Role.ADMINISTRATOR)) {                  // medical history and invoices: administrator only
            DefaultTableModel history = UiUtils.model("Date", "Doctor", "Diagnosis");
            for (Consultation c : facade.getPatientConsultations(p.getId())) {
                history.addRow(new Object[]{UiUtils.date(c.getDateTime().toLocalDate()),
                        facade.doctorName(c.getDoctorId()), c.getDiagnosis()});
            }
            tabs.addTab("Medical history", sized(UiUtils.table(history, "No consultations yet.")));

            DefaultTableModel invoices = UiUtils.model("Invoice", "Date", "Total", "Balance", "Status");
            for (Invoice i : facade.getInvoicesByPatient(p.getId())) {
                invoices.addRow(new Object[]{UiUtils.invoiceCode(i), UiUtils.date(i.getDate()), UiUtils.money(i.getTotal()),
                        UiUtils.money(i.getBalance()), UiUtils.pretty(i.getStatus())});
            }
            tabs.addTab("Invoices", sized(UiUtils.table(invoices, "No invoices yet.")));
        }
        tabs.setPreferredSize(new Dimension(560, 300));
        JOptionPane.showMessageDialog(this, tabs, p.getName(), JOptionPane.PLAIN_MESSAGE);
    }

    private static JScrollPane sized(JTable t) { return UiUtils.scroll(t); }
}