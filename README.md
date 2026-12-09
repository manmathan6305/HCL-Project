# Visitor Management System (JFS-50) — HCL Java Full Stack Capstone

**Domain:** Workplace / Security  
**Complexity:** Moderate  
**Schedule:** 40-Day Structured Development Plan  
**Current Milestone:** Day 13 / 40 (Phase 3 – Spring Boot Backend; Milestones `v1.0-core-java` & `v2.0-database` complete)  
**Repository:** https://github.com/manmathan6305/HCL-Project.git

---

## Overview

The **Visitor Management System (VMS)** is an enterprise workplace and campus security platform supporting four role-based personas (**ADMIN**, **SECURITY**, **HOST**, **VISITOR**) across eight core functional requirements (**FR1–FR8**):

1. **FR1:** Host pre-registers expected visitors with a defined time window.
2. **FR2:** Security registers walk-in visitors and routes requests for host approval.
3. **FR3:** Automatic blacklist verification prior to visit approval.
4. **FR4:** Unique, cryptographically signed, time-bound QR visitor pass generation upon approval.
5. **FR5:** Security QR pass scanning at entry and exit gates (`< 300 ms` target latency).
6. **FR6:** Overdue visitor detection and automatic overstay alerts.
7. **FR7:** Admin blacklist record management.
8. **FR8:** Admin daily and weekly visitor analytics & reports.

---

## Technology Stack

- **Backend:** Java 21, Spring Boot 3.3.5, Spring Security (BCrypt + JWT), Spring Data JPA, Spring Cloud Gateway, Spring Cloud Netflix Eureka, OpenFeign, Hibernate, Maven
- **Frontend:** React, TypeScript, Vite, React Router, Redux Toolkit, Axios, React Hook Form, Zod
- **Database:** MySQL 8, Flyway Migrations
- **Testing:** JUnit 5, Mockito, MockMvc, Testcontainers, React Testing Library, Playwright
- **DevOps:** Git & GitHub, Docker & Docker Compose, Jenkins, Kubernetes YAML

---

## Modules & Microservices Architecture

| Module / Service | Status | Purpose |
|------------------|--------|---------|
| `vms-core` | Implemented (Days 1–8) | Core Java 21 foundation, domain models, OOP hierarchy, custom exceptions, collections, bounded generics, memory buffer, modern Java 21 analytics & FR1–FR8 console engine |
| `vms-persistence` | Implemented (Days 11–12) | Reference 10-entity Spring Data JPA layer, Flyway migrations (`V1`/`V2`), reporting views, and `@Transactional` rollback verification |
| `visitor-service` | Active (Day 13+) | Spring Boot 3 microservice (`:8082`) owning `host`, `visitor`, `visit`, `approval` |
| `auth-service` | Scheduled (Day 16) | Authentication, JWT, BCrypt password hashing, user & RBAC management (`:8081`) |
| `gate-service` | Scheduled (Day 19) | Signed QR pass generation/validation, entry/exit gate logs, overstay alerts, reports (`:8083`) |
| `discovery-server` | Scheduled (Day 28) | Spring Cloud Netflix Eureka service registry (`:8761`) |
| `api-gateway` | Scheduled (Day 28) | Spring Cloud Gateway central routing & CORS (`:8080`) |
| `frontend` | Scheduled (Days 20–26) | React + TypeScript + Vite SPA for all 4 roles (`:5173`) |

---

## Current Repository Structure (Day 13)

