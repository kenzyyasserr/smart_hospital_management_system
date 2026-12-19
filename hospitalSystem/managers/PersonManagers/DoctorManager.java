package managers.PersonManagers;
import exception.HospitalException;
import exception.ValidationException;
import design.person.Doctor;
import fileHandling.PersonFileHandlers.DoctorFileHandler;
import managers.EntityManager;

import java.util.ArrayList;
import java.util.List;

public class DoctorManager extends EntityManager<Doctor>{
    private static DoctorManager instance;
    private final DoctorFileHandler fileHandler = new DoctorFileHandler();

    private DoctorManager() {
        items.addAll(fileHandler.loadDoctors());
    }

    public static DoctorManager getInstance() {
        if (instance == null) instance = new DoctorManager();
        return instance;
    }


    public void addDoctor(Doctor doctor) {
        if (doctor == null) throw new ValidationException("Doctor required");
        if (getById(doctor.getId()) != null)
            throw new HospitalException("Doctor ID already exists");
        addAndSave(doctor);
    }

    public List<Doctor> getActiveDoctors() {
        List<Doctor> result = new ArrayList<>();
        for (Doctor d : items) {
            if (d.isActive()) result.add(d);
        }
        return result;
    }

    // used when booking by department
    public List<Doctor> getActiveDoctorsByDepartment(int departmentId) {
        List<Doctor> result = new ArrayList<>();
        for (Doctor d : items) {
            if (d.isActive() && d.getDepartmentId() == departmentId) result.add(d);
        }
        return result;
    }

    public Doctor getDoctorByUsername(String username) {
    for (Doctor d : items) {
        if (d.getUsername().equalsIgnoreCase(username.trim())) return d;
    }
    return null;
    }

    // call after editing, activating or deactivating a doctor
    @Override
    public void save() {
        fileHandler.saveDoctors(items);
    }
}
