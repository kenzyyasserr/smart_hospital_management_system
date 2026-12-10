package smart_hospital_management_system.security;

import smart_hospital_management_system.service.UserService;

/**
 * PROXY pattern: checks permissions, then forwards to the real UserService.
 */
public class SecuredUserService implements UserService {
}
