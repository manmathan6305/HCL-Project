-- ============================================================================
-- visitor-service Flyway V2: Initial Hosts & Sample Visitors
-- ============================================================================

INSERT INTO host (auth_user_id, full_name, email, employee_code, department, office_location, available) VALUES
    (3, 'Priya Host', 'host@vms.local', 'EMP-103', 'Engineering', 'Block A - Floor 4', TRUE);

INSERT INTO visitor (full_name, email, phone, company, gov_id_number, blacklisted) VALUES
    ('Arjun Mehta', 'arjun.mehta@vendor.com', '9123456789', 'Acme Tech', 'AADHAR-1234', FALSE),
    ('Meera Rao', 'meera.rao@partner.com', '9123456780', 'PartnerCo', 'DL-998877', FALSE);

INSERT INTO visit (visitor_id, host_id, created_by_user_id, visit_type, status, purpose, scheduled_start, scheduled_end)
SELECT v.id, h.id, 3, 'PRE_REGISTERED', 'PENDING', 'Architecture Review', '2026-12-15 10:00:00', '2026-12-15 12:00:00'
FROM visitor v, host h
WHERE v.email = 'arjun.mehta@vendor.com' AND h.employee_code = 'EMP-103';
