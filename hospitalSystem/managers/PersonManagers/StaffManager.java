package managers.PersonManagers;
import exception.HospitalException;
import exception.ValidationException;

import design.person.*;
import fileHandling.PersonFileHandlers.StaffFileHandler;
import managers.EntityManager;

import java.util.ArrayList;
import java.util.List;

public class StaffManager extends  EntityManager<SystemUser>{
    private static StaffManager instance;
    private final StaffFileHandler fileHandler = new StaffFileHandler();

    private StaffManager() {
        items.addAll(fileHandler.loadStaff());
        if (items.isEmpty()) {
            // first run: someone has to be able to log in and add the rest
            items.add(new Administrator(nextId(), "Administrator", "0000000000", "admin", "admin123"));
            save();
        }
    }

    public static StaffManager getInstance() {
        if (instance == null) instance = new StaffManager();
        return instance;
    }


    public void addStaff(SystemUser user) {
        if (user == null) throw new ValidationException("User required");
        if (user.getRole() == Role.DOCTOR)
            throw new ValidationException("Doctors are added through DoctorManager");
        if (getById(user.getId()) != null)
            throw new HospitalException("Staff ID already exists");
        if (getStaffByUsername(user.getUsername()) != null)
            throw new ValidationException("Username already taken");
        addAndSave(user);
    }

    public SystemUser getStaffByUsername(String username) {
        for (SystemUser u : items) {
            if (u.getUsername().equalsIgnoreCase(username.trim())) return u;
        }
        return null;
    }

    public List<SystemUser> getStaffByRole(Role role) {
        List<SystemUser> result = new ArrayList<>();
        for (SystemUser u : items) {
            if (u.getRole() == role) result.add(u);
        }
        return result;
    }

    // call after changing a name, phone, username or password
    @Override
    public void save() {
        fileHandler.saveStaff(items);
    }
}