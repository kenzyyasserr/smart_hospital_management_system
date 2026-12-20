package gui.panels;

import design.item.consultations.Consultation;
import design.item.consultations.ConsultationStatus;
import design.item.consultations.MedicalTestRequest;
import design.item.consultations.VitalSigns;
import design.item.prescriptions.Medication;
import design.person.Patient;
import design.queue.QueueEntry;
import design.queue.QueueStatus;
import event.EventType;
import facade.HospitalFacade;
import facade.PatientFile;
import facade.PrescriptionLine;
import facade.QueueRow;
import gui.Theme;
import gui.UiUtils;
import gui.UiUtils.Item;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

// The doctor's workspace. Two views:
//   "idle"  - my called patients, with Call Next and Start (or Resume) buttons
//   "visit" - the consultation: summary + history on the left, tabs (vitals, diagnosis, notes, tests,
//             prescription) on the right, and the Complete Visit button.
@SuppressWarnings("unchecked")
public class ConsultationPanel extends BasePanel {
    private final CardLayout views = new CardLayout();
    private JPanel viewHost;

    // idle view
    private DefaultTableModel myModel;
    private JTable myTable;
    private JButton callNext, start;
    private final List<QueueRow> myPatients = new ArrayList<>();

    // visit view
    private Consultation current;
    private JLabel patientTitle, patientSub, allergies;
    private DefaultListModel<String> historyModel;
    private JButton complete, abandon;
    private JTextField systolic, diastolic, pulse, temperature, respiratory;
    private JTextArea symptoms, diagnosis, notes;
    private DefaultTableModel testModel, rxModel;
    private JTable testTable, rxTable;
    private List<MedicalTestRequest> tests = new ArrayList<>();
    private final List<PrescriptionLine> rxLines = new ArrayList<>();
    private final List<String> rxNames = new ArrayList<>();
    private JTextField testName, testInstructions, dosage, frequency, duration, rxInstructions;
    private JSpinner quantity;
    private JComboBox<Item<Medication>> medication;
    private JButton requestTest, cancelTest, addLine, removeLine;

    public ConsultationPanel(HospitalFacade facade) { super(facade); }

    // =====================================================================
    @Override protected void initComponents() {
        viewHost = new JPanel(views);
        viewHost.setOpaque(false);

        myModel = UiUtils.model("Token", "Patient", "Priority", "Status");
        myTable = UiUtils.table(myModel, "No patient is called yet. Press 'Call Next Patient'.");
        callNext = UiUtils.positive("Call Next Patient");
        start = UiUtils.primary("Start / Resume Consultation");
        start.setEnabled(false);

        patientTitle = UiUtils.label("", Theme.TITLE, Theme.TEXT);
        patientSub = UiUtils.muted("");
        allergies = UiUtils.label("", Theme.BOLD, Theme.RED);
        historyModel = new DefaultListModel<>();
        complete = UiUtils.positive("Complete Visit");
        abandon = UiUtils.secondary("Back (keep open)");

        systolic = UiUtils.textField(6); diastolic = UiUtils.textField(6);
        pulse = UiUtils.textField(6); temperature = UiUtils.textField(6); respiratory = UiUtils.textField(6);
        symptoms = UiUtils.textArea(5); diagnosis = UiUtils.textArea(5); notes = UiUtils.textArea(8);

        testModel = UiUtils.model("Test", "Instructions", "Status");
        testTable = UiUtils.table(testModel, "No tests requested.");
        testName = UiUtils.textField(16); testInstructions = UiUtils.textField(22);
        requestTest = UiUtils.primary("Request test");
        cancelTest = UiUtils.secondary("Cancel selected");

        rxModel = UiUtils.model("Medication", "Dosage", "Frequency", "Duration", "Qty", "Instructions");
        rxTable = UiUtils.table(rxModel, "No medication prescribed yet.");
        medication = new JComboBox<>();
        dosage = UiUtils.textField(8); frequency = UiUtils.textField(8); duration = UiUtils.textField(8);
        rxInstructions = UiUtils.textField(16);
        quantity = new JSpinner(new SpinnerNumberModel(1, 1, 999, 1));
        addLine = UiUtils.primary("Add to prescription");
        removeLine = UiUtils.secondary("Remove selected");
    }

