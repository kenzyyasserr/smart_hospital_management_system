package design.person;

public abstract class SystemUser extends Person
{
    private String username;
    private String password;

    public SystemUser(int id, String name, String phone, String username, String password){
        super(id, name, phone);
        this.username = username;
        this.password = password;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getUsername() {
        return username;
    }
}