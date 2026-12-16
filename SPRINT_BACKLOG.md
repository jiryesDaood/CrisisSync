# CrisisSync – Sprint Backlog (Assignment 2)

**Group:** G14
**Repository:** https://github.com/jiryesDaood/CrisisSync

| # | Full Name | ID Number | College Email |
| :-: | :--- | :--- | :--- |
| 1 | Jiryes Daood | 213559677 | Jiryes.Daood@e.braude.ac.il |
| 2 | Nati Tehaok | 207785825 | nati.tehaok@e.braude.ac.il |
| 3 | Adam Zayyad | 325488559 | Adam.zayyad@e.braude.ac.il |
| 4 | Mohamad Dabdoub | 214030090 | mohamad.dabdoub@e.braude.ac.il |

---

## 1. Roles and Areas of Responsibility

| Member | SCRUM role | Area of responsibility |
| :--- | :--- | :--- |
| Jiryes Daood | **Scrum Master**, technical lead | Architecture, OCSF communication and live broadcast, GitHub repository and pull-request merges |
| Adam Zayyad | **Product Owner** | UML model and Visual Paradigm project, tests, verification against REQUIREMENTS.md |
| Nati Tehaok | Developer | Server, MySQL database, concurrency control (race condition) |
| Mohamad Dabdoub | Developer | JavaFX client user interface and server monitor screen |

Weekly team meeting: Thursday 17:00. Daily short status update in the team WhatsApp group.
All four members take part in every part of the project; the area of responsibility defines who leads and commits that part.

---

## 2. Product Backlog (until the final submission, Assignment 3)

Derived from the use case model and REQUIREMENTS.md of Assignment 1.
Priority: **M** = must have, **S** = should have, **C** = could have.

| ID | Backlog item | Source | Priority | Area |
| :--- | :--- | :--- | :-: | :--- |
| PB-01 | Activity diagrams: reserve a resource package, generate the SLA report | A2 Part A | M | UML |
| PB-02 | ECB class diagram with OCSF, JavaFX, JDBC and a design pattern | A2 Part A | M | UML |
| PB-03 | ECB sequence diagrams: reservation incl. race condition, SLA reports | A2 Part A | M | UML |
| PB-04 | Package diagram (layered, no cycles) | A2 Part A | M | Architecture |
| PB-05 | MySQL schema `crisissync_proto` and Equipment table | A2 Part B | M | Server/DB |
| PB-06 | OCSF server and client (connect / disconnect monitor, broadcast) | A2 Part B | M | OCSF |
| PB-07 | Concurrency control on Equipment updates (row lock + version) | A2 Part B, FR-02, NFR-07 | M | Server/DB |
| PB-08 | JavaFX client: equipment table, filter, update form, conflict alert | A2 Part B | M | JavaFX |
| PB-09 | JavaFX server monitor: connected clients and audit log | A2 Part B | M | JavaFX |
| PB-10 | 4-computer test (1 server + 3 clients) | A2 Part B | M | Tests |
| PB-11 | SPRINT_BACKLOG.md and ARCHITECTURE.md | A2 Part C | M | Docs |
| PB-12 | Log in with role-based interfaces for the 5 user types | UC-01, NFR-05 | M | All |
| PB-13 | Resource pool: crew members and equipment, status updates, transfers | UC-07 – UC-10 | M | Server/DB |
| PB-14 | Open incident, create tasks, dependency graph with cycle check | UC-13 – UC-17 | M | Server/DB |
| PB-15 | Live incident status screen (server push) | UC-18, FR-05, NFR-02 | M | OCSF + JavaFX |
| PB-16 | Manual package reservation in one all-or-nothing transaction | UC-23, UC-25, UC-26, FR-01 – FR-05 | M | Server/DB |
| PB-17 | Automatic allocation with pluggable criteria and up to 2 retries | UC-24, UC-27, FR-06, FR-07 | M | Server/DB |
| PB-18 | Report task completion, release resources, update task readiness | UC-29, UC-21, UC-30, FR-08, FR-09 | M | Server/DB |
| PB-19 | Cancel task / dependent tasks / incident | UC-19, UC-20, UC-22 | M | Server/DB |
| PB-20 | Resource lost during an Active task and replacement | UC-09, UC-12, UC-28, FR-12, FR-13 | M | Server/DB + JavaFX |
| PB-21 | Close incident with settlement adapter (mock) | UC-31 – UC-33 | M | Server/DB |
| PB-22 | Monthly SLA Compliance Report and on-demand generation | UC-34, UC-35, FR-14 – FR-19 | M | Server/DB + JavaFX |
| PB-23 | Resource Utilization Report | UC-36 | S | Server/DB + JavaFX |
| PB-24 | Incident history and timeline (audit log) | UC-04, UC-05, FR-10 | S | Server/DB + JavaFX |
| PB-25 | User account management and initial data loading utility | UC-02, UC-03 | S | Server/DB |
| PB-26 | Acceptance tests TEST-01 – TEST-23 | REQUIREMENTS.md | S | Tests |

