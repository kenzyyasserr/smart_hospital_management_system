package managers;

import design.item.appointments.*;
import fileHandling.AppointmentFileHandler;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class AppointmentManager {
    private static AppointmentManager instance;
    private final AppointmentFileHandler fileHandler = new AppointmentFileHandler();
    private final List<Appointment> appointments = new ArrayList<>();

    private AppointmentManager() {
        appointments.addAll(fileHandler.loadAppointments());
    }

    public static AppointmentManager getInstance() {
        if (instance == null) instance = new AppointmentManager();
        return instance;
    }

    public int nextId() {
        int max = 0;
        for (Appointment a : appointments) {
            if (a.getId() > max) max = a.getId();
        }
        return max + 1;
    }

    public void addAppointment(Appointment appointment) {
        if (appointment == null) throw new IllegalArgumentException("Appointment required");
        if (getAppointmentById(appointment.getId()) != null)
            throw new IllegalArgumentException("Appointment ID already exists");
        appointments.add(appointment);
        save();
    }

    public Appointment getAppointmentById(int id) {
        for (Appointment a : appointments) {
            if (a.getId() == id) return a;
        }
        return null;
    }

    public List<Appointment> getAllAppointments() {
        return sorted(appointments);
    }

    public List<Appointment> getAppointmentsByPatient(int patientId) {
        List<Appointment> result = new ArrayList<>();
        for (Appointment a : appointments) {
            if (a.getPatientId() == patientId) result.add(a);
        }
        return sorted(result);
    }

    public List<Appointment> getAppointmentsByDoctor(int doctorId) {
        List<Appointment> result = new ArrayList<>();
        for (Appointment a : appointments) {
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
        for (Appointment a : appointments) {
            if (!a.getDate().isBefore(from) && !a.getDate().isAfter(to)) {
                result.add(a);
            }
        }
        return sorted(result);
    }

    // one doctor's schedule for one day
    public List<Appointment> getAppointmentsByDoctorAndDate(int doctorId, LocalDate date) {
        List<Appointment> result = new ArrayList<>();
        for (Appointment a : appointments) {
            if (a.getDoctorId() == doctorId && a.getDate().equals(date)) {
                result.add(a);
            }
        }
        return sorted(result);
    }

    // true if the doctor already has an active appointment at that time
    // (cancelled / completed / no-show ones don't block the slot)
    public boolean isSlotTaken(int doctorId, LocalDate date, LocalTime time) {
        for (Appointment a : appointments) {
            if (a.getDoctorId() == doctorId && a.getDate().equals(date)
                    && a.getTime().equals(time) && a.isActive()) {
                return true;
            }
        }
        return false;
    }

    // call after checkIn / start / complete / cancel / markNoShow / reschedule
    public void save() {
        fileHandler.saveAppointments(appointments);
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