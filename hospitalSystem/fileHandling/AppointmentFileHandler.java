package fileHandling;

import design.item.appointments.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class AppointmentFileHandler {
    private static final String FILE = "data/appointments.csv";

    public List<Appointment> loadAppointments() {
        List<Appointment> result = new ArrayList<>();
        for (String line : FileHandler.readLines(FILE)) {
            if (!line.isBlank()) result.add(FileHandler.parse(FILE, line, this::fromLine));
        }
        return result;
    }

    public void saveAppointments(List<Appointment> appointments) {
        List<String> lines = new ArrayList<>();
        for (Appointment a : appointments) {
            lines.add(toLine(a));
        }
        FileHandler.writeLines(FILE, lines);
    }

    private String toLine(Appointment a) {
        return a.getId() + "," + a.getPatientId() + "," + a.getDoctorId() + ","
                + a.getDate() + "," + a.getTime() + "," + a.getStatus();
    }

    private Appointment fromLine(String line) {
        String[] p = line.split(",", -1);
        return new Appointment(
                Integer.parseInt(p[0]),
                Integer.parseInt(p[1]),
                Integer.parseInt(p[2]),
                LocalDate.parse(p[3]),
                LocalTime.parse(p[4]),
                AppointmentStatus.valueOf(p[5]));
    }
}