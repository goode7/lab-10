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

### Application screens (`docs/screenshots/app/`)

**Login screen**

![Login screen](docs/screenshots/app/01-login.png)

**Employee: my support requests**

![Employee: my support requests](docs/screenshots/app/02-employee-my-requests.png)

**Employee: form validation (empty title)**

![Employee: form validation (empty title)](docs/screenshots/app/03-employee-validation-error.png)

**Employee: new support request**

![Employee: new support request](docs/screenshots/app/04-employee-new-request.png)

**Employee: confirm fixes**

![Employee: confirm fixes](docs/screenshots/app/05-employee-confirm-fixes.png)

**Employee: my equipment**

![Employee: my equipment](docs/screenshots/app/06-employee-my-equipment.png)

**Client IT Admin: dashboard**

![Client IT Admin: dashboard](docs/screenshots/app/07-admin-dashboard.png)

**Client IT Admin: support queue**

![Client IT Admin: support queue](docs/screenshots/app/08-admin-support-queue.png)

**Client IT Admin: escalate to provider (cross-enterprise)**

![Client IT Admin: escalate to provider (cross-enterprise)](docs/screenshots/app/09-admin-escalate-dialog.png)

**Client IT Admin: escalated service requests**

![Client IT Admin: escalated service requests](docs/screenshots/app/10-admin-escalated-to-providers.png)

**Client IT Admin: parts approvals**

![Client IT Admin: parts approvals](docs/screenshots/app/11-admin-parts-approvals.png)

**Client IT Admin: assets (CRUD)**

![Client IT Admin: assets (CRUD)](docs/screenshots/app/12-admin-assets.png)

**Client IT Admin: users (CRUD)**

![Client IT Admin: users (CRUD)](docs/screenshots/app/13-admin-users.png)

**Client IT Admin: add user dialog**

![Client IT Admin: add user dialog](docs/screenshots/app/14-admin-add-user-dialog.png)

**Client IT Admin: departments (CRUD)**

![Client IT Admin: departments (CRUD)](docs/screenshots/app/15-admin-departments.png)

**Service Desk Manager: dashboard**

![Service Desk Manager: dashboard](docs/screenshots/app/16-manager-dashboard.png)

**Service Desk Manager: incoming service requests**

![Service Desk Manager: incoming service requests](docs/screenshots/app/17-manager-incoming-requests.png)

**Service Desk Manager: assign technician**

![Service Desk Manager: assign technician](docs/screenshots/app/18-manager-assign-dialog.png)

**Service Desk Manager: assignments**

![Service Desk Manager: assignments](docs/screenshots/app/19-manager-assignments.png)

**Service Desk Manager: technicians (CRUD)**

![Service Desk Manager: technicians (CRUD)](docs/screenshots/app/20-manager-technicians.png)

**Service Desk Manager: teams (CRUD)**

![Service Desk Manager: teams (CRUD)](docs/screenshots/app/21-manager-teams.png)

**Technician: my assignments**

![Technician: my assignments](docs/screenshots/app/22-tech-my-assignments.png)

**Technician: request parts approval (cross-enterprise)**

![Technician: request parts approval (cross-enterprise)](docs/screenshots/app/23-tech-request-parts-dialog.png)

**Technician: my parts requests**

![Technician: my parts requests](docs/screenshots/app/24-tech-my-parts-requests.png)

**Request details: full work-request chain across both enterprises**

![Request details: full work-request chain across both enterprises](docs/screenshots/app/25-tech-request-details.png)

**My profile and change password**

![My profile and change password](docs/screenshots/app/26-tech-my-profile.png)

### CRUD verified in MySQL Workbench (`docs/screenshots/workbench/`)

The query used is in [`docs/workbench-queries.sql`](docs/workbench-queries.sql).

**Workbench connected to the Docker MySQL (127.0.0.1:3307)**

![Workbench connected to the Docker MySQL (127.0.0.1:3307)](docs/screenshots/workbench/01-connection-success.png)

**READ: SELECT on the asset table (7 rows)**

![READ: SELECT on the asset table (7 rows)](docs/screenshots/workbench/02-read-select-assets.png)

**CREATE in the app: asset NW-LT-099 added**

![CREATE in the app: asset NW-LT-099 added](docs/screenshots/workbench/03-create-app-asset-added.png)

**CREATE visible in MySQL: new row NW-LT-099 (8 rows)**

![CREATE visible in MySQL: new row NW-LT-099 (8 rows)](docs/screenshots/workbench/04-create-db-row-inserted.png)

**UPDATE in the app: status changed to In repair**

![UPDATE in the app: status changed to In repair](docs/screenshots/workbench/05-update-app-status-changed.png)

**UPDATE visible in MySQL: status IN_REPAIR**

![UPDATE visible in MySQL: status IN_REPAIR](docs/screenshots/workbench/06-update-db-row-updated.png)

**DELETE visible in MySQL: NW-LT-099 removed (7 rows)**

![DELETE visible in MySQL: NW-LT-099 removed (7 rows)](docs/screenshots/workbench/07-delete-db-row-removed.png)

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
