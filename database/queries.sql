-- ============================================================================
-- Visitor Management System (JFS-50) - Day 10: SQL Operations & Reporting
-- Covers CRUD operations, JOINs, GROUP BY/HAVING, indexes, constraints, and views
-- ============================================================================

USE vms_capstone;

-- ----------------------------------------------------------------------------
-- 1. ADDITIONAL REPORTING INDEXES & CONSTRAINTS
-- ----------------------------------------------------------------------------
CREATE INDEX idx_visit_created_at ON visit (created_at);
CREATE INDEX idx_gate_log_result_time ON gate_log (scan_result, scanned_at);

ALTER TABLE blacklist
    ADD CONSTRAINT chk_blacklist_identifier
        CHECK (email IS NOT NULL OR phone IS NOT NULL OR gov_id_number IS NOT NULL);

-- ----------------------------------------------------------------------------
-- 2. REPORTING VIEWS (FR6, FR8)
-- ----------------------------------------------------------------------------
CREATE OR REPLACE VIEW vw_daily_visitor_report AS
SELECT
    DATE(v.scheduled_start)                                              AS visit_date,
    COUNT(*)                                                             AS total_visits,
    SUM(CASE WHEN v.visit_type = 'PRE_REGISTERED' THEN 1 ELSE 0 END)     AS pre_registered_count,
    SUM(CASE WHEN v.visit_type = 'WALK_IN' THEN 1 ELSE 0 END)            AS walk_in_count,
    SUM(CASE WHEN v.status = 'APPROVED' THEN 1 ELSE 0 END)               AS approved_count,
    SUM(CASE WHEN v.status = 'REJECTED' THEN 1 ELSE 0 END)               AS rejected_count,
    SUM(CASE WHEN v.status = 'CHECKED_IN' THEN 1 ELSE 0 END)             AS checked_in_count,
    SUM(CASE WHEN v.status = 'CHECKED_OUT' THEN 1 ELSE 0 END)            AS checked_out_count,
    SUM(CASE WHEN v.status = 'EXPIRED' THEN 1 ELSE 0 END)                AS expired_count
FROM visit v
GROUP BY DATE(v.scheduled_start);

CREATE OR REPLACE VIEW vw_active_inside_and_overstays AS
SELECT
    v.id                                 AS visit_id,
    vis.full_name                        AS visitor_name,
    vis.company                          AS visitor_company,
    hu.full_name                         AS host_name,
    h.department                         AS host_department,
    p.pass_code                          AS pass_code,
    v.scheduled_end                      AS scheduled_end,
    v.checked_in_at                      AS checked_in_at,
    CASE
        WHEN CURRENT_TIMESTAMP > v.scheduled_end THEN TRUE
        ELSE FALSE
    END                                  AS is_overdue
FROM visit v
INNER JOIN visitor vis ON vis.id = v.visitor_id
INNER JOIN host h      ON h.id = v.host_id
INNER JOIN app_user hu ON hu.id = h.user_id
LEFT  JOIN pass p      ON p.visit_id = v.id
WHERE v.status = 'CHECKED_IN';

-- ----------------------------------------------------------------------------
-- 3. CRUD OPERATIONS (Visitor, Visit, Blacklist, Gate Log)
-- ----------------------------------------------------------------------------

-- CREATE: Register a new visitor (FR1/FR2)
INSERT INTO visitor (full_name, email, phone, company, gov_id_number, blacklisted)
VALUES ('Rohan Verma', 'rohan.verma@partner.com', '9876512345', 'PartnerTech', 'PASS-774411', FALSE);

-- READ: Fetch visitor and active visit schedule
SELECT v.id, vis.full_name, v.visit_type, v.status, v.scheduled_start, v.scheduled_end
FROM visit v
INNER JOIN visitor vis ON vis.id = v.visitor_id
WHERE vis.email = 'rohan.verma@partner.com';

-- UPDATE: Approve a pending visit and record audit approval (FR3/FR4)
UPDATE visit
SET status = 'APPROVED', updated_at = CURRENT_TIMESTAMP(6)
WHERE id = 1 AND status = 'PENDING';

-- UPDATE: Deactivate an outdated blacklist record (FR7)
UPDATE blacklist
SET active = FALSE, updated_at = CURRENT_TIMESTAMP(6)
WHERE id = 1;

