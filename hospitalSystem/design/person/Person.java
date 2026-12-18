package design.person;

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
            throw new IllegalArgumentException("Name is required");
        }
        this.name = name.trim();
    }

    public void setPhone(String phone) {
        if (phone == null || phone.isBlank()) {
            throw new IllegalArgumentException("Phone is required");
        }
        this.phone = phone.trim();
    }

    // turns null into "" and removes extra spaces
    protected static String text(String s) {
        return (s == null) ? "" : s.trim();
    }
}