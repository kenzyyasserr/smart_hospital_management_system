# CareFlow - Smart Hospital Management System

Java 17+ (tested with 21), Swing GUI, CSV files for storage. No external libraries.

## How to run

You need a JDK 17 or newer (`javac -version` must work in a terminal).
Open a terminal **in the project folder** (the one containing `data/`, `hospitalSystem/` and `test/`).
Windows PowerShell commands are shown; in Command Prompt, drop the `.\`.

**Start the application**
    .\run_app.bat
or:
    javac -d build\classes -sourcepath hospitalSystem hospitalSystem\Main.java
    java -cp build\classes Main

**Add demo data (optional, empty `data/` folder only)**
    .\seed_demo.bat
or:
    javac -d build\classes -sourcepath hospitalSystem demo\SeedDemoData.java
    java -cp build\classes demo.SeedDemoData

**Run the tests**
    .\run_tests.bat

In VS Code you can also open `Main.java`, `SeedDemoData.java` or `RunAllTests.java` and click the Run button.
On Linux or macOS use the same `javac` and `java` commands with `/` instead of `\`.

The app must be started from the project folder, because it reads and writes `./data`.

### First login

| Username | Password |
|---|---|
| `admin` | `admin123` |

The administrator creates everything else:
1. **Staff** screen: one account each for a receptionist, a pharmacist and an accountant.
2. **Doctors** screen: add a doctor (department, working hours, slot length, fee, username and password). Doctors log in with the username and password set here.
3. Seven departments (Cardiology, Pediatrics, ...) are created on the first run; more can be added on the Doctors screen.

### Five-minute tour (one user at a time, use *Log out* to switch)

| Who | What to do |
|---|---|
| Pharmacist | **Pharmacy** > *New medication* (a doctor can only prescribe medication that exists) |
| Receptionist | **Patients** > add a patient. **Appointments** > *Book appointment*, then *Check in* on the day (a token is issued) |
| Doctor | **Consultations** > *Call Next Patient* > *Start / Resume Consultation*. Fill vitals, diagnosis, notes, prescription, then *Complete Visit* |
| Pharmacist | **Pharmacy** > pick the pending prescription > *Dispense* (partial amounts and *Reject* are supported; stock cannot go below zero) |
| Accountant | **Billing** > *New invoice* for the consultation, then *Process Payment* (partial or full) |
| Administrator | **Overview** (dashboard), **Reports**, and all the lists |

Screens refresh by themselves when data changes (Observer), for example the queue.

### Who can do what

| Screen | Roles |
|---|---|
| Overview | Administrator |
| Patients | Receptionist, Administrator |
| Doctors, Staff | Administrator |
| Appointments | Receptionist (book, reschedule, cancel, check in), Administrator and Doctor (view) |
| Patient Queue | Receptionist, Doctor, Administrator |
| Consultations | Doctor |
| Pharmacy | Pharmacist, Administrator (view) |
| Billing | Accountant, Administrator (view) |
| Reports | Administrator, Accountant |

## Demo data (optional)

An empty system is slow to show. `seed_demo.bat` / `./seed_demo.sh` fill an **empty** `data/` folder with 4 doctors, 10 patients, 7 medications,
upcoming appointments, a live queue, three finished visits with prescriptions, and invoices in every state (unpaid, partially paid, paid).
It uses the same facade as the screens, so every rule is checked as usual. It is a separate tool, not part of the application.

| Username | Password | Role |
|---|---|---|
| `admin` | `admin123` | administrator |
| `reception` | `reception123` | receptionist |
| `dr.ahmed`, `dr.sara`, `dr.khaled`, `dr.laila` | `doctor123` | doctors (Cardiology, Pediatrics, Dermatology, General Medicine) |
| `pharmacist` | `pharmacist123` | pharmacist |
| `accountant` | `accountant123` | accountant |


- It refuses to run if `data/` already has records. To start again: close the app, delete the files inside `data/`, run it again.

## Tests

Run `.\run_tests.bat`. It compiles everything and runs five test
classes covering normal, invalid and boundary cases: `ManagementTest`, `AppointmentTest`, `PharmacyTest`,
`BillingTest`, `AuthorizationTest`. Expected last line: `Passed: 159   Failed: 0`.

Run them with run_tests.bat, which starts them inside build\testrun. Do not run RunAllTests from the project folder by hand, because it would add test accounts to data/
## Project structure

```
data/                       one CSV file per entity (created automatically if missing)
hospitalSystem/
  Main.java                 entry point
  design/                   model classes: person/, item/ (appointments, billing, consultations, prescriptions), queue/, department/
  design/item/appointments/state/   State pattern: the appointment lifecycle
  managers/                 in-memory lists + saving (EntityManager<T> is generic)
  fileHandling/             reading and writing the CSV files
  services/                 business rules (one service per area; BillingServiceProxy checks roles for billing)
  facade/                   HospitalFacade: the only class the GUI talks to
  event/                    Observer: EventPublisher, AppListener, EventType
  exception/                HospitalException, ValidationException, UnauthorizedException, PersistenceException
  gui/                      Swing: LoginFrame, MainFrame, Theme, UiUtils, panels/
demo/                       SeedDemoData: optional one-off tool that fills data/ with demo records
test/                       the tests (plain Java, no JUnit needed)
```

Layers: `gui` -> `facade` -> `services` -> `managers` -> `fileHandling`. The services and managers know nothing about Swing.

## Design patterns

| Category | Pattern | Where |
|---|---|---|
| Creational | Builder | `InvoiceBuilder` |
| Creational (not counted) | Singleton | the managers, `EventPublisher` |
| Structural | Facade | `HospitalFacade` |
| Structural | Proxy | `BillingServiceProxy` (role check in front of `BillingService`) |
| Behavioral | State | `AppointmentState` and its six states |
| Behavioral | Observer | `EventPublisher`, `AppListener`; every screen refreshes on the events it cares about |
| Behavioral | Template Method | `BasePanel.build()` |

## Exceptions

All extend `HospitalException`:
- `ValidationException`: a value the user typed is not acceptable (blank name, phone that is not 7 to 15 digits, payment <= 0, ...).
- `UnauthorizedException`: the logged-in role may not do this, or wrong username/password.
- `PersistenceException`: a CSV file cannot be read or written, or contains a damaged line.
- `HospitalException`: the system's state forbids the action (slot taken, not enough stock, appointment already completed, ...).

The GUI shows `UiUtils.messageOf(e)`, so users never see a stack trace. When a new record cannot be saved, it is taken out of memory again (`EntityManager.addAndSave`), so memory never holds something the file does not.

## Data files (`data/`)

`patients`, `doctors`, `staff`, `departments`, `appointments`, `queue_entries`, `consultations`, `medical_test_requests`, `prescriptions`, `prescription_items`, `medications`, `invoices`, `invoice_items`, `payments` (all `.csv`).
Do not edit them while the app is open. Deleting a file just starts that table empty (staff and departments are re-seeded).

## Concurrency

Every change that goes through `HospitalFacade` runs under one lock, so two users cannot book the same slot or dispense the same stock at the same time.

## Known limits

- Passwords are stored as plain text in `staff.csv` and `doctors.csv` (fine for a course project, not for a real hospital).
- If a file cannot be written while an existing record is being *edited*, the user gets the error message, but the edited value stays in memory until the app is restarted.
