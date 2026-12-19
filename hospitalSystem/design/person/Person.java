package design.person;
import exception.ValidationException;

import design.Entity;

public abstract class Person extends Entity {
    private String name;
    private String phone;

    public Person(int id, String name, String phone) {
        super(id);
        setName(name);
        setPhone(phone);
    }

    public String getName() { return name; }
    public String getPhone() { return phone; }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new ValidationException("Name is required");
        }
        this.name = name.trim();
    }

    public void setPhone(String phone) {
        if (phone == null || phone.isBlank()) {
            throw new ValidationException("Phone is required");
        }
        if (!phone.trim().matches("\\+?[0-9 \\-]{7,15}")) {
            throw new ValidationException("Phone must contain 7 to 15 digits (digits, spaces, - and + only)");
        }
        this.phone = phone.trim();
    }

    // turns null into "" and removes extra spaces
    protected static String text(String s) {
        return (s == null) ? "" : s.trim();
    }
}