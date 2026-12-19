package services;
import design.item.billing.Invoice;
import design.item.billing.Payment;
import java.util.List;

public interface BillingOperations {
    Invoice createConsultationInvoice(int consultationId, double discountPercent);
    Invoice createServiceInvoice(int consultationId, String description, int quantity, double price);
    void recordPayment(int invoiceId, double amount, String method);
    List<Payment> getPaymentHistory(int invoiceId);
    double getBalance(int invoiceId);
    List<Invoice> getInvoicesByPatient(int patientId);
}