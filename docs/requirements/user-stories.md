# User Stories, Story Points & Definition of Done — Visitor Management System (JFS-50)

## 1. User Roles

| Role | Description |
|------|-------------|
| **ADMIN** | System administrator managing users/roles, blacklist records, daily/weekly reports, and overstay alerts. |
| **SECURITY** | Gate security officer registering walk-ins, scanning/verifying QR passes, logging entry/exit, and monitoring pass/blacklist warnings. |
| **HOST** | Employee/host pre-registering expected visitors and approving or rejecting walk-in/visitor requests. |
| **VISITOR** | External visitor registering contact details, submitting visit requests, tracking status, and accessing approved QR passes. |

---

## 2. Functional Requirement User Stories (FR1–FR8)

### US-01 (FR1): Host Pre-Registers Visitors with Time Window
- **Story Points:** `5`
- **Role:** `HOST`
- **User Story:** As a **Host Employee**, I want to pre-register an expected visitor with their contact details, visit purpose, visit date, and allowed time window (`scheduledStart` to `scheduledEnd`), so that security expects the visitor and their visit is processed smoothly on arrival.
- **Acceptance Criteria:**
  - Given an authenticated `HOST`, when they submit valid visitor details, purpose, and a valid future time window (`scheduledEnd > scheduledStart`), the system creates a visit record linked to the host.
  - Pre-registered visits perform blacklist verification prior to pass issuance.
  - Invalid or reversed time windows are rejected with clear validation errors.

### US-02 (FR2): Security Registers Walk-In Visitors for Host Approval
- **Story Points:** `5`
- **Role:** `SECURITY`
- **User Story:** As a **Security Officer**, I want to register walk-in visitors at the reception/gate and route the request to the designated host, so that unscheduled visitors cannot enter without explicit host authorization.
- **Acceptance Criteria:**
  - Given an authenticated `SECURITY` user, when they submit walk-in visitor details, government ID reference, visit purpose, and target host, a `PENDING` walk-in visit is created.
  - The designated `HOST` sees the pending walk-in request in their approval queue and can approve or reject it.
  - Entry is denied until the host approves and a valid pass is issued.

### US-03 (FR3): Blacklist Verification Before Visit Approval
- **Story Points:** `5`
- **Role:** `HOST` / `SECURITY` (System Guard)
- **User Story:** As a **Security Officer / Host**, I want the system to automatically check the visitor against active blacklist records before any visit is approved, so that barred individuals are blocked from receiving a visitor pass.
- **Acceptance Criteria:**
  - Before transitioning a visit to `APPROVED`, the system checks active blacklist entries matching visitor email, phone, or government ID.
  - If a blacklist match exists, approval is blocked, a blacklist warning is returned/logged, and no QR pass is generated.
  - Inactive/removed blacklist entries do not block legitimate visits.

### US-04 (FR4): Generate Unique, Signed, Time-Bound QR Pass
- **Story Points:** `8`
- **Role:** `VISITOR` / `HOST`
- **User Story:** As an **Approved Visitor**, I want a unique, cryptographically signed, and time-bound QR visitor pass generated upon approval, so that I can present a tamper-proof pass at the security gate during my approved time window.
- **Acceptance Criteria:**
  - Approving a non-blacklisted visit triggers pass creation with a unique pass code, `validFrom`, `validUntil`, `ACTIVE` status, and HMAC-SHA256 signature.
  - Both the `VISITOR` (for their own visit) and `HOST` (for their approved visits) can view the pass details and QR payload/image.
  - Tampering with any pass claim invalidates signature verification.

### US-05 (FR5): Security Scans QR Pass at Entry and Exit
- **Story Points:** `8`
- **Role:** `SECURITY`
- **User Story:** As a **Security Officer**, I want to scan a visitor's QR pass at entry and exit gates, so that the system verifies pass authenticity/validity in under 300 ms and records accurate gate logs.
- **Acceptance Criteria:**
  - Scanning an `ACTIVE`, validly signed pass within its time window for `ENTRY` transitions the visit to `CHECKED_IN` and writes a `gate_log` entry.
  - Scanning for `EXIT` after `CHECKED_IN` transitions the visit to `CHECKED_OUT` and records exit time.
  - Duplicate `ENTRY` scans, `EXIT` before `ENTRY`, expired passes, revoked passes, forged signatures, and blacklisted visitors are rejected with explicit error messages.
  - Gate scan processing completes under 300 ms under defined benchmark conditions (`NFR-P3`).

