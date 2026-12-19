package design.item.prescriptions;
import exception.ValidationException;
import design.Entity;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
public class Prescription extends Entity {
    private int patientId;
    private int doctorId;
    private int consultationId;
    private LocalDate date;
    private List<PrescriptionItem> items = new ArrayList<>();

    public Prescription(int id, int patientId, int doctorId, int consultationId, LocalDate date) {
        super(id);
        if (date == null) throw new ValidationException("Date required");
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.consultationId = consultationId;
        this.date = date;
    }

    public int getPatientId() { return patientId; }
    public List<PrescriptionItem> getItems() { return List.copyOf(items); }

    public void addItem(PrescriptionItem item) {
        if (item == null) throw new ValidationException("Item required");
        items.add(item);
    }

    public boolean isPending() {
        return items.stream().anyMatch(PrescriptionItem::isPending);
    }
    public int getDoctorId() { return doctorId; }
    public int getConsultationId() { return consultationId; }
    public LocalDate getDate() { return date; }
}