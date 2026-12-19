package managers;
import exception.HospitalException;
import exception.ValidationException;

import design.item.appointments.*;
import fileHandling.AppointmentFileHandler;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class AppointmentManager extends EntityManager<Appointment>{
    private static AppointmentManager instance;
    private final AppointmentFileHandler fileHandler = new AppointmentFileHandler();

    private AppointmentManager() {
        items.addAll(fileHandler.loadAppointments());
    }

    public static AppointmentManager getInstance() {
        if (instance == null) instance = new AppointmentManager();
        return instance;
    }

    public void addAppointment(Appointment appointment) {
        if (appointment == null) throw new ValidationException("Appointment required");
        if (getById(appointment.getId()) != null)
            throw new HospitalException("Appointment ID already exists");
        addAndSave(appointment);
    }

    public List<Appointment> getAppointmentsByPatient(int patientId) {
        List<Appointment> result = new ArrayList<>();
        for (Appointment a : items) {
            if (a.getPatientId() == patientId) result.add(a);
        }
        return sorted(result);
    }

    public List<Appointment> getAppointmentsByDoctor(int doctorId) {
        List<Appointment> result = new ArrayList<>();
        for (Appointment a : items) {
            if (a.getDoctorId() == doctorId) result.add(a);
        }
        return sorted(result);
    }

    // daily schedule (all doctors)
    public List<Appointment> getAppointmentsByDate(LocalDate date) {
        return getAppointmentsBetween(date, date);
    }

    // weekly schedule: pass the first and last day of the week
    public List<Appointment> getAppointmentsBetween(LocalDate from, LocalDate to) {
        List<Appointment> result = new ArrayList<>();
        for (Appointment a : items) {
            if (!a.getDate().isBefore(from) && !a.getDate().isAfter(to)) {
                result.add(a);
            }
        }
        return sorted(result);
    }

    // one doctor's schedule for one day
    public List<Appointment> getAppointmentsByDoctorAndDate(int doctorId, LocalDate date) {
        List<Appointment> result = new ArrayList<>();
        for (Appointment a : items) {
            if (a.getDoctorId() == doctorId && a.getDate().equals(date)) {
                result.add(a);
            }
        }
        return sorted(result);
    }

    // true if the doctor already has an active appointment at that time
    // (cancelled / completed / no-show ones don't block the slot)
    public boolean isSlotTaken(int doctorId, LocalDate date, LocalTime time) {
        for (Appointment a : items) {
            if (a.getDoctorId() == doctorId && a.getDate().equals(date)
                    && a.getTime().equals(time) && a.isActive()) {
                return true;
            }
        }
        return false;
    }

    // call after checkIn / start / complete / cancel / markNoShow / reschedule
    @Override
    public void save() {
        fileHandler.saveAppointments(items);
    }

    // returns a copy ordered by date, then time (earliest first)
    private List<Appointment> sorted(List<Appointment> list) {
        List<Appointment> copy = new ArrayList<>(list);

        for (int i = 0; i < copy.size() - 1; i++) {
            for (int j = 0; j < copy.size() - 1 - i; j++) {
                if (comesAfter(copy.get(j), copy.get(j + 1))) {
                    // swap the two neighbours
                    Appointment temp = copy.get(j);
                    copy.set(j, copy.get(j + 1));
                    copy.set(j + 1, temp);
                }
            }
        }
        return copy;
    }

    // true if a happens later than b
    private boolean comesAfter(Appointment a, Appointment b) {
        if (a.getDate().isAfter(b.getDate())) return true;
        if (a.getDate().isBefore(b.getDate())) return false;
        return a.getTime().isAfter(b.getTime());   // same day, compare the time
    }
}