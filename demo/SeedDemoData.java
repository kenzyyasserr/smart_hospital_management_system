package demo;
import design.department.Department;
import design.item.appointments.Appointment;
import design.item.billing.Invoice;
import design.item.consultations.Consultation;
import design.item.consultations.VitalSigns;
import design.item.prescriptions.Prescription;
import design.item.prescriptions.PrescriptionItem;
import design.person.Doctor;
import design.person.Patient;
import design.person.Role;
import facade.HospitalFacade;
import facade.PrescriptionLine;
import managers.AppointmentManager;
import services.PharmacyService.DispenseRequest;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

// One-off tool (NOT part of the application): fills an EMPTY data folder with demo data
// so the screens have something to show. It only uses the facade, so every rule is checked
// exactly as when a person uses the screens. Run it from the project folder (see seed_demo.bat / .sh).
public class SeedDemoData {
    static HospitalFacade admin, reception, pharmacist, accountant;
    static final LocalDate TODAY = LocalDate.now();

    public static void main(String[] args) {
        admin = HospitalFacade.login("admin", "admin123");
        if (admin.getAllStaff().size() > 1 || !admin.getAllDoctors().isEmpty()) {
            System.out.println("The data folder already has records, so nothing was added.");
            System.out.println("To start again: close the app, delete the files inside data/, then run this again.");
            System.exit(1);
        }

        // ---------- staff and doctors ----------
        admin.createStaff(Role.RECEPTIONIST, "Rania Samir", "01000000001", "reception", "reception123");
        admin.createStaff(Role.PHARMACIST, "Peter Nabil", "01000000002", "pharmacist", "pharmacist123");
        admin.createStaff(Role.ACCOUNTANT, "Amira Fathy", "01000000003", "accountant", "accountant123");
        reception = HospitalFacade.login("reception", "reception123");
        pharmacist = HospitalFacade.login("pharmacist", "pharmacist123");
        accountant = HospitalFacade.login("accountant", "accountant123");

        Doctor ahmed = doctor("Dr Ahmed Hassan", "01000000010", "dr.ahmed", "Cardiology", "Cardiologist", 9, 17, 500);
        Doctor sara = doctor("Dr Sara Mansour", "01000000011", "dr.sara", "Pediatrics", "Pediatrician", 9, 17, 350);
        Doctor khaled = doctor("Dr Khaled Fawzy", "01000000012", "dr.khaled", "Dermatology", "Dermatologist", 9, 15, 400);
        Doctor laila = doctor("Dr Laila Youssef", "01000000013", "dr.laila", "General Medicine", "GP", 8, 16, 300);

        // ---------- pharmacy stock (two low, one out of stock) ----------
        int paracetamol = med("Paracetamol", "500mg", "Tablet", 8, 120, 30);
        int amoxicillin = med("Amoxicillin", "250mg", "Capsule", 24, 50, 25);
        med("Ibuprofen", "400mg", "Tablet", 12, 18, 20);
        med("Insulin Glargine", "100 IU/ml", "Pen", 340, 8, 10);
        med("Salbutamol", "100mcg", "Inhaler", 95, 35, 10);
        med("Omeprazole", "20mg", "Capsule", 18, 0, 15);
        int cream = med("Hydrocortisone Cream", "1%", "Tube", 35, 40, 10);

        // ---------- patients ----------
        List<Patient> p = new ArrayList<>();
        p.add(patient("Mona Hassan", "01011111101", 1991, 3, 14, "Penicillin"));
        p.add(patient("Omar Ali", "01011111102", 2005, 7, 2, "None"));
        p.add(patient("Nour Samir", "01011111103", 1980, 11, 21, "None"));
        p.add(patient("Youssef Adel", "01011111104", 2018, 1, 9, "None"));
        p.add(patient("Salma Nabil", "01011111105", 1964, 5, 30, "Aspirin"));
        p.add(patient("Karim Mostafa", "01011111106", 1997, 9, 17, "None"));
        p.add(patient("Laila Mahmoud", "01011111107", 1975, 12, 3, "None"));
        p.add(patient("Sara Mohamed", "01011111108", 2020, 4, 25, "None"));
        p.add(patient("Omar Hassan", "01011111109", 1988, 6, 12, "None"));
        p.add(patient("Hana Ibrahim", "01011111110", 2001, 8, 8, "Lactose"));

        // ---------- coming days (booked through the normal booking rules) ----------
        book(p.get(0), ahmed, 1, 9, 0);
        book(p.get(1), sara, 1, 9, 30);
        book(p.get(2), khaled, 1, 10, 0);
        book(p.get(3), ahmed, 1, 10, 30);
        book(p.get(4), laila, 2, 11, 0);
        book(p.get(5), sara, 2, 10, 0);
        book(p.get(6), ahmed, 3, 9, 0);
        Appointment toCancel = book(p.get(7), khaled, 3, 11, 30);
        reception.cancelAppointment(toCancel.getId());

        // ---------- today: three finished visits ----------
        Consultation c1 = visit(p.get(0), ahmed, 9, 0, "Chest tightness when climbing stairs",
                new VitalSigns(36.6, 76, 16, 120, 80), "Stable angina, follow-up", "ECG normal. Review in two weeks.",
                line(paracetamol, 10, "1 tablet", "when needed", "5 days", "after food"));
        pharmacy(c1, paracetamol, 10);
        Invoice i1 = accountant.createConsultationInvoice(c1.getId(), 0);
        accountant.recordPayment(i1.getId(), i1.getTotal(), "Cash");                       // PAID
        accountant.createServiceInvoice(c1.getId(), "ECG", 1, 250);                        // UNPAID

        Consultation c2 = visit(p.get(1), sara, 9, 30, "Fever and sore throat for two days",
                new VitalSigns(38.4, 96, 20, 110, 70), "Tonsillitis", "Rest and fluids.",
                line(amoxicillin, 14, "1 capsule", "three times a day", "7 days", "after food"),
                line(paracetamol, 6, "1 tablet", "when feverish", "3 days", ""));
        pharmacy(c2, amoxicillin, 14);
        pharmacy(c2, paracetamol, 3);                                                      // partial: 3 of 6 given
        Invoice i2 = accountant.createConsultationInvoice(c2.getId(), 10);
        accountant.recordPayment(i2.getId(), Math.round(i2.getTotal() / 2), "Card");       // PARTIALLY_PAID

        Consultation c3 = visit(p.get(2), khaled, 10, 0, "Itchy rash on both forearms",
                new VitalSigns(36.7, 72, 15, 118, 76), "Contact dermatitis", "Avoid the new detergent.",
                line(cream, 1, "thin layer", "twice a day", "10 days", "on the rash only"));
        accountant.createConsultationInvoice(c3.getId(), 0);                               // UNPAID, prescription pending

        // ---------- today: the live queue ----------
        Appointment inRoom = today(p.get(3), khaled, 10, 30);                              // in consultation
        reception.checkIn(inRoom.getId(), false);
        login(khaled).callNext(khaled.getId());
        login(khaled).startConsultation(inRoom.getId());

        Appointment called = today(p.get(4), ahmed, 10, 0);                                // called, not started
        reception.checkIn(called.getId(), false);
        login(ahmed).callNext(ahmed.getId());
        reception.checkIn(today(p.get(5), ahmed, 10, 30).getId(), false);                  // waiting

        reception.checkIn(today(p.get(6), sara, 10, 0).getId(), false);                    // waiting
        reception.checkIn(today(p.get(7), sara, 10, 30).getId(), true);                    // waiting, priority

        today(p.get(8), laila, 14, 0);                                                     // booked, not arrived yet
        Appointment missed = today(p.get(9), laila, 8, 0);
        reception.markNoShow(missed.getId());                                              // NO_SHOW

        System.out.println("Demo data added. Log in with:");
        System.out.println("  admin / admin123            (administrator)");
        System.out.println("  reception / reception123    (receptionist)");
        System.out.println("  dr.ahmed, dr.sara, dr.khaled, dr.laila / doctor123");
        System.out.println("  pharmacist / pharmacist123  (pharmacist)");
        System.out.println("  accountant / accountant123  (accountant)");
    }

