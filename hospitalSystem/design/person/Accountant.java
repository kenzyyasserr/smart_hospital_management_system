package design.person;

import design.Role;

public class Accountant extends SystemUser {
    public Accountant(int id, String name, String phone, String username, String password) {
        super(id, name, phone, username, password);
    }

    @Override
    public Role getRole() { return Role.ACCOUNTANT; }
}