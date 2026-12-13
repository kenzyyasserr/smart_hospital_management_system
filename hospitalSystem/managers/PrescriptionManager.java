package managers;
import design.item.prescriptions.*;
import java.util.ArrayList;
import java.util.List;

public class PrescriptionManager {
    private static PrescriptionManager instance;
    private final List<Prescription> prescriptions = new ArrayList<>();

    private PrescriptionManager() {
        /* fileHandler = new PrescriptionFileHandler();
        prescriptions.addAll(fileHandler.loadPrescriptions());
        */
    }

    public static PrescriptionManager getInstance() {
        if (instance == null) instance = new PrescriptionManager();
        return instance;
    }

    public void addPrescription(Prescription prescription) {
        if (prescription == null) throw new IllegalArgumentException("Prescription required");
        if (getPrescriptionById(prescription.getId()) != null)
            throw new IllegalArgumentException("Prescription ID already exists");
        prescriptions.add(prescription);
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
}