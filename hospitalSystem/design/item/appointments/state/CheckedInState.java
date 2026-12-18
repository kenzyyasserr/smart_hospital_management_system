package design.item.appointments.state;
import design.item.appointments.Appointment;
import design.item.appointments.AppointmentStatus;

public class CheckedInState extends AppointmentState {
    public AppointmentStatus getStatus() { return AppointmentStatus.CHECKED_IN; }

    @Override public void start(Appointment a)  { a.setState(new InProgressState()); }
    @Override public void cancel(Appointment a) { a.setState(new CancelledState()); }
    @Override public void markNoShow(Appointment a) { a.setState(new NoShowState()); }
}