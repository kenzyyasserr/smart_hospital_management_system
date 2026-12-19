package design.item.appointments.state;
import exception.HospitalException;
import exception.ValidationException;

import design.item.appointments.Appointment;
import design.item.appointments.AppointmentStatus;

public abstract class AppointmentState {

    // the file stores the status as text, this turns it back into a state object
    public static AppointmentState fromStatus(AppointmentStatus status) {
         switch (status) {
            case BOOKED:      return new BookedState();
            case CHECKED_IN:  return new CheckedInState();
            case IN_PROGRESS: return new InProgressState();
            case COMPLETED:   return new CompletedState();
            case CANCELLED:   return new CancelledState();
            case NO_SHOW:     return new NoShowState();
            default: throw new ValidationException("Unknown status: " + status);
        }
    }

    public abstract AppointmentStatus getStatus();

    // every action is refused by default, each state only overrides what it allows
    public void checkIn(Appointment a)     { refuse("checked in"); }
    public void start(Appointment a)       { refuse("started"); }
    public void complete(Appointment a)    { refuse("completed"); }
    public void cancel(Appointment a)      { refuse("cancelled"); }
    public void markNoShow(Appointment a)  { refuse("marked as no-show"); }
    public void reschedule(Appointment a)  { refuse("rescheduled"); }

    private void refuse(String action) {
        throw new HospitalException(
                "An appointment that is " + getStatus() + " cannot be " + action);
    }
}