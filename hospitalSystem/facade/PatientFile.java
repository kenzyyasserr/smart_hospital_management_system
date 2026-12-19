package facade;

import design.item.appointments.Appointment;
import design.item.billing.Invoice;
import design.item.consultations.Consultation;
import design.item.prescriptions.Prescription;
import design.person.Patient;
import java.util.List;

public class PatientFile {
    public Patient patient;
    public List<Consultation> consultations;
    public List<Prescription> prescriptions;
    public List<Appointment> appointments;
    public List<Invoice> invoices;
}