package facade;

import design.department.Department;
import design.item.appointments.Appointment;
import design.item.billing.Invoice;
import design.item.billing.Payment;
import design.item.consultations.Consultation;
import design.item.consultations.MedicalTestRequest;
import design.item.consultations.VitalSigns;
import design.item.prescriptions.Medication;
import design.item.prescriptions.Prescription;
import design.item.prescriptions.PrescriptionItem;
import design.person.Doctor;
import design.person.Patient;
import design.person.Role;
import design.person.SystemUser;
import design.queue.*;
import event.EventPublisher;
import event.EventType;
import exception.HospitalException;
import exception.ValidationException;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import services.*;

// Facade pattern: the GUI talks only to this class.
// Every operation first checks the logged-in user's role (requireRole), then calls the
// service, then tells the screens what changed (Observer). The services are private, so
// the GUI cannot skip the role check. Billing has its own Proxy (BillingServiceProxy).
public class HospitalFacade {
    private final PatientService patients = new PatientService();
    private final AppointmentService appointments = new AppointmentService();
    private final QueueService queue = new QueueService();
    private final ConsultationService consultations = new ConsultationService();
    private final PharmacyService pharmacy = new PharmacyService();
    private final DoctorService doctors = new DoctorService();
    private final ReportService reports = new ReportService();
    private final BillingOperations billing;   // goes through the proxy

    private final UserService users = new UserService();
    private final SystemUser user;

    // all changes are done one at a time, so two users cannot book the same slot
    // or dispense the same stock together
    private static final Object LOCK = new Object();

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

    private void requireRole(Role... roles) {
        users.requireRole(user, roles);
    }

    // runs a change under the lock, then tells the screens what changed
    private <T> T write(Supplier<T> action, EventType... events) {
        T result;
        synchronized (LOCK) {
            result = action.get();
        }
        for (EventType event : events) EventPublisher.getInstance().publish(event);
        return result;
    }

    private void writeVoid(Runnable action, EventType... events) {
        write(() -> { action.run(); return null; }, events);
    }

    // ---------- names for tables (any logged-in user) ----------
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

    // lists for drop-downs on many screens (any logged-in user)
    public List<Doctor> getAllDoctors() { return doctors.getAllDoctors(); }
    public List<Doctor> getActiveDoctors() { return doctors.getActiveDoctors(); }
    public List<Doctor> getDoctorsByDepartment(int departmentId) { return doctors.getDoctorsByDepartment(departmentId); }
    public List<Department> getDepartments() { return doctors.getDepartments(); }

    // ---------- patients (receptionist) ----------
    public Patient registerPatient(String name, String phone, String address, LocalDate dateOfBirth,
                                   String emergencyContact, String allergies) {
        requireRole(Role.RECEPTIONIST);
        return write(() -> patients.register(name, phone, address, dateOfBirth,
                emergencyContact, allergies), EventType.PATIENTS);
    }

    public void updatePatient(int patientId, String name, String phone, String address,
                              LocalDate dateOfBirth, String emergencyContact, String allergies) {
        requireRole(Role.RECEPTIONIST);
        writeVoid(() -> patients.update(patientId, name, phone, address, dateOfBirth,
                emergencyContact, allergies), EventType.PATIENTS);
    }

    public Patient findPatient(int patientId) {
        requireRole(Role.RECEPTIONIST, Role.DOCTOR, Role.ADMINISTRATOR);
        return patients.findById(patientId);
    }

    public List<Patient> searchPatientsByName(String text) {
        requireRole(Role.RECEPTIONIST, Role.ADMINISTRATOR);
        return patients.searchByName(text);
    }

    public List<Patient> searchPatientsByPhone(String text) {
        requireRole(Role.RECEPTIONIST, Role.ADMINISTRATOR);
        return patients.searchByPhone(text);
    }

