package fileHandling;

import design.item.consultations.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ConsultationFileHandler {
    private static final String FILE = "data/consultations.csv";

    public List<Consultation> loadConsultations() {
        List<Consultation> result = new ArrayList<>();
        for (String line : FileHandler.readLines(FILE)) {
            if (!line.isBlank()) result.add(FileHandler.parse(FILE, line, this::fromLine));
        }
        return result;
    }

    public void saveConsultations(List<Consultation> consultations) {
        List<String> lines = new ArrayList<>();
        for (Consultation c : consultations) {
            lines.add(toLine(c));
        }
        FileHandler.writeLines(FILE, lines);
    }

    private String toLine(Consultation c) {
        VitalSigns v = c.getVitalSigns();
        String vitals = (v == null)
                ? ",,,,"
                : v.getTemperature() + "," + v.getPulse() + "," + v.getRespiratoryRate()
                  + "," + v.getSystolic() + "," + v.getDiastolic();

        return c.getId() + "," + c.getPatientId() + "," + c.getDoctorId() + ","
                + c.getAppointmentId() + "," + c.getDateTime() + ","
                + FileHandler.clean(c.getSymptoms()) + ","
                + FileHandler.clean(c.getDiagnosis()) + ","
                + FileHandler.clean(c.getNotes()) + ","
                + c.getStatus() + "," + vitals;
    }

    private Consultation fromLine(String line) {
        String[] p = line.split(",", -1);

        VitalSigns vitals = null;
        if (!p[9].isEmpty()) {
            vitals = new VitalSigns(
                    Double.parseDouble(p[9]),
                    Integer.parseInt(p[10]),
                    Integer.parseInt(p[11]),
                    Integer.parseInt(p[12]),
                    Integer.parseInt(p[13]));
        }

        return new Consultation(
                Integer.parseInt(p[0]),
                Integer.parseInt(p[1]),
                Integer.parseInt(p[2]),
                Integer.parseInt(p[3]),
                LocalDateTime.parse(p[4]),
                p[5], p[6], p[7],
                vitals,
                ConsultationStatus.valueOf(p[8]));
    }
}