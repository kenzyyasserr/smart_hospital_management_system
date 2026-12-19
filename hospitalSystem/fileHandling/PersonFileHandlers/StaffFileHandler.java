package fileHandling.PersonFileHandlers;
import exception.PersistenceException;

import design.person.*;
import java.util.ArrayList;
import java.util.List;
import fileHandling.FileHandler;

public class StaffFileHandler {
    private static final String FILE = "data/staff.csv";

    public List<SystemUser> loadStaff() {
        List<SystemUser> result = new ArrayList<>();
        for (String line : FileHandler.readLines(FILE)) {
            if (!line.isBlank()) result.add(FileHandler.parse(FILE, line, this::fromLine));
        }
        return result;
    }

    public void saveStaff(List<SystemUser> staff) {
        List<String> lines = new ArrayList<>();
        for (SystemUser u : staff) {
            lines.add(toLine(u));
        }
        FileHandler.writeLines(FILE, lines);
    }

    private String toLine(SystemUser u) {
        return u.getId() + "," + u.getRole() + ","
                + FileHandler.clean(u.getName()) + ","
                + FileHandler.clean(u.getPhone()) + ","
                + u.getUsername() + "," + u.getPassword();
    }

    private SystemUser fromLine(String line) {
        String[] p = line.split(",", -1);
        int id = Integer.parseInt(p[0]);
        Role role = Role.valueOf(p[1]);
        String name = p[2], phone = p[3], username = p[4], password = p[5];

        return switch (role) {
            case ADMINISTRATOR -> new Administrator(id, name, phone, username, password);
            case RECEPTIONIST  -> new Receptionist(id, name, phone, username, password);
            case PHARMACIST    -> new Pharmacist(id, name, phone, username, password);
            case ACCOUNTANT    -> new Accountant(id, name, phone, username, password);
            default -> throw new PersistenceException("Unexpected role in staff file: " + role);
        };
    }
}