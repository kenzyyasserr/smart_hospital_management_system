package managers;
import design.item.prescriptions.*;
import java.util.ArrayList;
import java.util.List;

public class MedicationManager {
    private static MedicationManager instance;
    private final List<Medication> medications = new ArrayList<>();

    private MedicationManager() {
        /* fileHandler = new MedicationFileHandler();
        medications.addAll(fileHandler.loadMedications());
        */
    }

    public static MedicationManager getInstance() {
        if (instance == null) instance = new MedicationManager();
        return instance;
    }

    public void addMedication(Medication medication) {
        if (medication == null) throw new IllegalArgumentException("Medication required");
        if (getMedicationById(medication.getId()) != null)
            throw new IllegalArgumentException("Medication ID already exists");
        medications.add(medication);
    }

    public Medication getMedicationById(int id) {
        for (Medication medication : medications) {
            if (medication.getId() == id) return medication;
        }
        return null;
    }

    public List<Medication> getAllMedications() {
        return List.copyOf(medications);
    }
}