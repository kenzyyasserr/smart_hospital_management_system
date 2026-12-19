package facade;

import design.queue.QueueStatus;

public class QueueRow {
    public int entryId;
    public String token;          // e.g. Q-003
    public String patientName;
    public String doctorName;
    public boolean priority;
    public long waitMinutes;      // only for WAITING and CALLED, otherwise 0
    public QueueStatus status;
}