package design.person;
import exception.ValidationException;

import java.time.LocalTime;
public class Doctor extends SystemUser{
    private int departmentId;
    private String specialty;
    private LocalTime workStart;
    private LocalTime workEnd;
    private int appointmentMinutes;   // length of one appointment
    private double consultationFee;
    private boolean active;

    // used when adding a new doctor (starts active)
    public Doctor(int id, String name, String phone, String username, String password,
                  int departmentId, String specialty, LocalTime workStart, LocalTime workEnd,
                  int appointmentMinutes, double consultationFee) {
        this(id, name, phone, username, password, departmentId, specialty,
                workStart, workEnd, appointmentMinutes, consultationFee, true);
    }

    // used when loading a saved doctor from the file
    public Doctor(int id, String name, String phone, String username, String password,
                  int departmentId, String specialty, LocalTime workStart, LocalTime workEnd,
                  int appointmentMinutes, double consultationFee, boolean active) {
        super(id, name, phone, username, password);
        setDepartmentId(departmentId);
        this.specialty = text(specialty);
        setWorkingHours(workStart, workEnd);
        setAppointmentMinutes(appointmentMinutes);
        setConsultationFee(consultationFee);
        this.active = active;
    }

    public int getDepartmentId() { return departmentId; }
    public String getSpecialty() { return specialty; }
    public LocalTime getWorkStart() { return workStart; }
    public LocalTime getWorkEnd() { return workEnd; }
    public int getAppointmentMinutes() { return appointmentMinutes; }
    public double getConsultationFee() { return consultationFee; }
    
    @Override 
    public boolean isActive() { return active; }

    public void setDepartmentId(int departmentId) {
        if (departmentId <= 0) throw new ValidationException("Department is required");
        this.departmentId = departmentId;
    }

    public void setSpecialty(String specialty) { this.specialty = text(specialty); }

    public void setWorkingHours(LocalTime start, LocalTime end) {
        if (start == null || end == null || !start.isBefore(end)) {
            throw new ValidationException("Working hours are invalid");
        }
        this.workStart = start;
        this.workEnd = end;
    }

    public void setAppointmentMinutes(int minutes) {
        if (minutes <= 0) throw new ValidationException("Appointment length must be positive");
        this.appointmentMinutes = minutes;
    }

    public void setConsultationFee(double fee) {
        if (fee < 0) throw new ValidationException("Fee cannot be negative");
        this.consultationFee = fee;
    }

    public void deactivate() { active = false; }
    public void activate() { active = true; }


    // true if an appointment starting at this time fits inside the working hours
    public boolean isWorkingAt(LocalTime time) {
        return !time.isBefore(workStart)
            && !time.plusMinutes(appointmentMinutes).isAfter(workEnd);
    }

    @Override
    public Role getRole() { return Role.DOCTOR; }
}