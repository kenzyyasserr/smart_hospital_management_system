package smart_hospital_management_system.security;

import smart_hospital_management_system.service.DashboardService;

/**
 * PROXY pattern: checks permissions, then forwards to the real DashboardService.
 */
public class SecuredDashboardService implements DashboardService {
}