```text
HCL-Project/
├── .env.example
├── .gitignore
├── ADR-001.md
├── PROJECT-PROGRESS.md
├── README.md
├── pom.xml
├── database/
│   ├── schema.sql
│   ├── seed.sql
│   ├── queries.sql
│   └── migrations/
│       ├── V1__init_schema.sql
│       └── V2__seed_data.sql
├── docs/
│   ├── api/
│   │   └── api-contracts.md
│   ├── architecture/
│   │   ├── heap-stack-memory-notes.md
│   │   ├── layered-backend-architecture.md
│   │   └── system-architecture.md
│   ├── database/
│   │   ├── er-diagram.md
│   │   └── sql-reporting.md
│   ├── reports/
│   │   ├── phase-1-core-java-assessment.md
│   │   └── phase-2-database-assessment.md
│   └── requirements/
│       ├── project-backlog.md
│       └── user-stories.md
├── vms-core/
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/hcl/vms/core/
│       │   ├── app/          (CoreVisitorManagementEngine, GateEventRecord, SignedVisitorPass, VmsConsoleApplication)
│       │   ├── collection/   (GateQueueManager, VisitComparators, VisitorVisitDirectory)
│       │   ├── constant/     (Constants)
│       │   ├── enums/        (UserRole, VisitStatus, VisitType)
│       │   ├── exception/    (Checked & Unchecked VMS exception hierarchy)
│       │   ├── memory/       (VisitorIdRetentionBuffer)
│       │   ├── model/        (BaseEntity, Identifiable, RolePrincipal, User, Visit, Visitor)
│       │   ├── modern/       (GateScanOutcome, ModernVisitAnalyticsService, VmsFunctionalContracts, VmsModernDtos)
│       │   ├── policy/       (ApprovalPolicy Strategy & PreRegistered/WalkIn implementations)
│       │   ├── repository/   (CrudRepository, InMemoryRepository)
│       │   ├── role/         (AdminUser, HostEmployee, SecurityOfficer, VisitorAccount)
│       │   ├── util/         (GenericCollections, ValidationSupport)
│       │   └── validation/   (GateAuditSession, VisitIntakeCoordinator, VisitRequestValidator, VisitorBatchReader, VisitorValidator)
│       └── test/java/com/hcl/vms/core/
├── vms-persistence/
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/hcl/vms/persistence/
│       │   ├── entity/       (10 normalized JPA entities)
│       │   ├── repository/   (10 Spring Data JPA repositories)
│       │   └── service/      (TransactionalVisitWorkflowService)
│       ├── main/resources/db/migration/
│       └── test/java/com/hcl/vms/persistence/
└── visitor-service/
    ├── pom.xml
    └── src/
        ├── main/java/com/hcl/vms/visitor/
        │   ├── config/       (VisitorServiceProperties)
        │   ├── controller/   (VisitorServiceHealthController, VisitorController, VisitController)
        │   ├── dto/          (ServiceArchitectureInfoResponse, VisitorSummaryResponse, VisitSummaryResponse)
        │   ├── entity/       (HostEntity, VisitorEntity, VisitEntity, ApprovalEntity)
        │   ├── repository/   (HostRepository, VisitorRepository, VisitRepository, ApprovalRepository)
        │   └── service/      (VisitorDirectoryService/Impl, VisitManagementService/Impl)
        ├── main/resources/   (application*.yml profiles & db/migration/V1..V2)
        └── test/java/com/hcl/vms/visitor/
```

---

## Prerequisites & Quick Verification

- **Java:** JDK 21 (`java -version`)
- **Build Tool:** Apache Maven 3.9+ (`mvn -version`)
- **Git:** 2.x

Run the full multi-module Maven test suite (`38` passing tests across `vms-core`, `vms-persistence`, and `visitor-service`):

```powershell
$env:JAVA_HOME = "C:\Program Files\Java"
mvn -o clean test
```

Run the Phase 1 Core Java console demonstration (FR1–FR8):

```powershell
& "C:\Program Files\Java\bin\java.exe" -cp "vms-core\target\classes" com.hcl.vms.core.app.VmsConsoleApplication
```

---

## Project Documentation

- [40-Day Progress Tracker](PROJECT-PROGRESS.md)
- [Architecture Decision Record (ADR-001)](ADR-001.md)
- [System Architecture (Frontend → Backend → Database)](docs/architecture/system-architecture.md)
- [Layered Spring Boot Backend Architecture](docs/architecture/layered-backend-architecture.md)
- [REST API Contracts](docs/api/api-contracts.md)
- [ER Diagram (10 Core Entities)](docs/database/er-diagram.md)
- [SQL Operations & Reporting Guide](docs/database/sql-reporting.md)
- [Heap vs. Stack & Memory Management Notes](docs/architecture/heap-stack-memory-notes.md)
- [User Stories, Story Points & DoD](docs/requirements/user-stories.md)
- [Project Backlog](docs/requirements/project-backlog.md)
- [Phase 1 Core Java Assessment](docs/reports/phase-1-core-java-assessment.md)
- [Phase 2 Modern Java & Database Assessment](docs/reports/phase-2-database-assessment.md)
