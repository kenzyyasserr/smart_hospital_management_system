package services;

import design.person.Role;
import design.item.billing.Invoice;
import design.item.billing.Payment;
import design.person.SystemUser;
import java.util.List;

public class BillingServiceProxy implements BillingOperations {
    private final BillingService real = new BillingService();
    private final UserService users = new UserService();
    private final SystemUser user;

    public BillingServiceProxy(SystemUser user) { this.user = user; }

    private void allow(Role... roles) { users.requireRole(user, roles); }

    @Override
    public Invoice createConsultationInvoice(int consultationId, double discountPercent) {
        allow(Role.ACCOUNTANT);
        return real.createConsultationInvoice(consultationId, discountPercent);
    }

    @Override
    public Invoice createServiceInvoice(int consultationId, String description, int quantity, double price) {
        allow(Role.ACCOUNTANT);
        return real.createServiceInvoice(consultationId, description, quantity, price);
    }

    @Override
    public void recordPayment(int invoiceId, double amount, String method) {
        allow(Role.ACCOUNTANT);
        real.recordPayment(invoiceId, amount, method);
    }

    @Override
    public List<Payment> getPaymentHistory(int invoiceId) {
        allow(Role.ACCOUNTANT, Role.ADMINISTRATOR);
        return real.getPaymentHistory(invoiceId);
    }

    @Override
    public double getBalance(int invoiceId) {
        allow(Role.ACCOUNTANT, Role.ADMINISTRATOR);
        return real.getBalance(invoiceId);
    }

    @Override
    public List<Invoice> getInvoicesByPatient(int patientId) {
        allow(Role.ACCOUNTANT, Role.ADMINISTRATOR);
        return real.getInvoicesByPatient(patientId);
    }
}