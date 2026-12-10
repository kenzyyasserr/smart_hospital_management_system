package smart_hospital_management_system.security;

import smart_hospital_management_system.service.PatientService;

/**
 * PROXY pattern: checks permissions, then forwards to the real PatientService.
 */
public class SecuredPatientService implements PatientService {
}
