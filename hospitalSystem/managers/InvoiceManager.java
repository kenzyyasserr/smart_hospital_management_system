package managers;
import exception.HospitalException;
import exception.ValidationException;
import design.item.billing.*;
import fileHandling.InvoiceFileHandler;
import java.util.ArrayList;
import java.util.List;

public class InvoiceManager extends EntityManager<Invoice> {
    private static InvoiceManager instance;
    private final InvoiceFileHandler fileHandler = new InvoiceFileHandler();

    private InvoiceManager() {
        items.addAll(fileHandler.loadInvoices());
    }

    public static InvoiceManager getInstance() {
        if (instance == null) instance = new InvoiceManager();
        return instance;
    }

    public int nextItemId() {
        int max = 0;
        for (Invoice invoice : items) {
            for (InvoiceItem item : invoice.getItems()) {
                if (item.getId() > max) max = item.getId();
            }
        }
        return max + 1;
    }

    public int nextPaymentId() {
        int max = 0;
        for (Invoice invoice : items) {
            for (Payment payment : invoice.getPayments()) {
                if (payment.getId() > max) max = payment.getId();
            }
        }
        return max + 1;
    }

    public void addInvoice(Invoice invoice) {
        if (invoice == null) throw new ValidationException("Invoice required");
        if (getById(invoice.getId()) != null)
            throw new HospitalException("Invoice ID already exists");
        addAndSave(invoice);
    }

    public List<Invoice> getInvoicesByPatient(int patientId) {
        List<Invoice> result = new ArrayList<>();
        for (Invoice invoice : items) {
            if (invoice.getPatientId() == patientId) result.add(invoice);
        }
        return result;
    }

    public List<Invoice> getInvoicesByConsultation(int consultationId) {
        List<Invoice> result = new ArrayList<>();
        for (Invoice invoice : items) {
            if (invoice.getConsultationId() == consultationId) result.add(invoice);
        }
        return result;
    }

    // stops a consultation (or its medication) being billed twice
    public boolean hasInvoice(int consultationId, InvoiceType type) {
        for (Invoice invoice : items) {
            if (invoice.getConsultationId() == consultationId && invoice.getType() == type) {
                return true;
            }
        }
        return false;
    }

    // call after adding a payment or changing the discount
    @Override
    public void save() {
        fileHandler.saveInvoices(items);
    }
}