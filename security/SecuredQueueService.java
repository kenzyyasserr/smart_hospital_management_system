package smart_hospital_management_system.security;

import smart_hospital_management_system.service.QueueService;

/**
 * PROXY pattern: checks permissions, then forwards to the real QueueService.
 */
public class SecuredQueueService implements QueueService {
}
