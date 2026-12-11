# HelpBridge – Cross-Enterprise IT Help Desk

INFO 5100 – Lab 10 Independent Lab · Richmond Kyereme Goode · Northeastern University (Toronto)

HelpBridge is a Java Swing desktop application that links a company's employees and internal IT team
with an external IT service provider. An employee reports a problem. The client's IT administrator
solves it in-house or escalates it to the provider. The provider's service desk assigns a technician.
The technician can ask the client to approve the cost of a part, and the employee confirms the fix at
the end. Every step is a **work request** stored in MySQL, with a full audit trail.

---

## 1. Ecosystem

| Enterprise | Type | Organizations |
|---|---|---|
| **Northwind Retail Inc.** | Client | IT Department, Sales, Finance, Human Resources |
| **TechServe IT Solutions** | Service provider | Service Desk, Field Support |

### Roles (4 roles: 2 normal, 2 admin)

| Role | Enterprise | Kind | What they do |
|---|---|---|---|
| Employee | Northwind | Normal | Submit and track support requests, confirm fixes, see their equipment |
| Client IT Administrator | Northwind | **Admin** | Triage, resolve or escalate requests, approve parts costs, CRUD on users, assets and departments, dashboard |
| Service Desk Manager | TechServe | **Admin** | Assign technicians, return requests, CRUD on technicians and teams, dashboard |
| Technician | TechServe | Normal | Accept or decline jobs, start work, request parts, mark resolved |

### Work requests (5 types, 3 of them between enterprises)

| # | Work request | From → To | Crosses enterprises? |
|---|---|---|---|
| 1 | **Support Request** | Employee → Client IT Department | No |
| 2 | **Service Request** | Client IT Admin → Provider Service Desk | **Yes** |
| 3 | **Work Assignment** | Service Desk Manager → Technician | No |
| 4 | **Parts Approval** | Technician → Client IT Department | **Yes** |
| 5 | **Resolution Confirmation** | Technician → Employee who reported it | **Yes** |

Each type has its own status life cycle, enforced in its class (see `model/*Request.java`):

```
Support:       PENDING → RESOLVED | REJECTED | CANCELLED | ESCALATED → CLOSED
Service:       OPEN → ASSIGNED → IN_PROGRESS → RESOLVED → CLOSED     (or REJECTED / back to OPEN)
Assignment:    ASSIGNED → ACCEPTED → IN_PROGRESS → COMPLETED          (or DECLINED)
Parts:         PENDING → APPROVED | DENIED
Confirmation:  PENDING → CONFIRMED | REOPENED
```

![Workflow](docs/diagrams/workflow.png)

---

## 2. Technology

- Java 17, Swing (FlatLaf look and feel, with Nimbus as the fallback)
- MySQL 8.4 running in **Docker**, reached over **JDBC** (MySQL Connector/J 8.4)
- Maven project. NetBeans opens it directly.
- MySQL Workbench to inspect the data

---

## 3. Setup and run

### Prerequisites
Docker Desktop, JDK 17 or newer, NetBeans (or Maven), MySQL Workbench.

### Step 1 – Start the database
```bash
cd helpbridge
docker compose up -d
docker compose ps          # wait until helpbridge-mysql shows "healthy"
```
The first start runs `db/init.sql`, which creates the schema and loads demo data.

| Setting | Value |
|---|---|
| Host / port | `127.0.0.1` : **3307** (3307 avoids clashing with a local MySQL on 3306) |
| Database | `helpbridge` |
| User / password | `helpbridge` / `helpbridge123` |
| Root password | `root123` |

To **reset** the database to the demo data:
```bash
docker compose down -v && docker compose up -d
```

### Step 2 – Run the application
**NetBeans:** *File → Open Project →* pick the `helpbridge` folder → *Run* (F6).
Main class: `com.helpbridge.App`.

**Terminal:**
```bash
mvn compile exec:java
# or build one runnable jar
mvn package && java -jar target/helpbridge-1.0.0-jar-with-dependencies.jar
```

You can change the connection settings without editing code, in either of two ways:
- set the environment variables `HB_DB_URL`, `HB_DB_USER` and `HB_DB_PASSWORD`, or
- put a `db.properties` file in the folder you run the app from.

### Step 3 – Connect MySQL Workbench
*New connection →* Hostname `127.0.0.1`, Port `3307`, Username `helpbridge`, Password `helpbridge123`,
default schema `helpbridge`.

### Demo accounts (password `Pass@123` for all)
| Username | Role |
|---|---|
| `alice.emp` | Employee (Sales) |
| `carol.admin` | Client IT Administrator |
| `david.mgr` | Service Desk Manager |
| `erin.tech` | Technician |
| `brian.emp`, `hana.emp`, `frank.tech` | More employees and a second technician |

On the login screen, click a demo account to fill in its username and password.

---

## 4. Design

### Use case diagram
![Use cases](docs/diagrams/use-case-diagram.png)