### US-06 (FR6): Overdue Visitor Detection and Overstay Alerts
- **Story Points:** `5`
- **Role:** `ADMIN` / `SECURITY`
- **User Story:** As a **Security Officer / Admin**, I want the system to detect visitors who remain `CHECKED_IN` past their `validUntil` time and raise overstay alerts, so that security can follow up immediately.
- **Acceptance Criteria:**
  - Any `CHECKED_IN` visit whose `scheduledEnd` / pass `validUntil` has passed generates an open `OVERSTAY` alert without duplicating identical active alerts.
  - Security and Admin dashboards display active overstay alerts and allow acknowledging/resolving them once the visitor exits.

### US-07 (FR7): Admin Manages Blacklist Records
- **Story Points:** `5`
- **Role:** `ADMIN`
- **User Story:** As an **Admin**, I want to create, view, search, activate/deactivate, and remove blacklist records with reasons, so that workplace security bans are centrally controlled and auditable.
- **Acceptance Criteria:**
  - Only `ADMIN` users can create, update status, or delete blacklist entries; `VISITOR` and `HOST` receive `403 Forbidden`.
  - Blacklist records store identifier fields (name, email, phone, government ID), reason, active status, and audit timestamps.

### US-08 (FR8): Admin Views Daily and Weekly Visitor Reports
- **Story Points:** `5`
- **Role:** `ADMIN`
- **User Story:** As an **Admin**, I want to view daily and weekly visitor statistics (total visits, pre-registered vs. walk-in, approvals/rejections, check-ins/outs, overstays, and peak hours), so that I can monitor campus security operations.
- **Acceptance Criteria:**
  - Daily and weekly report endpoints and UI panels aggregate real persisted visit, gate log, and alert records.
  - Reports support date-range filtering and CSV export without hardcoded demo data.

---

## 3. Supporting Platform & Security Stories

| ID | Story Summary | Role | Points | Linked Requirements |
|----|---------------|------|-------:|---------------------|
| **US-09** | Role-Based Authentication, JWT & User Management | `ADMIN` / All | `8` | Auth & RBAC (`auth-service`) |
| **US-10** | Visitor Self-Registration, Request Submission & Status Tracking | `VISITOR` | `5` | Visitor Role Portal & IDOR Prevention |
| **US-11** | PII Masking (`NFR-P4`) & 30-Day Visitor ID Image Purge (`NFR-P1`) | `ADMIN` / `SECURITY` | `5` | `NFR-P1`, `NFR-P4` |
| **US-12** | Microservices Gateway, Eureka Discovery, Docker, CI/CD & K8s | DevOps / System | `8` | Architecture & Deployment |

**Total Estimated Backlog:** `72` Story Points

---

## 4. Definition of Done (DoD)

A feature, user story, or daily deliverable is **DONE** only when all of the following criteria are satisfied:

1. **Functional & Rubric Compliance:** Implementation satisfies all acceptance criteria for the targeted FR/NFR and demonstrates the scheduled Core Java / Spring / React / DevOps concepts without hardcoded demo shortcuts.
2. **Code Quality:** Follows clean OOP/SOLID principles, small single-purpose methods, meaningful names, zero swallowed exceptions, and no magic numbers.
3. **Database & Persistence:** Uses real relational persistence (MySQL / Flyway / JPA in backend phases) with proper constraints, keys, and transactions.
4. **Security Hygiene:** Role restrictions enforced in backend and frontend; zero secrets, passwords, or JWT keys committed to Git; no PII leaked in logs.
5. **Testing & Verification:** Unit, integration, or UI tests for the deliverable are executed and verified passing (`mvn test` / `npm test` / E2E); no unverified claims.
6. **Documentation & Progress:** `README.md`, technical docs, and `PROJECT-PROGRESS.md` are updated accurately.
7. **Git Hygiene:** Changes reviewed (`git status`, `git diff`), staged cleanly, committed with the prescribed Day commit message, and pushed/verified on GitHub `main`.
