-- ============================================================================
-- auth-service Flyway V2: Core RBAC Roles
-- ============================================================================

INSERT INTO role (name, description) VALUES
    ('ADMIN', 'System administrator managing users, blacklist, alerts, and reports'),
    ('SECURITY', 'Gate security officer managing walk-ins, QR scans, and entry/exit logs'),
    ('HOST', 'Host employee pre-registering visitors and approving visit requests'),
    ('VISITOR', 'External visitor submitting visit requests and viewing approved QR passes');
