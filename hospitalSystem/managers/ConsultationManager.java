package managers;
import design.item.consultations.*;
import fileHandling.ConsultationFileHandler;
import java.util.ArrayList;
import java.util.List;

public class ConsultationManager {
    private static ConsultationManager instance;
    private final ConsultationFileHandler fileHandler = new ConsultationFileHandler();
    private final List<Consultation> consultations = new ArrayList<>();

    private ConsultationManager() {
        consultations.addAll(fileHandler.loadConsultations());
    }

    public static ConsultationManager getInstance() {
        if (instance == null) instance = new ConsultationManager();
        return instance;
    }

    public int nextId() {
        int max = 0;
        for (Consultation c : consultations) {
            if (c.getId() > max) max = c.getId();
        }
        return max + 1;
    }

    public void addConsultation(Consultation consultation) {
        if (consultation == null) throw new IllegalArgumentException("Consultation required");
        if (getConsultationById(consultation.getId()) != null)
            throw new IllegalArgumentException("Consultation ID already exists");
        consultations.add(consultation);
        save();
    }

    public Consultation getConsultationById(int id) {
        for (Consultation c : consultations) {
            if (c.getId() == id) return c;
        }
        return null;
    }

    public List<Consultation> getAllConsultations() {
        return List.copyOf(consultations);
    }

    // the patient's previous consultations (their medical file)
    public List<Consultation> getConsultationsByPatient(int patientId) {
        List<Consultation> result = new ArrayList<>();
        for (Consultation c : consultations) {
            if (c.getPatientId() == patientId) result.add(c);
        }
        return result;
    }

    // call after changing an existing consultation (diagnosis, complete, ...)
    public void save() {
        fileHandler.saveConsultations(consultations);
    }
}