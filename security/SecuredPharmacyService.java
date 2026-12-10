package smart_hospital_management_system.security;

import smart_hospital_management_system.service.PharmacyService;

/**
 * PROXY pattern: checks permissions, then forwards to the real PharmacyService.
 */
public class SecuredPharmacyService implements PharmacyService {
}
