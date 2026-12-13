package services;
import design.item.prescriptions.*;
import managers.MedicationManager;
import managers.PrescriptionManager;
import java.util.List;

public class PharmacyService {
    private final MedicationManager medicationManager = MedicationManager.getInstance();
    private final PrescriptionManager prescriptionManager = PrescriptionManager.getInstance();

    public List<Prescription> getPendingPrescriptions() {
        return prescriptionManager.getPendingPrescriptions();
    }

    public boolean isAvailable(int medicationId, int quantity) {
        Medication medication = medicationManager.getMedicationById(medicationId);
        return medication != null && medication.hasStock(quantity);
    }

    public void dispense(PrescriptionItem item, int quantity) {
        Medication medication = medicationManager.getMedicationById(item.getMedicationId());
        if (medication == null) {
            throw new IllegalArgumentException("Unknown medication");
        }
        if (!item.isPending() || quantity <= 0 || quantity > item.getRemainingQuantity()) {
            throw new IllegalArgumentException("Invalid dispense request");
        }

        medication.removeStock(quantity);  
        item.dispense(quantity);          

        // save medications and prescriptions to CSV here once file handlers exist
    }

    public void reject(PrescriptionItem item, String reason) {
        item.reject(reason);
        // save prescriptions to CSV here once file handlers exist
    }
}