# Entity-Relationship (ER) Diagram — Visitor Management System (JFS-50)

## 1. Visual ER Diagram (All 10 Core Tables)

```mermaid
erDiagram
    role ||--o{ app_user : "assigned_to"
    app_user ||--o| host : "profile_for"
    app_user ||--o{ visit : "created_by"
    app_user ||--o{ approval : "decided_by"
    app_user ||--o{ gate_log : "scanned_by"
    app_user ||--o{ blacklist : "managed_by"
    app_user ||--o{ alert : "resolved_by"

    host ||--o{ visit : "hosts"
    visitor ||--o{ visit : "requests"
    visit ||--o{ approval : "reviewed_in"
    visit ||--o| pass : "issues"
    pass ||--o{ gate_log : "recorded_in"
    visit ||--o{ gate_log : "tracks"
    visit ||--o{ alert : "triggers"
    visitor ||--o{ alert : "associated_with"

    role {
        bigint id PK
        varchar name UK
        varchar description
        datetime created_at
    }

    app_user {
        bigint id PK
        bigint role_id FK
        varchar full_name
        varchar email UK
        varchar password_hash
        varchar phone
        boolean active
        datetime created_at
        datetime updated_at
    }

    host {
        bigint id PK
        bigint user_id FK
        varchar employee_code UK
        varchar department
        varchar office_location
        boolean available
    }

    visitor {
        bigint id PK
        varchar full_name
        varchar email UK
        varchar phone
        varchar company
        varchar gov_id_number
        varchar id_image_path
        datetime id_image_captured_at
        boolean blacklisted
        datetime created_at
    }

    visit {
        bigint id PK
        bigint visitor_id FK
        bigint host_id FK
        bigint created_by_user_id FK
        varchar visit_type
        varchar status
        varchar purpose
        datetime scheduled_start
        datetime scheduled_end
        datetime checked_in_at
        datetime checked_out_at
        datetime created_at
    }

    approval {
        bigint id PK
        bigint visit_id FK
        bigint approver_user_id FK
        varchar decision
        boolean blacklist_checked
        varchar remarks
        datetime decided_at
    }

    pass {
        bigint id PK
        bigint visit_id FK
        varchar pass_code UK
        varchar qr_payload
        varchar hmac_signature
        varchar status
        datetime valid_from
        datetime valid_until
        datetime issued_at
    }

    gate_log {
        bigint id PK
        bigint pass_id FK
        bigint visit_id FK
        bigint security_user_id FK
        varchar action
        varchar gate_name
        varchar scan_result
        int latency_ms
        datetime scanned_at
    }

    blacklist {
        bigint id PK
        varchar full_name
        varchar email
        varchar phone
        varchar gov_id_number
        varchar reason
        boolean active
        bigint created_by_user_id FK
        datetime created_at
    }

    alert {
        bigint id PK
        bigint visit_id FK
        bigint visitor_id FK
        varchar alert_type
        varchar severity
        varchar status
        varchar message
        bigint resolved_by_user_id FK
        datetime triggered_at
        datetime resolved_at
    }
```

---

## 2. Entity Ownership & Normalization Notes

- **3NF Normalization:** Role metadata (`role`), employee host metadata (`host`), visitor PII (`visitor`), visit lifecycle (`visit`), audit decisions (`approval`), cryptographic passes (`pass`), immutable scan logs (`gate_log`), security bans (`blacklist`), and operational alerts (`alert`) are separated cleanly with zero transitive dependencies.
- **Microservice Database Boundaries (Phase 3 & 5):**
  - `auth-service` (`vms_auth_db`): `role`, `app_user`
  - `visitor-service` (`vms_visitor_db`): `host`, `visitor`, `visit`, `approval`
  - `gate-service` (`vms_gate_db`): `pass`, `gate_log`, `blacklist`, `alert`
- **Unified Schema (`database/schema.sql`):** Represents the full relational blueprint with explicit foreign keys, unique constraints, `CHECK` constraints, and hot-path indexes (e.g., `idx_pass_code` and `idx_blacklist_lookup` for sub-300 ms NFR-P3 gate verification).
