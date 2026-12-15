package design.item.appointments.state;
import design.item.appointments.Appointment;
import design.item.appointments.AppointmentStatus;

public class BookedState extends AppointmentState {
    public AppointmentStatus getStatus() { return AppointmentStatus.BOOKED; }

    @Override public void checkIn(Appointment a)    { a.setState(new CheckedInState()); }
    @Override public void cancel(Appointment a)     { a.setState(new CancelledState()); }
    @Override public void markNoShow(Appointment a) { a.setState(new NoShowState()); }
    @Override public void reschedule(Appointment a) { /* allowed, nothing to change */ }
}