    @Override protected void setupLayout() {
        viewHost.add(buildIdleView(), "idle");
        viewHost.add(buildVisitView(), "visit");
        add(viewHost, BorderLayout.CENTER);
        views.show(viewHost, "idle");
    }

    private JPanel buildIdleView() {
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setOpaque(false);
        p.add(topBar("My Patients Today", start, callNext), BorderLayout.NORTH);
        p.add(tableCard(myTable), BorderLayout.CENTER);
        return p;
    }

    private JPanel buildVisitView() {
        // header: patient name + Complete Visit
        UiUtils.Card header = new UiUtils.Card(new BorderLayout(12, 0));
        JPanel names = new JPanel(new GridLayout(2, 1));
        names.setOpaque(false);
        names.add(patientTitle);
        names.add(patientSub);
        header.add(names, BorderLayout.WEST);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(abandon);
        buttons.add(complete);
        header.add(buttons, BorderLayout.EAST);

        // left: summary
        UiUtils.Card summary = new UiUtils.Card(new BorderLayout(0, 8));
        summary.setPreferredSize(new Dimension(260, 0));
        JPanel top = new JPanel(new GridLayout(3, 1, 0, 4));
        top.setOpaque(false);
        top.add(UiUtils.heading("Patient Summary"));
        top.add(UiUtils.label("Allergies", Theme.SMALL, Theme.RED));
        top.add(allergies);
        summary.add(top, BorderLayout.NORTH);
        JPanel history = new JPanel(new BorderLayout(0, 6));
        history.setOpaque(false);
        history.add(UiUtils.label("Previous visits", Theme.SMALL, Theme.PRIMARY), BorderLayout.NORTH);
        JList<String> historyList = new JList<>(historyModel);
        historyList.setFont(Theme.BODY);
        history.add(UiUtils.scroll(historyList), BorderLayout.CENTER);
        summary.add(history, BorderLayout.CENTER);

        // right: tabs
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Vitals", pad(vitalsTab()));
        tabs.addTab("Diagnosis", pad(diagnosisTab()));
        tabs.addTab("Notes", pad(labeled("Clinical notes", UiUtils.scroll(notes))));
        tabs.addTab("Tests", pad(testsTab()));
        tabs.addTab("Prescription", pad(prescriptionTab()));

        JPanel body = new JPanel(new BorderLayout(12, 0));
        body.setOpaque(false);
        body.add(summary, BorderLayout.WEST);
        body.add(tabs, BorderLayout.CENTER);

        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setOpaque(false);
        p.add(header, BorderLayout.NORTH);
        p.add(body, BorderLayout.CENTER);
        return p;
    }

    private JPanel vitalsTab() {
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(8, 6, 8, 12);
        c.anchor = GridBagConstraints.WEST;
        Object[][] fields = {
                {"Blood pressure - systolic (mmHg)", systolic}, {"Blood pressure - diastolic (mmHg)", diastolic},
                {"Heart rate (bpm)", pulse}, {"Respiratory rate (per min)", respiratory}, {"Temperature (\u00B0C)", temperature}};
        for (int i = 0; i < fields.length; i++) {
            JTextField f = (JTextField) fields[i][1];
            JLabel l = UiUtils.label((String) fields[i][0], Theme.BOLD, Theme.TEXT);
            l.setLabelFor(f);
            f.getAccessibleContext().setAccessibleName((String) fields[i][0]);
            c.gridx = 0; c.gridy = i; grid.add(l, c);
            c.gridx = 1; grid.add(f, c);
        }
        c.gridx = 0; c.gridy = fields.length; c.gridwidth = 2;
        grid.add(UiUtils.muted("Fill all five values, or leave them all empty if vitals were not taken."), c);
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(grid, BorderLayout.NORTH);
        return wrap;
    }

