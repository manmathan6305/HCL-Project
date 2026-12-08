-- ============================================================================
-- Flyway V1: Core Schema (10 Entities) + Reporting Views (MySQL 8 & H2 Compatible)
-- ============================================================================

CREATE TABLE role (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(30)  NOT NULL,
    description VARCHAR(150) NOT NULL,
    created_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_role_name UNIQUE (name),
    CONSTRAINT chk_role_name CHECK (name IN ('ADMIN', 'SECURITY', 'HOST', 'VISITOR'))
);

CREATE TABLE app_user (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    role_id       BIGINT       NOT NULL,
    full_name     VARCHAR(100) NOT NULL,
    email         VARCHAR(150) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    phone         VARCHAR(20)  NOT NULL,
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at    DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_app_user_email UNIQUE (email),
    CONSTRAINT fk_app_user_role FOREIGN KEY (role_id) REFERENCES role (id)
);

CREATE INDEX idx_app_user_role ON app_user (role_id, active);

CREATE TABLE host (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT       NOT NULL,
    employee_code   VARCHAR(40)  NOT NULL,
    department      VARCHAR(100) NOT NULL,
    office_location VARCHAR(100) NULL,
    available       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_host_user UNIQUE (user_id),
    CONSTRAINT uk_host_emp_code UNIQUE (employee_code),
    CONSTRAINT fk_host_user FOREIGN KEY (user_id) REFERENCES app_user (id)
);

CREATE TABLE visitor (
    id                   BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name            VARCHAR(100) NOT NULL,
    email                VARCHAR(150) NOT NULL,
    phone                VARCHAR(20)  NOT NULL,
    company              VARCHAR(120) NOT NULL DEFAULT 'Independent',
    gov_id_number        VARCHAR(80)  NOT NULL,
    id_image_path        VARCHAR(255) NULL,
    id_image_captured_at DATETIME(6)  NULL,
    blacklisted          BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at           DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at           DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_visitor_email UNIQUE (email)
);

CREATE INDEX idx_visitor_phone_gov ON visitor (phone, gov_id_number);
CREATE INDEX idx_visitor_id_retention ON visitor (id_image_captured_at);

CREATE TABLE visit (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    visitor_id         BIGINT       NOT NULL,
    host_id            BIGINT       NOT NULL,
    created_by_user_id BIGINT       NOT NULL,
    visit_type         VARCHAR(20)  NOT NULL,
    status             VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    purpose            VARCHAR(250) NOT NULL,
    scheduled_start    DATETIME(6)  NOT NULL,
    scheduled_end      DATETIME(6)  NOT NULL,
    checked_in_at      DATETIME(6)  NULL,
    checked_out_at     DATETIME(6)  NULL,
    created_at         DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at         DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_visit_visitor FOREIGN KEY (visitor_id) REFERENCES visitor (id),
    CONSTRAINT fk_visit_host FOREIGN KEY (host_id) REFERENCES host (id),
    CONSTRAINT fk_visit_creator FOREIGN KEY (created_by_user_id) REFERENCES app_user (id),
    CONSTRAINT chk_visit_window CHECK (scheduled_end > scheduled_start),
    CONSTRAINT chk_visit_type CHECK (visit_type IN ('PRE_REGISTERED', 'WALK_IN')),
    CONSTRAINT chk_visit_status CHECK (status IN (
        'PENDING', 'APPROVED', 'REJECTED', 'CANCELLED', 'CHECKED_IN', 'CHECKED_OUT', 'EXPIRED'
    ))
);

CREATE INDEX idx_visit_status_window ON visit (status, scheduled_start, scheduled_end);
CREATE INDEX idx_visit_host_status ON visit (host_id, status);

CREATE TABLE approval (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    visit_id          BIGINT       NOT NULL,
    approver_user_id  BIGINT       NOT NULL,
    decision          VARCHAR(20)  NOT NULL,
    blacklist_checked BOOLEAN      NOT NULL DEFAULT TRUE,
    remarks           VARCHAR(250) NULL,
    decided_at        DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_approval_visit FOREIGN KEY (visit_id) REFERENCES visit (id),
    CONSTRAINT fk_approval_user FOREIGN KEY (approver_user_id) REFERENCES app_user (id),
    CONSTRAINT chk_approval_decision CHECK (decision IN ('APPROVED', 'REJECTED'))
);

CREATE TABLE pass (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    visit_id       BIGINT        NOT NULL,
    pass_code      VARCHAR(64)   NOT NULL,
    qr_payload     VARCHAR(1000) NOT NULL,
    hmac_signature VARCHAR(128)  NOT NULL,
    status         VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE',
    valid_from     DATETIME(6)   NOT NULL,
    valid_until    DATETIME(6)   NOT NULL,
    issued_at      DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_pass_visit UNIQUE (visit_id),
    CONSTRAINT uk_pass_code UNIQUE (pass_code),
    CONSTRAINT fk_pass_visit FOREIGN KEY (visit_id) REFERENCES visit (id),
    CONSTRAINT chk_pass_window CHECK (valid_until > valid_from),
    CONSTRAINT chk_pass_status CHECK (status IN ('ACTIVE', 'USED', 'REVOKED', 'EXPIRED'))
);

