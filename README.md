# Visitor Management System (JFS-50) — HCL Java Full Stack Capstone

**Domain:** Workplace / Security  
**Complexity:** Moderate  
**Schedule:** 40-Day Structured Development Plan  
**Repository:** https://github.com/manmathan6305/HCL-Project.git

---

## Overview

The **Visitor Management System (VMS)** is an enterprise workplace and campus security platform supporting four role-based personas (**ADMIN**, **SECURITY**, **HOST**, **VISITOR**) across eight core functional requirements (**FR1–FR8**):

1. **FR1:** Host pre-registers expected visitors with a defined time window.
2. **FR2:** Security registers walk-in visitors and routes requests for host approval.
3. **FR3:** Automatic blacklist verification prior to visit approval.
4. **FR4:** Unique, cryptographically signed, time-bound QR visitor pass generation upon approval.
5. **FR5:** Security QR pass scanning at entry and exit gates (< 300 ms target latency).
6. **FR6:** Overdue visitor detection and automatic overstay alerts.
7. **FR7:** Admin blacklist record management.
8. **FR8:** Admin daily and weekly visitor analytics & reports.

---

## Technology Stack

- **Backend:** Java 21, Spring Boot 3, Spring Security (BCrypt + JWT), Spring Data JPA, Spring Cloud Gateway, Spring Cloud Netflix Eureka, OpenFeign, Hibernate, Maven
- **Frontend:** React, TypeScript, Vite, React Router, Redux Toolkit, Axios, React Hook Form, Zod
- **Database:** MySQL 8, Flyway Migrations
- **Testing:** JUnit 5, Mockito, MockMvc, Testcontainers, React Testing Library, Playwright
- **DevOps:** Git & GitHub, Docker & Docker Compose, Jenkins, Kubernetes YAML

---

## Microservices Architecture

| Module / Service | Purpose |
|------------------|---------|
| `vms-core` | Phase 1 Core Java 21 foundation, shared domain contracts, exceptions, collections, generics, design patterns |
| `discovery-server` | Spring Cloud Netflix Eureka service registry (Phase 5) |
| `api-gateway` | Spring Cloud Gateway central routing & CORS (Phase 5) |
| `auth-service` | Authentication, JWT, BCrypt password hashing, user & RBAC management (Phase 3) |
| `visitor-service` | Visitor registration, pre-registration, walk-in requests, host approvals, blacklist check (Phase 3) |
| `gate-service` | Signed QR pass generation/validation, entry/exit gate logs, overstay alerts, reports (Phase 3) |
| `frontend` | React + TypeScript + Vite SPA for all 4 roles (Phase 4) |

---

## Current Repository Structure (Day 1)

```text
HCL-Project/
├── .env.example
├── .gitignore
├── ADR-001.md
├── PROJECT-PROGRESS.md
├── README.md
├── pom.xml
├── docs/
│   ├── architecture/
│   │   └── system-architecture.md
│   └── requirements/
│       ├── project-backlog.md
│       └── user-stories.md
└── vms-core/
    ├── pom.xml
    └── src/
        ├── main/java/com/hcl/vms/core/package-info.java
        └── test/java/com/hcl/vms/core/ProjectSetupVerificationTest.java
```

---

## Prerequisites & Quick Verification (Day 1)

- **Java:** JDK 21 (`java -version`)
- **Build Tool:** Apache Maven 3.9+ (`mvn -version`)
- **Git:** 2.x

Verify the multi-module Maven build and Day 1 setup tests:

```bash
mvn clean test
```

---

## Project Documentation

- [40-Day Progress Tracker](PROJECT-PROGRESS.md)
- [Architecture Decision Record (ADR-001)](ADR-001.md)
- [System Architecture](docs/architecture/system-architecture.md)
- [User Stories, Story Points & DoD](docs/requirements/user-stories.md)
- [Project Backlog](docs/requirements/project-backlog.md)
