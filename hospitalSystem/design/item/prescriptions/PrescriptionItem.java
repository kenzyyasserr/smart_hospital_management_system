package design.item.prescriptions;
import design.item.prescriptions.PrescriptionItemStatus;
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
    private PrescriptionItemStatus status = PrescriptionItemStatus.PENDING;
    private String rejectionReason;

    public PrescriptionItem(int id, int prescriptionId, int medicationId,
                            String dosage, String frequency, String duration,
                            String instructions, int quantity) {
        super(id);
        if (dosage == null || dosage.isBlank() || frequency == null || frequency.isBlank()
                || duration == null || duration.isBlank())
            throw new IllegalArgumentException("Dosage, frequency and duration are required");
        if (quantity <= 0) throw new IllegalArgumentException("Quantity must be positive");
        this.prescriptionId = prescriptionId;
        this.medicationId = medicationId;
        this.dosage = dosage;
        this.frequency = frequency;
        this.duration = duration;
        this.instructions = instructions;
        this.quantity = quantity;
    }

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
        if (!isPending()) throw new IllegalStateException("Item is already closed");
        if (qty <= 0 || qty > getRemainingQuantity())
            throw new IllegalArgumentException("Invalid dispense quantity");
        dispensedQuantity += qty;
        status = (dispensedQuantity == quantity)
                ? PrescriptionItemStatus.FILLED
                : PrescriptionItemStatus.PARTIALLY_FILLED;
    }

    /** Refuses whatever hasn't been dispensed yet. */
    public void reject(String reason) {
        if (!isPending()) throw new IllegalStateException("Item is already closed");
        if (reason == null || reason.isBlank())
            throw new IllegalArgumentException("Reason required");
        rejectionReason = reason;
        status = PrescriptionItemStatus.REJECTED;
    }

    @Override
    public String toCsv() {
        return id + "," + prescriptionId + "," + medicationId + "," + dosage + ","
             + frequency + "," + duration + "," + instructions + "," + quantity + ","
             + dispensedQuantity + "," + status + "," + (rejectionReason == null ? "" : rejectionReason);
    }
}