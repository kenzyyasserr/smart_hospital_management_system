package smart_hospital_management_system.repository.mapper;

import smart_hospital_management_system.repository.CsvMapper;
import smart_hospital_management_system.model.user.SystemUser;

/**
 * Maps SystemUser to and from its CSV file. Uses the user factory to build the right SystemUser subclass.
 */
public class UserCsvMapper implements CsvMapper<SystemUser> {
}
