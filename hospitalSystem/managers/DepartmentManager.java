package managers;
import exception.HospitalException;
import exception.ValidationException;

import design.department.Department;
import fileHandling.DepartmentFileHandler;


public class DepartmentManager extends EntityManager<Department>{
    private static DepartmentManager instance;
    private final DepartmentFileHandler fileHandler = new DepartmentFileHandler();

    private DepartmentManager() {
        items.addAll(fileHandler.loadDepartments());
        if (items.isEmpty()) {
            addSampleDepartments();   // first run only
        }
    }

    public static DepartmentManager getInstance() {
        if (instance == null) instance = new DepartmentManager();
        return instance;
    }

    private void addSampleDepartments() {
        String[] names = {"Cardiology", "Pediatrics", "Dermatology", "Neurology",
                          "Orthopedics", "General Medicine", "Dentistry"};
        for (String name : names) {
            items.add(new Department(nextId(), name));
        }
        save();
    }

    public void addDepartment(Department department) {
        if (department == null) throw new ValidationException("Department required");
        if (getById(department.getId()) != null)
            throw new HospitalException("Department ID already exists");
        if (getDepartmentByName(department.getName()) != null)
            throw new ValidationException("This department already exists");
        addAndSave(department);
    }

    public Department getDepartmentByName(String name) {
        for (Department d : items) {
            if (d.getName().equalsIgnoreCase(name.trim())) return d;
        }
        return null;
    }

    // call after renaming a department
    @Override
    public void save() {
        fileHandler.saveDepartments(items);
    }
}