# SQL Operations, Indexing & Reporting Guide (Day 10)

## 1. Reporting Views (`database/queries.sql`)
- **`vw_daily_visitor_report`:** Aggregates daily total visits, `PRE_REGISTERED` vs `WALK_IN` counts, and status breakdowns (`APPROVED`, `REJECTED`, `CHECKED_IN`, `CHECKED_OUT`, `EXPIRED`) for Admin FR8 reports.
- **`vw_active_inside_and_overstays`:** Joins `visit`, `visitor`, `host`, `app_user`, and `pass` for live Security gate visibility and real-time overdue flagging (`FR6`).

## 2. Indexing Strategy (NFR-P3 Sub-300 ms Gate Scans)
- `uk_pass_code` on `pass(pass_code)` enables $O(\log N)$ B-Tree lookup on QR scan.
- `idx_blacklist_active_lookup` on `blacklist(active, email, phone, gov_id_number)` accelerates FR3 blacklist verification.
- `idx_visit_status_window` and `idx_gate_log_result_time` prevent full-table scans on overstay detection (`FR6`) and daily/weekly reporting (`FR8`).

## 3. Constraint Safeguards
- `chk_blacklist_identifier` guarantees every blacklist record includes at least one searchable identifier (`email`, `phone`, or `gov_id_number`).
- `chk_visit_window` and `chk_pass_window` enforce valid non-inverted time windows directly at the relational layer.
