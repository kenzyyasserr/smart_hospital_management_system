package fileHandling;

import design.queue.QueueEntry;
import design.queue.QueueStatus;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class QueueFileHandler {
    private static final String FILE = "data/queue_entries.csv";

    public List<QueueEntry> loadEntries() {
        List<QueueEntry> result = new ArrayList<>();
        for (String line : FileHandler.readLines(FILE)) {
            if (!line.isBlank()) result.add(FileHandler.parse(FILE, line, this::fromLine));
        }
        return result;
    }

    public void saveEntries(List<QueueEntry> entries) {
        List<String> lines = new ArrayList<>();
        for (QueueEntry e : entries) {
            lines.add(toLine(e));
        }
        FileHandler.writeLines(FILE, lines);
    }

    private String toLine(QueueEntry e) {
        return e.getId() + "," + e.getPatientId() + "," + e.getDoctorId() + ","
                + e.getAppointmentId() + "," + e.getToken() + "," + e.isPriority() + ","
                + e.getCheckInTime() + "," + e.getStatus();
    }

    private QueueEntry fromLine(String line) {
        String[] p = line.split(",", -1);
        return new QueueEntry(
                Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]),
                Integer.parseInt(p[3]), Integer.parseInt(p[4]),
                Boolean.parseBoolean(p[5]), LocalDateTime.parse(p[6]),
                QueueStatus.valueOf(p[7]));
    }
}