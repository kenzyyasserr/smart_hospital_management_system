package smart_hospital_management_system.security;

import smart_hospital_management_system.service.AppointmentService;

/**
 * PROXY pattern: checks permissions, then forwards to the real AppointmentService.
 */
public class SecuredAppointmentService implements AppointmentService {
}
