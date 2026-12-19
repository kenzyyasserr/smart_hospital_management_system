package managers.PersonManagers;
import exception.HospitalException;
import exception.ValidationException;
import design.person.Patient;
import fileHandling.PersonFileHandlers.PatientFileHandler;
import managers.EntityManager;

import java.util.ArrayList;
import java.util.List;

public class PatientManager extends EntityManager<Patient>{
    private static PatientManager instance;
    private final PatientFileHandler fileHandler = new PatientFileHandler();

    private PatientManager() {
        items.addAll(fileHandler.loadPatients());
    }

    public static PatientManager getInstance() {
        if (instance == null) instance = new PatientManager();
        return instance;
    }

    public void addPatient(Patient patient) {
        if (patient == null) throw new ValidationException("Patient required");
        if (getById(patient.getId()) != null)
            throw new HospitalException("Patient ID already exists");
        if (isDuplicate(patient))
            throw new ValidationException("This patient is already registered");
        addAndSave(patient);
    }

    // search by part of the name (ignores upper/lower case)
    public List<Patient> searchByName(String text) {
        List<Patient> result = new ArrayList<>();
        for (Patient p : items) {
            if (p.getName().toLowerCase().contains(text.trim().toLowerCase())) result.add(p);
        }
        return result;
    }

    // search by part of the phone number
    public List<Patient> searchByPhone(String text) {
        List<Patient> result = new ArrayList<>();
        for (Patient p : items) {
            if (p.getPhone().contains(text.trim())) result.add(p);
        }
        return result;
    }

    // same name and same date of birth counts as the same person
    private boolean isDuplicate(Patient newPatient) {
        for (Patient p : items) {
            if (p.getName().equalsIgnoreCase(newPatient.getName())
                    && p.getDateOfBirth().equals(newPatient.getDateOfBirth())) {
                return true;
            }
        }
        return false;
    }

    // call after editing a patient's details
    @Override
    public void save() {
        fileHandler.savePatients(items);
    }
}