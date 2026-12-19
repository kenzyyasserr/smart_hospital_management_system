package managers;
import exception.HospitalException;
import exception.ValidationException;

import design.item.prescriptions.*;
import fileHandling.PrescriptionFileHandler;
import java.util.ArrayList;
import java.util.List;

public class PrescriptionManager extends EntityManager<Prescription>{
    private static PrescriptionManager instance;
    private final PrescriptionFileHandler fileHandler = new PrescriptionFileHandler();

    private PrescriptionManager() {
        items.addAll(fileHandler.loadPrescriptions());
    }

    public static PrescriptionManager getInstance() {
        if (instance == null) instance = new PrescriptionManager();
        return instance;
    }

    // items have their own ids too
    public int nextItemId() {
        int max = 0;
        for (Prescription p : items) {
            for (PrescriptionItem item : p.getItems()) {
                if (item.getId() > max) max = item.getId();
            }
        }
        return max + 1;
    }

    public void addPrescription(Prescription prescription) {
        if (prescription == null) throw new ValidationException("Prescription required");
        if (getById(prescription.getId()) != null)
            throw new HospitalException("Prescription ID already exists");
        addAndSave(prescription);
    }

    public List<Prescription> getPendingPrescriptions() {
        List<Prescription> pending = new ArrayList<>();
        for (Prescription prescription : items) {
            if (prescription.isPending()) pending.add(prescription);
        }
        return pending;
    }

    public List<Prescription> getPrescriptionsByPatient(int patientId) {
        List<Prescription> result = new ArrayList<>();
        for (Prescription prescription : items) {
            if (prescription.getPatientId() == patientId) result.add(prescription);
        }
        return result;
    }

    public List<Prescription> getPrescriptionsByConsultation(int consultationId) {
        List<Prescription> result = new ArrayList<>();
        for (Prescription prescription : items) {
            if (prescription.getConsultationId() == consultationId) result.add(prescription);
        }
        return result;
    }

    // call after adding items, dispensing, rejecting...
    @Override
    public void save() {
        fileHandler.savePrescriptions(items);
    }
}