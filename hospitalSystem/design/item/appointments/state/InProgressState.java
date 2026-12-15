package design.item.appointments.state;
import design.item.appointments.Appointment;
import design.item.appointments.AppointmentStatus;

public class InProgressState extends AppointmentState {
    public AppointmentStatus getStatus() { return AppointmentStatus.IN_PROGRESS; }

    @Override public void complete(Appointment a) { a.setState(new CompletedState()); }
}