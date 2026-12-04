# System Architecture — Visitor Management System (JFS-50)

## 1. End-to-End Layered Architecture (Frontend → Backend → Database)

The system is organized into **4 clear layers** so every request flows cleanly from the browser down to its owning MySQL database:

1. **Presentation Layer (Frontend):** React + TypeScript + Vite SPA serving the 4 role dashboards (`ADMIN`, `SECURITY`, `HOST`, `VISITOR`).
2. **Gateway & Discovery Layer:** `api-gateway` (single entry point on port `8080`) routes requests using `discovery-server` (Eureka on port `8761`).
3. **Microservices Layer (Backend):** Three independent Spring Boot 3 services (`auth-service`, `visitor-service`, `gate-service`) sharing pure Java 21 domain contracts from `vms-core`.
4. **Data Layer (Database):** Three isolated MySQL 8 schemas managed by Flyway (`vms_auth_db`, `vms_visitor_db`, `vms_gate_db`).

```mermaid
flowchart TD
    subgraph L1["1. USERS & FRONTEND LAYER (React + TypeScript + Vite - Port 5173)"]
        USERS["4 User Roles: ADMIN | SECURITY | HOST | VISITOR"]
        SPA["React SPA (Redux Toolkit, React Router, Axios JWT, Zod)"]
        USERS --> SPA
    end

    subgraph L2["2. EDGE & DISCOVERY LAYER (Spring Cloud)"]
        GW["api-gateway (Port 8080) - Routing, CORS, JWT Header Forwarding"]
        EUREKA["discovery-server (Port 8761) - Eureka Service Registry"]
        SPA -->|"HTTPS / REST + Bearer JWT"| GW
        GW -.->|"Resolves Service Instances"| EUREKA
    end

    subgraph L3["3. BACKEND MICROSERVICES LAYER (Java 21 + Spring Boot 3)"]
        AUTH["auth-service (Port 8081) - Login, BCrypt, JWT, Users & Roles"]
        VISITOR["visitor-service (Port 8082) - Pre-Reg FR1, Walk-In FR2, Approvals, 30-Day ID Purge"]
        GATE["gate-service (Port 8083) - Signed QR Passes FR4, Gate Scan FR5, Overstay FR6, Blacklist FR7, Reports FR8"]
        CORE["vms-core (Shared Java 21 Library) - Domain Models, Exceptions, Patterns"]

        GW -->|"/api/auth/**, /api/users/**"| AUTH
        GW -->|"/api/visitors/**, /api/visits/**"| VISITOR
        GW -->|"/api/gate/**, /api/blacklist/**, /api/reports/**"| GATE

        VISITOR -->|"OpenFeign: Verify Host"| AUTH
        VISITOR -->|"OpenFeign: Blacklist Check FR3 & Issue QR Pass FR4"| GATE

        AUTH -.-> CORE
        VISITOR -.-> CORE
        GATE -.-> CORE
    end

    subgraph L4["4. DATABASE LAYER (MySQL 8.0 + Flyway Migrations)"]
        DB_AUTH[("vms_auth_db: app_user, role")]
        DB_VISITOR[("vms_visitor_db: visitor, visit, host, approval")]
        DB_GATE[("vms_gate_db: pass, gate_log, blacklist, alert")]

        AUTH -->|"Spring Data JPA"| DB_AUTH
        VISITOR -->|"Spring Data JPA"| DB_VISITOR
        GATE -->|"Spring Data JPA"| DB_GATE
    end

    AUTH -.->|"Registers"| EUREKA
    VISITOR -.->|"Registers"| EUREKA
    GATE -.->|"Registers"| EUREKA
```

---

## 2. How Requests Flow (Easy Step-by-Step Guide)

