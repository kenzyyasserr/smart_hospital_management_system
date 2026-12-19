package services;

import design.queue.*;
import design.item.appointments.Appointment;
import design.item.appointments.AppointmentStatus;
import design.item.billing.Invoice;
import design.item.billing.Payment;
import design.item.consultations.Consultation;
import design.item.consultations.ConsultationStatus;
import design.item.prescriptions.Medication;
import design.person.Doctor;
import design.person.Patient;
import managers.PersonManagers.*;
import managers.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ReportService {
    private final PatientManager patients = PatientManager.getInstance();
    private final DoctorManager doctors = DoctorManager.getInstance();
    private final AppointmentManager appointments = AppointmentManager.getInstance();
    private final QueueManager queue = QueueManager.getInstance();
    private final ConsultationManager consultations = ConsultationManager.getInstance();
    private final InvoiceManager invoices = InvoiceManager.getInstance();
    private final MedicationManager medications = MedicationManager.getInstance();

    // one line of the "recent activity" list
    public static class Activity {
        public final LocalDateTime time;
        public final String text;

        public Activity(LocalDateTime time, String text) {
            this.time = time;
            this.text = text;
        }
    }

    // ---------- the dashboard cards ----------
    public int countPatients() {
        return patients.getAll().size();
    }

    // appointments on a day, not counting cancelled ones
    public int countAppointments(LocalDate date) {
        int count = 0;
        for (Appointment a : appointments.getAppointmentsByDate(date)) {
            if (a.getStatus() != AppointmentStatus.CANCELLED) count++;
        }
        return count;
    }

    // booked but not arrived yet ("8 awaiting check-in")
    public int countAwaitingCheckIn(LocalDate date) {
        return countByStatus(date, AppointmentStatus.BOOKED);
    }

    public int countCancellations(LocalDate date) {
        return countByStatus(date, AppointmentStatus.CANCELLED);
    }

    public int countCompletedConsultations(LocalDate date) {
        int count = 0;
        for (Consultation c : consultations.getAll()) {
            if (c.getStatus() == ConsultationStatus.COMPLETED
                    && c.getDateTime().toLocalDate().equals(date)) {
                count++;
            }
        }
        return count;
    }

    // patients waiting in today's queue
    public int countWaiting() {
        int count = 0;
        for (QueueEntry e : queue.getTodaysEntries()) {
            if (e.getStatus() == QueueStatus.WAITING) count++;
        }
        return count;
    }

    // ---------- money ----------
    // revenue = payments actually received in that period
    public double getRevenue(LocalDate from, LocalDate to) {
        double sum = 0;
        for (Invoice invoice : invoices.getAll()) {
            for (Payment p : invoice.getPayments()) {
                if (!p.getDate().isBefore(from) && !p.getDate().isAfter(to)) {
                    sum += p.getAmount();
                }
            }
        }
        return sum;
    }

    public double getRevenue(LocalDate date) {
        return getRevenue(date, date);
    }

    // "manage unpaid balances"
    public List<Invoice> getUnpaidInvoices() {
        List<Invoice> result = new ArrayList<>();
        for (Invoice invoice : invoices.getAll()) {
            if (!invoice.isPaid()) result.add(invoice);
        }
        return result;
    }

    public double getTotalOutstanding() {
        double sum = 0;
        for (Invoice invoice : getUnpaidInvoices()) {
            sum += invoice.getBalance();
        }
        return sum;
    }

    // ---------- schedules and charts ----------
    // all doctors' appointments on a day, in time order
    public List<Appointment> getSchedule(LocalDate date) {
        return appointments.getAppointmentsByDate(date);
    }

    // same, filtered by status (pass null for all of them)
    public List<Appointment> getSchedule(LocalDate date, AppointmentStatus status) {
        if (status == null) return getSchedule(date);

        List<Appointment> result = new ArrayList<>();
        for (Appointment a : appointments.getAppointmentsByDate(date)) {
            if (a.getStatus() == status) result.add(a);
        }
        return result;
    }

    // the weekly chart: 7 numbers, one per day starting at firstDay
    public int[] getWeeklyVisits(LocalDate firstDay) {
        return countPerDay(firstDay, null);
    }

    public int[] getWeeklyCompleted(LocalDate firstDay) {
        return countPerDay(firstDay, AppointmentStatus.COMPLETED);
    }

    // ---------- pharmacy ----------
    public List<Medication> getLowStockMedications() {
        List<Medication> result = new ArrayList<>();
        for (Medication m : medications.getAll()) {
            if (m.isLowStock()) result.add(m);
        }
        return result;
    }

    // ---------- patient directory ----------
    // search by name or phone (empty text shows everyone), sorted A to Z
    public List<Patient> getPatientDirectory(String text) {
        String search = (text == null) ? "" : text.trim().toLowerCase();

        List<Patient> result = new ArrayList<>();
        for (Patient p : patients.getAll()) {
            if (search.isEmpty()
                    || p.getName().toLowerCase().contains(search)
                    || p.getPhone().contains(search)) {
                result.add(p);
            }
        }

        for (int i = 0; i < result.size() - 1; i++) {
            for (int j = 0; j < result.size() - 1 - i; j++) {
                if (result.get(j).getName().compareToIgnoreCase(result.get(j + 1).getName()) > 0) {
                    Patient temp = result.get(j);
                    result.set(j, result.get(j + 1));
                    result.set(j + 1, temp);
                }
            }
        }
        return result;
    }

    // ---------- recent activity ----------
    // newest first, at most "limit" lines
    public List<Activity> getRecentActivity(int limit) {
        List<Activity> all = new ArrayList<>();

        for (QueueEntry e : queue.getAll()) {
            all.add(new Activity(e.getCheckInTime(),
                    "Patient checked in: " + patientName(e.getPatientId())
                    + " (" + e.getTokenLabel() + ")"));
        }
        for (Consultation c : consultations.getAll()) {
            all.add(new Activity(c.getDateTime(),
                    "Consultation started: " + patientName(c.getPatientId())
                    + " with " + doctorName(c.getDoctorId())));
        }

        // newest first
        for (int i = 0; i < all.size() - 1; i++) {
            for (int j = 0; j < all.size() - 1 - i; j++) {
                if (all.get(j).time.isBefore(all.get(j + 1).time)) {
                    Activity temp = all.get(j);
                    all.set(j, all.get(j + 1));
                    all.set(j + 1, temp);
                }
            }
        }
        return new ArrayList<>(all.subList(0, Math.min(limit, all.size())));
    }

    // ---------- helpers ----------
    private int countByStatus(LocalDate date, AppointmentStatus status) {
        int count = 0;
        for (Appointment a : appointments.getAppointmentsByDate(date)) {
            if (a.getStatus() == status) count++;
        }
        return count;
    }

    // status == null means "every appointment that is not cancelled"
    private int[] countPerDay(LocalDate firstDay, AppointmentStatus status) {
        int[] counts = new int[7];
        for (int i = 0; i < 7; i++) {
            for (Appointment a : appointments.getAppointmentsByDate(firstDay.plusDays(i))) {
                boolean counted = (status == null)
                        ? a.getStatus() != AppointmentStatus.CANCELLED
                        : a.getStatus() == status;
                if (counted) counts[i]++;
            }
        }
        return counts;
    }

    private String patientName(int patientId) {
        Patient patient = patients.getById(patientId);
        return (patient == null) ? "unknown patient" : patient.getName();
    }

    private String doctorName(int doctorId) {
        Doctor doctor = doctors.getById(doctorId);
        return (doctor == null) ? "unknown doctor" : "Dr. " + doctor.getName();
    }
}