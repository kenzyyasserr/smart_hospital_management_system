package managers;
import design.item.consultations.*;
import fileHandling.MedicalTestRequestFileHandler;
import java.util.ArrayList;
import java.util.List;

public class MedicalTestRequestManager {
    private static MedicalTestRequestManager instance;
    private final MedicalTestRequestFileHandler fileHandler = new MedicalTestRequestFileHandler();
    private final List<MedicalTestRequest> requests = new ArrayList<>();

    private MedicalTestRequestManager() {
        requests.addAll(fileHandler.loadRequests());
    }

    public static MedicalTestRequestManager getInstance() {
        if (instance == null) instance = new MedicalTestRequestManager();
        return instance;
    }

    public int nextId() {
        int max = 0;
        for (MedicalTestRequest r : requests) {
            if (r.getId() > max) max = r.getId();
        }
        return max + 1;
    }

    public void addRequest(MedicalTestRequest request) {
        if (request == null) throw new IllegalArgumentException("Test request required");
        if (getRequestById(request.getId()) != null)
            throw new IllegalArgumentException("Test request ID already exists");
        requests.add(request);
        save();
    }

    public MedicalTestRequest getRequestById(int id) {
        for (MedicalTestRequest r : requests) {
            if (r.getId() == id) return r;
        }
        return null;
    }

    public List<MedicalTestRequest> getAllRequests() {
        return List.copyOf(requests);
    }

    // all the tests requested during one consultation
    public List<MedicalTestRequest> getRequestsByConsultation(int consultationId) {
        List<MedicalTestRequest> result = new ArrayList<>();
        for (MedicalTestRequest r : requests) {
            if (r.getConsultationId() == consultationId) result.add(r);
        }
        return result;
    }

    // call after cancel()
    public void save() {
        fileHandler.saveRequests(requests);
    }
}