| Flow | Frontend Action | Backend Service(s) Involved | Database Table(s) Updated |
|------|-----------------|-----------------------------|---------------------------|
| **1. Login & Auth** | User submits credentials in React Login form | `api-gateway` → `auth-service` (validates BCrypt hash, issues JWT) | Reads `vms_auth_db.app_user`, `role` |
| **2. Pre-Register / Walk-In (FR1, FR2)** | Host or Security submits visitor + time window | `api-gateway` → `visitor-service` (validates host via `auth-service`) | Writes `vms_visitor_db.visitor`, `visit` (`PENDING`) |
| **3. Host Approval & QR Pass (FR3, FR4)** | Host clicks Approve | `visitor-service` → `gate-service` via OpenFeign (checks blacklist FR3, signs QR pass FR4) | Reads `vms_gate_db.blacklist`; writes `approval`, `pass` |
| **4. Gate QR Scan (FR5, NFR-P3 < 300ms)** | Security scans QR at entry/exit | `api-gateway` → `gate-service` (verifies HMAC-SHA256 signature & window locally) | Reads `pass`, `blacklist`; writes `vms_gate_db.gate_log` |
| **5. Overstay Alerts & Reports (FR6, FR8)** | Scheduled check / Admin opens Reports | `gate-service` detects overdue `CHECKED_IN` visits & aggregates logs | Writes `vms_gate_db.alert`; queries `gate_log`, `pass` |

---

## 3. Service Ownership & Responsibilities

| Module / Service | Port | Owned Database & Tables | Core Responsibilities |
|------------------|------|-------------------------|-----------------------|
| `vms-core` | Library | — | Core Java 21 models, OOP hierarchy, exceptions, generics, collections, Strategy/Factory/Builder patterns |
| `discovery-server` | `8761` | — | Eureka service registration & health discovery |
| `api-gateway` | `8080` | — | Single public API entry point, route predicates, CORS |
| `auth-service` | `8081` | `vms_auth_db` (`app_user`, `role`) | Registration, BCrypt hashing, JWT access/refresh tokens, logout, RBAC user management |
| `visitor-service` | `8082` | `vms_visitor_db` (`visitor`, `visit`, `host`, `approval`) | Visitor profiles, host pre-registration (FR1), walk-in requests (FR2), blacklist pre-check (FR3 via Feign), approval/rejection, 30-day ID purge (NFR-P1) |
| `gate-service` | `8083` | `vms_gate_db` (`pass`, `gate_log`, `blacklist`, `alert`) | Signed time-bound QR pass generation (FR4/NFR-P2), entry/exit scanning (FR5/NFR-P3 <300ms), overstay alerts (FR6), blacklist CRUD (FR7), daily/weekly reports (FR8) |
| `frontend` | `5173` / `80` | — | Role-based UI for `ADMIN`, `SECURITY`, `HOST`, `VISITOR` |

---

## 4. Core Visit Lifecycle State Machine

```mermaid
stateDiagram-v2
    [*] --> PENDING: "Pre-Register (FR1) or Walk-In (FR2)"
    PENDING --> APPROVED: "Host Approves and Not Blacklisted (FR3, FR4)"
    PENDING --> REJECTED: "Host Rejects"
    PENDING --> CANCELLED: "Visitor or Host Cancels"
    PENDING --> EXPIRED: "Time Window Elapsed"

    APPROVED --> CHECKED_IN: "Gate Entry QR Scan (FR5)"
    APPROVED --> CANCELLED: "Cancelled Before Entry"
    APPROVED --> EXPIRED: "Pass Expired Without Entry"

    CHECKED_IN --> CHECKED_OUT: "Gate Exit QR Scan (FR5)"
    CHECKED_IN --> CHECKED_IN: "Overdue Past Window -> Overstay Alert (FR6)"

    REJECTED --> [*]
    CANCELLED --> [*]
    CHECKED_OUT --> [*]
    EXPIRED --> [*]
```

---

## 5. Security & Non-Functional Controls

- **NFR-P1 (30-Day ID Purge):** Scheduled purge job removes visitor government ID image references/blobs older than 30 days.
- **NFR-P2 (Signed Time-Bound QR Passes):** QR payload contains `passId`, `visitId`, `visitorId`, `validFrom`, `validUntil`, and an HMAC-SHA256 signature verified on scan.
- **NFR-P3 (< 300 ms Gate Scan):** `gate-service` evaluates pass signature, expiry, blacklist status, and duplicate-scan state locally against indexed tables without synchronous cross-service bottlenecks on the hot scan path.
- **NFR-P4 (PII Access Control):** Government ID numbers, contact details, and ID images are restricted to authorized `SECURITY` and `ADMIN` roles; IDOR checks enforce resource ownership for `HOST` and `VISITOR` users.
