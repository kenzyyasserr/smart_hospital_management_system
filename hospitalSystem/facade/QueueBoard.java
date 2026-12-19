package facade;

import java.util.ArrayList;
import java.util.List;

public class QueueBoard {
    public int waiting;
    public int called;
    public int inConsultation;
    public long averageWaitMinutes;   // average of the patients waiting right now
    public List<QueueRow> rows = new ArrayList<>();
}