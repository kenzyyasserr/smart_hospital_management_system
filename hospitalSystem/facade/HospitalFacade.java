package facade;

import design.queue.*;
import design.person.Role;
import design.department.Department;
import design.item.appointments.Appointment;
import design.item.consultations.Consultation;
import design.item.consultations.VitalSigns;
import design.item.prescriptions.Prescription;
import design.person.Doctor;
import design.person.Patient;
import design.person.SystemUser;
import services.*;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

public class HospitalFacade {
    // the services the GUI can call directly
    public final PatientService patients = new PatientService();
    public final AppointmentService appointments = new AppointmentService();
    public final QueueService queue = new QueueService();
    public final ConsultationService consultations = new ConsultationService();
    public final PharmacyService pharmacy = new PharmacyService();
    public final DoctorService doctors = new DoctorService();
    public final ReportService reports = new ReportService();
    public final BillingOperations billing;   // goes through the proxy

    private final UserService users = new UserService();
    private final SystemUser user;

    public HospitalFacade(SystemUser user) {
        this.user = user;
        this.billing = new BillingServiceProxy(user);
    }

    // ---------- login and roles ----------
    // the login screen needs one call
    public static HospitalFacade login(String username, String password) {
        SystemUser user = new UserService().login(username, password);
        return new HospitalFacade(user);
    }

    public SystemUser getUser() { return user; }

    // used to decide which sidebar buttons to show
    public boolean can(Role... roles) {
        return users.hasRole(user, roles);
    }

    // ---------- names for tables ----------
    public String patientName(int patientId) {
        Patient patient = patients.findById(patientId);
        return (patient == null) ? "Unknown patient" : patient.getName();
    }

    public String doctorName(int doctorId) {
        Doctor doctor = findDoctor(doctorId);
        return (doctor == null) ? "Unknown doctor" : doctor.getName();
    }

    public String departmentName(int doctorId) {
        Doctor doctor = findDoctor(doctorId);
        if (doctor == null) return "-";
        for (Department department : doctors.getDepartments()) {
            if (department.getId() == doctor.getDepartmentId()) return department.getName();
        }
        return "-";
    }

    // ---------- reception ----------
    // new patient + first appointment in one step
    public Appointment registerAndBook(String name, String phone, String address,
                                       LocalDate dateOfBirth, String emergencyContact,
                                       String allergies, int doctorId,
                                       LocalDate date, LocalTime time) {
        Patient patient = patients.register(name, phone, address, dateOfBirth,
                emergencyContact, allergies);
        return appointments.book(patient.getId(), doctorId, date, time);
    }

    // schedule screens: the same rows for a day, a week, or one doctor's day
    public List<AppointmentRow> getDayRows(LocalDate date) {
        return toRows(appointments.getDailySchedule(date));
    }

    public List<AppointmentRow> getWeekRows(LocalDate firstDay) {
        return toRows(appointments.getWeeklySchedule(firstDay));
    }

    public List<AppointmentRow> getDoctorRows(int doctorId, LocalDate date) {
        return toRows(appointments.getDoctorSchedule(doctorId, date));
    }

    // the live queue screen: the four cards and the table
    public QueueBoard getQueueBoard() {
        QueueBoard board = new QueueBoard();
        long totalWait = 0;

        for (QueueEntry entry : queue.getTodaysQueue()) {
            QueueRow row = new QueueRow();
            row.entryId = entry.getId();
            row.token = entry.getTokenLabel();
            row.patientName = patientName(entry.getPatientId());
            row.doctorName = doctorName(entry.getDoctorId());
            row.priority = entry.isPriority();
            row.status = entry.getStatus();

            boolean stillWaiting = entry.getStatus() == QueueStatus.WAITING
                                || entry.getStatus() == QueueStatus.CALLED;
            if (stillWaiting) {
                row.waitMinutes = Duration.between(entry.getCheckInTime(), LocalDateTime.now()).toMinutes();
            }

            if (entry.getStatus() == QueueStatus.WAITING) {
                board.waiting++;
                totalWait += row.waitMinutes;
            } else if (entry.getStatus() == QueueStatus.CALLED) {
                board.called++;
            } else if (entry.getStatus() == QueueStatus.IN_CONSULTATION) {
                board.inConsultation++;
            }
            board.rows.add(row);
        }

        board.averageWaitMinutes = (board.waiting == 0) ? 0 : totalWait / board.waiting;
        return board;
    }

