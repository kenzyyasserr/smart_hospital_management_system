package design.person;

import design.Role;

public class Administrator extends SystemUser {
    public Administrator(int id, String name, String phone, String username, String password) {
        super(id, name, phone, username, password);
    }

    @Override
    public Role getRole() { return Role.ADMINISTRATOR; }
}