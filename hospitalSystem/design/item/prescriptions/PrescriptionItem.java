package design.item.prescriptions;
import exception.HospitalException;
import exception.ValidationException;
import design.Entity;

public class PrescriptionItem extends Entity {
    private int prescriptionId;
    private int medicationId;
    private String dosage;
    private String frequency;
    private String duration;
    private String instructions;
    private int quantity;
    private int dispensedQuantity;
    private PrescriptionItemStatus status;
    private String rejectionReason;

    // new item
    public PrescriptionItem(int id, int prescriptionId, int medicationId,
                            String dosage, String frequency, String duration,
                            String instructions, int quantity) {
        this(id, prescriptionId, medicationId, dosage, frequency, duration,
            instructions, quantity, 0, PrescriptionItemStatus.PENDING, null);
    }

    // used when loading from the file
    public PrescriptionItem(int id, int prescriptionId, int medicationId,
                            String dosage, String frequency, String duration,
                            String instructions, int quantity,
                            int dispensedQuantity, PrescriptionItemStatus status,
                            String rejectionReason) {
        super(id);
        if (dosage == null || dosage.isBlank() || frequency == null || frequency.isBlank()
                || duration == null || duration.isBlank())
            throw new ValidationException("Dosage, frequency and duration are required");
        if (quantity <= 0) throw new ValidationException("Quantity must be positive");
        if (dispensedQuantity < 0 || dispensedQuantity > quantity)
            throw new ValidationException("Invalid dispensed quantity");
        this.prescriptionId = prescriptionId;
        this.medicationId = medicationId;
        this.dosage = dosage;
        this.frequency = frequency;
        this.duration = duration;
        this.instructions = (instructions == null) ? "" : instructions;
        this.quantity = quantity;
        this.dispensedQuantity = dispensedQuantity;
        this.status = status;
        this.rejectionReason = rejectionReason;
    }

    public int getPrescriptionId() { return prescriptionId; }
    public String getDosage() { return dosage; }
    public String getFrequency() { return frequency; }
    public String getDuration() { return duration; }
    public String getInstructions() { return instructions; }
    public int getMedicationId() { return medicationId; }
    public int getQuantity() { return quantity; }
    public int getDispensedQuantity() { return dispensedQuantity; }
    public int getRemainingQuantity() { return quantity - dispensedQuantity; }
    public PrescriptionItemStatus getStatus() { return status; }
    public String getRejectionReason() { return rejectionReason; }

    public boolean isPending() {
        return status == PrescriptionItemStatus.PENDING
            || status == PrescriptionItemStatus.PARTIALLY_FILLED;
    }

    public void dispense(int qty) {
        if (!isPending()) throw new HospitalException("Item is already closed");
        if (qty <= 0 || qty > getRemainingQuantity())
            throw new ValidationException("Invalid dispense quantity");
        dispensedQuantity += qty;
        status = (dispensedQuantity == quantity)
                ? PrescriptionItemStatus.FILLED
                : PrescriptionItemStatus.PARTIALLY_FILLED;
    }

    /** Refuses whatever hasn't been dispensed yet. */
    public void reject(String reason) {
        if (!isPending()) throw new HospitalException("Item is already closed");
        if (reason == null || reason.isBlank())
            throw new ValidationException("Reason required");
        rejectionReason = reason;
        status = PrescriptionItemStatus.REJECTED;
    }

}