package design.item.appointments.state;
import design.item.appointments.AppointmentStatus;

public class CompletedState extends AppointmentState {
    public AppointmentStatus getStatus() { return AppointmentStatus.COMPLETED; }
}