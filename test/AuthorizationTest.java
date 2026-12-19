package test;
import design.person.Doctor;
import design.person.Patient;
import design.person.Role;
import exception.UnauthorizedException;
import facade.HospitalFacade;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;

// every role may only do what the specification gives it
public class AuthorizationTest {
    public static void main(String[] args) {
        Doctor doctor = TestFixture.newDoctor();
        HospitalFacade doctorF = TestFixture.loginAs(doctor);
        Patient patient = TestFixture.newPatient();
        HospitalFacade rec = TestFixture.reception, pha = TestFixture.pharmacist,
                acc = TestFixture.accountant, adm = TestFixture.admin;

        Check.title("Receptionist");
        Check.throwsError("receptionist cannot add a doctor", UnauthorizedException.class, () ->
                rec.addDoctor("D", "01000000001", "dd", "pw", 1, "x", LocalTime.of(8, 0), LocalTime.of(9, 0), 30, 1));
        Check.throwsError("receptionist cannot see the dashboard", UnauthorizedException.class, rec::getDashboard);
        Check.throwsError("receptionist cannot create staff", UnauthorizedException.class, () ->
                rec.createStaff(Role.PHARMACIST, "x", "01000000001", "xx", "pw"));
        Check.throwsError("receptionist cannot dispense", UnauthorizedException.class, () ->
                pha_dispense(rec));
        Check.throwsError("receptionist cannot record payments", UnauthorizedException.class, () ->
                rec.recordPayment(1, 10, "cash"));
        Check.throwsError("receptionist cannot open a medical file", UnauthorizedException.class, () ->
                rec.getPatientFile(patient.getId()));
        Check.that("receptionist can book", Check.value(() ->
                rec.bookAppointment(patient.getId(), doctor.getId(), TestFixture.TOMORROW, TestFixture.NINE) != null));

        Check.title("Doctor");
        Check.throwsError("doctor cannot register patients", UnauthorizedException.class, () ->
                doctorF.registerPatient("Name", "01000000001", "x", LocalDate.of(1990, 1, 1), "", ""));
        Check.throwsError("doctor cannot book appointments", UnauthorizedException.class, () ->
                doctorF.bookAppointment(patient.getId(), doctor.getId(), TestFixture.TOMORROW, LocalTime.of(10, 0)));
        Check.throwsError("doctor cannot restock medication", UnauthorizedException.class, () -> doctorF.restock(1, 5));
        Check.throwsError("doctor cannot create invoices", UnauthorizedException.class, () ->
                doctorF.createConsultationInvoice(1, 0));
        Check.that("doctor can open a medical file", Check.value(() -> doctorF.getPatientFile(patient.getId()) != null));

        Check.title("Pharmacist");
        Check.throwsError("pharmacist cannot check patients in", UnauthorizedException.class, () -> pha.checkIn(1, false));
        Check.throwsError("pharmacist cannot complete a visit", UnauthorizedException.class, () ->
                pha.completeVisit(1, "a", null, "b", "", new ArrayList<>()));
        Check.throwsError("pharmacist cannot see invoices", UnauthorizedException.class, () -> pha.getInvoicesByPatient(1));
        Check.that("pharmacist can add medication", Check.value(() ->
                pha.addMedication("AuthMed", "1mg", "pill", 1, 5, 1) != null));

        Check.title("Accountant (billing proxy)");
        Check.throwsError("accountant cannot register patients", UnauthorizedException.class, () ->
                acc.registerPatient("Name", "01000000001", "x", LocalDate.of(1990, 1, 1), "", ""));
        Check.throwsError("accountant cannot call the next patient", UnauthorizedException.class, () -> acc.callNext(1));
        Check.throwsError("accountant cannot add medication", UnauthorizedException.class, () ->
                acc.addMedication("x", "1", "p", 1, 1, 1));
        Check.that("accountant can read unpaid invoices", Check.value(() -> acc.getUnpaidInvoices() != null));
        Check.throwsError("administrator cannot create invoices (accountant only)", UnauthorizedException.class, () ->
                adm.createConsultationInvoice(1, 0));
        Check.throwsError("administrator cannot record payments", UnauthorizedException.class, () ->
                adm.recordPayment(1, 10, "cash"));
        Check.that("administrator can read billing balances (the proxy lets the call through)", Check.value(() -> {
            try { adm.getBalance(99999); }
            catch (UnauthorizedException e) { return false; }      // blocked by the proxy
            catch (exception.HospitalException e) { return true; } // allowed, the invoice just does not exist
            return true;
        }));

        Check.title("Administrator");
        Check.that("administrator can open the dashboard", Check.value(() -> adm.getDashboard() != null));
        Check.throwsError("administrator cannot dispense", UnauthorizedException.class, () -> pha_dispense(adm));
        Check.throwsError("administrator cannot register patients", UnauthorizedException.class, () ->
                adm.registerPatient("Name", "01000000001", "x", LocalDate.of(1990, 1, 1), "", ""));

        Check.title("Design: the GUI cannot skip the checks");
        Check.that("the facade keeps every service private", Check.value(() -> {
            for (Field f : HospitalFacade.class.getDeclaredFields()) {
                if (Modifier.isPublic(f.getModifiers())) return false;
            }
            return true;
        }));
        Check.that("can() reports the user's role", rec.can(Role.RECEPTIONIST) && !rec.can(Role.DOCTOR));
        Check.that("no roles means no access", !rec.can());

        Check.summary();
    }

    private static void pha_dispense(HospitalFacade f) {
        f.dispense(1, new ArrayList<>());
    }
}
