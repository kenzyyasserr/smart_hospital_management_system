package services;

import design.queue.*;
import design.item.appointments.Appointment;
import design.person.Doctor;
import managers.*;
import managers.PersonManagers.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class AppointmentService {
    private final AppointmentManager appointments = AppointmentManager.getInstance();
    private final DoctorManager doctors = DoctorManager.getInstance();
    private final PatientManager patients = PatientManager.getInstance();
    private final DepartmentManager departments = DepartmentManager.getInstance();
    private final QueueManager queue = QueueManager.getInstance();

    // ---------- booking ----------
    public Appointment book(int patientId, int doctorId, LocalDate date, LocalTime time) {
        if (patients.getById(patientId) == null)
            throw new IllegalArgumentException("Patient not found");

        // the list already leaves out past times, times outside working hours and taken slots
        if (!getAvailableSlots(doctorId, date).contains(time))
            throw new IllegalArgumentException("That time is not available for this doctor");

        Appointment appointment = new Appointment(appointments.nextId(), patientId, doctorId, date, time);
        appointments.addAppointment(appointment);
        return appointment;
    }

    // "with a doctor or department": picks the first doctor in the department who is free
    public Appointment bookByDepartment(int patientId, int departmentId, LocalDate date, LocalTime time) {
        if (departments.getById(departmentId) == null)
            throw new IllegalArgumentException("Department not found");

        for (Doctor doctor : doctors.getActiveDoctorsByDepartment(departmentId)) {
            if (getAvailableSlots(doctor.getId(), date).contains(time)) {
                return book(patientId, doctor.getId(), date, time);
            }
        }
        throw new IllegalArgumentException("No doctor in this department is free at that time");
    }

    // ---------- slots ----------
    // "view available slots"
    public List<LocalTime> getAvailableSlots(int doctorId, LocalDate date) {
        Doctor doctor = getActiveDoctor(doctorId);
        List<LocalTime> result = new ArrayList<>();
        if (date.isBefore(LocalDate.now())) return result;

        LocalTime time = doctor.getWorkStart();
        while (doctor.isWorkingAt(time)) {
            boolean alreadyPassed = date.equals(LocalDate.now()) && time.isBefore(LocalTime.now());
            if (!alreadyPassed && !appointments.isSlotTaken(doctorId, date, time)) {
                result.add(time);
            }
            LocalTime next = time.plusMinutes(doctor.getAppointmentMinutes());
            if (next.isBefore(time)) break;   // went past midnight
            time = next;
        }
        return result;
    }

    // "view occupied slots"
    public List<Appointment> getOccupiedSlots(int doctorId, LocalDate date) {
        List<Appointment> result = new ArrayList<>();
        for (Appointment a : appointments.getAppointmentsByDoctorAndDate(doctorId, date)) {
            if (a.isActive()) result.add(a);
        }
        return result;
    }

    // ---------- changing appointments ----------
    public void reschedule(int appointmentId, LocalDate newDate, LocalTime newTime) {
        Appointment appointment = get(appointmentId);

        if (!getAvailableSlots(appointment.getDoctorId(), newDate).contains(newTime))
            throw new IllegalArgumentException("That time is not available for this doctor");

        appointment.reschedule(newDate, newTime);   // the state decides if it is allowed
        appointments.save();
    }

    public void cancel(int appointmentId) {
        Appointment appointment = get(appointmentId);
        appointment.cancel();

        // if the patient was already in the queue, take them out of it
        QueueEntry entry = queue.getByAppointment(appointmentId);
        if (entry != null) entry.cancel();

        appointments.save();
        queue.save();
    }

    public void markNoShow(int appointmentId) {
        get(appointmentId).markNoShow();
        appointments.save();
    }

    // ---------- schedules ----------
    public List<Appointment> getDailySchedule(LocalDate date) {
        return appointments.getAppointmentsByDate(date);
    }

    // pass the first day of the week; shows 7 days
    public List<Appointment> getWeeklySchedule(LocalDate firstDay) {
        return appointments.getAppointmentsBetween(firstDay, firstDay.plusDays(6));
    }

    public List<Appointment> getDoctorSchedule(int doctorId, LocalDate date) {
        return appointments.getAppointmentsByDoctorAndDate(doctorId, date);
    }

    public List<Appointment> getDoctorWeeklySchedule(int doctorId, LocalDate firstDay) {
        List<Appointment> result = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            result.addAll(appointments.getAppointmentsByDoctorAndDate(doctorId, firstDay.plusDays(i)));
        }
        return result;
    }

    public List<Appointment> getPatientAppointments(int patientId) {
        return appointments.getAppointmentsByPatient(patientId);
    }

    // ---------- helpers ----------
    private Appointment get(int id) {
        Appointment appointment = appointments.getById(id);
        if (appointment == null) throw new IllegalArgumentException("Appointment not found");
        return appointment;
    }

    private Doctor getActiveDoctor(int doctorId) {
        Doctor doctor = doctors.getById(doctorId);
        if (doctor == null) throw new IllegalArgumentException("Doctor not found");
        if (!doctor.isActive()) throw new IllegalStateException("This doctor is not active");
        return doctor;
    }
}