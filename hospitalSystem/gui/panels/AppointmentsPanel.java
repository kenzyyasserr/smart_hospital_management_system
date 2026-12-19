package gui.panels;

import design.department.Department;
import design.item.appointments.AppointmentStatus;
import design.person.Doctor;
import design.person.Role;
import design.queue.QueueEntry;
import event.EventType;
import facade.AppointmentRow;
import facade.HospitalFacade;
import facade.PatientRow;
import gui.FormPanel;
import gui.Theme;
import gui.UiUtils;
import gui.UiUtils.Item;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

// Schedule (day or week, all doctors or one doctor) with the receptionist's actions:
// book, reschedule, check in, no-show and cancel. Doctors and the administrator only view.
@SuppressWarnings("unchecked")
public class AppointmentsPanel extends BasePanel {
    private LocalDate date = LocalDate.now();
    private JLabel dateLabel;
    private JComboBox<String> viewMode;
    private JComboBox<Item<Integer>> doctorFilter;
    private JButton previous, next, today, book, reschedule, checkIn, noShow, cancel;
    private DefaultTableModel model;
    private JTable table;
    private final List<AppointmentRow> rows = new ArrayList<>();
    private boolean loadingFilter;                              // true while the doctor list is being filled

    public AppointmentsPanel(HospitalFacade facade) { super(facade); }

    @Override protected void initComponents() {
        dateLabel = UiUtils.label("", Theme.HEADING, Theme.TEXT);
        viewMode = new JComboBox<>(new String[]{"Day", "Week"});
        doctorFilter = new JComboBox<>();
        previous = UiUtils.secondary("<");
        next = UiUtils.secondary(">");
        today = UiUtils.secondary("Today");
        book = UiUtils.primary("+ Book");
        reschedule = UiUtils.secondary("Reschedule");
        checkIn = UiUtils.positive("Check in");
        noShow = UiUtils.secondary("No-show");
        cancel = UiUtils.danger("Cancel");
        model = UiUtils.model("Date", "Time", "Patient", "Doctor", "Department", "Status");
        table = UiUtils.table(model, "No appointments for this selection.");

        boolean receptionist = facade.can(Role.RECEPTIONIST);   // only the receptionist changes appointments
        for (JButton b : new JButton[]{book, reschedule, checkIn, noShow, cancel}) b.setVisible(receptionist);
        for (JButton b : new JButton[]{reschedule, checkIn, noShow, cancel}) b.setEnabled(false);
        fillDoctorFilter();
    }

    @Override protected void setupLayout() {
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        left.add(previous); left.add(today); left.add(next); left.add(dateLabel);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        right.add(UiUtils.muted("View")); right.add(viewMode);
        right.add(UiUtils.muted("Doctor")); right.add(doctorFilter);
        UiUtils.Card bar = new UiUtils.Card(new BorderLayout(12, 0));
        bar.add(left, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(book); actions.add(reschedule); actions.add(checkIn); actions.add(noShow); actions.add(cancel);
        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);
        top.add(bar, BorderLayout.NORTH);
        top.add(actions, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);
        add(tableCard(table), BorderLayout.CENTER);
        add(UiUtils.muted("Select an appointment to reschedule, check in, mark as no-show or cancel it."), BorderLayout.SOUTH);
    }

