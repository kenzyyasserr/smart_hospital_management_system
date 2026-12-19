package fileHandling;

import design.item.billing.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class InvoiceFileHandler {
    private static final String FILE = "data/invoices.csv";
    private static final String ITEMS_FILE = "data/invoice_items.csv";
    private static final String PAYMENTS_FILE = "data/payments.csv";

    public List<Invoice> loadInvoices() {
        // 1. load the invoices
        List<Invoice> result = new ArrayList<>();
        for (String line : FileHandler.readLines(FILE)) {
            if (!line.isBlank()) result.add(FileHandler.parse(FILE, line, this::invoiceFromLine));
        }

        // 2. load the items and attach each one to its invoice
        for (String line : FileHandler.readLines(ITEMS_FILE)) {
            if (line.isBlank()) continue;
            InvoiceItem item = FileHandler.parse(ITEMS_FILE, line, this::itemFromLine);
            Invoice owner = findInvoice(result, item.getInvoiceId());
            if (owner != null) owner.addItem(item);
        }

        // 3. load the payments and attach each one to its invoice
        for (String line : FileHandler.readLines(PAYMENTS_FILE)) {
            if (line.isBlank()) continue;
            Payment payment = FileHandler.parse(PAYMENTS_FILE, line, this::paymentFromLine);
            Invoice owner = findInvoice(result, payment.getInvoiceId());
            if (owner != null) owner.loadPayment(payment);   // skips the "already paid" checks
        }
        return result;
    }

    public void saveInvoices(List<Invoice> invoices) {
        List<String> invoiceLines = new ArrayList<>();
        List<String> itemLines = new ArrayList<>();
        List<String> paymentLines = new ArrayList<>();

        for (Invoice invoice : invoices) {
            invoiceLines.add(invoiceToLine(invoice));
            for (InvoiceItem item : invoice.getItems()) {
                itemLines.add(itemToLine(item));
            }
            for (Payment payment : invoice.getPayments()) {
                paymentLines.add(paymentToLine(payment));
            }
        }
        FileHandler.writeLines(FILE, invoiceLines);
        FileHandler.writeLines(ITEMS_FILE, itemLines);
        FileHandler.writeLines(PAYMENTS_FILE, paymentLines);
    }

    private Invoice findInvoice(List<Invoice> list, int id) {
        for (Invoice i : list) {
            if (i.getId() == id) return i;
        }
        return null;
    }

    // ---------- invoice ----------
    private String invoiceToLine(Invoice i) {
    return i.getId() + "," + i.getPatientId() + "," + i.getConsultationId() + ","
            + i.getType() + "," + i.getDate() + "," + i.getDiscountPercent();
    }

    private Invoice invoiceFromLine(String line) {
        String[] p = line.split(",", -1);
        return new Invoice(
                Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]),
                InvoiceType.valueOf(p[3]), LocalDate.parse(p[4]), Double.parseDouble(p[5]));
    }

    // ---------- invoice item ----------
    private String itemToLine(InvoiceItem i) {
        return i.getId() + "," + i.getInvoiceId() + ","
                + FileHandler.clean(i.getDescription()) + ","
                + i.getQuantity() + "," + i.getUnitPrice();
    }

    private InvoiceItem itemFromLine(String line) {
        String[] p = line.split(",", -1);
        return new InvoiceItem(
                Integer.parseInt(p[0]), Integer.parseInt(p[1]), p[2],
                Integer.parseInt(p[3]), Double.parseDouble(p[4]));
    }

    // ---------- payment ----------
    private String paymentToLine(Payment p) {
        return p.getId() + "," + p.getInvoiceId() + "," + p.getAmount() + ","
                + FileHandler.clean(p.getMethod()) + "," + p.getDate();
    }

    private Payment paymentFromLine(String line) {
        String[] p = line.split(",", -1);
        return new Payment(
                Integer.parseInt(p[0]), Integer.parseInt(p[1]),
                Double.parseDouble(p[2]), p[3], LocalDate.parse(p[4]));
    }
}