    private JPanel diagnosisTab() {
        JPanel p = new JPanel(new GridLayout(2, 1, 0, 12));
        p.setOpaque(false);
        p.add(labeled("Symptoms (required)", UiUtils.scroll(symptoms)));
        p.add(labeled("Diagnosis (required)", UiUtils.scroll(diagnosis)));
        return p;
    }

    private JPanel testsTab() {
        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        form.setOpaque(false);
        form.add(UiUtils.muted("Test")); form.add(testName);
        form.add(UiUtils.muted("Instructions")); form.add(testInstructions);
        form.add(requestTest); form.add(cancelTest);
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setOpaque(false);
        p.add(form, BorderLayout.NORTH);
        p.add(UiUtils.scroll(testTable), BorderLayout.CENTER);
        return p;
    }

    private JPanel prescriptionTab() {
        // three short rows, so nothing wraps and gets hidden on a normal-sized window
        JPanel row1 = formRow();
        row1.add(UiUtils.muted("Medication")); row1.add(medication);
        row1.add(UiUtils.muted("Qty")); row1.add(quantity);
        JPanel row2 = formRow();
        row2.add(UiUtils.muted("Dosage")); row2.add(dosage);
        row2.add(UiUtils.muted("Frequency")); row2.add(frequency);
        row2.add(UiUtils.muted("Duration")); row2.add(duration);
        JPanel row3 = formRow();
        row3.add(UiUtils.muted("Instructions")); row3.add(rxInstructions);
        row3.add(addLine); row3.add(removeLine);
        JPanel form = new JPanel(new GridLayout(3, 1));
        form.setOpaque(false);
        form.add(row1); form.add(row2); form.add(row3);
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setOpaque(false);
        p.add(form, BorderLayout.NORTH);
        p.add(UiUtils.scroll(rxTable), BorderLayout.CENTER);
        return p;
    }