    // patient directory: search text, plus age and last visit
    public List<PatientRow> getPatientDirectory(String searchText) {
        requireRole(Role.RECEPTIONIST, Role.ADMINISTRATOR);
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

    public List<Appointment> getPatientAppointments(int patientId) {
        requireRole(Role.RECEPTIONIST, Role.ADMINISTRATOR);
        return patients.getAppointments(patientId);
    }

    // finished consultations of one patient (the accountant needs them to create invoices)
    public List<Consultation> getPatientConsultations(int patientId) {
        requireRole(Role.DOCTOR, Role.ACCOUNTANT, Role.ADMINISTRATOR);
        return patients.getMedicalHistory(patientId);
    }

    // ---------- appointments (receptionist) ----------
    // new patient + first appointment in one step
    public Appointment registerAndBook(String name, String phone, String address,
                                       LocalDate dateOfBirth, String emergencyContact,
                                       String allergies, int doctorId,
                                       LocalDate date, LocalTime time) {
        requireRole(Role.RECEPTIONIST);
        return write(() -> {
            Patient patient = patients.register(name, phone, address, dateOfBirth,
                    emergencyContact, allergies);
            return appointments.book(patient.getId(), doctorId, date, time);
        }, EventType.PATIENTS, EventType.APPOINTMENTS);
    }

    public Appointment bookAppointment(int patientId, int doctorId, LocalDate date, LocalTime time) {
        requireRole(Role.RECEPTIONIST);
        return write(() -> appointments.book(patientId, doctorId, date, time), EventType.APPOINTMENTS);
    }

    public Appointment bookByDepartment(int patientId, int departmentId, LocalDate date, LocalTime time) {
        requireRole(Role.RECEPTIONIST);
        return write(() -> appointments.bookByDepartment(patientId, departmentId, date, time),
                EventType.APPOINTMENTS);
    }

    public void rescheduleAppointment(int appointmentId, LocalDate newDate, LocalTime newTime) {
        requireRole(Role.RECEPTIONIST);
        writeVoid(() -> appointments.reschedule(appointmentId, newDate, newTime), EventType.APPOINTMENTS);
    }

    public void cancelAppointment(int appointmentId) {
        requireRole(Role.RECEPTIONIST);
        writeVoid(() -> appointments.cancel(appointmentId), EventType.APPOINTMENTS, EventType.QUEUE);
    }

    public void markNoShow(int appointmentId) {
        requireRole(Role.RECEPTIONIST);
        writeVoid(() -> appointments.markNoShow(appointmentId), EventType.APPOINTMENTS);
    }

    public List<LocalTime> getAvailableSlots(int doctorId, LocalDate date) {
        requireRole(Role.RECEPTIONIST, Role.ADMINISTRATOR);
        return appointments.getAvailableSlots(doctorId, date);
    }

    public List<Appointment> getOccupiedSlots(int doctorId, LocalDate date) {
        requireRole(Role.RECEPTIONIST, Role.ADMINISTRATOR);
        return appointments.getOccupiedSlots(doctorId, date);
    }

    // schedule screens: the same rows for a day, a week, or one doctor's day
    public List<AppointmentRow> getDayRows(LocalDate date) {
        requireRole(Role.RECEPTIONIST, Role.ADMINISTRATOR, Role.DOCTOR);
        return toRows(appointments.getDailySchedule(date));
    }

    public List<AppointmentRow> getWeekRows(LocalDate firstDay) {
        requireRole(Role.RECEPTIONIST, Role.ADMINISTRATOR, Role.DOCTOR);
        return toRows(appointments.getWeeklySchedule(firstDay));
    }

    public List<AppointmentRow> getDoctorRows(int doctorId, LocalDate date) {
        requireRole(Role.RECEPTIONIST, Role.ADMINISTRATOR, Role.DOCTOR);
        return toRows(appointments.getDoctorSchedule(doctorId, date));
    }

    // ---------- queue ----------
    public QueueEntry checkIn(int appointmentId, boolean priority) {
        requireRole(Role.RECEPTIONIST);
        return write(() -> queue.checkIn(appointmentId, priority), EventType.QUEUE, EventType.APPOINTMENTS);
    }

    // the doctor calls the next patient (priority patients first)
    public QueueEntry callNext(int doctorId) {
        requireRole(Role.DOCTOR);
        return write(() -> queue.callNext(doctorId), EventType.QUEUE);
    }

    // a called patient did not respond
    public void markNoResponse(int entryId) {
        requireRole(Role.RECEPTIONIST, Role.DOCTOR);
        writeVoid(() -> queue.markNoResponse(entryId), EventType.QUEUE, EventType.APPOINTMENTS);
    }

    // the live queue screen: the four cards and the table
    public QueueBoard getQueueBoard() {
        requireRole(Role.RECEPTIONIST, Role.DOCTOR, Role.ADMINISTRATOR);
        QueueBoard board = new QueueBoard();
        long totalWait = 0;

        for (QueueEntry entry : queue.getTodaysQueue()) {
            QueueRow row = new QueueRow();
            row.entryId = entry.getId();
            row.token = entry.getTokenLabel();
            row.patientName = patientName(entry.getPatientId());
            row.doctorName = doctorName(entry.getDoctorId());
            row.patientId = entry.getPatientId();
            row.doctorId = entry.getDoctorId();
            row.appointmentId = entry.getAppointmentId();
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

    // ---------- doctor: consultation ----------
    // "open the patient's medical file": everything about one patient
    public PatientFile getPatientFile(int patientId) {
        requireRole(Role.DOCTOR);
        PatientFile file = new PatientFile();
        file.patient = patients.findById(patientId);
        if (file.patient == null) throw new HospitalException("Patient not found");

        file.consultations = consultations.getPreviousConsultations(patientId);
        file.prescriptions = consultations.getPreviousPrescriptions(patientId);
        file.appointments = patients.getAppointments(patientId);
        file.invoices = patients.getInvoices(patientId);
        return file;
    }

    // the patient must have been called from the queue first
    public Consultation startConsultation(int appointmentId) {
        requireRole(Role.DOCTOR);
        return write(() -> consultations.start(appointmentId),
                EventType.CONSULTATIONS, EventType.QUEUE, EventType.APPOINTMENTS);
    }

    public MedicalTestRequest requestTest(int consultationId, String testName, String instructions) {
        requireRole(Role.DOCTOR);
        return write(() -> consultations.requestTest(consultationId, testName, instructions),
                EventType.CONSULTATIONS);
    }

    public void cancelTest(int requestId) {
        requireRole(Role.DOCTOR);
        writeVoid(() -> consultations.cancelTest(requestId), EventType.CONSULTATIONS);
    }

    public List<MedicalTestRequest> getTests(int consultationId) {
        requireRole(Role.DOCTOR);
        return consultations.getTests(consultationId);
    }

    // the "Complete Visit" button: saves all the tabs, writes the prescription, closes the visit.
    // Everything that can be checked is checked BEFORE anything is changed, so a mistake in
    // the prescription tab cannot leave a half-finished visit behind.
    public void completeVisit(int consultationId, String symptoms, VitalSigns vitals,
                              String diagnosis, String notes, List<PrescriptionLine> lines) {
        requireRole(Role.DOCTOR);
        final List<PrescriptionLine> prescriptionLines = (lines == null) ? new ArrayList<>() : lines;

        if (symptoms == null || symptoms.isBlank())
            throw new ValidationException("Record the symptoms first");
        if (diagnosis == null || diagnosis.isBlank())
            throw new ValidationException("Record the diagnosis first");
        for (PrescriptionLine line : prescriptionLines) {
            checkLine(line);
        }

        writeVoid(() -> {
            consultations.record(consultationId, symptoms, vitals, diagnosis, notes);

            if (!prescriptionLines.isEmpty()) {
                Prescription prescription = consultations.createPrescription(consultationId);
                for (PrescriptionLine line : prescriptionLines) {
                    consultations.addMedicationToPrescription(prescription.getId(), line.medicationId,
                            line.dosage, line.frequency, line.duration, line.instructions, line.quantity);
                }
            }

            consultations.complete(consultationId);
        }, EventType.CONSULTATIONS, EventType.QUEUE, EventType.APPOINTMENTS, EventType.PHARMACY);
    }

    // ---------- pharmacy ----------
    public List<Prescription> getPendingPrescriptions() {
        requireRole(Role.PHARMACIST);
        return pharmacy.getPendingPrescriptions();
    }

    public boolean isAvailable(PrescriptionItem item) {
        requireRole(Role.PHARMACIST);
        return pharmacy.isAvailable(item);
    }

    public Invoice dispense(int prescriptionId, List<PharmacyService.DispenseRequest> requests) {
        requireRole(Role.PHARMACIST);
        return write(() -> pharmacy.dispense(prescriptionId, requests), EventType.PHARMACY, EventType.BILLING);
    }

    public void rejectItem(int prescriptionId, int itemId, String reason) {
        requireRole(Role.PHARMACIST);
        writeVoid(() -> pharmacy.reject(prescriptionId, itemId, reason), EventType.PHARMACY);
    }

    public Medication addMedication(String name, String strength, String form,
                                    double unitPrice, int stock, int reorderLevel) {
        requireRole(Role.PHARMACIST);
        return write(() -> pharmacy.addMedication(name, strength, form, unitPrice, stock, reorderLevel),
                EventType.PHARMACY);
    }

    public void restock(int medicationId, int quantity) {
        requireRole(Role.PHARMACIST);
        writeVoid(() -> pharmacy.restock(medicationId, quantity), EventType.PHARMACY);
    }

    // the doctor needs the list to write a prescription, the pharmacist to manage it
    public List<Medication> searchMedication(String text) {
        requireRole(Role.PHARMACIST, Role.DOCTOR, Role.ADMINISTRATOR);
        return pharmacy.searchMedication(text);
    }

    public Medication getMedication(int id) {
        requireRole(Role.PHARMACIST, Role.DOCTOR, Role.ADMINISTRATOR);
        return pharmacy.getMedication(id);
    }

    public List<Medication> getLowStockMedications() {
        requireRole(Role.PHARMACIST, Role.ADMINISTRATOR);
        return pharmacy.getLowStockMedications();
    }

    // ---------- billing (the proxy checks the accountant / administrator roles) ----------
    public Invoice createConsultationInvoice(int consultationId, double discountPercent) {
        return write(() -> billing.createConsultationInvoice(consultationId, discountPercent), EventType.BILLING);
    }

    public Invoice createServiceInvoice(int consultationId, String description, int quantity, double price) {
        return write(() -> billing.createServiceInvoice(consultationId, description, quantity, price),
                EventType.BILLING);
    }

    public void recordPayment(int invoiceId, double amount, String method) {
        writeVoid(() -> billing.recordPayment(invoiceId, amount, method), EventType.BILLING);
    }

    public List<Payment> getPaymentHistory(int invoiceId) { return billing.getPaymentHistory(invoiceId); }
    public double getBalance(int invoiceId) { return billing.getBalance(invoiceId); }
    public List<Invoice> getInvoicesByPatient(int patientId) { return billing.getInvoicesByPatient(patientId); }

    public List<Invoice> getUnpaidInvoices() {
        requireRole(Role.ACCOUNTANT, Role.ADMINISTRATOR);
        return reports.getUnpaidInvoices();
    }

    public double getTotalOutstanding() {
        requireRole(Role.ACCOUNTANT, Role.ADMINISTRATOR);
        return reports.getTotalOutstanding();
    }

    public double getRevenue(LocalDate from, LocalDate to) {
        requireRole(Role.ACCOUNTANT, Role.ADMINISTRATOR);
        return reports.getRevenue(from, to);
    }

    // ---------- administrator: doctors and departments ----------
    public Doctor addDoctor(String name, String phone, String username, String password,
                            int departmentId, String specialty, LocalTime workStart, LocalTime workEnd,
                            int appointmentMinutes, double consultationFee) {
        requireRole(Role.ADMINISTRATOR);
        return write(() -> doctors.addDoctor(name, phone, username, password, departmentId, specialty,
                workStart, workEnd, appointmentMinutes, consultationFee), EventType.DOCTORS);
    }

    public void updateDoctor(int doctorId, String name, String phone,
                             int departmentId, String specialty, double consultationFee) {
        requireRole(Role.ADMINISTRATOR);
        writeVoid(() -> doctors.updateDoctor(doctorId, name, phone, departmentId, specialty, consultationFee),
                EventType.DOCTORS);
    }

    // working hours and appointment length (the specification gives this to the receptionist)
    public void updateDoctorSchedule(int doctorId, LocalTime start, LocalTime end, int minutes) {
        requireRole(Role.RECEPTIONIST, Role.ADMINISTRATOR);
        writeVoid(() -> doctors.updateSchedule(doctorId, start, end, minutes),
                EventType.DOCTORS, EventType.APPOINTMENTS);
    }

    public void deactivateDoctor(int doctorId) {
        requireRole(Role.ADMINISTRATOR);
        writeVoid(() -> doctors.deactivate(doctorId), EventType.DOCTORS);
    }

    public void activateDoctor(int doctorId) {
        requireRole(Role.ADMINISTRATOR);
        writeVoid(() -> doctors.activate(doctorId), EventType.DOCTORS);
    }

    public List<Appointment> getDoctorAppointments(int doctorId) {
        requireRole(Role.ADMINISTRATOR, Role.RECEPTIONIST, Role.DOCTOR);
        return doctors.getAppointments(doctorId);
    }

    public Department addDepartment(String name) {
        requireRole(Role.ADMINISTRATOR);
        return write(() -> doctors.addDepartment(name), EventType.DOCTORS);
    }

    public void renameDepartment(int departmentId, String newName) {
        requireRole(Role.ADMINISTRATOR);
        writeVoid(() -> doctors.renameDepartment(departmentId, newName), EventType.DOCTORS);
    }

    // ---------- administrator: staff accounts ----------
    public SystemUser createStaff(Role role, String name, String phone, String username, String password) {
        requireRole(Role.ADMINISTRATOR);
        return write(() -> users.createStaff(role, name, phone, username, password), EventType.STAFF);
    }

    public void updateStaff(int staffId, String name, String phone) {
        requireRole(Role.ADMINISTRATOR);
        writeVoid(() -> users.updateStaff(staffId, name, phone), EventType.STAFF);
    }

    public List<SystemUser> getAllStaff() {
        requireRole(Role.ADMINISTRATOR);
        return users.getAllStaff();
    }

    public void resetPassword(String username, String newPassword) {
        requireRole(Role.ADMINISTRATOR);
        writeVoid(() -> users.resetPassword(username, newPassword), EventType.STAFF);
    }

    // any user can change their own password
    public void changeMyPassword(String oldPassword, String newPassword) {
        writeVoid(() -> users.changePassword(user, oldPassword, newPassword));
    }

    // ---------- administrator: dashboard and reports ----------
    // the dashboard: every card, the chart, the activity list and today's schedule
    public DashboardData getDashboard() {
        requireRole(Role.ADMINISTRATOR);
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
        data.todaysSchedule = toRows(appointments.getDailySchedule(today));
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
            row.patientId = a.getPatientId();
            row.doctorId = a.getDoctorId();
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
            throw new ValidationException("A medication in the prescription does not exist");
        if (line.dosage == null || line.dosage.isBlank()
                || line.frequency == null || line.frequency.isBlank()
                || line.duration == null || line.duration.isBlank())
            throw new ValidationException("Dosage, frequency and duration are required");
        if (line.quantity <= 0)
            throw new ValidationException("Medication quantity must be positive");
    }
}
