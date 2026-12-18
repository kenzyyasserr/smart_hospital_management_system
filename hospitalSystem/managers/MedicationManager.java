package managers;

import design.item.prescriptions.*;
import fileHandling.MedicationFileHandler;


public class MedicationManager extends EntityManager<Medication>{
    private static MedicationManager instance;
    private final MedicationFileHandler fileHandler = new MedicationFileHandler();

    private MedicationManager() {
        items.addAll(fileHandler.loadMedications());
    }

    public static MedicationManager getInstance() {
        if (instance == null) instance = new MedicationManager();
        return instance;
    }

    public void addMedication(Medication medication) {
        if (medication == null) throw new IllegalArgumentException("Medication required");
        if (getById(medication.getId()) != null)
            throw new IllegalArgumentException("Medication ID already exists");
        items.add(medication);
        save();
    }

    // call after restock / removeStock / any change
    @Override
    public void save() {
        fileHandler.saveMedications(items);
    }
}