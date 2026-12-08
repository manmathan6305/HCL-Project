-- ============================================================================
-- Visitor Management System (JFS-50) - Standalone Reference Seed Data
-- Note: Password hashes below are synthetic bcrypt test placeholders for local dev only.
-- ============================================================================

INSERT INTO role (id, name, description) VALUES
    (1, 'ADMIN', 'System administrator managing users, blacklist, alerts, and reports'),
    (2, 'SECURITY', 'Gate officer managing walk-ins, QR scans, and entry/exit logs'),
    (3, 'HOST', 'Host employee pre-registering visitors and approving visit requests'),
    (4, 'VISITOR', 'External visitor submitting requests and viewing approved QR passes');

INSERT INTO app_user (id, role_id, full_name, email, password_hash, phone, active) VALUES
    (1, 1, 'Kavya Admin', 'admin@vms.local', '$2a$10$7EqJtq98hPqEX7fNZaFWoOhi5R4kM5x0M1Q8w6z8p0rQ9kQ7Q7Q7a', '9876543210', TRUE),
    (2, 2, 'Vikram Security', 'security@vms.local', '$2a$10$7EqJtq98hPqEX7fNZaFWoOhi5R4kM5x0M1Q8w6z8p0rQ9kQ7Q7Q7a', '9876543211', TRUE),
    (3, 3, 'Priya Host', 'host@vms.local', '$2a$10$7EqJtq98hPqEX7fNZaFWoOhi5R4kM5x0M1Q8w6z8p0rQ9kQ7Q7Q7a', '9876543212', TRUE),
    (4, 4, 'Arjun Visitor', 'visitor@vms.local', '$2a$10$7EqJtq98hPqEX7fNZaFWoOhi5R4kM5x0M1Q8w6z8p0rQ9kQ7Q7Q7a', '9876543213', TRUE);

INSERT INTO host (id, user_id, employee_code, department, office_location, available) VALUES
    (1, 3, 'EMP-103', 'Engineering', 'Block A - Floor 4', TRUE);

INSERT INTO visitor (id, full_name, email, phone, company, gov_id_number, blacklisted) VALUES
    (1, 'Arjun Mehta', 'arjun.mehta@vendor.com', '9123456789', 'Acme Tech', 'AADHAR-1234', FALSE),
    (2, 'Meera Rao', 'meera.rao@partner.com', '9123456780', 'PartnerCo', 'DL-998877', FALSE),
    (3, 'Restricted Guest', 'blocked@risk.com', '9000000001', 'Unknown', 'ID-0000', TRUE);

INSERT INTO blacklist (id, full_name, email, phone, gov_id_number, reason, active, created_by_user_id) VALUES
    (1, 'Restricted Guest', 'blocked@risk.com', '9000000001', 'ID-0000', 'Previous unescorted restricted-zone entry', TRUE, 1);

INSERT INTO visit (id, visitor_id, host_id, created_by_user_id, visit_type, status, purpose, scheduled_start, scheduled_end) VALUES
    (1, 1, 1, 3, 'PRE_REGISTERED', 'PENDING', 'Quarterly Architecture Review', '2026-12-10 10:00:00', '2026-12-10 12:00:00'),
    (2, 2, 1, 2, 'WALK_IN', 'APPROVED', 'Server Rack Delivery', '2026-12-10 09:00:00', '2026-12-10 11:00:00');

INSERT INTO approval (id, visit_id, approver_user_id, decision, blacklist_checked, remarks) VALUES
    (1, 2, 3, 'APPROVED', TRUE, 'Verified delivery PO with security desk');

INSERT INTO pass (id, visit_id, pass_code, qr_payload, hmac_signature, status, valid_from, valid_until) VALUES
    (1, 2, 'VMS-SEED-2001', 'passId=1|visitId=2|visitorId=2|code=VMS-SEED-2001', 'seed-hmac-signature-placeholder', 'ACTIVE', '2026-12-10 09:00:00', '2026-12-10 11:00:00');
