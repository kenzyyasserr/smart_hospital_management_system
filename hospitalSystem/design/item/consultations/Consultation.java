package design.item.consultations;
import exception.HospitalException;
import exception.ValidationException;

import design.Entity;
import java.time.LocalDateTime;

public class Consultation extends Entity {
    private int patientId;
    private int doctorId;
    private int appointmentId;
    private LocalDateTime dateTime;

    private String symptoms;
    private String diagnosis;
    private String notes;
    private VitalSigns vitalSigns;   // null until recorded
    private ConsultationStatus status;

    // used when starting a new consultation
    public Consultation(int id, int patientId, int doctorId,
                        int appointmentId, LocalDateTime dateTime) {
        this(id, patientId, doctorId, appointmentId, dateTime,
                "", "", "", null, ConsultationStatus.IN_PROGRESS);
    }

    // used when loading a saved consultation from the file
    public Consultation(int id, int patientId, int doctorId, int appointmentId,
                        LocalDateTime dateTime, String symptoms, String diagnosis,
                        String notes, VitalSigns vitalSigns, ConsultationStatus status) {
        super(id);

        if (patientId <= 0 || doctorId <= 0) {
            throw new ValidationException("Patient and doctor are required");
        }
        if (dateTime == null) {
            throw new ValidationException("Date is required");
        }

        this.patientId = patientId;
        this.doctorId = doctorId;
        this.appointmentId = appointmentId;
        this.dateTime = dateTime;
        this.symptoms = symptoms;
        this.diagnosis = diagnosis;
        this.notes = notes;
        this.vitalSigns = vitalSigns;
        this.status = status;
    }

    // ---------- getters ----------
    public int getPatientId() { return patientId; }
    public int getDoctorId() { return doctorId; }
    public int getAppointmentId() { return appointmentId; }
    public LocalDateTime getDateTime() { return dateTime; }
    public String getSymptoms() { return symptoms; }
    public String getDiagnosis() { return diagnosis; }
    public String getNotes() { return notes; }
    public VitalSigns getVitalSigns() { return vitalSigns; }
    public ConsultationStatus getStatus() { return status; }

    // ---------- changing the consultation ----------
    public void setSymptoms(String symptoms) {
        checkInProgress();
        this.symptoms = (symptoms == null) ? "" : symptoms.trim();
    }

    public void setDiagnosis(String diagnosis) {
        checkInProgress();
        this.diagnosis = (diagnosis == null) ? "" : diagnosis.trim();
    }

    public void setNotes(String notes) {
        checkInProgress();
        this.notes = (notes == null) ? "" : notes.trim();
    }

    public void setVitalSigns(VitalSigns vitalSigns) {
        checkInProgress();
        this.vitalSigns = vitalSigns;
    }

    public void complete() {
        checkInProgress();
        if (symptoms.isBlank()) {
            throw new HospitalException("Record the symptoms first");
        }
        if (diagnosis.isBlank()) {
            throw new HospitalException("Record the diagnosis first");
        }
        status = ConsultationStatus.COMPLETED;
    }

    private void checkInProgress() {
        if (status == ConsultationStatus.COMPLETED) {
            throw new HospitalException("This consultation is already completed");
        }
    }
}