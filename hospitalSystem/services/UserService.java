package services;
import exception.HospitalException;
import exception.UnauthorizedException;
import exception.ValidationException;

import design.person.Role;
import design.person.*;
import managers.PersonManagers.DoctorManager;
import managers.PersonManagers.StaffManager;

public class UserService {
    private final StaffManager staff = StaffManager.getInstance();
    private final DoctorManager doctors = DoctorManager.getInstance();

    // ---------- login ----------
    public SystemUser login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            throw new ValidationException("Enter your username and password");
        }

        SystemUser user = findByUsername(username);

        // same message for "no such user" and "wrong password", so nobody can guess usernames
        if (user == null || !user.checkPassword(password)) {
            throw new UnauthorizedException("Invalid username or password");
        }

        if (user instanceof Doctor) {
            Doctor doctor = (Doctor) user;
            if (!doctor.isActive()) {
                throw new UnauthorizedException("This account has been deactivated");
            }
        }
        return user;
    }

    // ---------- accounts (administrator) ----------
    // doctors are added through DoctorService, everyone else here
    public SystemUser createStaff(Role role, String name, String phone,
                                  String username, String password) {
        if (role == Role.DOCTOR) {
            throw new ValidationException("Doctors are added from the doctor screen");
        }
        if (isUsernameTaken(username)) {
            throw new ValidationException("Username already taken");
        }

        int id = staff.nextId();
        SystemUser user = switch (role) {
            case ADMINISTRATOR -> new Administrator(id, name, phone, username, password);
            case RECEPTIONIST  -> new Receptionist(id, name, phone, username, password);
            case PHARMACIST    -> new Pharmacist(id, name, phone, username, password);
            case ACCOUNTANT    -> new Accountant(id, name, phone, username, password);
            default -> throw new ValidationException("Unknown role");
        };

        staff.addStaff(user);
        return user;
    }

    public void updateStaff(int staffId, String name, String phone) {
        SystemUser user = staff.getById(staffId);
        if (user == null) throw new HospitalException("Staff member not found");
        user.setName(name);
        user.setPhone(phone);
        staff.save();
    }

    public java.util.List<SystemUser> getAllStaff() {
        return staff.getAll();
    }

    // ---------- passwords ----------
    // a user changing their own password
    public void changePassword(SystemUser user, String oldPassword, String newPassword) {
        if (!user.checkPassword(oldPassword)) {
            throw new UnauthorizedException("The current password is wrong");
        }
        user.setPassword(newPassword);
        saveFor(user);
    }

    // an administrator setting a new password for someone who forgot theirs
    public void resetPassword(String username, String newPassword) {
        SystemUser user = findByUsername(username);
        if (user == null) throw new HospitalException("User not found");
        user.setPassword(newPassword);
        saveFor(user);
    }

    // ---------- roles ----------
    // "Role... allowed" means you can pass any number of roles
    public boolean hasRole(SystemUser user, Role... allowed) {
        if (user == null) return false;
        for (Role role : allowed) {
            if (user.getRole() == role) return true;
        }
        return false;
    }

    public void requireRole(SystemUser user, Role... allowed) {
        if (!hasRole(user, allowed)) {
            throw new UnauthorizedException();
        }
    }

    // ---------- shared ----------
    // doctors and staff live in two lists, so a username must be checked in both
    public boolean isUsernameTaken(String username) {
        if (username == null || username.isBlank()) return false;
        return findByUsername(username) != null;
    }

    private SystemUser findByUsername(String username) {
        SystemUser user = staff.getStaffByUsername(username);
        if (user != null) return user;
        return doctors.getDoctorByUsername(username);
    }

    // a doctor is saved by DoctorManager, everyone else by StaffManager
    private void saveFor(SystemUser user) {
        if (user instanceof Doctor) {
            doctors.save();
        } else {
            staff.save();
        }
    }
}