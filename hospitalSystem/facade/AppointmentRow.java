package facade;

import design.item.appointments.AppointmentStatus;
import java.time.LocalDate;
import java.time.LocalTime;

public class AppointmentRow {
    public int appointmentId;
    public int patientId;
    public int doctorId;
    public LocalDate date;
    public LocalTime time;
    public String patientName;
    public String doctorName;
    public String departmentName;
    public AppointmentStatus status;
}