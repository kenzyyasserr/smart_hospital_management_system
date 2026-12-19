package design.item.billing;
import exception.HospitalException;
import exception.ValidationException;

import design.Entity;
import java.util.ArrayList;
import java.util.List;
import java.time.LocalDate;

public class Invoice extends Entity {
    private int patientId;
    private int consultationId;
    private LocalDate date;
    private double discountPercent; 
    private List<InvoiceItem> items = new ArrayList<>();
    private List<Payment> payments = new ArrayList<>();
    private InvoiceType type;

    public Invoice(int id, int patientId, int consultationId, InvoiceType type,
                LocalDate date, double discountPercent) {
        super(id);
        if (type == null) throw new ValidationException("Invoice type required");
        this.patientId = patientId;
        this.consultationId = consultationId;
        this.type = type;
        this.date = date;
        setDiscountPercent(discountPercent);
    }

    //*****getters and setters*****
    public int getPatientId() { 
        return patientId; 
    }
    public InvoiceType getType() { 
        return type; 
    }
    public int getConsultationId() {
        return consultationId; 
    }
    public LocalDate getDate() {
        return date; 
    }
    public double getDiscountPercent() { 
        return discountPercent;
    }

    public void setDiscountPercent(double d) {
        if (d<0 || d>100) {
            throw new ValidationException("Discount must be between 0 and 100");
        }
        this.discountPercent = d;
    }
    // *****invoice items*****
    public void addItem(InvoiceItem item) { 
        items.add(item); 
    }
    public List<InvoiceItem> getItems() { 
        return List.copyOf(items); 
    }
    // *****calculations*****
    public double getSubtotal() {
        double sum = 0;
        for (InvoiceItem i:items) {
            sum += i.getSubtotal();
        }
        return sum;
    }

    public double getTotal() {
        return getSubtotal() * (1 - discountPercent/100);
    }

    public double getAmountPaid() {
        double sum = 0;
        for (Payment p:payments){
            sum += p.getAmount();
        }
        return sum;
    }

    public double getBalance() {
        return getTotal() - getAmountPaid(); 
    }

    public boolean isPaid() {
        return getBalance() <= 0.001; 
    }

    // UNPAID -> PARTIALLY_PAID -> PAID, worked out from the payments so it can never disagree with them
    public InvoiceStatus getStatus() {
        if (isPaid()) return InvoiceStatus.PAID;
        if (getAmountPaid() > 0) return InvoiceStatus.PARTIALLY_PAID;
        return InvoiceStatus.UNPAID;
    }

    // *****payments*****
    public void addPayment(Payment p) {
        if (isPaid()) {
            throw new HospitalException("Invoice is already fully paid");
        }
        if (p.getAmount() > getBalance() + 0.001) {
            throw new ValidationException("Payment exceeds remaining balance");
        }
        payments.add(p);
    }

    public List<Payment> getPayments() { return List.copyOf(payments); }

    // Used only when loading from CSV (skips validation)
    public void loadPayment(Payment p) { 
        payments.add(p); 
    }

}