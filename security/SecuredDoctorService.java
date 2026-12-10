package smart_hospital_management_system.security;

import smart_hospital_management_system.service.DoctorService;

/**
 * PROXY pattern: checks permissions, then forwards to the real DoctorService.
 */
public class SecuredDoctorService implements DoctorService {
}
