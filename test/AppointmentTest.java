package test;
import design.item.appointments.Appointment;
import design.item.appointments.AppointmentStatus;
import design.person.Doctor;
import design.person.Patient;
import exception.HospitalException;
import facade.AppointmentRow;
import java.time.LocalDate;
import java.time.LocalTime;

// booking, rescheduling, cancelling, check-in and the status rules
public class AppointmentTest {
    public static void main(String[] args) {
        Doctor doctor = TestFixture.newDoctor();
        Patient patient = TestFixture.newPatient();
        LocalDate day = TestFixture.TOMORROW;

        Check.title("Booking - normal");
        Appointment a = TestFixture.reception.bookAppointment(patient.getId(), doctor.getId(), day, TestFixture.NINE);
        Check.that("new appointment is BOOKED", a.getStatus() == AppointmentStatus.BOOKED);
        Check.that("the slot is no longer available",
                !TestFixture.reception.getAvailableSlots(doctor.getId(), day).contains(TestFixture.NINE));
        Check.that("the slot shows as occupied", TestFixture.reception.getOccupiedSlots(doctor.getId(), day).size() == 1);
        Check.that("day schedule contains the appointment", Check.value(() -> {
            for (AppointmentRow r : TestFixture.reception.getDoctorRows(doctor.getId(), day)) {
                if (r.appointmentId == a.getId()) return true;
            }
            return false;
        }));

        Check.title("Booking - invalid");
        Check.throwsError("double booking the same slot is refused", HospitalException.class, () ->
                TestFixture.reception.bookAppointment(patient.getId(), doctor.getId(), day, TestFixture.NINE));
        Check.throwsError("nonexistent patient is refused", HospitalException.class, () ->
                TestFixture.reception.bookAppointment(99999, doctor.getId(), day, LocalTime.of(10, 0)));
        Check.throwsError("nonexistent doctor is refused", HospitalException.class, () ->
                TestFixture.reception.bookAppointment(patient.getId(), 99999, day, LocalTime.of(10, 0)));
        Check.throwsError("before working hours (07:30) is refused", HospitalException.class, () ->
                TestFixture.reception.bookAppointment(patient.getId(), doctor.getId(), day, LocalTime.of(7, 30)));
        Check.throwsError("after working hours (17:00) is refused", HospitalException.class, () ->
                TestFixture.reception.bookAppointment(patient.getId(), doctor.getId(), day, LocalTime.of(17, 0)));
        Check.throwsError("a time that is not a slot start (09:10) is refused", HospitalException.class, () ->
                TestFixture.reception.bookAppointment(patient.getId(), doctor.getId(), day, LocalTime.of(9, 10)));
        Check.throwsError("a date in the past is refused", HospitalException.class, () ->
                TestFixture.reception.bookAppointment(patient.getId(), doctor.getId(), LocalDate.now().minusDays(1), TestFixture.NINE));

        Doctor inactive = TestFixture.newDoctor();
        TestFixture.admin.deactivateDoctor(inactive.getId());
        Check.throwsError("inactive doctor is refused", HospitalException.class, () ->
                TestFixture.reception.bookAppointment(patient.getId(), inactive.getId(), day, TestFixture.NINE));

        Check.title("Booking - boundary");
        Check.that("first slot of the day (08:00) is accepted", Check.value(() ->
                TestFixture.reception.bookAppointment(patient.getId(), doctor.getId(), day, LocalTime.of(8, 0)) != null));
        Check.that("last slot of the day (15:30) is accepted", Check.value(() ->
                TestFixture.reception.bookAppointment(patient.getId(), doctor.getId(), day, LocalTime.of(15, 30)) != null));
        Check.throwsError("a slot that ends after closing time (16:00) is refused", HospitalException.class, () ->
                TestFixture.reception.bookAppointment(patient.getId(), doctor.getId(), day, LocalTime.of(16, 0)));

        Check.title("Booking by department");
        Check.that("booking by department finds a free doctor", Check.value(() ->
                TestFixture.reception.bookByDepartment(patient.getId(), 1, day.plusDays(1), LocalTime.of(11, 0)) != null));
        Check.throwsError("unknown department is refused", HospitalException.class, () ->
                TestFixture.reception.bookByDepartment(patient.getId(), 999, day, TestFixture.NINE));

        Check.title("Reschedule and cancel");
        TestFixture.reception.rescheduleAppointment(a.getId(), day, LocalTime.of(10, 30));
        Check.that("reschedule moves the appointment", a.getTime().equals(LocalTime.of(10, 30)));
        Check.that("old slot is free again",
                TestFixture.reception.getAvailableSlots(doctor.getId(), day).contains(TestFixture.NINE));
        Check.throwsError("reschedule outside working hours is refused", HospitalException.class, () ->
                TestFixture.reception.rescheduleAppointment(a.getId(), day, LocalTime.of(20, 0)));
        TestFixture.reception.cancelAppointment(a.getId());
        Check.that("cancelled appointment has status CANCELLED", a.getStatus() == AppointmentStatus.CANCELLED);
        Check.that("cancelled slot can be booked again", Check.value(() ->
                TestFixture.reception.bookAppointment(patient.getId(), doctor.getId(), day, LocalTime.of(10, 30)) != null));
        Check.throwsError("cancelling twice is refused", HospitalException.class, () ->
                TestFixture.reception.cancelAppointment(a.getId()));
        Check.throwsError("rescheduling a cancelled appointment is refused", HospitalException.class, () ->
                TestFixture.reception.rescheduleAppointment(a.getId(), day, LocalTime.of(12, 0)));
        Check.throwsError("unknown appointment id is refused", HospitalException.class, () ->
                TestFixture.reception.cancelAppointment(99999));

        Check.title("Check-in and status transitions");
        Appointment future = TestFixture.reception.bookAppointment(patient.getId(), doctor.getId(), day, LocalTime.of(14, 0));
        Check.throwsError("only today's appointments can be checked in", HospitalException.class, () ->
                TestFixture.reception.checkIn(future.getId(), false));

        Patient p2 = TestFixture.newPatient();
        Doctor d2 = TestFixture.newDoctor();
        Appointment today = TestFixture.todayAppointment(p2.getId(), d2.getId());
        TestFixture.reception.checkIn(today.getId(), false);
        Check.that("check-in moves the appointment to CHECKED_IN", today.getStatus() == AppointmentStatus.CHECKED_IN);
        Check.throwsError("checking in twice is refused", HospitalException.class, () ->
                TestFixture.reception.checkIn(today.getId(), false));
        Check.throwsError("consultation cannot start before the patient is called", HospitalException.class, () ->
                TestFixture.loginAs(d2).startConsultation(today.getId()));
        TestFixture.loginAs(d2).callNext(d2.getId());
        TestFixture.loginAs(d2).startConsultation(today.getId());
        Check.that("starting moves it to IN_PROGRESS", today.getStatus() == AppointmentStatus.IN_PROGRESS);
        Check.throwsError("an appointment in progress cannot be cancelled", HospitalException.class, () ->
                TestFixture.reception.cancelAppointment(today.getId()));

        Check.title("Completed appointments");
        Patient p3 = TestFixture.newPatient();
        Doctor d3 = TestFixture.newDoctor();
        Appointment done = TestFixture.todayAppointment(p3.getId(), d3.getId());
        TestFixture.reception.checkIn(done.getId(), false);
        TestFixture.loginAs(d3).callNext(d3.getId());
        design.item.consultations.Consultation c = TestFixture.loginAs(d3).startConsultation(done.getId());
        TestFixture.loginAs(d3).completeVisit(c.getId(), "headache", null, "migraine", "", null);
        Check.that("finished visit completes the appointment", done.getStatus() == AppointmentStatus.COMPLETED);
        Check.throwsError("cancelling a completed appointment is refused", HospitalException.class, () ->
                TestFixture.reception.cancelAppointment(done.getId()));
        Check.throwsError("no-show on a completed appointment is refused", HospitalException.class, () ->
                TestFixture.reception.markNoShow(done.getId()));

        Check.title("Queue rules");
        Doctor qd = TestFixture.newDoctor();
        Patient q1 = TestFixture.newPatient(), q2 = TestFixture.newPatient();
        Appointment a1 = TestFixture.todayAppointment(q1.getId(), qd.getId());
        Appointment a2 = TestFixture.todayAppointment(q2.getId(), qd.getId());
        TestFixture.reception.checkIn(a1.getId(), false);
        TestFixture.reception.checkIn(a2.getId(), true);
        Check.that("a priority patient is called first", TestFixture.loginAs(qd).callNext(qd.getId()).getAppointmentId() == a2.getId());
        Check.that("then the normal patient", TestFixture.loginAs(qd).callNext(qd.getId()).getAppointmentId() == a1.getId());
        Check.throwsError("calling when nobody waits is refused", HospitalException.class, () ->
                TestFixture.loginAs(qd).callNext(qd.getId()));
        TestFixture.reception.markNoResponse(
                TestFixture.reception.getQueueBoard().rows.stream().filter(r -> r.token != null && r.patientName.equals(q1.getName()))
                        .findFirst().get().entryId);
        Check.that("a patient who does not respond becomes NO_SHOW", a1.getStatus() == AppointmentStatus.NO_SHOW);

        Check.summary();
    }
}
