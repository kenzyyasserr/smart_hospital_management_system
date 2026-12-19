package design.person;
import exception.ValidationException;

public abstract class SystemUser extends Person {
    private String username;
    private String password;

    public SystemUser(int id, String name, String phone, String username, String password) {
        super(id, name, phone);
        setUsername(username);
        setPassword(password);
    }

    // each kind of user says what role it has
    public abstract Role getRole();

    public String getUsername() { return username; }
    public String getPassword() { return password; }   // needed by the file handler
    
    // every user is active unless a subclass says otherwise (Doctor can be deactivated)
    public boolean isActive() { return true; }

    public void setUsername(String username) {
        checkValid(username, "Username");
        this.username = username.trim();
    }

    public void setPassword(String password) {
        checkValid(password, "Password");
        this.password = password;
    }

    public boolean checkPassword(String attempt) {
        return password.equals(attempt);
    }

    // commas and line breaks would break the saved file
    private static void checkValid(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(field + " is required");
        }
        if (value.contains(",") || value.contains("\n") || value.contains("\r")) {
            throw new ValidationException(field + " cannot contain commas or line breaks");
        }
    }
}