-- DELETE: Purge expired visitor ID image metadata older than 30 days (NFR-P1)
UPDATE visitor
SET id_image_path = NULL, id_image_captured_at = NULL
WHERE id_image_captured_at IS NOT NULL
  AND id_image_captured_at <= DATE_SUB(CURRENT_TIMESTAMP(6), INTERVAL 30 DAY);

-- DELETE: Remove a temporary inactive blacklist entry (FR7)
DELETE FROM blacklist
WHERE active = FALSE AND email = 'temporary.hold@example.com';

-- ----------------------------------------------------------------------------
-- 4. JOIN & GROUP BY / HAVING REPORTING QUERIES (FR3, FR5, FR6, FR8)
-- ----------------------------------------------------------------------------

-- Q1: Multi-table JOIN showing full visit audit trail (Visitor + Host + Approval + Pass + Latest Gate Action)
SELECT
    v.id                AS visit_id,
    vis.full_name       AS visitor_name,
    hu.full_name        AS host_name,
    h.department        AS department,
    v.visit_type        AS visit_type,
    v.status            AS visit_status,
    ap.decision         AS approval_decision,
    p.pass_code         AS pass_code,
    p.valid_until       AS pass_valid_until
FROM visit v
INNER JOIN visitor vis  ON vis.id = v.visitor_id
INNER JOIN host h       ON h.id = v.host_id
INNER JOIN app_user hu  ON hu.id = h.user_id
LEFT  JOIN approval ap  ON ap.visit_id = v.id
LEFT  JOIN pass p       ON p.visit_id = v.id
ORDER BY v.scheduled_start DESC;

-- Q2: GROUP BY + HAVING — Hosts with 2 or more completed/active visits in the last 7 days (FR8)
SELECT
    h.employee_code     AS employee_code,
    hu.full_name        AS host_name,
    h.department        AS department,
    COUNT(v.id)         AS total_visits_hosted,
    SUM(CASE WHEN v.status IN ('CHECKED_IN', 'CHECKED_OUT') THEN 1 ELSE 0 END) AS entered_campus_count
FROM host h
INNER JOIN app_user hu ON hu.id = h.user_id
INNER JOIN visit v     ON v.host_id = h.id
WHERE v.scheduled_start >= DATE_SUB(CURRENT_DATE, INTERVAL 7 DAY)
GROUP BY h.id, h.employee_code, hu.full_name, h.department
HAVING COUNT(v.id) >= 2
ORDER BY total_visits_hosted DESC;

-- Q3: GROUP BY + HAVING — Peak Entry Hours report for Gate Security planning (FR8)
SELECT
    HOUR(g.scanned_at)  AS entry_hour_24h,
    COUNT(*)            AS entry_scan_count,
    ROUND(AVG(g.latency_ms), 2) AS avg_scan_latency_ms
FROM gate_log g
WHERE g.action = 'ENTRY' AND g.scan_result = 'ALLOWED'
GROUP BY HOUR(g.scanned_at)
HAVING COUNT(*) >= 1
ORDER BY entry_scan_count DESC;

-- Q4: FR3 Blacklist Pre-Check Query (matches email, phone, or government ID)
SELECT b.id, b.full_name, b.reason, b.created_at
FROM blacklist b
WHERE b.active = TRUE
  AND (
      LOWER(b.email) = LOWER('blocked@risk.com')
      OR b.phone = '9000000001'
      OR b.gov_id_number = 'ID-0000'
  );

-- Q5: FR6 Overstay Alert Candidate Query (CHECKED_IN past scheduled_end with no open alert)
SELECT
    v.id            AS visit_id,
    vis.full_name   AS visitor_name,
    vis.phone       AS visitor_phone,
    v.scheduled_end AS expected_exit
FROM visit v
INNER JOIN visitor vis ON vis.id = v.visitor_id
LEFT  JOIN alert a     ON a.visit_id = v.id AND a.alert_type = 'OVERSTAY' AND a.status IN ('OPEN', 'ACKNOWLEDGED')
WHERE v.status = 'CHECKED_IN'
  AND v.scheduled_end < CURRENT_TIMESTAMP(6)
  AND a.id IS NULL;

-- Q6: Query the Daily Visitor Reporting View (FR8)
SELECT * FROM vw_daily_visitor_report
ORDER BY visit_date DESC;
