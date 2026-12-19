package design.item.appointments;
import exception.ValidationException;
import design.Entity;
import design.item.appointments.state.*;
import java.time.LocalDate;
import java.time.LocalTime;

public class Appointment extends Entity {
    private int patientId;
    private int doctorId;
    private LocalDate date;
    private LocalTime time;
    private AppointmentState state;

    // used when booking a new appointment
    public Appointment(int id, int patientId, int doctorId,
                       LocalDate date, LocalTime time) {
        this(id, patientId, doctorId, date, time, AppointmentStatus.BOOKED);
    }

    // used when loading a saved appointment from the file
    public Appointment(int id, int patientId, int doctorId,
                       LocalDate date, LocalTime time, AppointmentStatus status) {
        super(id);

        if (patientId <= 0 || doctorId <= 0) {
            throw new ValidationException("Patient and doctor are required");
        }
        if (date == null || time == null) {
            throw new ValidationException("Date and time are required");
        }

        this.patientId = patientId;
        this.doctorId = doctorId;
        this.date = date;
        this.time = time;
        this.state = AppointmentState.fromStatus(status);
    }

    // ---------- getters ----------
    public int getPatientId() { return patientId; }
    public int getDoctorId() { return doctorId; }
    public LocalDate getDate() { return date; }
    public LocalTime getTime() { return time; }
    public AppointmentStatus getStatus() { return state.getStatus(); }

    // still holds a time slot (not cancelled, completed or no-show)
    public boolean isActive() {
        AppointmentStatus s = getStatus();
        return s == AppointmentStatus.BOOKED
            || s == AppointmentStatus.CHECKED_IN
            || s == AppointmentStatus.IN_PROGRESS;
    }

    // ---------- actions (the state decides if they're allowed) ----------
    public void checkIn()    { state.checkIn(this); }
    public void start()      { state.start(this); }
    public void complete()   { state.complete(this); }
    public void cancel()     { state.cancel(this); }
    public void markNoShow() { state.markNoShow(this); }

    public void reschedule(LocalDate newDate, LocalTime newTime) {
        if (newDate == null || newTime == null) {
            throw new ValidationException("Date and time are required");
        }
        state.reschedule(this);   // throws if not allowed
        this.date = newDate;
        this.time = newTime;
    }

    // only the state classes should call this
    public void setState(AppointmentState newState) {
        this.state = newState;
    }
}