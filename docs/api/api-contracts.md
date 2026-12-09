# REST API Contracts — Visitor Management System (JFS-50)

**Base Gateway URL:** `http://localhost:8080`  
**Error Contract:** Standard RFC-7807 / structured `ApiErrorResponse` (`timestamp`, `status`, `errorCode`, `message`, `path`, `fieldErrors`)

---

## 1. Auth Service (`auth-service`, Port `8081`)

| Method | Endpoint | Allowed Roles | Description | Success Status |
|--------|----------|---------------|-------------|----------------|
| `POST` | `/api/v1/auth/register` | Public (`VISITOR` default) | Register visitor/user account with BCrypt password | `201 Created` |
| `POST` | `/api/v1/auth/login` | Public | Authenticate and issue JWT access + refresh tokens | `200 OK` |
| `POST` | `/api/v1/auth/refresh` | Authenticated / Refresh Token | Rotate/refresh access JWT | `200 OK` |
| `POST` | `/api/v1/auth/logout` | Authenticated | Revoke refresh token / logout | `204 No Content` |
| `GET` | `/api/v1/users` | `ADMIN` | List all users & roles | `200 OK` |
| `POST` | `/api/v1/users` | `ADMIN` | Create Staff (`SECURITY`, `HOST`, `ADMIN`) user | `201 Created` |
| `PATCH` | `/api/v1/users/{id}/status` | `ADMIN` | Activate / deactivate user account | `200 OK` |

---

## 2. Visitor Service (`visitor-service`, Port `8082`)

| Method | Endpoint | Allowed Roles | Linked FR/NFR | Description | Success Status |
|--------|----------|---------------|---------------|-------------|----------------|
| `GET` | `/api/v1/visitors/health` | Public / Monitoring | Architecture | Service metadata & active profile check | `200 OK` |
| `POST` | `/api/v1/visitors` | `ADMIN`, `SECURITY`, `HOST`, `VISITOR` | FR1, FR2 | Register visitor profile | `201 Created` |
| `GET` | `/api/v1/visitors` | `ADMIN`, `SECURITY`, `HOST` | NFR-P4 | Search/list visitors (masked PII for `HOST`) | `200 OK` |
| `GET` | `/api/v1/visitors/{id}` | `ADMIN`, `SECURITY`, `HOST`, `VISITOR` (self) | NFR-P4 | Fetch visitor profile with IDOR & PII rules | `200 OK` |
| `POST` | `/api/v1/visits/pre-register` | `HOST`, `ADMIN` | FR1 | Host pre-registers visitor with time window | `201 Created` |
| `POST` | `/api/v1/visits/walk-in` | `SECURITY`, `ADMIN` | FR2 | Security registers walk-in request (`PENDING`) | `201 Created` |
| `POST` | `/api/v1/visits/request` | `VISITOR` | Visitor Portal | Visitor submits self-service visit request | `201 Created` |
| `GET` | `/api/v1/visits` | `ADMIN`, `SECURITY`, `HOST`, `VISITOR` | FR1–FR2 | List visits scoped by caller role & ownership | `200 OK` |
| `GET` | `/api/v1/visits/{id}` | `ADMIN`, `SECURITY`, `HOST` (owner), `VISITOR` (owner) | IDOR | Get single visit detail | `200 OK` |
| `PATCH` | `/api/v1/visits/{id}/schedule` | `HOST` (owner), `ADMIN` | FR1 | Update scheduled window while `PENDING` | `200 OK` |
| `POST` | `/api/v1/visits/{id}/approve` | `HOST` (owner), `ADMIN` | FR2, FR3, FR4 | Check blacklist & approve; triggers QR pass | `200 OK` |
| `POST` | `/api/v1/visits/{id}/reject` | `HOST` (owner), `ADMIN` | FR2 | Reject pending visit with remarks | `200 OK` |
| `PATCH` | `/api/v1/visits/{id}/cancel` | `HOST` (owner), `VISITOR` (owner), `ADMIN` | Lifecycle | Cancel visit before check-in | `200 OK` |
| `GET` | `/api/v1/visits/{id}/approvals` | `ADMIN`, `HOST`, `SECURITY` | Audit | Nested resource: approval audit history | `200 OK` |

---

## 3. Gate Service (`gate-service`, Port `8083`)

| Method | Endpoint | Allowed Roles | Linked FR/NFR | Description | Success Status |
|--------|----------|---------------|---------------|-------------|----------------|
| `POST` | `/api/v1/passes/issue` | Internal / `HOST` / `ADMIN` | FR4, NFR-P2 | Generate HMAC-SHA256 signed time-bound QR pass | `201 Created` |
| `GET` | `/api/v1/passes/visit/{visitId}` | `VISITOR` (owner), `HOST` (owner), `SECURITY`, `ADMIN` | FR4 | Retrieve signed QR pass & validity window | `200 OK` |
| `POST` | `/api/v1/gate/scan` | `SECURITY`, `ADMIN` | FR5, NFR-P3 | Scan QR pass (`ENTRY` / `EXIT`) under 300 ms | `200 OK` |
| `GET` | `/api/v1/gate/logs` | `ADMIN`, `SECURITY` | FR5 | View entry/exit gate logs | `200 OK` |
| `GET` | `/api/v1/alerts/overstays` | `ADMIN`, `SECURITY` | FR6 | List & detect overdue `CHECKED_IN` visitors | `200 OK` |
| `PATCH` | `/api/v1/alerts/{id}/resolve` | `ADMIN`, `SECURITY` | FR6 | Acknowledge/resolve overstay alert | `200 OK` |
| `POST` | `/api/v1/blacklist` | `ADMIN` | FR7 | Add blacklist entry | `201 Created` |
| `GET` | `/api/v1/blacklist` | `ADMIN`, `SECURITY` | FR3, FR7 | Search/list blacklist records | `200 OK` |
| `GET` | `/api/v1/blacklist/check` | Internal / `SECURITY` / `ADMIN` | FR3 | Verify email/phone/govId against active blacklist | `200 OK` |
| `PATCH` | `/api/v1/blacklist/{id}/status` | `ADMIN` | FR7 | Activate/deactivate blacklist entry | `200 OK` |
| `DELETE` | `/api/v1/blacklist/{id}` | `ADMIN` | FR7 | Delete blacklist record | `204 No Content` |
| `GET` | `/api/v1/reports/daily` | `ADMIN` | FR8 | Daily visitor report summary | `200 OK` |
| `GET` | `/api/v1/reports/weekly` | `ADMIN` | FR8 | Weekly visitor report summary | `200 OK` |
