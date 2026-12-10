package smart_hospital_management_system.repository;

import smart_hospital_management_system.model.common.Identifiable;

/**
 * File-based Repository: in-memory copy, safe save (temp file then replace), skips corrupted lines.
 */
public class FileRepository<T extends Identifiable> implements Repository<T> {
}
