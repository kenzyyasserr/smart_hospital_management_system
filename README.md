# smart_hospital_management_system

Smart Hospital Management System (Java, Swing, CSV file storage).

## Structure (by layer, then by responsibility)

The fixes are in, and this tree matches your current folder.

```
final_project/
├── README.md
├── files/                              # CSV persistence (one file per entity)
│   ├── users.csv
│   ├── patients.csv
│   ├── departments.csv
│   ├── doctors.csv
│   ├── appointments.csv
│   ├── queue.csv
│   ├── consultations.csv
│   ├── prescriptions.csv
│   ├── prescription_items.csv
│   ├── medications.csv
│   ├── invoices.csv
│   ├── invoice_items.csv
│   └── payments.csv
├── hospitalSystem/
│   ├── Main.java                       # entry point: wires everything, opens the login screen
│   ├── design/                         # model classes (data + business rules)
│   │   ├── Entity.java                 # abstract base: id + CSV conversion
│   │   ├── Person.java                 # abstract: name, phone
│   │   ├── Patient.java
│   │   ├── Doctor.java
│   │   ├── Department.java
│   │   ├── User.java
│   │   ├── Role.java                   # enum of user roles
│   │   ├── Appointment.java
│   │   ├── QueueEntry.java
│   │   ├── Consultation.java
│   │   ├── Prescription.java
│   │   ├── PrescriptionItem.java
│   │   ├── Medication.java
│   │   ├── Invoice.java
│   │   ├── InvoiceItem.java
│   │   └── Payment.java
│   ├── state/                          # State pattern: appointment lifecycle
│   │   ├── AppointmentState.java       # interface
│   │   ├── BookedState.java
│   │   ├── CheckedInState.java
│   │   ├── InProgressState.java
│   │   ├── CompletedState.java
│   │   ├── CancelledState.java
│   │   └── NoShowState.java
│   ├── event/                          # Observer pattern: screens refresh on data changes
│   │   ├── EventType.java
│   │   ├── AppListener.java            # interface
│   │   └── EventPublisher.java         # Singleton
│   ├── dataManagement/                 # file-based data access
│   │   ├── Management.java             # generic interface
│   │   └── CsvManagement.java          # generic CSV implementation
│   ├── services/                       # business logic
│   │   ├── UserService.java
│   │   ├── PatientService.java
│   │   ├── DoctorService.java          # doctors, departments, schedules
│   │   ├── AppointmentService.java
│   │   ├── QueueService.java
│   │   ├── ConsultationService.java
│   │   ├── PharmacyService.java
│   │   ├── BillingService.java
│   │   ├── ReportService.java
│   │   └── InvoiceBuilder.java         # Builder pattern
│   ├── facade/                         # Facade + Proxy patterns
│   │   ├── HospitalFacade.java         # interface: the single entry point for the GUI
│   │   ├── DefaultHospitalFacade.java  # Facade: delegates to the services
│   │   ├── AuthorizedHospitalFacade.java # Proxy: checks the user's role first
│   │   └── Session.java                # Singleton: the logged-in user
│   ├── exception/
│   │   ├── HospitalException.java      # base exception
│   │   ├── ValidationException.java
│   │   ├── UnauthorizedException.java
│   │   └── PersistenceException.java
│   └── gui/                            # Swing presentation layer
│       ├── LoginFrame.java
│       ├── MainFrame.java              # sidebar + role-based navigation
│       ├── Theme.java                  # shared colors and fonts
│       ├── UiUtils.java                # dialogs and notifications
│       ├── StatCard.java
│       ├── BarChartPanel.java
│       └── panels/
│           ├── BasePanel.java          # Template Method: shared screen skeleton
│           ├── DashboardPanel.java
│           ├── PatientsPanel.java
│           ├── DoctorsPanel.java
│           ├── UsersPanel.java
│           ├── AppointmentsPanel.java
│           ├── QueuePanel.java
│           ├── ConsultationPanel.java
│           ├── PharmacyPanel.java
│           ├── BillingPanel.java
│           └── ReportsPanel.java
└── test/                               # normal, invalid and boundary cases
    ├── ManagementTest.java
    ├── AppointmentTest.java
    ├── PharmacyTest.java
    ├── BillingTest.java
    └── AuthorizationTest.java
```


## Design patterns

| Category | Pattern | Class(es) |
|---|---|---|
| Creational | Builder | `InvoiceBuilder` |
| Creational (not counted) | Singleton | `Session`, `EventPublisher` |
| Structural | Facade | `DefaultHospitalFacade` |
| Structural | Proxy | `AuthorizedHospitalFacade` |
| Behavioral | State | `AppointmentState` and its 6 implementations |
| Behavioral | Observer | `EventPublisher`, `AppListener` |
| Behavioral (bonus) | Template Method | `BasePanel` |

![models](image.png)