---

## 3. Sprint Backlog (4 weekly sprints of Assignment 2)

Status at the end of each sprint: **Done** or **Carried over** (to the next sprint).

### Sprint 1 – 20.11 to 26.11

**Sprint goal:** Activity and package diagrams, and definition of the ECB architecture.

| Task | Backlog | Est. hours | Owner | Status |
| :--- | :--- | :-: | :--- | :--- |
| Study the Assignment 2 brief and the course ECB / UML standard | — | 3 | All | Done |
| Activity diagram 1: reserve a resource package | PB-01 | 4 | Jiryes | Carried over |
| Activity diagram 2: generate and view the SLA report | PB-01 | 3 | Jiryes | Carried over |
| Package diagram and layer structure | PB-04 | 3 | Adam | Carried over |

*Review:* the diagram work did not start in this sprint and moved to Sprint 2.

### Sprint 2 – 27.11 to 03.12

**Sprint goal:** ECB class diagram, design pattern and sequence diagrams.

| Task | Backlog | Est. hours | Owner | Status |
| :--- | :--- | :-: | :--- | :--- |
| Team agreement document (roles, meeting time, working model) | — | 2 | All | Done |
| Activity diagrams 1 and 2 (PlantUML drafts) | PB-01 | 7 | Jiryes | Done |
| ECB class diagram including OCSF, JavaFX and JDBC layers | PB-02 | 8 | Adam | Carried over |
| Design patterns: Strategy, Template Method, Adapter | PB-02 | 3 | Jiryes | Done |
| Sequence diagram 1: reservation incl. race condition | PB-03 | 5 | Nati | Carried over |
| Sequence diagram 2: SLA reports | PB-03 | 4 | Mohamad | Carried over |

*Review:* all PlantUML drafts were written; pushing them and the Visual Paradigm work moved to Sprint 3.

### Sprint 3 – 04.12 to 10.12

**Sprint goal:** MySQL setup, OCSF server and race-condition prevention.

| Task | Backlog | Est. hours | Owner | Status |
| :--- | :--- | :-: | :--- | :--- |
| ECB class diagram pushed | PB-02 | 2 | Adam | Done |
| Sequence diagrams pushed | PB-03 | 2 | Nati, Mohamad | Done |
| Visual Paradigm project with all 6 diagrams, PNG exports | PB-01 – PB-04 | 6 | Adam | Done |
| Package diagram | PB-04 | 3 | Adam | Done |
| MySQL schema and Equipment table (brief script) | PB-05 | 2 | Nati | Carried over |
| OCSF server with connect / disconnect monitoring | PB-06 | 6 | Jiryes | Carried over |
| Pessimistic locking with version check | PB-07 | 6 | Nati | Carried over |

*Review:* Part A was finished and pushed; the prototype work started late and moved to Sprint 4.

### Sprint 4 – 11.12 to 17.12

**Sprint goal:** JavaFX interface, OCSF broadcast, 4-station tests and submission of Assignment 2.

| Task | Backlog | Est. hours | Owner | Status |
| :--- | :--- | :-: | :--- | :--- |
| Diagram fixes: listener abstract classes, sync with the code | PB-02, PB-04 | 3 | Adam | Done |
| Maven project, OCSF+ framework and common entities | PB-06 | 4 | Jiryes | Done |
| MySQL schema and Equipment table | PB-05 | 2 | Nati | Done |
| DAO layer and pessimistic locking with version check | PB-07 | 8 | Nati | Done |
| OCSF server / client and live broadcast | PB-06 | 6 | Jiryes | Done |
| JavaFX client and server monitor | PB-08, PB-09 | 10 | Mohamad | Done |
| Race-condition tests | PB-07 | 4 | Adam | Done |
| 4-computer test (1 server + 3 clients) | PB-10 | 3 | All | Done |
| SPRINT_BACKLOG.md and ARCHITECTURE.md | PB-11 | 4 | Jiryes, Adam | Done |
| Package and submit G14_Assignment2.zip | PB-11 | 1 | Jiryes | Done |

*Review:* the prototype was built, reviewed and tested on 4 computers over a phone hotspot (the campus Wi-Fi blocks laptop-to-laptop connections).

---

## 4. Next Sprint (planned, towards Assignment 3)

### Sprint 5 – after the Assignment 2 defense

**Sprint goal:** start the full system: login, resource pool and incident / task management.

| Task | Backlog | Est. hours | Owner | Status |
| :--- | :--- | :-: | :--- | :--- |
| Full database schema for users, resources, incidents, tasks, assignments | PB-12 – PB-14 | 8 | Nati | Planned |
| Login and role-based main screens | PB-12 | 8 | Mohamad | Planned |
| Protocol messages for the full system | PB-15 | 4 | Jiryes | Planned |
| Open incident and create tasks with cycle check | PB-14 | 8 | Nati | Planned |
| Acceptance tests for OP-1 | PB-26 | 6 | Adam | Planned |
