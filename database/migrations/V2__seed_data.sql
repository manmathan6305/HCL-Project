-- ============================================================================
-- Flyway V2: Initial Seed Data for Local & Integration Verification
-- Password hashes are synthetic dev placeholders only (no real secrets).
-- ============================================================================

INSERT INTO role (name, description) VALUES
    ('ADMIN', 'System administrator managing users, blacklist, alerts, and reports'),
    ('SECURITY', 'Gate officer managing walk-ins, QR scans, and entry/exit logs'),
    ('HOST', 'Host employee pre-registering visitors and approving visit requests'),
    ('VISITOR', 'External visitor submitting requests and viewing approved QR passes');

INSERT INTO app_user (role_id, full_name, email, password_hash, phone, active)
SELECT r.id, 'Kavya Admin', 'admin@vms.local', '$2a$10$devPlaceholderHashOnlyNotRealSecret000000000000000001', '9876543210', TRUE
FROM role r WHERE r.name = 'ADMIN';

INSERT INTO app_user (role_id, full_name, email, password_hash, phone, active)
SELECT r.id, 'Vikram Security', 'security@vms.local', '$2a$10$devPlaceholderHashOnlyNotRealSecret000000000000000002', '9876543211', TRUE
FROM role r WHERE r.name = 'SECURITY';

INSERT INTO app_user (role_id, full_name, email, password_hash, phone, active)
SELECT r.id, 'Priya Host', 'host@vms.local', '$2a$10$devPlaceholderHashOnlyNotRealSecret000000000000000003', '9876543212', TRUE
FROM role r WHERE r.name = 'HOST';

INSERT INTO app_user (role_id, full_name, email, password_hash, phone, active)
SELECT r.id, 'Arjun Visitor', 'visitor@vms.local', '$2a$10$devPlaceholderHashOnlyNotRealSecret000000000000000004', '9876543213', TRUE
FROM role r WHERE r.name = 'VISITOR';

INSERT INTO host (user_id, employee_code, department, office_location, available)
SELECT u.id, 'EMP-103', 'Engineering', 'Block A - Floor 4', TRUE
FROM app_user u WHERE u.email = 'host@vms.local';

INSERT INTO visitor (full_name, email, phone, company, gov_id_number, blacklisted) VALUES
    ('Arjun Mehta', 'arjun.mehta@vendor.com', '9123456789', 'Acme Tech', 'AADHAR-1234', FALSE),
    ('Meera Rao', 'meera.rao@partner.com', '9123456780', 'PartnerCo', 'DL-998877', FALSE),
    ('Restricted Guest', 'blocked@risk.com', '9000000001', 'Unknown', 'ID-0000', TRUE);

INSERT INTO blacklist (full_name, email, phone, gov_id_number, reason, active, created_by_user_id)
SELECT 'Restricted Guest', 'blocked@risk.com', '9000000001', 'ID-0000', 'Previous unescorted restricted-zone entry', TRUE, u.id
FROM app_user u WHERE u.email = 'admin@vms.local';

INSERT INTO visit (visitor_id, host_id, created_by_user_id, visit_type, status, purpose, scheduled_start, scheduled_end)
SELECT v.id, h.id, u.id, 'PRE_REGISTERED', 'PENDING', 'Quarterly Architecture Review', '2026-12-10 10:00:00', '2026-12-10 12:00:00'
FROM visitor v, host h, app_user u
WHERE v.email = 'arjun.mehta@vendor.com' AND h.employee_code = 'EMP-103' AND u.email = 'host@vms.local';

INSERT INTO visit (visitor_id, host_id, created_by_user_id, visit_type, status, purpose, scheduled_start, scheduled_end)
SELECT v.id, h.id, u.id, 'WALK_IN', 'PENDING', 'Server Rack Delivery', '2026-12-10 09:00:00', '2026-12-10 11:00:00'
FROM visitor v, host h, app_user u
WHERE v.email = 'meera.rao@partner.com' AND h.employee_code = 'EMP-103' AND u.email = 'security@vms.local';

INSERT INTO visit (visitor_id, host_id, created_by_user_id, visit_type, status, purpose, scheduled_start, scheduled_end)
SELECT v.id, h.id, u.id, 'PRE_REGISTERED', 'PENDING', 'Restricted Visit Attempt', '2026-12-10 14:00:00', '2026-12-10 16:00:00'
FROM visitor v, host h, app_user u
WHERE v.email = 'blocked@risk.com' AND h.employee_code = 'EMP-103' AND u.email = 'host@vms.local';
