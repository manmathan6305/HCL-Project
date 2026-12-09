-- ============================================================================
-- visitor-service Flyway V1: Bounded Schema (host, visitor, visit, approval)
-- ============================================================================

CREATE TABLE host (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    auth_user_id    BIGINT       NOT NULL,
    full_name       VARCHAR(100) NOT NULL,
    email           VARCHAR(150) NOT NULL,
    employee_code   VARCHAR(40)  NOT NULL,
    department      VARCHAR(100) NOT NULL,
    office_location VARCHAR(100) NULL,
    available       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_vs_host_auth_user UNIQUE (auth_user_id),
    CONSTRAINT uk_vs_host_emp_code UNIQUE (employee_code)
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
    CONSTRAINT uk_vs_visitor_email UNIQUE (email)
);

CREATE INDEX idx_vs_visitor_phone_gov ON visitor (phone, gov_id_number);
CREATE INDEX idx_vs_visitor_retention ON visitor (id_image_captured_at);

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
    CONSTRAINT fk_vs_visit_visitor FOREIGN KEY (visitor_id) REFERENCES visitor (id),
    CONSTRAINT fk_vs_visit_host FOREIGN KEY (host_id) REFERENCES host (id),
    CONSTRAINT chk_vs_visit_window CHECK (scheduled_end > scheduled_start),
    CONSTRAINT chk_vs_visit_type CHECK (visit_type IN ('PRE_REGISTERED', 'WALK_IN')),
    CONSTRAINT chk_vs_visit_status CHECK (status IN (
        'PENDING', 'APPROVED', 'REJECTED', 'CANCELLED', 'CHECKED_IN', 'CHECKED_OUT', 'EXPIRED'
    ))
);

CREATE INDEX idx_vs_visit_status ON visit (status, scheduled_start, scheduled_end);
CREATE INDEX idx_vs_visit_host ON visit (host_id, status);

CREATE TABLE approval (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    visit_id          BIGINT       NOT NULL,
    approver_user_id  BIGINT       NOT NULL,
    decision          VARCHAR(20)  NOT NULL,
    blacklist_checked BOOLEAN      NOT NULL DEFAULT TRUE,
    remarks           VARCHAR(250) NULL,
    decided_at        DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_vs_approval_visit FOREIGN KEY (visit_id) REFERENCES visit (id),
    CONSTRAINT chk_vs_approval_decision CHECK (decision IN ('APPROVED', 'REJECTED'))
);
