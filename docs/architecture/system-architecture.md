# System Architecture — Visitor Management System (JFS-50)

## 1. Architectural Overview

The Visitor Management System follows a **bounded microservices architecture** built on **Java 21**, **Spring Boot 3**, **Spring Cloud**, **MySQL 8**, and **React + TypeScript**.

```
                   +-----------------------------------+
                   |   React + TypeScript (Vite SPA)   |
                   |  Redux Toolkit | RHF + Zod | Axios|
                   +-----------------+-----------------+
                                     | HTTPS / REST (JWT)
                                     v
                   +-----------------------------------+
                   |     api-gateway (Port 8080)       |
                   |  Spring Cloud Gateway + CORS      |
                   +--+--------------+--------------+--+
                      |              |              |
         +------------+              |              +------------+
         v                           v                           v
+-----------------+        +-------------------+        +------------------+
|  auth-service   |        |  visitor-service  |        |   gate-service   |
|   (Port 8081)   |<--Fei--|    (Port 8082)    |--Fei-->|   (Port 8083)    |
+--------+--------+        +---------+---------+        +--------+---------+
         |                           |                           |
         v                           v                           v
+-----------------+        +-------------------+        +------------------+
|  vms_auth_db    |        |  vms_visitor_db   |        |   vms_gate_db    |
| app_user, role  |        | visitor, visit,   |        | pass, gate_log,  |
|                 |        | host, approval    |        | blacklist, alert |
+-----------------+        +-------------------+        +------------------+
         ^                           ^                           ^
         +---------------------------+---------------------------+
                                     |
                   +-----------------+-----------------+
                   |    discovery-server (Port 8761)   |
                   |   Spring Cloud Netflix Eureka     |
                   +-----------------------------------+
```

## 2. Service Ownership & Responsibilities

| Module / Service | Port | Owned Entities | Core Responsibilities |
|------------------|------|----------------|-----------------------|
| `vms-core` | Library | Shared Domain & Contracts | Core Java 21 models, OOP hierarchy, exceptions, generics, collections, Strategy/Factory/Builder patterns |
| `discovery-server` | `8761` | — | Eureka service registration & discovery |
| `api-gateway` | `8080` | — | Centralized routing, CORS, rate/header policies |
| `auth-service` | `8081` | `app_user`, `role` | Registration, BCrypt hashing, JWT access/refresh tokens, logout, RBAC user management |
| `visitor-service` | `8082` | `visitor`, `visit`, `host`, `approval` | Visitor profiles, host pre-registration (FR1), walk-in requests (FR2), blacklist pre-check (FR3 via Feign), approval/rejection, 30-day ID purge (NFR-P1) |
| `gate-service` | `8083` | `pass`, `gate_log`, `blacklist`, `alert` | Signed time-bound QR pass generation (FR4/NFR-P2), entry/exit scanning (FR5/NFR-P3 <300ms), overstay alerts (FR6), blacklist CRUD (FR7), daily/weekly reports (FR8) |
| `frontend` | `5173` / `80` | — | Role-based UI for `ADMIN`, `SECURITY`, `HOST`, `VISITOR` |

## 3. Core Visit Lifecycle State Machine

```
PENDING ──(Host Approves + Not Blacklisted)──> APPROVED ──(Gate Entry Scan)──> CHECKED_IN ──(Gate Exit Scan)──> CHECKED_OUT
   │                                              │                                │
   ├──(Host Rejects)──> REJECTED                  └──(Window Elapsed / No Scan)──> EXPIRED
   └──(Visitor/Host Cancels)──> CANCELLED                                          └──(Overstay Detected)──> Alert Raised
```

## 4. Security & Non-Functional Controls

- **NFR-P1 (30-Day ID Purge):** Scheduled purge job removes visitor government ID image references/blobs older than 30 days.
- **NFR-P2 (Signed Time-Bound QR Passes):** QR payload contains `passId`, `visitId`, `visitorId`, `validFrom`, `validUntil`, and an HMAC-SHA256 signature verified on scan.
- **NFR-P3 (< 300 ms Gate Scan):** `gate-service` evaluates pass signature, expiry, blacklist status, and duplicate-scan state locally against indexed tables without synchronous cross-service bottlenecks on the hot scan path.
- **NFR-P4 (PII Access Control):** Government ID numbers, contact details, and ID images are restricted to authorized `SECURITY` and `ADMIN` roles; IDOR checks enforce resource ownership for `HOST` and `VISITOR` users.
