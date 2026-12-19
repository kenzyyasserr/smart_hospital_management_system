package facade;

import java.time.LocalDate;

public class PatientRow {
    public int id;
    public String name;
    public String phone;
    public int age;
    public LocalDate lastVisit;   // null if the patient never had a consultation
}