package design.item.billing;

// the invoice lifecycle from the specification (worked out from the payments, never stored)
public enum InvoiceStatus {
    UNPAID, PARTIALLY_PAID, PAID
}
