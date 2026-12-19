package design.item.billing;
import exception.HospitalException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class InvoiceBuilder {
    private final int invoiceId;
    private int nextItemId;              // counts up for every item we create
    private final int patientId;
    private final int consultationId;
    private final InvoiceType type;

    private LocalDate date = LocalDate.now();
    private double discountPercent = 0;
    private final List<InvoiceItem> items = new ArrayList<>();

    // the service gets invoiceId and firstItemId from InvoiceManager (nextId, nextItemId)
    public InvoiceBuilder(int invoiceId, int firstItemId, int patientId,
                          int consultationId, InvoiceType type) {
        this.invoiceId = invoiceId;
        this.nextItemId = firstItemId;
        this.patientId = patientId;
        this.consultationId = consultationId;
        this.type = type;
    }

    public InvoiceBuilder date(LocalDate date) {
        this.date = date;
        return this;
    }

    public InvoiceBuilder discount(double percent) {
        this.discountPercent = percent;   // Invoice checks it is between 0 and 100
        return this;
    }

    public InvoiceBuilder addConsultationFee(double fee) {
        return addItem("Consultation fee", 1, fee);
    }

    public InvoiceBuilder addMedication(String name, int quantity, double unitPrice) {
        return addItem(name, quantity, unitPrice);
    }

    public InvoiceBuilder addItem(String description, int quantity, double unitPrice) {
        items.add(new InvoiceItem(nextItemId++, invoiceId, description, quantity, unitPrice));
        return this;
    }

    public Invoice build() {
        if (items.isEmpty()) {
            throw new HospitalException("An invoice needs at least one item");
        }
        Invoice invoice = new Invoice(invoiceId, patientId, consultationId, type, date, discountPercent);
        for (InvoiceItem item : items) {
            invoice.addItem(item);
        }
        return invoice;
    }
}