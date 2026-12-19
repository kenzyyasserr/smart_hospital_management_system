package managers;
import exception.HospitalException;
import exception.ValidationException;
import design.item.consultations.*;
import fileHandling.ConsultationFileHandler;
import java.util.ArrayList;
import java.util.List;

public class ConsultationManager extends EntityManager<Consultation>{
    private static ConsultationManager instance;
    private final ConsultationFileHandler fileHandler = new ConsultationFileHandler();

    private ConsultationManager() {
        items.addAll(fileHandler.loadConsultations());
    }

    public static ConsultationManager getInstance() {
        if (instance == null) instance = new ConsultationManager();
        return instance;
    }

    public void addConsultation(Consultation consultation) {
        if (consultation == null) throw new ValidationException("Consultation required");
        if (getById(consultation.getId()) != null)
            throw new HospitalException("Consultation ID already exists");
        addAndSave(consultation);
    }

    // the patient's previous items (their medical file)
    public List<Consultation> getConsultationsByPatient(int patientId) {
        List<Consultation> result = new ArrayList<>();
        for (Consultation c : items) {
            if (c.getPatientId() == patientId) result.add(c);
        }
        return result;
    }

    // call after changing an existing consultation (diagnosis, complete, ...)
    @Override
    public void save() {
        fileHandler.saveConsultations(items);
    }
}