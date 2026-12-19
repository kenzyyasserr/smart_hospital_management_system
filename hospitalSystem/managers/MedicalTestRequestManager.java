package managers;
import exception.HospitalException;
import exception.ValidationException;
import design.item.consultations.*;
import fileHandling.MedicalTestRequestFileHandler;
import java.util.ArrayList;
import java.util.List;

public class MedicalTestRequestManager extends EntityManager<MedicalTestRequest>{
    private static MedicalTestRequestManager instance;
    private final MedicalTestRequestFileHandler fileHandler = new MedicalTestRequestFileHandler();

    private MedicalTestRequestManager() {
        items.addAll(fileHandler.loadRequests());
    }

    public static MedicalTestRequestManager getInstance() {
        if (instance == null) instance = new MedicalTestRequestManager();
        return instance;
    }


    public void addRequest(MedicalTestRequest request) {
        if (request == null) throw new ValidationException("Test request required");
        if (getById(request.getId()) != null)
            throw new HospitalException("Test request ID already exists");
        addAndSave(request);
    }

    // all the tests requested during one consultation
    public List<MedicalTestRequest> getRequestsByConsultation(int consultationId) {
        List<MedicalTestRequest> result = new ArrayList<>();
        for (MedicalTestRequest r : items) {
            if (r.getConsultationId() == consultationId) result.add(r);
        }
        return result;
    }

    // call after cancel()
    @Override
    public void save() {
        fileHandler.saveRequests(items);
    }
}