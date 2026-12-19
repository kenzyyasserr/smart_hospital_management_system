package design.item.consultations;
import exception.HospitalException;
import exception.ValidationException;
import design.Entity;
import java.time.LocalDateTime;

public class MedicalTestRequest extends Entity {
    private int consultationId;
    private String testName;
    private String instructions;
    private LocalDateTime requestedAt;
    private MedicalTestStatus status;

    // used when a doctor requests a new test
    public MedicalTestRequest(int id, int consultationId, String testName,
                              String instructions, LocalDateTime requestedAt) {
        this(id, consultationId, testName, instructions, requestedAt,
                MedicalTestStatus.REQUESTED);
    }

    // used when loading a saved request from the file
    public MedicalTestRequest(int id, int consultationId, String testName,
                              String instructions, LocalDateTime requestedAt,
                              MedicalTestStatus status) {
        super(id);

        if (consultationId <= 0) {
            throw new ValidationException("Consultation is required");
        }
        if (testName == null || testName.isBlank()) {
            throw new ValidationException("Test name is required");
        }
        if (requestedAt == null) {
            throw new ValidationException("Date is required");
        }

        this.consultationId = consultationId;
        this.testName = testName.trim();
        this.instructions = (instructions == null) ? "" : instructions.trim();
        this.requestedAt = requestedAt;
        this.status = status;
    }

    public int getConsultationId() { return consultationId; }
    public String getTestName() { return testName; }
    public String getInstructions() { return instructions; }
    public LocalDateTime getRequestedAt() { return requestedAt; }
    public MedicalTestStatus getStatus() { return status; }

    public void cancel() {
        if (status == MedicalTestStatus.CANCELLED) {
            throw new HospitalException("Test is already cancelled");
        }
        status = MedicalTestStatus.CANCELLED;
    }
}
