package services;
import exception.HospitalException;

import design.queue.QueueEntry;
import design.item.appointments.Appointment;
import managers.AppointmentManager;
import managers.QueueManager;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class QueueService {
    private final AppointmentManager appointments = AppointmentManager.getInstance();
    private final QueueManager queue = QueueManager.getInstance();

    // "check patients in when they arrive" + "assign queue tokens"
    public QueueEntry checkIn(int appointmentId, boolean priority) {
        Appointment appointment = appointments.getById(appointmentId);
        if (appointment == null) throw new HospitalException("Appointment not found");
        if (!appointment.getDate().equals(LocalDate.now()))
            throw new HospitalException("Only today's appointments can be checked in");

        appointment.checkIn();   // throws if the appointment is not BOOKED

        QueueEntry entry = new QueueEntry(queue.nextId(), appointment.getPatientId(),
                appointment.getDoctorId(), appointmentId, queue.nextToken(),
                priority, LocalDateTime.now());

        appointments.save();
        queue.addEntry(entry);
        return entry;
    }

    // "display waiting patients and their status"
    public List<QueueEntry> getTodaysQueue() {
        return queue.getTodaysEntries();
    }

    // one doctor's waiting list, in calling order
    public List<QueueEntry> getWaiting(int doctorId) {
        return queue.getWaitingByDoctor(doctorId);
    }

    // "allow doctors to call the next patient" (priority first)
    public QueueEntry callNext(int doctorId) {
        List<QueueEntry> waiting = queue.getWaitingByDoctor(doctorId);
        if (waiting.isEmpty()) throw new HospitalException("No patients are waiting");

        QueueEntry next = waiting.get(0);
        next.call();
        queue.save();
        return next;
    }

    // "handle patients who do not respond when called"
    public void markNoResponse(int entryId) {
        QueueEntry entry = queue.getById(entryId);
        if (entry == null) throw new HospitalException("Queue entry not found");

        entry.markNoResponse();
        Appointment appointment = appointments.getById(entry.getAppointmentId());
        appointment.markNoShow();   // frees the slot

        queue.save();
        appointments.save();
    }
}