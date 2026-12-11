package design.item.billing;
import java.time.LocalDate;

import design.Entity;

public class Payment extends Entity {
    private int invoiceId;
    private double amount;
    private String method;   // "cash", "card", ...
    private LocalDate date;

    public Payment(int id, int invoiceId, double amount, String method, LocalDate date) {
        super(id);
        if (amount <= 0) {
            throw new IllegalArgumentException("Payment amount must be positive");
        }
        this.invoiceId = invoiceId;
        this.amount = amount;
        this.method = method;
        this.date = date;
    }

    public int getInvoiceId() {
        return invoiceId; 
    }
    public double getAmount() {
        return amount; 
    }
    public String getMethod() {
        return method; 
    }
    public LocalDate getDate() { 
        return date; 
    }

    @Override
    public String toCsv() {
        return id + "," + invoiceId + "," + amount + "," + method + "," + date;
    }
}