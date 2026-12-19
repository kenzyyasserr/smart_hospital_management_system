package services;
import exception.HospitalException;
import exception.ValidationException;

import design.department.Department;
import design.item.appointments.Appointment;
import design.person.Doctor;
import managers.AppointmentManager;
import managers.DepartmentManager;
import managers.PersonManagers.DoctorManager;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public class DoctorService {
    private final DoctorManager doctors = DoctorManager.getInstance();
    private final DepartmentManager departments = DepartmentManager.getInstance();
    private final AppointmentManager appointments = AppointmentManager.getInstance();
    private final UserService users = new UserService();

    // ---------- doctors ----------
    // "add doctors", "assign departments and specialties", "define schedules, durations, fees"
    public Doctor addDoctor(String name, String phone, String username, String password,
                            int departmentId, String specialty,
                            LocalTime workStart, LocalTime workEnd,
                            int appointmentMinutes, double consultationFee) {
        getDepartment(departmentId);   // the department must exist
        if (users.isUsernameTaken(username)) {
            throw new ValidationException("Username already taken");
        }

        Doctor doctor = new Doctor(doctors.nextId(), name, phone, username, password,
                departmentId, specialty, workStart, workEnd,
                appointmentMinutes, consultationFee);
        doctors.addDoctor(doctor);
        return doctor;
    }

    // "edit doctors": personal details, department, specialty and fee
    public void updateDoctor(int doctorId, String name, String phone,
                             int departmentId, String specialty, double consultationFee) {
        Doctor doctor = get(doctorId);
        getDepartment(departmentId);

        doctor.setName(name);
        doctor.setPhone(phone);
        doctor.setDepartmentId(departmentId);
        doctor.setSpecialty(specialty);
        doctor.setConsultationFee(consultationFee);
        doctors.save();
    }

    // "define working schedules and appointment durations"
    // refuses a change that would leave existing appointments outside the new hours
    public void updateSchedule(int doctorId, LocalTime start, LocalTime end, int minutes) {
        Doctor doctor = get(doctorId);

        if (start == null || end == null || !start.isBefore(end)) {
            throw new ValidationException("Working hours are invalid");
        }
        if (minutes <= 0) {
            throw new ValidationException("Appointment length must be positive");
        }

        int outside = 0;
        for (Appointment a : appointments.getAppointmentsByDoctor(doctorId)) {
            if (!isUpcoming(a)) continue;
            boolean fits = !a.getTime().isBefore(start)
                        && !a.getTime().plusMinutes(minutes).isAfter(end);
            if (!fits) outside++;
        }
        if (outside > 0) {
            throw new HospitalException(outside + " upcoming appointment(s) would fall "
                    + "outside the new schedule. Reschedule them first.");
        }

        doctor.setWorkingHours(start, end);
        doctor.setAppointmentMinutes(minutes);
        doctors.save();
    }

    // "deactivate doctors"
    public void deactivate(int doctorId) {
        Doctor doctor = get(doctorId);

        int upcoming = 0;
        for (Appointment a : appointments.getAppointmentsByDoctor(doctorId)) {
            if (isUpcoming(a)) upcoming++;
        }
        if (upcoming > 0) {
            throw new HospitalException("This doctor still has " + upcoming
                    + " upcoming appointment(s). Reschedule or cancel them first.");
        }

        doctor.deactivate();
        doctors.save();
    }

    public void activate(int doctorId) {
        get(doctorId).activate();
        doctors.save();
    }

    // ---------- viewing ----------
    public Doctor getDoctor(int doctorId) { return get(doctorId); }
    public List<Doctor> getAllDoctors() { return doctors.getAll(); }
    public List<Doctor> getActiveDoctors() { return doctors.getActiveDoctors(); }

    public List<Doctor> getDoctorsByDepartment(int departmentId) {
        return doctors.getActiveDoctorsByDepartment(departmentId);
    }

    // "view each doctor's schedule and appointments"
    // the working hours are on the Doctor object, the day-by-day view
    // comes from AppointmentService.getDoctorSchedule(...)
    public List<Appointment> getAppointments(int doctorId) {
        get(doctorId);
        return appointments.getAppointmentsByDoctor(doctorId);
    }

    // ---------- departments ----------
    // "support adding departments without major changes"
    public Department addDepartment(String name) {
        Department department = new Department(departments.nextId(), name);
        departments.addDepartment(department);   // refuses a name that already exists
        return department;
    }

    public void renameDepartment(int departmentId, String newName) {
        Department department = getDepartment(departmentId);
        if (newName == null || newName.isBlank()) {
            throw new ValidationException("Department name is required");
        }

        Department sameName = departments.getDepartmentByName(newName);
        if (sameName != null && sameName.getId() != departmentId) {
            throw new ValidationException("This department already exists");
        }

        department.setName(newName);
        departments.save();
    }

    public List<Department> getDepartments() {
        return departments.getAll();
    }

    // ---------- helpers ----------
    private Doctor get(int doctorId) {
        Doctor doctor = doctors.getById(doctorId);
        if (doctor == null) throw new HospitalException("Doctor not found");
        return doctor;
    }

    private Department getDepartment(int departmentId) {
        Department department = departments.getById(departmentId);
        if (department == null) throw new HospitalException("Department not found");
        return department;
    }

    // still holds a slot, and today or later
    private boolean isUpcoming(Appointment a) {
        return a.isActive() && !a.getDate().isBefore(LocalDate.now());
    }
}