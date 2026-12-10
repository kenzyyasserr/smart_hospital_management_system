package smart_hospital_management_system.model.user;

/**
 * Every action that needs authorization; checked by the security proxies.
 */
public enum Permission {
    MANAGE_USERS,
    MANAGE_DEPARTMENTS,
    MANAGE_DOCTORS,
    MANAGE_PATIENTS,
    VIEW_PATIENTS,
    VIEW_MEDICAL_HISTORY,
    MANAGE_APPOINTMENTS,
    VIEW_SCHEDULES,
    MANAGE_QUEUE,
    CALL_NEXT_PATIENT,
    CONDUCT_CONSULTATION,
    MANAGE_PRESCRIPTIONS,
    DISPENSE_MEDICATION,
    MANAGE_INVENTORY,
    MANAGE_BILLING,
    VIEW_BILLING,
    VIEW_DASHBOARD,
    VIEW_REPORTS
}
