package com.hcl.vms.persistence;

import com.hcl.vms.core.enums.VisitStatus;
import com.hcl.vms.persistence.entity.AlertEntity;
import com.hcl.vms.persistence.entity.AppUserEntity;
import com.hcl.vms.persistence.entity.GateLogEntity;
import com.hcl.vms.persistence.entity.PassEntity;
import com.hcl.vms.persistence.entity.VisitEntity;
import com.hcl.vms.persistence.repository.AlertRepository;
import com.hcl.vms.persistence.repository.AppUserRepository;
import com.hcl.vms.persistence.repository.GateLogRepository;
import com.hcl.vms.persistence.repository.PassRepository;
import com.hcl.vms.persistence.repository.VisitRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DatabaseQueriesAndAssessmentTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private VisitRepository visitRepository;

    @Autowired
    private PassRepository passRepository;

    @Autowired
    private GateLogRepository gateLogRepository;

    @Autowired
    private AlertRepository alertRepository;

    @Autowired
    private AppUserRepository userRepository;

    @Test
    void shouldValidateReportingViewAndGroupByHavingQueries() {
        List<Map<String, Object>> viewRows = jdbcTemplate.queryForList(
                "SELECT total_visits, pre_registered_count, walk_in_count FROM vw_daily_visitor_report");
        assertEquals(1, viewRows.size());
        assertEquals(3L, ((Number) viewRows.get(0).get("total_visits")).longValue());
        assertEquals(2L, ((Number) viewRows.get(0).get("pre_registered_count")).longValue());
        assertEquals(1L, ((Number) viewRows.get(0).get("walk_in_count")).longValue());

        List<Map<String, Object>> hostBreakdown = jdbcTemplate.queryForList("""
                SELECT h.employee_code, COUNT(v.id) AS visit_count
                FROM host h
                INNER JOIN visit v ON v.host_id = h.id
                GROUP BY h.id, h.employee_code
                HAVING COUNT(v.id) >= 2
                """);
        assertEquals(1, hostBreakdown.size());
        assertEquals("EMP-103", hostBreakdown.get(0).get("employee_code"));
        assertEquals(3L, ((Number) hostBreakdown.get(0).get("visit_count")).longValue());
    }

    @Test
    void shouldPersistGateLogsAlertsAndEnforceDatabaseConstraints() {
        AppUserEntity security = userRepository.findByEmailIgnoreCase("security@vms.local").orElseThrow();
        VisitEntity visit = visitRepository.findById(2L).orElseThrow();

        visit.setStatus(VisitStatus.CHECKED_IN);
        visit.setCheckedInAt(LocalDateTime.of(2026, 12, 10, 9, 5));
        visitRepository.saveAndFlush(visit);

        PassEntity pass = new PassEntity();
        pass.setVisit(visit);
        pass.setPassCode("VMS-ASSESS-002");
        pass.setQrPayload("visit=2|code=VMS-ASSESS-002");
        pass.setHmacSignature("assess-sig-002");
        pass.setStatus("ACTIVE");
        pass.setValidFrom(visit.getScheduledStart());
        pass.setValidUntil(visit.getScheduledEnd());
        passRepository.saveAndFlush(pass);

        GateLogEntity gateLog = new GateLogEntity();
        gateLog.setPass(pass);
        gateLog.setVisit(visit);
        gateLog.setSecurityUser(security);
        gateLog.setAction("ENTRY");
        gateLog.setScanResult("ALLOWED");
        gateLog.setLatencyMs(18);
        gateLogRepository.saveAndFlush(gateLog);
        assertEquals(1, gateLogRepository.findByVisitIdOrderByScannedAtDesc(visit.getId()).size());

        List<VisitEntity> overdue = visitRepository.findOverdueCheckedInVisits(
                VisitStatus.CHECKED_IN, LocalDateTime.of(2026, 12, 10, 12, 0));
        assertFalse(overdue.isEmpty());

        AlertEntity alert = new AlertEntity();
        alert.setVisit(visit);
        alert.setVisitor(visit.getVisitor());
        alert.setAlertType("OVERSTAY");
        alert.setMessage("Visitor overdue past 11:00");
        alertRepository.saveAndFlush(alert);
        assertEquals(1, alertRepository.findByStatusOrderByTriggeredAtDesc("OPEN").size());

        // Constraint check: inverted scheduled_end <= scheduled_start must fail
        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update("""
                INSERT INTO visit (visitor_id, host_id, created_by_user_id, visit_type, status, purpose, scheduled_start, scheduled_end)
                VALUES (1, 1, 3, 'PRE_REGISTERED', 'PENDING', 'Invalid window', '2026-12-10 12:00:00', '2026-12-10 10:00:00')
                """));

        // Constraint check: blacklist with zero identifiers must fail
        assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update("""
                INSERT INTO blacklist (full_name, reason, active, created_by_user_id)
                VALUES ('No Identifier', 'Missing contact', TRUE, 1)
                """));
        assertTrue(true);
    }
}