    @Override protected void registerListeners() {
        previous.addActionListener(e -> move(-1));
        next.addActionListener(e -> move(1));
        today.addActionListener(e -> { date = LocalDate.now(); refresh(); });
        viewMode.addActionListener(e -> refresh());
        doctorFilter.addActionListener(e -> { if (!loadingFilter) refresh(); });
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());
        book.addActionListener(e -> bookForm());
        reschedule.addActionListener(e -> rescheduleForm());
        checkIn.addActionListener(e -> checkInSelected());
        noShow.addActionListener(e -> {
            AppointmentRow r = selected();
            if (r != null && UiUtils.confirm(this, "Mark " + r.patientName + " as a no-show?"))
                attempt(() -> facade.markNoShow(r.appointmentId), "Marked as no-show");
        });
        cancel.addActionListener(e -> {
            AppointmentRow r = selected();
            if (r != null && UiUtils.confirm(this, "Cancel the appointment of " + r.patientName + "?"))
                attempt(() -> facade.cancelAppointment(r.appointmentId), "Appointment cancelled");
        });
    }

    @Override protected Set<EventType> refreshOn() {
        return EnumSet.of(EventType.APPOINTMENTS, EventType.PATIENTS, EventType.DOCTORS);
    }

    private boolean weekView() { return "Week".equals(viewMode.getSelectedItem()); }

    private void move(int direction) {
        date = date.plusDays((weekView() ? 7L : 1L) * direction);
        refresh();
    }

    // the doctor filter: "All doctors" first. A logged-in doctor only sees his own schedule.
    private void fillDoctorFilter() {
        loadingFilter = true;
        Item<Integer> previousChoice = (Item<Integer>) doctorFilter.getSelectedItem();
        doctorFilter.removeAllItems();
        if (facade.can(Role.DOCTOR)) {
            doctorFilter.addItem(new Item<>(facade.getUser().getId(), "My schedule"));
            doctorFilter.setEnabled(false);
        } else {
            doctorFilter.addItem(new Item<>(null, "All doctors"));
            for (Doctor d : facade.getAllDoctors()) doctorFilter.addItem(new Item<>(d.getId(), d.getName()));
            if (previousChoice != null) {
                for (int i = 0; i < doctorFilter.getItemCount(); i++) {
                    if (java.util.Objects.equals(doctorFilter.getItemAt(i).value(), previousChoice.value()))
                        doctorFilter.setSelectedIndex(i);
                }
            }
        }
        loadingFilter = false;
    }

    @Override protected void loadData() {
        fillDoctorFilter();
        LocalDate monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        dateLabel.setText(weekView()
                ? "Week of " + UiUtils.date(monday)
                : date.getDayOfWeek().toString().charAt(0) + date.getDayOfWeek().toString().substring(1).toLowerCase()
                  + ", " + UiUtils.date(date));
        List<AppointmentRow> all = weekView() ? facade.getWeekRows(monday) : facade.getDayRows(date);
        Item<Integer> chosen = (Item<Integer>) doctorFilter.getSelectedItem();
        Integer doctorId = (chosen == null) ? null : chosen.value();

        rows.clear();
        for (AppointmentRow r : all) if (doctorId == null || r.doctorId == doctorId) rows.add(r);
        rows.sort(Comparator.comparing((AppointmentRow r) -> r.date).thenComparing(r -> r.time));

        model.setRowCount(0);
        for (AppointmentRow r : rows) {
            model.addRow(new Object[]{UiUtils.date(r.date), r.time.format(UiUtils.TIME), r.patientName,
                    r.doctorName, r.departmentName, UiUtils.pretty(r.status)});
        }
        updateButtons();
    }

    private AppointmentRow selected() {
        int i = UiUtils.selectedRow(table);
        return (i < 0 || i >= rows.size()) ? null : rows.get(i);
    }

    // the buttons follow the appointment status (the system still checks the rules itself)
    private void updateButtons() {
        AppointmentRow r = selected();
        AppointmentStatus s = (r == null) ? null : r.status;
        reschedule.setEnabled(s == AppointmentStatus.BOOKED);
        checkIn.setEnabled(s == AppointmentStatus.BOOKED);
        noShow.setEnabled(s == AppointmentStatus.BOOKED);
        cancel.setEnabled(s == AppointmentStatus.BOOKED || s == AppointmentStatus.CHECKED_IN);
    }

    // ---------- actions ----------
    private void checkInSelected() {
        AppointmentRow r = selected();
        if (r == null) return;
        JCheckBox priority = new JCheckBox("Priority case (emergency, elderly, ...)");
        Object[] message = {"Check in " + r.patientName + " for " + r.doctorName + "?", priority};
        if (JOptionPane.showConfirmDialog(this, message, "Check in", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.QUESTION_MESSAGE) != JOptionPane.OK_OPTION) return;
        QueueEntry[] entry = new QueueEntry[1];
        if (attempt(() -> entry[0] = facade.checkIn(r.appointmentId, priority.isSelected()), null)) {
            UiUtils.success(this, "Checked in. Token " + entry[0].getTokenLabel());
        }
    }

    private void bookForm() {
        FormPanel form = new FormPanel();

        // patient: type to search, then choose
        JTextField find = UiUtils.textField(18);
        JComboBox<Item<Integer>> patient = new JComboBox<>();
        Runnable fillPatients = () -> {
            patient.removeAllItems();
            int shown = 0;
            for (PatientRow p : facade.getPatientDirectory(find.getText())) {
                patient.addItem(new Item<>(p.id, p.name + "  (" + UiUtils.patientCode(p.id) + ")"));
                if (++shown == 40) break;
            }
        };
        find.getDocument().addDocumentListener(UiUtils.onChange(fillPatients));
        fillPatients.run();
        form.add("Find patient", find);
        form.add("Patient", patient);

        // department, then a doctor of that department (or "any doctor")
        JComboBox<Item<Integer>> department = new JComboBox<>();
        for (Department d : facade.getDepartments()) department.addItem(new Item<>(d.getId(), d.getName()));
        JComboBox<Item<Integer>> doctor = new JComboBox<>();
        form.add("Department", department);
        form.add("Doctor", doctor);

        JTextField dateField = form.add("Date (yyyy-MM-dd)", UiUtils.textField(18));
        dateField.setText((date.isBefore(LocalDate.now()) ? LocalDate.now() : date).toString());
        JComboBox<String> slot = form.add("Time", new JComboBox<>());

        Runnable fillSlots = () -> {
            slot.removeAllItems();
            Item<Integer> doc = (Item<Integer>) doctor.getSelectedItem();
            LocalDate day = UiUtils.parseDate(dateField.getText());
            if (doc == null || day == null) return;
            if (doc.value() == null) {                        // any doctor: offer the usual times, the system picks the doctor
                slot.setEditable(true);
                for (LocalTime t = LocalTime.of(8, 0); t.isBefore(LocalTime.of(18, 0)); t = t.plusMinutes(30))
                    slot.addItem(t.format(UiUtils.TIME));
                return;
            }
            slot.setEditable(false);
            try {
                for (LocalTime t : facade.getAvailableSlots(doc.value(), day)) slot.addItem(t.format(UiUtils.TIME));
            } catch (RuntimeException e) {
                // inactive doctor or an invalid date: no slots to show, the form explains it on Book
            }
        };
        Runnable fillDoctors = () -> {
            doctor.removeAllItems();
            Item<Integer> dep = (Item<Integer>) department.getSelectedItem();
            if (dep == null) return;
            doctor.addItem(new Item<>(null, "Any available doctor"));
            for (Doctor d : facade.getDoctorsByDepartment(dep.value())) {
                if (d.isActive()) doctor.addItem(new Item<>(d.getId(), d.getName()));
            }
        };
        department.addActionListener(e -> { fillDoctors.run(); fillSlots.run(); });
        doctor.addActionListener(e -> fillSlots.run());
        dateField.getDocument().addDocumentListener(UiUtils.onChange(fillSlots));
        fillDoctors.run();
        fillSlots.run();

        boolean done = FormPanel.show(this, "Book appointment", "Book", form, () -> {
            Item<Integer> pat = (Item<Integer>) patient.getSelectedItem();
            Item<Integer> dep = (Item<Integer>) department.getSelectedItem();
            Item<Integer> doc = (Item<Integer>) doctor.getSelectedItem();
            LocalDate day = UiUtils.parseDate(dateField.getText());
            LocalTime time = UiUtils.parseTime((String) slot.getSelectedItem());
            if (pat == null) return "Search for the patient and choose one";
            if (dep == null || doc == null) return "Choose a department and a doctor";
            if (day == null) return "Write the date like 2026-12-25";
            if (time == null) return "Choose a time (for example 09:30)";
            if (doc.value() == null) facade.bookByDepartment(pat.value(), dep.value(), day, time);
            else facade.bookAppointment(pat.value(), doc.value(), day, time);
            return null;
        });
        if (done) UiUtils.success(this, "Appointment booked");
    }

    private void rescheduleForm() {
        AppointmentRow r = selected();
        if (r == null) return;
        FormPanel form = new FormPanel();
        form.add("Patient", UiUtils.label(r.patientName + " with " + r.doctorName, Theme.BODY, Theme.TEXT));
        JTextField dateField = form.add("New date (yyyy-MM-dd)", UiUtils.textField(18));
        dateField.setText(r.date.toString());
        JComboBox<String> slot = form.add("New time", new JComboBox<>());
        Runnable fillSlots = () -> {
            slot.removeAllItems();
            LocalDate day = UiUtils.parseDate(dateField.getText());
            if (day == null) return;
            try {
                for (LocalTime t : facade.getAvailableSlots(r.doctorId, day)) slot.addItem(t.format(UiUtils.TIME));
            } catch (RuntimeException e) { /* no slots to show */ }
        };
        dateField.getDocument().addDocumentListener(UiUtils.onChange(fillSlots));
        fillSlots.run();
        boolean done = FormPanel.show(this, "Reschedule", "Reschedule", form, () -> {
            LocalDate day = UiUtils.parseDate(dateField.getText());
            LocalTime time = UiUtils.parseTime((String) slot.getSelectedItem());
            if (day == null) return "Write the date like 2026-12-25";
            if (time == null) return "Choose a free time";
            facade.rescheduleAppointment(r.appointmentId, day, time);
            return null;
        });
        if (done) UiUtils.success(this, "Appointment rescheduled");
    }
}