package smart_hospital_management_system.security;

import smart_hospital_management_system.service.ConsultationService;

/**
 * PROXY pattern: checks permissions, then forwards to the real ConsultationService.
 */
public class SecuredConsultationService implements ConsultationService {
}
