package design.person;

import design.Entity;
import java.time.LocalDate;

public abstract class Person extends Entity{
    protected String name;
    protected String phone;
    protected LocalDate dateOfBirth;
    
    public Person(int id, String name, String phone) {
        super(id);
        this.name = name;
        this.phone = phone;
    }

    public String getName(){
        return name;
    }

    public void setName(String name){
        this.name = name;
    }

    public String getPhone(){
        return phone;
    }

    public void setPhone(String phone){
        this.phone = phone;
    }

    public LocalDate getDateOfBirth(){
        return dateOfBirth;
    }

    public void getDateOfBirth(LocalDate dateOfBirth){
        this.dateOfBirth = dateOfBirth;
    }


}