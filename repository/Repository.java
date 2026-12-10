package smart_hospital_management_system.repository;

import smart_hospital_management_system.model.common.Identifiable;

/**
 * Generic data access: find, save, delete. Services depend on this, not on files.
 */
public interface Repository<T extends Identifiable> {
}
