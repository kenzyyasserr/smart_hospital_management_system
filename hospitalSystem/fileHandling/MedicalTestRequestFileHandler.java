package fileHandling;
import design.item.consultations.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class MedicalTestRequestFileHandler {
    private static final String FILE = "data/medical_test_requests.csv";

    public List<MedicalTestRequest> loadRequests() {
        List<MedicalTestRequest> result = new ArrayList<>();
        for (String line : FileHandler.readLines(FILE)) {
            if (!line.isBlank()) result.add(FileHandler.parse(FILE, line, this::fromLine));
        }
        return result;
    }

    public void saveRequests(List<MedicalTestRequest> requests) {
        List<String> lines = new ArrayList<>();
        for (MedicalTestRequest r : requests) {
            lines.add(toLine(r));
        }
        FileHandler.writeLines(FILE, lines);
    }

    private String toLine(MedicalTestRequest r) {
        return r.getId() + "," + r.getConsultationId() + ","
                + FileHandler.clean(r.getTestName()) + ","
                + FileHandler.clean(r.getInstructions()) + ","
                + r.getRequestedAt() + "," + r.getStatus();
    }

    private MedicalTestRequest fromLine(String line) {
        String[] p = line.split(",", -1);
        return new MedicalTestRequest(
                Integer.parseInt(p[0]),
                Integer.parseInt(p[1]),
                p[2],
                p[3],
                LocalDateTime.parse(p[4]),
                MedicalTestStatus.valueOf(p[5]));
    }
}