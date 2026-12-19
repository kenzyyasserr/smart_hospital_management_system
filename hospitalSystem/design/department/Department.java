package design.department;
import exception.ValidationException;
import design.Entity;

public class Department extends Entity {
    private String name;

    public Department(int id, String name) {
        super(id);
        setName(name);
    }

    public String getName() { return name; }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new ValidationException("Department name is required");
        }
        this.name = name.trim();
    }
}