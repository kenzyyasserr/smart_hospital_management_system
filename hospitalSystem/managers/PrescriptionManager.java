package managers;

import design.item.prescriptions.*;
import fileHandling.PrescriptionFileHandler;
import java.util.ArrayList;
import java.util.List;

public class PrescriptionManager {
    private static PrescriptionManager instance;
    private final PrescriptionFileHandler fileHandler = new PrescriptionFileHandler();
    private final List<Prescription> prescriptions = new ArrayList<>();

    private PrescriptionManager() {
        prescriptions.addAll(fileHandler.loadPrescriptions());
    }

    public static PrescriptionManager getInstance() {
        if (instance == null) instance = new PrescriptionManager();
        return instance;
    }

    public int nextId() {
        int max = 0;
        for (Prescription p : prescriptions) {
            if (p.getId() > max) max = p.getId();
        }
        return max + 1;
    }

    // items have their own ids too
    public int nextItemId() {
        int max = 0;
        for (Prescription p : prescriptions) {
            for (PrescriptionItem item : p.getItems()) {
                if (item.getId() > max) max = item.getId();
            }
        }
        return max + 1;
    }

    public void addPrescription(Prescription prescription) {
        if (prescription == null) throw new IllegalArgumentException("Prescription required");
        if (getPrescriptionById(prescription.getId()) != null)
            throw new IllegalArgumentException("Prescription ID already exists");
        prescriptions.add(prescription);
        save();
    }

    public Prescription getPrescriptionById(int id) {
        for (Prescription prescription : prescriptions) {
            if (prescription.getId() == id) return prescription;
        }
        return null;
    }

    public List<Prescription> getAllPrescriptions() {
        return List.copyOf(prescriptions);
    }

    public List<Prescription> getPendingPrescriptions() {
        List<Prescription> pending = new ArrayList<>();
        for (Prescription prescription : prescriptions) {
            if (prescription.isPending()) pending.add(prescription);
        }
        return pending;
    }

    public List<Prescription> getPrescriptionsByPatient(int patientId) {
        List<Prescription> result = new ArrayList<>();
        for (Prescription prescription : prescriptions) {
            if (prescription.getPatientId() == patientId) result.add(prescription);
        }
        return result;
    }

    public List<Prescription> getPrescriptionsByConsultation(int consultationId) {
        List<Prescription> result = new ArrayList<>();
        for (Prescription prescription : prescriptions) {
            if (prescription.getConsultationId() == consultationId) result.add(prescription);
        }
        return result;
    }

    // call after adding items, dispensing, rejecting...
    public void save() {
        fileHandler.savePrescriptions(prescriptions);
    }
}