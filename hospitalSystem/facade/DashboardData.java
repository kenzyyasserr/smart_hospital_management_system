package facade;

import design.item.prescriptions.Medication;
import java.util.List;
import services.ReportService;

public class DashboardData {
    public int patients;
    public int appointmentsToday;
    public int awaitingCheckIn;
    public int waiting;
    public int completedToday;
    public int cancellationsToday;
    public double revenueToday;
    public int[] weeklyVisits;        // Mon to Sun
    public int[] weeklyCompleted;
    public List<Medication> lowStock;
    public List<ReportService.Activity> recentActivity;
    public List<AppointmentRow> todaysSchedule;
}