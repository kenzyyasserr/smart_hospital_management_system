package design.person;
import exception.ValidationException;

import java.time.LocalDate;
import java.time.Period;

public class Patient extends Person {
    private String address;
    private LocalDate dateOfBirth;
    private String emergencyContact;
    private String allergies;

    public Patient(int id, String name, String phone, String address,
                   LocalDate dateOfBirth, String emergencyContact, String allergies) {
        super(id, name, phone);
        setDateOfBirth(dateOfBirth);
        this.address = text(address);
        this.emergencyContact = text(emergencyContact);
        this.allergies = text(allergies);
    }

    public String getAddress() { return address; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public String getEmergencyContact() { return emergencyContact; }
    public String getAllergies() { return allergies; }

    public int getAge() {
        return Period.between(dateOfBirth, LocalDate.now()).getYears();
    }

    public void setAddress(String address) { this.address = text(address); }
    public void setEmergencyContact(String contact) { this.emergencyContact = text(contact); }
    public void setAllergies(String allergies) { this.allergies = text(allergies); }

    public void setDateOfBirth(LocalDate dateOfBirth) {
        if (dateOfBirth == null || dateOfBirth.isAfter(LocalDate.now())) {
            throw new ValidationException("Invalid date of birth");
        }
        this.dateOfBirth = dateOfBirth;
    }
}