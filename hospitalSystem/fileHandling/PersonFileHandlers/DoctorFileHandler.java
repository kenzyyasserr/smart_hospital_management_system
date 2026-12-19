package fileHandling.PersonFileHandlers;

import design.person.Doctor;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import fileHandling.FileHandler;

public class DoctorFileHandler {
    private static final String FILE = "data/doctors.csv";

    public List<Doctor> loadDoctors() {
        List<Doctor> result = new ArrayList<>();
        for (String line : FileHandler.readLines(FILE)) {
            if (!line.isBlank()) result.add(FileHandler.parse(FILE, line, this::fromLine));
        }
        return result;
    }

    public void saveDoctors(List<Doctor> doctors) {
        List<String> lines = new ArrayList<>();
        for (Doctor d : doctors) {
            lines.add(toLine(d));
        }
        FileHandler.writeLines(FILE, lines);
    }

    private String toLine(Doctor d) {
    return d.getId() + "," + FileHandler.clean(d.getName()) + ","
            + FileHandler.clean(d.getPhone()) + ","
            + d.getUsername() + "," + d.getPassword() + ","
            + d.getDepartmentId() + "," + FileHandler.clean(d.getSpecialty()) + ","
            + d.getWorkStart() + "," + d.getWorkEnd() + ","
            + d.getAppointmentMinutes() + "," + d.getConsultationFee() + ","
            + d.isActive();
    }

    private Doctor fromLine(String line) {
        String[] p = line.split(",", -1);
        return new Doctor(
                Integer.parseInt(p[0]), p[1], p[2], p[3], p[4],
                Integer.parseInt(p[5]), p[6],
                LocalTime.parse(p[7]), LocalTime.parse(p[8]),
                Integer.parseInt(p[9]), Double.parseDouble(p[10]),
                Boolean.parseBoolean(p[11]));
    }
}