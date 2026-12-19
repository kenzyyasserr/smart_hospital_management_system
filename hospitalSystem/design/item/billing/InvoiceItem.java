package design.item.billing;
import exception.ValidationException;

import design.Entity;

public class InvoiceItem extends Entity {
    private int invoiceId;
    private String description; // like "Consultation fee", "Paracetamol", "Blood test"
    private int quantity;
    private double unitPrice;

    public InvoiceItem(int id, int invoiceId, String description, int quantity, double unitPrice) {
        super(id);
        if (quantity<=0 || unitPrice<0) {
            throw new ValidationException("Invalid quantity or price");
        }
        this.invoiceId = invoiceId;
        this.description = description;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    public int getInvoiceId() { 
        return invoiceId; 
    }
    public String getDescription() { 
        return description; 
    }
    public int getQuantity() { 
        return quantity;
    }
    public double getUnitPrice() { 
        return unitPrice; 
    }
    public double getSubtotal() { 
        return quantity * unitPrice; 
    }
}