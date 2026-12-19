package fileHandling.PersonFileHandlers;

import design.person.Patient;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import fileHandling.FileHandler;

public class PatientFileHandler {
    private static final String FILE = "data/patients.csv";

    public List<Patient> loadPatients() {
        List<Patient> result = new ArrayList<>();
        for (String line : FileHandler.readLines(FILE)) {
            if (!line.isBlank()) result.add(FileHandler.parse(FILE, line, this::fromLine));
        }
        return result;
    }

    public void savePatients(List<Patient> patients) {
        List<String> lines = new ArrayList<>();
        for (Patient p : patients) {
            lines.add(toLine(p));
        }
        FileHandler.writeLines(FILE, lines);
    }

    private String toLine(Patient p) {
        return p.getId() + "," + FileHandler.clean(p.getName()) + ","
                + FileHandler.clean(p.getPhone()) + ","
                + FileHandler.clean(p.getAddress()) + ","
                + p.getDateOfBirth() + ","
                + FileHandler.clean(p.getEmergencyContact()) + ","
                + FileHandler.clean(p.getAllergies());
    }

    private Patient fromLine(String line) {
        String[] p = line.split(",", -1);
        return new Patient(
                Integer.parseInt(p[0]), p[1], p[2], p[3],
                LocalDate.parse(p[4]), p[5], p[6]);
    }
}