CREATE INDEX idx_pass_validity ON pass (status, valid_from, valid_until);

CREATE TABLE gate_log (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    pass_id          BIGINT       NOT NULL,
    visit_id         BIGINT       NOT NULL,
    security_user_id BIGINT       NOT NULL,
    action           VARCHAR(20)  NOT NULL,
    gate_name        VARCHAR(60)  NOT NULL DEFAULT 'MAIN-GATE',
    scan_result      VARCHAR(30)  NOT NULL,
    latency_ms       INT          NOT NULL DEFAULT 0,
    notes            VARCHAR(250) NULL,
    scanned_at       DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_gate_log_pass FOREIGN KEY (pass_id) REFERENCES pass (id),
    CONSTRAINT fk_gate_log_visit FOREIGN KEY (visit_id) REFERENCES visit (id),
    CONSTRAINT fk_gate_log_security FOREIGN KEY (security_user_id) REFERENCES app_user (id),
    CONSTRAINT chk_gate_action CHECK (action IN ('ENTRY', 'EXIT', 'DENIED'))
);

CREATE INDEX idx_gate_log_scanned_at ON gate_log (scanned_at);
CREATE INDEX idx_gate_log_visit ON gate_log (visit_id, action);

CREATE TABLE blacklist (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name          VARCHAR(100) NOT NULL,
    email              VARCHAR(150) NULL,
    phone              VARCHAR(20)  NULL,
    gov_id_number      VARCHAR(80)  NULL,
    reason             VARCHAR(250) NOT NULL,
    active             BOOLEAN      NOT NULL DEFAULT TRUE,
    created_by_user_id BIGINT       NOT NULL,
    created_at         DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at         DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_blacklist_creator FOREIGN KEY (created_by_user_id) REFERENCES app_user (id),
    CONSTRAINT chk_blacklist_identifier CHECK (email IS NOT NULL OR phone IS NOT NULL OR gov_id_number IS NOT NULL)
);

CREATE INDEX idx_blacklist_active_lookup ON blacklist (active, email, phone, gov_id_number);

CREATE TABLE alert (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    visit_id            BIGINT       NOT NULL,
    visitor_id          BIGINT       NOT NULL,
    alert_type          VARCHAR(30)  NOT NULL,
    severity            VARCHAR(20)  NOT NULL DEFAULT 'HIGH',
    status              VARCHAR(20)  NOT NULL DEFAULT 'OPEN',
    message             VARCHAR(250) NOT NULL,
    resolved_by_user_id BIGINT       NULL,
    triggered_at        DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    resolved_at         DATETIME(6)  NULL,
    CONSTRAINT fk_alert_visit FOREIGN KEY (visit_id) REFERENCES visit (id),
    CONSTRAINT fk_alert_visitor FOREIGN KEY (visitor_id) REFERENCES visitor (id),
    CONSTRAINT fk_alert_resolver FOREIGN KEY (resolved_by_user_id) REFERENCES app_user (id),
    CONSTRAINT chk_alert_status CHECK (status IN ('OPEN', 'ACKNOWLEDGED', 'RESOLVED'))
);

CREATE INDEX idx_alert_status_type ON alert (status, alert_type, triggered_at);

CREATE VIEW vw_daily_visitor_report AS
SELECT
    CAST(v.scheduled_start AS DATE)                                      AS visit_date,
    COUNT(*)                                                             AS total_visits,
    SUM(CASE WHEN v.visit_type = 'PRE_REGISTERED' THEN 1 ELSE 0 END)     AS pre_registered_count,
    SUM(CASE WHEN v.visit_type = 'WALK_IN' THEN 1 ELSE 0 END)            AS walk_in_count,
    SUM(CASE WHEN v.status = 'APPROVED' THEN 1 ELSE 0 END)               AS approved_count,
    SUM(CASE WHEN v.status = 'REJECTED' THEN 1 ELSE 0 END)               AS rejected_count,
    SUM(CASE WHEN v.status = 'CHECKED_IN' THEN 1 ELSE 0 END)             AS checked_in_count,
    SUM(CASE WHEN v.status = 'CHECKED_OUT' THEN 1 ELSE 0 END)            AS checked_out_count,
    SUM(CASE WHEN v.status = 'EXPIRED' THEN 1 ELSE 0 END)                AS expired_count
FROM visit v
GROUP BY CAST(v.scheduled_start AS DATE);
