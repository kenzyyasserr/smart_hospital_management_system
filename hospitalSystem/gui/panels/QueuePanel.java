package gui.panels;

import design.person.Role;
import design.queue.QueueEntry;
import design.queue.QueueStatus;
import event.EventType;
import facade.HospitalFacade;
import facade.QueueBoard;
import facade.QueueRow;
import gui.StatCard;
import gui.Theme;
import gui.UiUtils;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

// The live queue: four cards and the table of today's tokens.
// The doctor calls the next patient; the receptionist or the doctor marks "no response".
public class QueuePanel extends BasePanel {
    private StatCard waiting, called, inConsultation, averageWait;
    private DefaultTableModel model;
    private JTable table;
    private JButton callNext, noResponse;
    private final List<QueueRow> rows = new ArrayList<>();

    public QueuePanel(HospitalFacade facade) { super(facade); }

    @Override protected void initComponents() {
        waiting = new StatCard("Waiting", Theme.ORANGE);
        called = new StatCard("Called", Theme.PRIMARY);
        inConsultation = new StatCard("In Consultation", Theme.TEAL);
        averageWait = new StatCard("Avg. Wait", Theme.PURPLE);
        model = UiUtils.model("Token", "Patient", "Doctor", "Priority", "Wait", "Status");
        table = UiUtils.table(model, "Nobody is in the queue yet. Patients appear here after check-in.");
        callNext = UiUtils.positive("Call Next Patient");
        noResponse = UiUtils.secondary("No response");
        callNext.setVisible(facade.can(Role.DOCTOR));
        noResponse.setVisible(facade.can(Role.RECEPTIONIST, Role.DOCTOR));
        noResponse.setEnabled(false);
    }

    @Override protected void setupLayout() {
        JPanel cards = new JPanel(new GridLayout(1, 4, 12, 0));
        cards.setOpaque(false);
        cards.add(waiting); cards.add(called); cards.add(inConsultation); cards.add(averageWait);
        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        top.add(cards, BorderLayout.NORTH);
        top.add(topBar("Live Patient Queue", noResponse, callNext), BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);
        add(tableCard(table), BorderLayout.CENTER);
    }

    @Override protected void registerListeners() {
        table.getSelectionModel().addListSelectionListener(e -> {
            QueueRow r = selected();
            noResponse.setEnabled(r != null && r.status == QueueStatus.CALLED);
        });
        callNext.addActionListener(e -> {
            QueueEntry[] entry = new QueueEntry[1];
            if (attempt(() -> entry[0] = facade.callNext(facade.getUser().getId()), null)) {
                UiUtils.success(this, "Called " + entry[0].getTokenLabel() + " - " + facade.patientName(entry[0].getPatientId()));
            }
        });
        noResponse.addActionListener(e -> {
            QueueRow r = selected();
            if (r != null && UiUtils.confirm(this, r.patientName + " did not respond to the call?"))
                attempt(() -> facade.markNoResponse(r.entryId), "Marked as no response");
        });
    }

    @Override protected Set<EventType> refreshOn() {
        return EnumSet.of(EventType.QUEUE, EventType.APPOINTMENTS, EventType.PATIENTS, EventType.DOCTORS);
    }
    @Override protected int autoRefreshSeconds() { return 30; }     // waiting times keep growing

    @Override protected void loadData() {
        QueueBoard board = facade.getQueueBoard();
        boolean isDoctor = facade.can(Role.DOCTOR);
        rows.clear();
        for (QueueRow r : board.rows) {
            if (!isDoctor || r.doctorId == facade.getUser().getId()) rows.add(r);   // a doctor sees his own queue
        }
        int w = 0, c = 0, inC = 0;
        long totalWait = 0;
        model.setRowCount(0);
        for (QueueRow r : rows) {
            if (r.status == QueueStatus.WAITING) { w++; totalWait += r.waitMinutes; }
            else if (r.status == QueueStatus.CALLED) c++;
            else if (r.status == QueueStatus.IN_CONSULTATION) inC++;
            boolean live = r.status == QueueStatus.WAITING || r.status == QueueStatus.CALLED;
            model.addRow(new Object[]{r.token, r.patientName, r.doctorName, r.priority ? "Priority" : "Normal",
                    live ? r.waitMinutes + " min" : "-", UiUtils.pretty(r.status)});
        }
        waiting.setValue(String.valueOf(w));
        called.setValue(String.valueOf(c));
        inConsultation.setValue(String.valueOf(inC));
        averageWait.setValue((w == 0 ? 0 : totalWait / w) + " min");
    }

    private QueueRow selected() {
        int i = UiUtils.selectedRow(table);
        return (i < 0 || i >= rows.size()) ? null : rows.get(i);
    }
}