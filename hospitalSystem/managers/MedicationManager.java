package managers;

import design.item.prescriptions.*;
import fileHandling.MedicationFileHandler;
import java.util.ArrayList;
import java.util.List;

public class MedicationManager {
    private static MedicationManager instance;
    private final MedicationFileHandler fileHandler = new MedicationFileHandler();
    private final List<Medication> medications = new ArrayList<>();

    private MedicationManager() {
        medications.addAll(fileHandler.loadMedications());
    }

    public static MedicationManager getInstance() {
        if (instance == null) instance = new MedicationManager();
        return instance;
    }

    public int nextId() {
        int max = 0;
        for (Medication m : medications) {
            if (m.getId() > max) max = m.getId();
        }
        return max + 1;
    }

    public void addMedication(Medication medication) {
        if (medication == null) throw new IllegalArgumentException("Medication required");
        if (getMedicationById(medication.getId()) != null)
            throw new IllegalArgumentException("Medication ID already exists");
        medications.add(medication);
        save();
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

    // call after restock / removeStock / any change
    public void save() {
        fileHandler.saveMedications(medications);
    }
}