    // ---------- small helpers ----------
    static Doctor doctor(String name, String phone, String username, String department, String specialty,
                         int startHour, int endHour, double fee) {
        int departmentId = -1;
        for (Department d : admin.getDepartments()) {
            if (d.getName().equals(department)) departmentId = d.getId();
        }
        return admin.addDoctor(name, phone, username, "doctor123", departmentId, specialty,
                LocalTime.of(startHour, 0), LocalTime.of(endHour, 0), 30, fee);
    }

    static HospitalFacade login(Doctor d) { return HospitalFacade.login(d.getUsername(), "doctor123"); }

    static int med(String name, String strength, String form, double price, int stock, int reorder) {
        return pharmacist.addMedication(name, strength, form, price, stock, reorder).getId();
    }

    static Patient patient(String name, String phone, int year, int month, int day, String allergies) {
        return reception.registerPatient(name, phone, "Alexandria", LocalDate.of(year, month, day),
                "01222222222", allergies);
    }

    static Appointment book(Patient patient, Doctor doctor, int daysAhead, int hour, int minute) {
        return reception.bookAppointment(patient.getId(), doctor.getId(), TODAY.plusDays(daysAhead),
                LocalTime.of(hour, minute));
    }

    // an appointment for today at a fixed time (added directly, because the booking rules refuse times that already passed)
    static Appointment today(Patient patient, Doctor doctor, int hour, int minute) {
        AppointmentManager m = AppointmentManager.getInstance();
        Appointment a = new Appointment(m.nextId(), patient.getId(), doctor.getId(), TODAY, LocalTime.of(hour, minute));
        m.addAppointment(a);
        return a;
    }

    static PrescriptionLine line(int medicationId, int quantity, String dosage, String frequency,
                                 String duration, String instructions) {
        PrescriptionLine l = new PrescriptionLine();
        l.medicationId = medicationId; l.quantity = quantity; l.dosage = dosage;
        l.frequency = frequency; l.duration = duration; l.instructions = instructions;
        return l;
    }

    // check in -> call -> start -> complete, the same steps the receptionist and doctor take on the screens
    static Consultation visit(Patient patient, Doctor doctor, int hour, int minute, String symptoms,
                              VitalSigns vitals, String diagnosis, String notes, PrescriptionLine... lines) {
        HospitalFacade doc = login(doctor);
        Appointment a = today(patient, doctor, hour, minute);
        reception.checkIn(a.getId(), false);
        doc.callNext(doctor.getId());
        Consultation c = doc.startConsultation(a.getId());
        doc.completeVisit(c.getId(), symptoms, vitals, diagnosis, notes, List.of(lines));
        return c;
    }

    // the pharmacist hands over `quantity` of one medication from this consultation's prescription
    static void pharmacy(Consultation c, int medicationId, int quantity) {
        for (Prescription pr : pharmacist.getPendingPrescriptions()) {
            if (pr.getConsultationId() != c.getId()) continue;
            for (PrescriptionItem item : pr.getItems()) {
                if (item.getMedicationId() == medicationId && item.isPending()) {
                    List<DispenseRequest> request = new ArrayList<>();
                    request.add(new DispenseRequest(item.getId(), quantity));
                    pharmacist.dispense(pr.getId(), request);
                    return;
                }
            }
        }
    }
}
