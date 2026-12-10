# smart_hospital_management_system

Smart Hospital Management System (Java, Swing, CSV file storage).

## Structure (by layer, then by responsibility)

| Package | Layer / responsibility |
|---|---|
| `app` | Entry point and wiring after login |
| `model` | Data classes, grouped by area (user, patient, appointment, queue, clinical, pharmacy, billing, department) |
| `repository` | File-based data access (generic `Repository<T>`, one CSV mapper per entity) |
| `service` | Business rules (interfaces) and `service/impl` (implementations) |
| `security` | Session and permission-checking proxies |
| `factory` | Creation of the right `SystemUser` subclass |
| `event` | Event bus, events and activity log |
| `report` | Reports and their output formats |
| `exception` | Application exceptions |
| `util` | IDs and validation helpers |
| `gui` | Swing screens, dialogs, reusable components, theme |
| `test` | Tests for normal, invalid and boundary cases |
| `data` | CSV files (not code) |

## Design patterns

| Pattern | Category | Where |
|---|---|---|
| Factory Method | Creational | `factory` |
| Proxy | Structural | `security/Secured*Service` |
| Bridge | Structural | `report` + `report/render` + `gui/TableReportRenderer` |
| State | Behavioral | `model/appointment/state` |
| Observer | Behavioral | `event` |

## How to run

From the folder that contains `smart_hospital_management_system/`:

```
javac -d out $(find smart_hospital_management_system -name "*.java")
java -cp out smart_hospital_management_system.app.Main
```
