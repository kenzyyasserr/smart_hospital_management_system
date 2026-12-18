package services;

import design.queue.*;
import managers.PersonManagers.*;
import design.item.appointments.Appointment;
import design.item.consultations.*;
import design.item.prescriptions.*;
import managers.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class ConsultationService {
    private final ConsultationManager consultations = ConsultationManager.getInstance();
    private final AppointmentManager appointments = AppointmentManager.getInstance();
    private final QueueManager queue = QueueManager.getInstance();
    private final MedicalTestRequestManager tests = MedicalTestRequestManager.getInstance();
    private final PrescriptionManager prescriptions = PrescriptionManager.getInstance();
    private final MedicationManager medications = MedicationManager.getInstance();
    private final PatientManager patients = PatientManager.getInstance();

    // ---------- the patient's medical file ----------
    // "view previous diagnoses and prescriptions"
    public List<Consultation> getPreviousConsultations(int patientId) {
        if (patients.getById(patientId) == null)
            throw new IllegalArgumentException("Patient not found");
        return consultations.getConsultationsByPatient(patientId);
    }

    public List<Prescription> getPreviousPrescriptions(int patientId) {
        return prescriptions.getPrescriptionsByPatient(patientId);
    }

    public List<MedicalTestRequest> getTests(int consultationId) {
        return tests.getRequestsByConsultation(consultationId);
    }

    // ---------- during the visit ----------
    // the patient must have been called from the queue first
    public Consultation start(int appointmentId) {
        Appointment appointment = appointments.getById(appointmentId);
        if (appointment == null) throw new IllegalArgumentException("Appointment not found");

        QueueEntry entry = queue.getByAppointment(appointmentId);
        if (entry == null || entry.getStatus() != QueueStatus.CALLED)
            throw new IllegalStateException("This patient has not been called yet");

        appointment.start();          // CHECKED_IN -> IN_PROGRESS
        entry.startConsultation();

        Consultation consultation = new Consultation(consultations.nextId(),
                appointment.getPatientId(), appointment.getDoctorId(),
                appointmentId, LocalDateTime.now());

        appointments.save();
        queue.save();
        consultations.addConsultation(consultation);
        return consultation;
    }

    // "record symptoms, vital signs, diagnosis and notes"
    public void record(int consultationId, String symptoms, VitalSigns vitals,
                       String diagnosis, String notes) {
        Consultation consultation = getOpen(consultationId);
        consultation.setSymptoms(symptoms);
        consultation.setVitalSigns(vitals);
        consultation.setDiagnosis(diagnosis);
        consultation.setNotes(notes);
        consultations.save();
    }

    // "request medical tests"
    public MedicalTestRequest requestTest(int consultationId, String testName, String instructions) {
        getOpen(consultationId);
        MedicalTestRequest request = new MedicalTestRequest(tests.nextId(), consultationId,
                testName, instructions, LocalDateTime.now());
        tests.addRequest(request);
        return request;
    }

    public void cancelTest(int requestId) {
        MedicalTestRequest request = tests.getById(requestId);
        if (request == null) throw new IllegalArgumentException("Test request not found");
        getOpen(request.getConsultationId());
        request.cancel();
        tests.save();
    }

    // "create prescriptions": first the prescription, then one call per medication
    public Prescription createPrescription(int consultationId) {
        Consultation consultation = getOpen(consultationId);

        // patient and doctor come from the consultation, so they always match
        Prescription prescription = new Prescription(prescriptions.nextId(),
                consultation.getPatientId(), consultation.getDoctorId(),
                consultationId, LocalDate.now());
        prescriptions.addPrescription(prescription);
        return prescription;
    }

    public void addMedicationToPrescription(int prescriptionId, int medicationId,
                                            String dosage, String frequency, String duration,
                                            String instructions, int quantity) {
        Prescription prescription = prescriptions.getById(prescriptionId);
        if (prescription == null) throw new IllegalArgumentException("Prescription not found");
        getOpen(prescription.getConsultationId());

        if (medications.getById(medicationId) == null)
            throw new IllegalArgumentException("Medication not found");

        prescription.addItem(new PrescriptionItem(prescriptions.nextItemId(), prescriptionId,
                medicationId, dosage, frequency, duration, instructions, quantity));
        prescriptions.save();
    }

    // "complete the consultation"
    public void complete(int consultationId) {
        Consultation consultation = getOpen(consultationId);
        consultation.complete();   // needs symptoms and a diagnosis

        Appointment appointment = appointments.getById(consultation.getAppointmentId());
        appointment.complete();

        QueueEntry entry = queue.getByAppointment(consultation.getAppointmentId());
        if (entry != null) entry.complete();

        consultations.save();
        appointments.save();
        queue.save();
    }

    // finds the consultation and makes sure it is still open
    private Consultation getOpen(int consultationId) {
        Consultation consultation = consultations.getById(consultationId);
        if (consultation == null) throw new IllegalArgumentException("Consultation not found");
        if (consultation.getStatus() == ConsultationStatus.COMPLETED)
            throw new IllegalStateException("This consultation is already completed");
        return consultation;
    }
}