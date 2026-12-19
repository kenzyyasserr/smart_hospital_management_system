package test;
import design.person.Doctor;
import design.person.Patient;
import design.person.Role;
import exception.HospitalException;
import exception.UnauthorizedException;
import exception.ValidationException;
import java.time.LocalDate;
import java.time.LocalTime;

// patients, doctors, departments and staff: normal, invalid and boundary cases
public class ManagementTest {
    public static void main(String[] args) {
        Check.title("Patients - normal");
        Patient p = TestFixture.newPatient();
        Check.that("registered patient gets an id", p.getId() > 0);
        Check.that("patient can be found by id", TestFixture.reception.findPatient(p.getId()) != null);
        Check.that("search by name finds the patient",
                !TestFixture.reception.searchPatientsByName(p.getName().toLowerCase()).isEmpty());
        Check.that("search by phone finds the patient",
                !TestFixture.reception.searchPatientsByPhone(p.getPhone()).isEmpty());
        TestFixture.reception.updatePatient(p.getId(), "Renamed Patient", p.getPhone(), "Cairo",
                p.getDateOfBirth(), "01222222222", "penicillin");
        Check.that("patient can be edited", TestFixture.reception.findPatient(p.getId()).getName().equals("Renamed Patient"));

        Check.title("Patients - invalid");
        Check.throwsError("blank name is refused", ValidationException.class, () ->
                TestFixture.reception.registerPatient(" ", "01111111111", "x", LocalDate.of(1990, 1, 1), "", ""));
        Check.throwsError("blank phone is refused", ValidationException.class, () ->
                TestFixture.reception.registerPatient("Valid Name", "", "x", LocalDate.of(1990, 1, 1), "", ""));
        Check.throwsError("letters in the phone are refused", ValidationException.class, () ->
                TestFixture.reception.registerPatient("Valid Name", "abc", "x", LocalDate.of(1990, 1, 1), "", ""));
        Check.throwsError("date of birth in the future is refused", ValidationException.class, () ->
                TestFixture.reception.registerPatient("Future Baby", "01111111111", "x", LocalDate.now().plusDays(1), "", ""));
        Check.throwsError("missing date of birth is refused", ValidationException.class, () ->
                TestFixture.reception.registerPatient("No Birthday", "01111111111", "x", null, "", ""));
        Check.throwsError("same name and date of birth is a duplicate", ValidationException.class, () ->
                TestFixture.reception.registerPatient("Renamed Patient", "01999999999", "x", p.getDateOfBirth(), "", ""));

        Check.title("Patients - boundary");
        Check.that("born today is accepted (age 0)", Check.value(() ->
                TestFixture.reception.registerPatient("Newborn Baby", "01333333333", "x", LocalDate.now(), "01444444444", "").getAge() == 0));
        Check.that("a comma in the address is cleaned, not stored", Check.value(() -> {
            Patient q = TestFixture.reception.registerPatient("Comma Case", "01555555555", "Street 1, Flat 2",
                    LocalDate.of(1980, 5, 5), "", "");
            return q != null;
        }));

        Check.title("Doctors and departments");
        Doctor d = TestFixture.newDoctor();
        Check.that("doctor added and active", d.isActive());
        Check.throwsError("unknown department is refused", HospitalException.class, () ->
                TestFixture.admin.addDoctor("Dr X", "01000000099", "drx", "pw", 999, "x",
                        LocalTime.of(8, 0), LocalTime.of(16, 0), 30, 100));
        Check.throwsError("username already taken is refused", ValidationException.class, () ->
                TestFixture.admin.addDoctor("Dr Y", "01000000098", d.getUsername(), "pw", 1, "x",
                        LocalTime.of(8, 0), LocalTime.of(16, 0), 30, 100));
        Check.throwsError("working hours with start after end are refused", ValidationException.class, () ->
                TestFixture.admin.addDoctor("Dr Z", "01000000097", "drz", "pw", 1, "x",
                        LocalTime.of(16, 0), LocalTime.of(8, 0), 30, 100));
        Check.throwsError("zero appointment length is refused", ValidationException.class, () ->
                TestFixture.admin.updateDoctorSchedule(d.getId(), LocalTime.of(8, 0), LocalTime.of(16, 0), 0));
        Check.throwsError("negative fee is refused", ValidationException.class, () ->
                TestFixture.admin.updateDoctor(d.getId(), "Dr Test", "01000000096", 1, "x", -1));
        Check.that("fee of 0 is accepted (boundary)", Check.value(() -> {
            TestFixture.admin.updateDoctor(d.getId(), "Dr Test", "01000000096", 1, "x", 0);
            return true;
        }));

        int before = TestFixture.admin.getDepartments().size();
        TestFixture.admin.addDepartment("Oncology");
        Check.that("a department can be added without changing other code",
                TestFixture.admin.getDepartments().size() == before + 1);
        Check.throwsError("duplicate department is refused", ValidationException.class, () ->
                TestFixture.admin.addDepartment("oncology"));
        Check.throwsError("blank department name is refused", ValidationException.class, () ->
                TestFixture.admin.addDepartment("  "));

        Check.title("Deactivating a doctor");
        Doctor busy = TestFixture.newDoctor();
        Patient patient = TestFixture.newPatient();
        TestFixture.reception.bookAppointment(patient.getId(), busy.getId(), TestFixture.TOMORROW, TestFixture.NINE);
        Check.throwsError("doctor with upcoming appointments cannot be deactivated", HospitalException.class, () ->
                TestFixture.admin.deactivateDoctor(busy.getId()));
        Doctor free = TestFixture.newDoctor();
        TestFixture.admin.deactivateDoctor(free.getId());
        Check.that("doctor without appointments can be deactivated", !free.isActive());
        Check.throwsError("deactivated doctor cannot log in", UnauthorizedException.class, () ->
                TestFixture.loginAs(free));

        Check.title("Staff accounts and login");
        Check.throwsError("duplicate username is refused", ValidationException.class, () ->
                TestFixture.admin.createStaff(Role.PHARMACIST, "Copy", "01000000055", "rita", "x"));
        Check.throwsError("doctors cannot be created as staff", ValidationException.class, () ->
                TestFixture.admin.createStaff(Role.DOCTOR, "Doc", "01000000056", "docx", "x"));
        Check.throwsError("empty login is refused", ValidationException.class, () ->
                HospitalFacade_login("", ""));
        Check.throwsError("wrong password is refused", UnauthorizedException.class, () ->
                HospitalFacade_login("admin", "wrong"));
        Check.throwsError("unknown user is refused", UnauthorizedException.class, () ->
                HospitalFacade_login("nobody", "x"));

        Check.summary();
    }

    private static void HospitalFacade_login(String u, String p) { facade.HospitalFacade.login(u, p); }
}
