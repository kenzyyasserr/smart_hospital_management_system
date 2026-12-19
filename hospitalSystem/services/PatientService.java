package services;
import exception.HospitalException;

import design.item.appointments.Appointment;
import design.item.billing.Invoice;
import design.item.consultations.Consultation;
import design.person.Patient;
import managers.*;
import managers.PersonManagers.PatientManager;
import java.time.LocalDate;
import java.util.List;

public class PatientService {
    private final PatientManager patients = PatientManager.getInstance();
    private final AppointmentManager appointments = AppointmentManager.getInstance();
    private final ConsultationManager consultations = ConsultationManager.getInstance();
    private final InvoiceManager invoices = InvoiceManager.getInstance();

    // "register new patients and generate unique patient IDs" + "prevent duplicates"
    public Patient register(String name, String phone, String address, LocalDate dateOfBirth,
                            String emergencyContact, String allergies) {
        Patient patient = new Patient(patients.nextId(), name, phone, address,
                dateOfBirth, emergencyContact, allergies);
        patients.addPatient(patient);   // refuses a duplicate
        return patient;
    }

    // "edit patient information"
    public void update(int patientId, String name, String phone, String address,
                       LocalDate dateOfBirth, String emergencyContact, String allergies) {
        Patient patient = get(patientId);
        patient.setDateOfBirth(dateOfBirth);   // the setters check the values
        patient.setName(name);
        patient.setPhone(phone);
        patient.setAddress(address);
        patient.setEmergencyContact(emergencyContact);
        patient.setAllergies(allergies);
        patients.save();
    }

    // "search using different criteria"
    public Patient findById(int id) { return patients.getById(id); }
    public List<Patient> searchByName(String text) { return patients.searchByName(text); }
    public List<Patient> searchByPhone(String text) { return patients.searchByPhone(text); }
    public List<Patient> getAll() { return patients.getAll(); }

    // "view medical history, appointments and invoices"
    public List<Consultation> getMedicalHistory(int patientId) {
        get(patientId);
        return consultations.getConsultationsByPatient(patientId);
    }

    public List<Appointment> getAppointments(int patientId) {
        get(patientId);
        return appointments.getAppointmentsByPatient(patientId);
    }

    public List<Invoice> getInvoices(int patientId) {
        get(patientId);
        return invoices.getInvoicesByPatient(patientId);
    }

    private Patient get(int id) {
        Patient patient = patients.getById(id);
        if (patient == null) throw new HospitalException("Patient not found");
        return patient;
    }
    
}