    private static JPanel formRow() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        row.setOpaque(false);
        return row;
    }

    private static JPanel labeled(String text, JComponent body) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        p.add(UiUtils.label(text, Theme.BOLD, Theme.TEXT), BorderLayout.NORTH);
        p.add(body, BorderLayout.CENTER);
        return p;
    }

    private static JPanel pad(JComponent c) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(new EmptyBorder(14, 14, 14, 14));
        p.add(c);
        return p;
    }

    // =====================================================================
    @Override protected void registerListeners() {
        myTable.getSelectionModel().addListSelectionListener(e -> start.setEnabled(selectedPatient() != null));
        callNext.addActionListener(e -> {
            QueueEntry[] entry = new QueueEntry[1];
            if (attempt(() -> entry[0] = facade.callNext(facade.getUser().getId()), null)) {
                UiUtils.success(this, "Called " + entry[0].getTokenLabel() + " - " + facade.patientName(entry[0].getPatientId()));
            }
        });
        start.addActionListener(e -> startSelected());
        abandon.addActionListener(e -> views.show(viewHost, "idle"));      // the consultation stays open
        complete.addActionListener(e -> completeVisit());
        requestTest.addActionListener(e -> requestTest());
        cancelTest.addActionListener(e -> {
            int i = UiUtils.selectedRow(testTable);
            if (i >= 0 && i < tests.size()) attempt(() -> facade.cancelTest(tests.get(i).getId()), "Test cancelled");
        });
        addLine.addActionListener(e -> addPrescriptionLine());
        removeLine.addActionListener(e -> {
            int i = UiUtils.selectedRow(rxTable);
            if (i >= 0 && i < rxLines.size()) { rxLines.remove(i); rxNames.remove(i); fillPrescriptionTable(); }
        });
    }

    @Override protected Set<EventType> refreshOn() {
        return EnumSet.of(EventType.QUEUE, EventType.APPOINTMENTS, EventType.CONSULTATIONS, EventType.PHARMACY, EventType.PATIENTS);
    }
    @Override protected int autoRefreshSeconds() { return 30; }

    // reloads only the lists: whatever the doctor typed in the visit is never touched
    @Override protected void loadData() {
        myPatients.clear();
        for (QueueRow r : facade.getQueueBoard().rows) {
            boolean mine = r.doctorId == facade.getUser().getId();
            boolean active = r.status == QueueStatus.CALLED || r.status == QueueStatus.IN_CONSULTATION;
            if (mine && active) myPatients.add(r);
        }
        myModel.setRowCount(0);
        for (QueueRow r : myPatients) {
            myModel.addRow(new Object[]{r.token, r.patientName, r.priority ? "Priority" : "Normal", UiUtils.pretty(r.status)});
        }

        Item<Medication> chosen = (Item<Medication>) medication.getSelectedItem();
        medication.removeAllItems();
        for (Medication m : facade.searchMedication("")) {
            Item<Medication> item = new Item<>(m, m.getName() + " " + nullToEmpty(m.getStrength()) + "  (stock " + m.getStockQuantity() + ")");
            medication.addItem(item);
            if (chosen != null && chosen.value().getId() == m.getId()) medication.setSelectedItem(item);
        }
        if (current != null) fillTests();
    }

    private static String nullToEmpty(String s) { return s == null ? "" : s; }

    private QueueRow selectedPatient() {
        int i = UiUtils.selectedRow(myTable);
        return (i < 0 || i >= myPatients.size()) ? null : myPatients.get(i);
    }

    // =====================================================================
    private void startSelected() {
        QueueRow r = selectedPatient();
        if (r == null) return;
        Consultation found = null;
        if (r.status == QueueStatus.CALLED) {
            Consultation[] box = new Consultation[1];
            if (!attempt(() -> box[0] = facade.startConsultation(r.appointmentId), null)) return;
            found = box[0];
        } else {                                              // already in consultation: resume the open one
            PatientFile file = facade.getPatientFile(r.patientId);
            for (Consultation c : file.consultations) {
                if (c.getAppointmentId() == r.appointmentId && c.getStatus() == ConsultationStatus.IN_PROGRESS) found = c;
            }
            if (found == null) { UiUtils.error(this, "The open consultation of this patient could not be found."); return; }
        }
        openVisit(found);
    }

    private void openVisit(Consultation c) {
        current = c;
        PatientFile file = facade.getPatientFile(c.getPatientId());
        Patient p = file.patient;
        patientTitle.setText("Patient: " + p.getName());
        patientSub.setText(UiUtils.patientCode(p.getId()) + "  \u2022  " + p.getAge() + " years  \u2022  " + facade.departmentName(c.getDoctorId()));
        allergies.setText(p.getAllergies().isEmpty() ? "None recorded" : p.getAllergies());

        historyModel.clear();
        List<Consultation> done = new ArrayList<>();
        for (Consultation old : file.consultations) if (old.getStatus() == ConsultationStatus.COMPLETED) done.add(old);
        done.sort(Comparator.comparing(Consultation::getDateTime).reversed());
        for (Consultation old : done) historyModel.addElement(UiUtils.date(old.getDateTime().toLocalDate()) + " \u2022 " + old.getDiagnosis());
        if (done.isEmpty()) historyModel.addElement("No previous visits");

        VitalSigns v = c.getVitalSigns();                     // a resumed visit keeps what was saved
        systolic.setText(v == null ? "" : String.valueOf(v.getSystolic()));
        diastolic.setText(v == null ? "" : String.valueOf(v.getDiastolic()));
        pulse.setText(v == null ? "" : String.valueOf(v.getPulse()));
        respiratory.setText(v == null ? "" : String.valueOf(v.getRespiratoryRate()));
        temperature.setText(v == null ? "" : String.valueOf(v.getTemperature()));
        symptoms.setText(c.getSymptoms());
        diagnosis.setText(c.getDiagnosis());
        notes.setText(c.getNotes());
        dosage.setText(""); frequency.setText(""); duration.setText(""); rxInstructions.setText("");
        rxLines.clear(); rxNames.clear(); fillPrescriptionTable();
        fillTests();
        views.show(viewHost, "visit");
    }

    private void fillTests() {
        tests = facade.getTests(current.getId());
        testModel.setRowCount(0);
        for (MedicalTestRequest t : tests) testModel.addRow(new Object[]{t.getTestName(), t.getInstructions(), UiUtils.pretty(t.getStatus())});
    }

    private void requestTest() {
        if (UiUtils.blank(testName.getText())) { UiUtils.error(this, "Write the name of the test first"); return; }
        if (attempt(() -> facade.requestTest(current.getId(), testName.getText(), testInstructions.getText()), "Test requested")) {
            testName.setText("");
            testInstructions.setText("");
        }
    }

    private void addPrescriptionLine() {
        Item<Medication> chosen = (Item<Medication>) medication.getSelectedItem();
        if (chosen == null) { UiUtils.error(this, "There is no medication in the pharmacy yet"); return; }
        if (UiUtils.blank(dosage.getText()) || UiUtils.blank(frequency.getText()) || UiUtils.blank(duration.getText())) {
            UiUtils.error(this, "Dosage, frequency and duration are required");
            return;
        }
        PrescriptionLine line = new PrescriptionLine();
        line.medicationId = chosen.value().getId();
        line.dosage = dosage.getText().trim();
        line.frequency = frequency.getText().trim();
        line.duration = duration.getText().trim();
        line.instructions = rxInstructions.getText().trim();
        line.quantity = (Integer) quantity.getValue();
        rxLines.add(line);
        rxNames.add(chosen.value().getName());
        fillPrescriptionTable();
        dosage.setText(""); frequency.setText(""); duration.setText(""); rxInstructions.setText("");
    }

    private void fillPrescriptionTable() {
        rxModel.setRowCount(0);
        for (int i = 0; i < rxLines.size(); i++) {
            PrescriptionLine l = rxLines.get(i);
            rxModel.addRow(new Object[]{rxNames.get(i), l.dosage, l.frequency, l.duration, l.quantity, l.instructions});
        }
    }

    // vital signs: all five or none. Returns a message when something is wrong.
    private String readVitals(VitalSigns[] out) {
        String[] texts = {systolic.getText(), diastolic.getText(), pulse.getText(), respiratory.getText(), temperature.getText()};
        int filled = 0;
        for (String t : texts) if (!UiUtils.blank(t)) filled++;
        if (filled == 0) { out[0] = null; return null; }
        if (filled < texts.length) return "Fill all five vital signs, or leave them all empty";
        Integer s = UiUtils.parseInt(texts[0]), d = UiUtils.parseInt(texts[1]), h = UiUtils.parseInt(texts[2]), r = UiUtils.parseInt(texts[3]);
        Double t = UiUtils.parseDouble(texts[4]);
        if (s == null || d == null || h == null || r == null || t == null) return "Vital signs must be numbers";
        out[0] = new VitalSigns(t, h, r, s, d);               // the model rejects zero or negative values
        return null;
    }

    private void completeVisit() {
        if (current == null) return;
        if (UiUtils.blank(symptoms.getText())) { UiUtils.error(this, "Record the symptoms first (Diagnosis tab)"); return; }
        if (UiUtils.blank(diagnosis.getText())) { UiUtils.error(this, "Record the diagnosis first (Diagnosis tab)"); return; }
        VitalSigns[] vitals = new VitalSigns[1];
        String problem;
        try {
            problem = readVitals(vitals);
        } catch (RuntimeException e) {
            problem = UiUtils.messageOf(e);
        }
        if (problem != null) { UiUtils.error(this, problem); return; }
        if (!UiUtils.blank(dosage.getText()) || !UiUtils.blank(frequency.getText()) || !UiUtils.blank(duration.getText())) {
            UiUtils.error(this, "You filled in a medication but did not click \"Add to prescription\". Click it, or clear the fields.");
            return;
        }
        if (!UiUtils.confirm(this, "Complete the visit? It cannot be edited afterwards.")) return;

        int id = current.getId();
        List<PrescriptionLine> lines = new ArrayList<>(rxLines);
        if (attempt(() -> facade.completeVisit(id, symptoms.getText(), vitals[0], diagnosis.getText(), notes.getText(), lines),
                "Visit completed")) {
            current = null;
            views.show(viewHost, "idle");
        }
    }
}