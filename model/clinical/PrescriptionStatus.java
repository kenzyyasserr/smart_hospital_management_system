package smart_hospital_management_system.model.clinical;

/**
 * Lifecycle of a prescription (supports partial fulfillment and rejection).
 */
public enum PrescriptionStatus {
    PENDING,
    PARTIALLY_DISPENSED,
    DISPENSED,
    REJECTED
}
