package managers;
import exception.HospitalException;
import exception.ValidationException;

import design.queue.*;
import fileHandling.QueueFileHandler;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class QueueManager extends EntityManager<QueueEntry> {
    private static QueueManager instance;
    private final QueueFileHandler fileHandler = new QueueFileHandler();

    private QueueManager() {
        items.addAll(fileHandler.loadEntries());
    }

    public static QueueManager getInstance() {
        if (instance == null) instance = new QueueManager();
        return instance;
    }

    public void addEntry(QueueEntry entry) {
        if (entry == null) throw new ValidationException("Queue entry required");
        if (getById(entry.getId()) != null)
            throw new HospitalException("Queue entry ID already exists");
        addAndSave(entry);
    }

    public QueueEntry getByAppointment(int appointmentId) {
        for (QueueEntry e : items) {
            if (e.getAppointmentId() == appointmentId) return e;
        }
        return null;
    }

    // tokens restart from 1 every day
    public int nextToken() {
        int max = 0;
        for (QueueEntry e : items) {
            if (isToday(e) && e.getToken() > max) max = e.getToken();
        }
        return max + 1;
    }

    // everyone who checked in today, in the order they arrived
    public List<QueueEntry> getTodaysEntries() {
        List<QueueEntry> result = new ArrayList<>();
        for (QueueEntry e : items) {
            if (isToday(e)) result.add(e);
        }
        return result;
    }

    // one doctor's waiting patients: priority first, then lowest token
    public List<QueueEntry> getWaitingByDoctor(int doctorId) {
        List<QueueEntry> result = new ArrayList<>();
        for (QueueEntry e : items) {
            if (e.getDoctorId() == doctorId && e.getStatus() == QueueStatus.WAITING && isToday(e)) {
                result.add(e);
            }
        }

        for (int i = 0; i < result.size() - 1; i++) {
            for (int j = 0; j < result.size() - 1 - i; j++) {
                if (comesBefore(result.get(j + 1), result.get(j))) {
                    QueueEntry temp = result.get(j);
                    result.set(j, result.get(j + 1));
                    result.set(j + 1, temp);
                }
            }
        }
        return result;
    }

    // true if a should be called before b
    private boolean comesBefore(QueueEntry a, QueueEntry b) {
        if (a.isPriority() != b.isPriority()) return a.isPriority();
        return a.getToken() < b.getToken();
    }

    private boolean isToday(QueueEntry e) {
        return e.getCheckInTime().toLocalDate().equals(LocalDate.now());
    }

    @Override
    public void save() {
        fileHandler.saveEntries(items);
    }
}