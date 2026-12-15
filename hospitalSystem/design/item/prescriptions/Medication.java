
package design.item.prescriptions;

import design.Entity;


public class Medication extends Entity {
    private String name;
    private String strength;
    private String form;
    private double unitPrice;
    private int stockQuantity;
    private int reorderLevel;

    public Medication(int id, String name, String strength, String form,
                      double unitPrice, int stockQuantity, int reorderLevel) {
        super(id);
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Name required");
        if (unitPrice < 0 || stockQuantity < 0 || reorderLevel < 0)
            throw new IllegalArgumentException("Values cannot be negative");
        this.name = name;
        this.strength = strength;
        this.form = form;
        this.unitPrice = unitPrice;
        this.stockQuantity = stockQuantity;
        this.reorderLevel = reorderLevel;
    }

    public String getName() { return name; }
    public int getStockQuantity() { return stockQuantity; }
    public boolean hasStock(int qty) { return qty > 0 && stockQuantity >= qty; }
    public boolean isLowStock() { return stockQuantity <= reorderLevel; }

    public void restock(int qty) {
        if (qty <= 0) throw new IllegalArgumentException("Quantity must be positive");
        stockQuantity += qty;
    }

    public void removeStock(int qty) {
        if (!hasStock(qty)) throw new IllegalArgumentException("Insufficient stock");
        stockQuantity -= qty;
    }
    public String getStrength() { return strength; }
    public String getForm() { return form; }
    public double getUnitPrice() { return unitPrice; }
    public int getReorderLevel() { return reorderLevel; }
}