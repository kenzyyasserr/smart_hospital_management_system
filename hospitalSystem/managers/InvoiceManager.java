package managers;
import design.item.billing.*;
import fileHandling.InvoiceFileHandler;
import java.util.ArrayList;
import java.util.List;

public class InvoiceManager {
    private static InvoiceManager instance;
    private final InvoiceFileHandler fileHandler = new InvoiceFileHandler();
    private final List<Invoice> invoices = new ArrayList<>();

    private InvoiceManager() {
        invoices.addAll(fileHandler.loadInvoices());
    }

    public static InvoiceManager getInstance() {
        if (instance == null) instance = new InvoiceManager();
        return instance;
    }

    public int nextId() {
        int max = 0;
        for (Invoice i : invoices) {
            if (i.getId() > max) max = i.getId();
        }
        return max + 1;
    }

    public int nextItemId() {
        int max = 0;
        for (Invoice invoice : invoices) {
            for (InvoiceItem item : invoice.getItems()) {
                if (item.getId() > max) max = item.getId();
            }
        }
        return max + 1;
    }

    public int nextPaymentId() {
        int max = 0;
        for (Invoice invoice : invoices) {
            for (Payment payment : invoice.getPayments()) {
                if (payment.getId() > max) max = payment.getId();
            }
        }
        return max + 1;
    }

    public void addInvoice(Invoice invoice) {
        if (invoice == null) throw new IllegalArgumentException("Invoice required");
        if (getInvoiceById(invoice.getId()) != null)
            throw new IllegalArgumentException("Invoice ID already exists");
        invoices.add(invoice);
        save();
    }

    public Invoice getInvoiceById(int id) {
        for (Invoice invoice : invoices) {
            if (invoice.getId() == id) return invoice;
        }
        return null;
    }

    public List<Invoice> getAllInvoices() {
        return List.copyOf(invoices);
    }

    public List<Invoice> getInvoicesByPatient(int patientId) {
        List<Invoice> result = new ArrayList<>();
        for (Invoice invoice : invoices) {
            if (invoice.getPatientId() == patientId) result.add(invoice);
        }
        return result;
    }

    // call after adding a payment or changing the discount
    public void save() {
        fileHandler.saveInvoices(invoices);
    }
}