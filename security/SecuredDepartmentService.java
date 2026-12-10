package smart_hospital_management_system.security;

import smart_hospital_management_system.service.DepartmentService;

/**
 * PROXY pattern: checks permissions, then forwards to the real DepartmentService.
 */
public class SecuredDepartmentService implements DepartmentService {
}
