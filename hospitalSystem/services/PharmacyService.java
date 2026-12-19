package services;
import exception.HospitalException;
import exception.ValidationException;

import design.item.billing.*;
import design.item.prescriptions.*;
import managers.*;
import java.util.ArrayList;
import java.util.List;

public class PharmacyService {
    private final PrescriptionManager prescriptions = PrescriptionManager.getInstance();
    private final MedicationManager medications = MedicationManager.getInstance();
    private final InvoiceManager invoices = InvoiceManager.getInstance();

    // one line of "give this much of this item"
    public static class DispenseRequest {
        public final int itemId;
        public final int quantity;

        public DispenseRequest(int itemId, int quantity) {
            this.itemId = itemId;
            this.quantity = quantity;
        }
    }

    // "view pending prescriptions"
    public List<Prescription> getPendingPrescriptions() {
        return prescriptions.getPendingPrescriptions();
    }

    // "check medication availability"
    public boolean isAvailable(PrescriptionItem item) {
        Medication medication = medications.getById(item.getMedicationId());
        return medication != null && medication.hasStock(item.getRemainingQuantity());
    }

    // "dispense medication", "update inventory", "support partial fulfillment",
    // "prevent dispensing more than available stock"
    public Invoice dispense(int prescriptionId, List<DispenseRequest> requests) {
        Prescription prescription = getPrescription(prescriptionId);
        if (requests == null || requests.isEmpty())
            throw new ValidationException("Nothing to dispense");

        // 1. check everything first, so a mistake in line 3 doesn't leave lines 1 and 2 half done
        for (DispenseRequest r : requests) {
            PrescriptionItem item = findItem(prescription, r.itemId);
            Medication medication = medications.getById(item.getMedicationId());

            if (!item.isPending()) throw new HospitalException("An item is already closed");
            if (r.quantity <= 0 || r.quantity > item.getRemainingQuantity())
                throw new ValidationException("Invalid quantity for " + medication.getName());
            if (!medication.hasStock(r.quantity))
                throw new HospitalException("Not enough stock of " + medication.getName());
        }

        // 2. do it, and write the invoice lines as we go
        InvoiceBuilder builder = new InvoiceBuilder(invoices.nextId(), invoices.nextItemId(),
                prescription.getPatientId(), prescription.getConsultationId(), InvoiceType.PHARMACY);

        for (DispenseRequest r : requests) {
            PrescriptionItem item = findItem(prescription, r.itemId);
            Medication medication = medications.getById(item.getMedicationId());

            item.dispense(r.quantity);
            medication.removeStock(r.quantity);
            builder.addMedication(medication.getName(), r.quantity, medication.getUnitPrice());
        }

        // 3. save
        prescriptions.save();
        medications.save();
        Invoice invoice = builder.build();
        invoices.addInvoice(invoice);
        return invoice;
    }

    // "support rejection when appropriate"
    public void reject(int prescriptionId, int itemId, String reason) {
        PrescriptionItem item = findItem(getPrescription(prescriptionId), itemId);
        item.reject(reason);
        prescriptions.save();
    }

    // ---------- inventory ----------
    public Medication addMedication(String name, String strength, String form,
                                    double unitPrice, int stock, int reorderLevel) {
        Medication medication = new Medication(medications.nextId(), name, strength, form,
                unitPrice, stock, reorderLevel);
        medications.addMedication(medication);
        return medication;
    }

    public void restock(int medicationId, int quantity) {
        Medication medication = medications.getById(medicationId);
        if (medication == null) throw new HospitalException("Medication not found");
        medication.restock(quantity);
        medications.save();
    }

    public List<Medication> getLowStockMedications() {
        List<Medication> result = new ArrayList<>();
        for (Medication m : medications.getAll()) {
            if (m.isLowStock()) result.add(m);
        }
        return result;
    }

    public List<Medication> searchMedication(String text) {
        List<Medication> result = new ArrayList<>();
        for (Medication m : medications.getAll()) {
            if (m.getName().toLowerCase().contains(text.trim().toLowerCase())) result.add(m);
        }
        return result;
    }
    public Medication getMedication(int id) {
        return medications.getById(id);   // null if it doesn't exist
    }

    // ---------- helpers ----------
    private Prescription getPrescription(int id) {
        Prescription prescription = prescriptions.getById(id);
        if (prescription == null) throw new HospitalException("Prescription not found");
        return prescription;
    }

    private PrescriptionItem findItem(Prescription prescription, int itemId) {
        for (PrescriptionItem item : prescription.getItems()) {
            if (item.getId() == itemId) return item;
        }
        throw new HospitalException("Item not found in this prescription");
    }
}