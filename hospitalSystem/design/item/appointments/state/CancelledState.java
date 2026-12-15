package design.item.appointments.state;
import design.item.appointments.AppointmentStatus;

public class CancelledState extends AppointmentState {
    public AppointmentStatus getStatus() { return AppointmentStatus.CANCELLED; }
}