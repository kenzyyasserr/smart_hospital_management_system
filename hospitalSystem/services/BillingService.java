package services;
import exception.HospitalException;
import exception.ValidationException;

import design.item.billing.*;
import design.item.consultations.*;
import design.person.Doctor;
import managers.PersonManagers.DoctorManager;
import managers.*;
import java.time.LocalDate;
import java.util.List;

public class BillingService implements BillingOperations{
    private final InvoiceManager invoices = InvoiceManager.getInstance();
    private final ConsultationManager consultations = ConsultationManager.getInstance();
    private final DoctorManager doctors = DoctorManager.getInstance();

    // "generate invoices for consultations"
    public Invoice createConsultationInvoice(int consultationId, double discountPercent) {
        Consultation consultation = consultations.getById(consultationId);
        if (consultation == null) throw new HospitalException("Consultation not found");
        if (consultation.getStatus() != ConsultationStatus.COMPLETED)
            throw new HospitalException("The consultation is not completed yet");
        if (invoices.hasInvoice(consultationId, InvoiceType.CONSULTATION))
            throw new HospitalException("This consultation is already billed");

        Doctor doctor = doctors.getById(consultation.getDoctorId());

        Invoice invoice = new InvoiceBuilder(invoices.nextId(), invoices.nextItemId(),
                consultation.getPatientId(), consultationId, InvoiceType.CONSULTATION)
                .addConsultationFee(doctor.getConsultationFee())
                .discount(discountPercent)
                .build();

        invoices.addInvoice(invoice);
        return invoice;
    }

    // "...and additional services" (e.g. a test done in our hospital)
    public Invoice createServiceInvoice(int consultationId, String description,
                                        int quantity, double price) {
        Consultation consultation = consultations.getById(consultationId);
        if (consultation == null) throw new HospitalException("Consultation not found");

        Invoice invoice = new InvoiceBuilder(invoices.nextId(), invoices.nextItemId(),
                consultation.getPatientId(), consultationId, InvoiceType.SERVICE)
                .addItem(description, quantity, price)
                .build();

        invoices.addInvoice(invoice);
        return invoice;
    }

    // "record full or partial payments" + "prevent invalid payments"
    public void recordPayment(int invoiceId, double amount, String method) {
        Invoice invoice = getInvoice(invoiceId);
        if (method == null || method.isBlank())
            throw new ValidationException("Payment method is required");

        Payment payment = new Payment(invoices.nextPaymentId(), invoiceId,
                amount, method.trim(), LocalDate.now());
        invoice.addPayment(payment);   // throws if already paid or more than the balance
        invoices.save();
    }

    // "display payment history and remaining balances"
    public List<Payment> getPaymentHistory(int invoiceId) {
        return getInvoice(invoiceId).getPayments();
    }

    public double getBalance(int invoiceId) {
        return getInvoice(invoiceId).getBalance();
    }

    public List<Invoice> getInvoicesByPatient(int patientId) {
        return invoices.getInvoicesByPatient(patientId);
    }

    private Invoice getInvoice(int id) {
        Invoice invoice = invoices.getById(id);
        if (invoice == null) throw new HospitalException("Invoice not found");
        return invoice;
    }
}