package smart_hospital_management_system.security;

import smart_hospital_management_system.service.BillingService;

/**
 * PROXY pattern: checks permissions, then forwards to the real BillingService.
 */
public class SecuredBillingService implements BillingService {
}
