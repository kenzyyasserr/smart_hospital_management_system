package design.item.appointments.state;

import design.item.appointments.AppointmentStatus;

public class NoShowState extends AppointmentState {
    public AppointmentStatus getStatus() { return AppointmentStatus.NO_SHOW; }
}