### Class diagram
![Class diagram](docs/diagrams/class-diagram.png)

### Data model (ERD)
![ERD](docs/diagrams/erd.png)

### OOP concepts used
| Concept | Where |
|---|---|
| Abstract class and inheritance | `WorkRequest` with 5 subclasses; `WorkArea` with 4 role work areas; `FormDialog` with 6 dialogs |
| Polymorphism | Each `WorkRequest` subclass defines its own `transitions()`, and `moveTo()` validates against them |
| Interfaces and generics | `CrudDao<T>`, `Badge`, `Refreshable`; generic `DataTablePanel<T>` and `ListTableModel<T>` |
| Encapsulation | Private fields with getters and setters; status changes only through `moveTo()` |
| Design patterns | Singleton (`Database`), Factory (`WorkRequestFactory`, `WorkAreaFactory`), DAO, layered architecture |
| Exceptions | `ValidationException` (user errors) and `DataAccessException` (database errors, translated into readable messages) |

### Layers
```
ui (Swing)  →  service (business rules, permissions, transactions)  →  dao (JDBC)  →  MySQL (Docker)
                 ↑ model (entities, enums, state machines)
```

### Robustness
- Every workflow step runs inside **one transaction** and locks the rows it touches (`SELECT … FOR UPDATE`).
- Each step also checks the role, the enterprise and the allowed status change.
- Every button runs through `Ui.attempt()`, so an error shows a message instead of crashing the app.
- Forms stay open when validation fails. Duplicate and foreign-key errors become plain-English messages.
- Passwords are stored as salted SHA-256 hashes, never as plain text.

---

## 5. CRUD coverage

| Entity | Create | Read | Update | Delete | Screen |
|---|---|---|---|---|---|
| Users (employees, IT admins) | ✔ | ✔ | ✔ | ✔ | Client IT Admin → Users |
| Technicians and managers | ✔ | ✔ | ✔ | ✔ | Service Desk Manager → Technicians |
| Assets | ✔ | ✔ | ✔ | ✔ | Client IT Admin → Assets |
| Departments / teams | ✔ | ✔ | ✔ (rename) | ✔ | Departments / Teams tabs |
| Work requests | ✔ | ✔ | ✔ (status, notes) | ✔ (cancel) | All work areas |
| Own profile | | ✔ | ✔ | | My profile |

---

## 6. Screenshots

All screenshots are in [`docs/screenshots`](docs/screenshots).

### Application screens (`docs/screenshots/app/`)
| File | Screen |
|---|---|
| `01-login.png` | Login |
| `02-employee-requests.png` · `03-employee-new-request.png` · `04-employee-confirm.png` · `05-employee-equipment.png` | Employee |
| `06-admin-dashboard.png` · `07-admin-support-queue.png` · `08-admin-escalate.png` · `09-admin-escalated.png` · `10-admin-parts.png` | Client IT Admin, workflow |
| `11-admin-assets.png` · `12-admin-users.png` · `13-admin-user-dialog.png` · `14-admin-departments.png` | Client IT Admin, CRUD |
| `15-manager-dashboard.png` · `16-manager-incoming.png` · `17-manager-assign.png` · `18-manager-technicians.png` · `19-manager-teams.png` | Service Desk Manager |
| `20-tech-assignments.png` · `21-tech-parts-dialog.png` · `22-request-details.png` · `23-profile.png` · `24-validation-error.png` | Technician and shared screens |

### CRUD verified in MySQL Workbench (`docs/screenshots/workbench/`)
The queries are in [`docs/workbench-queries.sql`](docs/workbench-queries.sql).
| File | What it shows |
|---|---|
| `01-connection.png` | Workbench connected to the Docker MySQL on port 3307 |
| `02-user-create.png` · `03-user-update.png` · `04-user-delete.png` | User CRUD reflected in `user_account` |
| `05-asset-create.png` · `06-asset-update.png` · `07-asset-delete.png` | Asset CRUD reflected in `asset` |
| `08-org-crud.png` | Department / team CRUD in `organization` |
| `09-work-request-chain.png` · `10-cross-enterprise.png` · `11-history.png` | Work requests, cross-enterprise counts, audit trail |

## 7. Project structure
```
helpbridge/
├── docker-compose.yml        MySQL 8.4 container (port 3307)
├── db/init.sql               schema and demo data
├── pom.xml
├── docs/diagrams/            use case, class, ERD, workflow (.mmd source and .png)
├── docs/screenshots/
└── src/main/java/com/helpbridge/
    ├── App.java
    ├── config/      Database (Singleton, transactions)
    ├── model/       entities, enums, WorkRequest hierarchy, factory
    ├── dao/         CrudDao<T> and JDBC DAOs
    ├── service/     WorkflowService, UserService, AssetService, …
    ├── exception/
    └── ui/          LoginFrame, MainFrame, components/, dialogs/, workarea/
```
