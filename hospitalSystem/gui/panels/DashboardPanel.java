package gui.panels;

import design.item.prescriptions.Medication;
import event.EventType;
import facade.AppointmentRow;
import facade.DashboardData;
import facade.HospitalFacade;
import gui.BarChartPanel;
import gui.StatCard;
import gui.Theme;
import gui.UiUtils;
import services.ReportService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.EnumSet;
import java.util.Set;

// Administrator's overview: cards, weekly chart, recent activity, low stock and today's schedule.
// Every number comes from facade.getDashboard(), so it always shows the real system data.
public class DashboardPanel extends BasePanel {
    private StatCard patients, appointments, waiting, completed, cancelled, revenue;
    private BarChartPanel chart;
    private DefaultTableModel activityModel, stockModel, scheduleModel;
    private JTable activityTable, stockTable, scheduleTable;

    public DashboardPanel(HospitalFacade facade) { super(facade); }

    @Override protected void initComponents() {
        patients     = new StatCard("Registered Patients", Theme.PRIMARY);
        appointments = new StatCard("Appointments Today", Theme.TEAL);
        waiting      = new StatCard("Waiting Queue", Theme.ORANGE);
        completed    = new StatCard("Completed Today", Theme.GREEN);
        cancelled    = new StatCard("Cancellations Today", Theme.RED);
        revenue      = new StatCard("Revenue Today", Theme.PURPLE);
        chart = new BarChartPanel();
        activityModel = UiUtils.model("Time", "Activity");
        stockModel    = UiUtils.model("Medication", "Stock", "Reorder level");
        scheduleModel = UiUtils.model("Time", "Doctor", "Patient", "Department", "Status");
        activityTable = UiUtils.table(activityModel, "No activity yet.");
        stockTable    = UiUtils.table(stockModel, "All medication is well stocked.");
        scheduleTable = UiUtils.table(scheduleModel, "No appointments today.");
    }

    @Override protected void setupLayout() {
        JPanel cards = new JPanel(new GridLayout(1, 6, 12, 0));
        cards.setOpaque(false);
        for (StatCard c : new StatCard[]{patients, appointments, waiting, completed, cancelled, revenue}) cards.add(c);
        add(cards, BorderLayout.NORTH);

        JPanel middle = new JPanel(new GridBagLayout());
        middle.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH; c.weighty = 1; c.insets = new Insets(0, 0, 0, 12);
        c.gridx = 0; c.weightx = 2;
        middle.add(section("Appointments This Week (dark = visits, light = completed)", chart), c);
        c.gridx = 1; c.weightx = 1;
        middle.add(section("Recent Activity", UiUtils.scroll(activityTable)), c);
        c.gridx = 2; c.weightx = 1; c.insets = new Insets(0, 0, 0, 0);
        middle.add(section("Low-Stock Medication", UiUtils.scroll(stockTable)), c);

        JPanel center = new JPanel(new GridLayout(2, 1, 0, 14));
        center.setOpaque(false);
        center.add(middle);
        center.add(section("Today's Schedule", UiUtils.scroll(scheduleTable)));
        add(center, BorderLayout.CENTER);
    }

    private static JPanel section(String title, JComponent body) {
        UiUtils.Card card = new UiUtils.Card(new BorderLayout(0, 8));
        card.add(UiUtils.heading(title), BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    @Override protected void registerListeners() { /* nothing to click here; the Observer reloads it */ }

    @Override protected Set<EventType> refreshOn() { return EnumSet.allOf(EventType.class); }
    @Override protected int autoRefreshSeconds()   { return 60; }

    @Override protected void loadData() {
        DashboardData d = facade.getDashboard();
        patients.setValue(String.valueOf(d.patients));
        appointments.setValue(String.valueOf(d.appointmentsToday));
        appointments.setNote(d.awaitingCheckIn + " awaiting check-in");
        waiting.setValue(String.valueOf(d.waiting));
        completed.setValue(String.valueOf(d.completedToday));
        cancelled.setValue(String.valueOf(d.cancellationsToday));
        revenue.setValue(UiUtils.money(d.revenueToday));
        chart.setData(new String[]{"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"}, d.weeklyVisits, d.weeklyCompleted);

        DateTimeFormatter when = DateTimeFormatter.ofPattern("dd MMM HH:mm");
        activityModel.setRowCount(0);
        for (ReportService.Activity a : d.recentActivity) activityModel.addRow(new Object[]{a.time.format(when), a.text});

        stockModel.setRowCount(0);
        for (Medication m : d.lowStock) stockModel.addRow(new Object[]{m.getName(), m.getStockQuantity(), m.getReorderLevel()});

        scheduleModel.setRowCount(0);
        for (AppointmentRow r : d.todaysSchedule) {
            scheduleModel.addRow(new Object[]{r.time.format(UiUtils.TIME), r.doctorName, r.patientName,
                    r.departmentName, UiUtils.pretty(r.status)});
        }
    }
}