package test;
import design.item.appointments.Appointment;
import design.person.Role;
import design.person.Doctor;
import design.person.Patient;
import facade.HospitalFacade;
import facade.PrescriptionLine;
import managers.AppointmentManager;
import design.item.consultations.Consultation;
import design.item.consultations.VitalSigns;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

// shared set-up: one user of every role, a doctor, a patient and helpers for common flows
public class TestFixture {
    static final HospitalFacade admin = HospitalFacade.login("admin", "admin123");
    static HospitalFacade reception, pharmacist, accountant;
    static final LocalDate TOMORROW = LocalDate.now().plusDays(1);
    static final LocalTime NINE = LocalTime.of(9, 0);
    private static int counter = 0;

    static {
        admin.createStaff(Role.RECEPTIONIST, "Rita Reception", "01000000001", "rita", "pass1");
        admin.createStaff(Role.PHARMACIST, "Pam Pharmacist", "01000000002", "pam", "pass2");
        admin.createStaff(Role.ACCOUNTANT, "Adam Accountant", "01000000003", "adam", "pass3");
        reception = HospitalFacade.login("rita", "pass1");
        pharmacist = HospitalFacade.login("pam", "pass2");
        accountant = HospitalFacade.login("adam", "pass3");
    }

    static int next() { return ++counter; }

    // a new doctor in department 1, working 08:00-16:00, 30-minute slots, fee 500
    static Doctor newDoctor() {
        int n = next();
        return admin.addDoctor("Dr Test " + n, "0100000" + String.format("%04d", n), "doc" + n, "pw" + n,
                1, "General", LocalTime.of(8, 0), LocalTime.of(16, 0), 30, 500);
    }

    static HospitalFacade loginAs(Doctor doctor) {
        return HospitalFacade.login(doctor.getUsername(), "pw" + doctor.getUsername().substring(3));
    }

    // an appointment for TODAY (made directly, so the test does not depend on the time of day)
    static Appointment todayAppointment(int patientId, int doctorId) {
        AppointmentManager m = AppointmentManager.getInstance();
        Appointment a = new Appointment(m.nextId(), patientId, doctorId, LocalDate.now(), LocalTime.of(8, 0));
        m.addAppointment(a);
        return a;
    }

    // check in -> call -> start -> complete; returns the finished consultation
    static Consultation finishedConsultation(Patient patient, Doctor doctor, List<PrescriptionLine> lines) {
        HospitalFacade doctorFacade = loginAs(doctor);
        Appointment a = todayAppointment(patient.getId(), doctor.getId());
        reception.checkIn(a.getId(), false);
        doctorFacade.callNext(doctor.getId());
        Consultation c = doctorFacade.startConsultation(a.getId());
        doctorFacade.completeVisit(c.getId(), "cough", new VitalSigns(36.8, 75, 16, 120, 80),
                "flu", "rest", lines);
        return c;
    }

    static Patient newPatient() {
        int n = next();
        return reception.registerPatient("Patient " + n, "0111000" + String.format("%04d", n),
                "Alexandria", LocalDate.of(1990, 1, 1).plusDays(n), "0122000" + String.format("%04d", n), "none");
    }

}