    // patient directory: search text, plus age and last visit
    public List<PatientRow> getPatientDirectory(String searchText) {
        List<PatientRow> rows = new ArrayList<>();
        for (Patient patient : reports.getPatientDirectory(searchText)) {
            PatientRow row = new PatientRow();
            row.id = patient.getId();
            row.name = patient.getName();
            row.phone = patient.getPhone();
            row.age = patient.getAge();
            row.lastVisit = lastVisit(patient.getId());
            rows.add(row);
        }
        return rows;
    }

    // ---------- doctor ----------
    // "open the patient's medical file": everything about one patient
    public PatientFile getPatientFile(int patientId) {
        PatientFile file = new PatientFile();
        file.patient = patients.findById(patientId);
        if (file.patient == null) throw new IllegalArgumentException("Patient not found");

        file.consultations = consultations.getPreviousConsultations(patientId);
        file.prescriptions = consultations.getPreviousPrescriptions(patientId);
        file.appointments = patients.getAppointments(patientId);
        file.invoices = patients.getInvoices(patientId);
        return file;
    }

    // the "Complete Visit" button: saves all the tabs, writes the prescription, closes the visit.
    // Everything that can be checked is checked BEFORE anything is changed, so a mistake in
    // the prescription tab cannot leave a half-finished visit behind.
    public void completeVisit(int consultationId, String symptoms, VitalSigns vitals,
                              String diagnosis, String notes, List<PrescriptionLine> lines) {
        if (lines == null) lines = new ArrayList<>();

        if (symptoms == null || symptoms.isBlank())
            throw new IllegalArgumentException("Record the symptoms first");
        if (diagnosis == null || diagnosis.isBlank())
            throw new IllegalArgumentException("Record the diagnosis first");
        for (PrescriptionLine line : lines) {
            checkLine(line);
        }

        consultations.record(consultationId, symptoms, vitals, diagnosis, notes);

        if (!lines.isEmpty()) {
            Prescription prescription = consultations.createPrescription(consultationId);
            for (PrescriptionLine line : lines) {
                consultations.addMedicationToPrescription(prescription.getId(), line.medicationId,
                        line.dosage, line.frequency, line.duration, line.instructions, line.quantity);
            }
        }

        consultations.complete(consultationId);
    }

    // ---------- administrator ----------
    // the dashboard: every card, the chart, the activity list and today's schedule
    public DashboardData getDashboard() {
        LocalDate today = LocalDate.now();
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

        DashboardData data = new DashboardData();
        data.patients = reports.countPatients();
        data.appointmentsToday = reports.countAppointments(today);
        data.awaitingCheckIn = reports.countAwaitingCheckIn(today);
        data.waiting = reports.countWaiting();
        data.completedToday = reports.countCompletedConsultations(today);
        data.cancellationsToday = reports.countCancellations(today);
        data.revenueToday = reports.getRevenue(today);
        data.weeklyVisits = reports.getWeeklyVisits(monday);
        data.weeklyCompleted = reports.getWeeklyCompleted(monday);
        data.lowStock = reports.getLowStockMedications();
        data.recentActivity = reports.getRecentActivity(5);
        data.todaysSchedule = getDayRows(today);
        return data;
    }

    // ---------- helpers ----------
    private List<AppointmentRow> toRows(List<Appointment> list) {
        List<AppointmentRow> rows = new ArrayList<>();
        for (Appointment a : list) {
            AppointmentRow row = new AppointmentRow();
            row.appointmentId = a.getId();
            row.date = a.getDate();
            row.time = a.getTime();
            row.patientName = patientName(a.getPatientId());
            row.doctorName = doctorName(a.getDoctorId());
            row.departmentName = departmentName(a.getDoctorId());
            row.status = a.getStatus();
            rows.add(row);
        }
        return rows;
    }

    private Doctor findDoctor(int doctorId) {
        for (Doctor doctor : doctors.getAllDoctors()) {
            if (doctor.getId() == doctorId) return doctor;
        }
        return null;
    }

    private LocalDate lastVisit(int patientId) {
        LocalDate latest = null;
        for (Consultation c : patients.getMedicalHistory(patientId)) {
            LocalDate day = c.getDateTime().toLocalDate();
            if (latest == null || day.isAfter(latest)) latest = day;
        }
        return latest;
    }

    private void checkLine(PrescriptionLine line) {
        if (pharmacy.getMedication(line.medicationId) == null)
            throw new IllegalArgumentException("A medication in the prescription does not exist");
        if (line.dosage == null || line.dosage.isBlank()
                || line.frequency == null || line.frequency.isBlank()
                || line.duration == null || line.duration.isBlank())
            throw new IllegalArgumentException("Dosage, frequency and duration are required");
        if (line.quantity <= 0)
            throw new IllegalArgumentException("Medication quantity must be positive");
    }
}