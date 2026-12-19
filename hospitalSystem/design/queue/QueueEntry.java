package design.queue;
import exception.HospitalException;
import exception.ValidationException;
import design.Entity;
import java.time.LocalDateTime;

public class QueueEntry extends Entity {
    private int patientId;
    private int doctorId;
    private int appointmentId;
    private int token;
    private boolean priority;
    private LocalDateTime checkInTime;
    private QueueStatus status;

    // used at check-in
    public QueueEntry(int id, int patientId, int doctorId, int appointmentId,
                      int token, boolean priority, LocalDateTime checkInTime) {
        this(id, patientId, doctorId, appointmentId, token, priority,
                checkInTime, QueueStatus.WAITING);
    }

    // used when loading from the file
    public QueueEntry(int id, int patientId, int doctorId, int appointmentId,
                      int token, boolean priority, LocalDateTime checkInTime,
                      QueueStatus status) {
        super(id);
        if (patientId <= 0 || doctorId <= 0 || appointmentId <= 0) {
            throw new ValidationException("Patient, doctor and appointment are required");
        }
        if (token <= 0) throw new ValidationException("Invalid token");
        if (checkInTime == null) throw new ValidationException("Check-in time is required");

        this.patientId = patientId;
        this.doctorId = doctorId;
        this.appointmentId = appointmentId;
        this.token = token;
        this.priority = priority;
        this.checkInTime = checkInTime;
        this.status = status;
    }

    public int getPatientId() { return patientId; }
    public int getDoctorId() { return doctorId; }
    public int getAppointmentId() { return appointmentId; }
    public int getToken() { return token; }
    public boolean isPriority() { return priority; }
    public LocalDateTime getCheckInTime() { return checkInTime; }
    public QueueStatus getStatus() { return status; }

    public String getTokenLabel() {
        return String.format("Q-%03d", token);
    }

    // ---------- status changes ----------
    public void call()                { require(QueueStatus.WAITING, "called");  status = QueueStatus.CALLED; }
    public void startConsultation()   { require(QueueStatus.CALLED, "taken in"); status = QueueStatus.IN_CONSULTATION; }
    public void complete()            { require(QueueStatus.IN_CONSULTATION, "completed"); status = QueueStatus.DONE; }
    public void markNoResponse()      { require(QueueStatus.CALLED, "marked as not responding"); status = QueueStatus.NO_RESPONSE; }

    public void cancel() {
        if (status != QueueStatus.WAITING && status != QueueStatus.CALLED) {
            throw new HospitalException("A patient who is " + status + " cannot be cancelled");
        }
        status = QueueStatus.CANCELLED;
    }

    private void require(QueueStatus expected, String action) {
        if (status != expected) {
            throw new HospitalException("A patient who is " + status + " cannot be " + action);
        }
    }
}