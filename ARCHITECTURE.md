# CrisisSync – Architecture (Assignment 2)

Course 61756, Software Engineering Methods – ORT Braude College
**Group:** G14 | **Repository:** https://github.com/jiryesDaood/CrisisSync

## 1. Team and Areas of Responsibility

| Member | ID | Role | Area of responsibility |
| :--- | :--- | :--- | :--- |
| Jiryes Daood | 213559677 | Scrum Master, technical lead | Architecture, OCSF communication and live broadcast, repository |
| Adam Zayyad | 325488559 | Product Owner | UML model and Visual Paradigm project, tests |
| Nati Tehaok | 207785825 | Developer | Server, MySQL, concurrency control |
| Mohamad Dabdoub | 214030090 | Developer | JavaFX client and server monitor |

The sprint plan is in [SPRINT_BACKLOG.md](SPRINT_BACKLOG.md).

## 2. Repository Layout

| Path | Content |
| :--- | :--- |
| `Assignment1/` | Use case model and REQUIREMENTS.md (Assignment 1) |
| `Assignment2/diagrams/` | PlantUML sources (`.puml`) and exported images (`.png`) |
| `Assignment2/G14_Assignment2.vpp` | Visual Paradigm 18.1 model with all diagrams |
| `Assignment2/prototype/` | Maven multi-module prototype: `braude-ocsf-plus` (course framework, unchanged), `crisissync-common`, `crisissync-server`, `crisissync-client` |
| `Assignment2/prototype/sql/crisissync_proto.sql` | Script that creates the `Equipment` table (run in MySQL Workbench) |

## 3. UML Diagrams

### 3.1 Activity diagrams
**Process 1 – Reserve a resource package for a task** (availability check, locking, completion report, release)

![Activity 1](Assignment2/diagrams/activity_reserve_package.png)

**Process 2 – Generate and view the SLA Compliance Report**

![Activity 2](Assignment2/diagrams/activity_sla_report.png)

### 3.2 ECB class diagram
![ECB Class Diagram](Assignment2/diagrams/class_diagram_ecb.png)

### 3.3 ECB sequence diagrams
**Sequence 1 – Reserve a resource package** (successful reservation with broadcast, race condition, task cancellation, completion and release)

![Sequence 1](Assignment2/diagrams/sequence_reserve_package_ecb.png)

**Sequence 2 – Generate and view SLA reports** (automatic monthly run, stored reports of different months, on-demand report for a past month)

![Sequence 2](Assignment2/diagrams/sequence_sla_report_ecb.png)

### 3.4 Package diagram
![Package Diagram](Assignment2/diagrams/package_diagram.png)

Layers: `client.boundary → client.control → common.protocol / common.entity`, and `server.boundary → server.control → server.dao → jdbc`. Client and server never import each other; they communicate only through OCSF messages defined in `common.protocol`. Only `server.dao` runs SQL and opens database connections.

## 4. Design Patterns

### 4.1 Strategy – automatic allocation criterion (main pattern)
- **Where:** `AllocationCriterion` (abstract strategy) with `rank(candidates, incident)`, and `NearestToIncidentCriterion` (default concrete strategy). `ReservationControl.autoAllocate(taskId, criterionName, user)` picks the criterion by name.
- **Requirement it serves:** the story requires that new auto-allocation criteria can be added in the future (FR-06, D-04). A new criterion is one new subclass; `ReservationControl` does not change.

### 4.2 Other patterns in the model
- **Template Method** – `ReportGenerator.generate(month)` fixes the steps (`collectData`, `buildReport`); `SlaReportGenerator` and `UtilizationReportGenerator` fill them. Serves the requirement that a new report needs minimal development.
- **Adapter** – `ClearingSystemAdapter` with `MockClearingSystemAdapter`, which simulates the National Clearing and Settlement System (story note 4).
- **Observer** – implemented in the prototype: screens extend the listener classes (`EquipmentUpdateListener`, `ServerEventListener`) and register with their control. Server pushes reach the screens without the controls depending on screen classes.

## 5. Race-Condition Prevention in the Prototype

**Mechanism: pessimistic locking with a version check**, chosen to match our Assignment 1 decision D-02 and the story's implementation note 1 (`SELECT ... FOR UPDATE`).

Every update request (`ResourceControl.updateEquipment`) runs in one JDBC transaction:
1. **Own connection per request.** OCSF serves each client on its own thread, and each request opens its own connection (`DatabaseConnectionManager.openContext()`), so concurrent requests really compete in MySQL.
2. **Lock the row:** `SELECT ... FROM Equipment WHERE equipment_id = ? FOR UPDATE`. A second request for the same item waits here until the first transaction ends. The wait is limited to 5 seconds (`innodb_lock_wait_timeout = 5`, our decision D-03); after that the request is rejected with "try again".
3. **Version check:** the client sends the `version` it saw on its screen. If the locked row has a different version, another client changed it first → **CONFLICT**, nothing is written.
4. **Business rules:** a new status of Reserved requires the item to be Available (an OutOfService item cannot be reserved; a Reserved item cannot be reserved or transferred again) → **REJECTED**.
5. **Update and commit:** `UPDATE ... SET status, current_station_id, last_status_update = NOW(), version = version + 1`, re-read the saved row, `COMMIT`. Any failure rolls back and releases the lock.
6. **Broadcast after commit:** the server sends the saved row to all clients with `sendToAllClients`. All screens therefore show exactly what is stored in MySQL.

**Example – three clients reserve item 101 at the same moment (all saw version 1):**
- Client A gets the row lock, updates and commits → version 2, green message, server log `WON`.
- Clients B and C wait for the lock, then find version 2 ≠ 1 → rollback, "Update not saved" alert, server log `BLOCKED`.
- All three tables update to the same row through the broadcast; MySQL Workbench shows Reserved, version 2.

The server monitor logs every request with the real SQL (`SELECT ... FOR UPDATE`, `UPDATE`, `COMMIT` / `ROLLBACK`) and the client that sent it.

## 6. Prototype Scope Compared to the Full Model

The class diagram models the full CrisisSync system; the prototype implements its equipment part, as defined in the brief.

| Model element | In the prototype |
| :--- | :--- |
| `Action` (15 message types) | 3 types: `GET_EQUIPMENT`, `UPDATE_EQUIPMENT`, `EQUIPMENT_UPDATED` |
| `Resource.getCurrentLocation()` | Not implemented – the brief's table has no location column |
| `Station.name` | Not stored – the table holds only `current_station_id` |
| `SessionControl.login()` / users | Not implemented – the prototype has no user accounts |
| `EquipmentStatus.OUT_OF_SERVICE` | Stored as `OutOfService`; equals the story's "Faulty / In Repair" |

## 7. Running the Prototype

Requirements: BellSoft Liberica **Full** JDK 25 (includes JavaFX) and MySQL 8 with the `crisissync_proto.Equipment` table.

1. Server computer: run `java -jar G14_Prototype_Server.jar`, enter the MySQL user and password, click **Start Server**. The screen shows the server's IP address.
2. Each client computer: run `java -jar G14_Prototype_Client.jar`, enter the server's IP and port `5555`, click **Connect**.

Build from source: `mvn -DskipTests package` in `Assignment2/prototype` (the tests reset the Equipment table).
