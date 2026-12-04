package com.hcl.vms.core.app;

import com.hcl.vms.core.enums.VisitStatus;
import com.hcl.vms.core.exception.BlacklistedVisitorException;
import com.hcl.vms.core.exception.InvalidPassException;
import com.hcl.vms.core.exception.UnauthorizedOperationException;
import com.hcl.vms.core.model.Visit;
import com.hcl.vms.core.model.Visitor;
import com.hcl.vms.core.role.AdminUser;
import com.hcl.vms.core.role.HostEmployee;
import com.hcl.vms.core.role.SecurityOfficer;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CoreIntegrationFr1ToFr8Test {

    @Test
    void shouldExecuteAllEightFunctionalRequirementsAndNegativeGuards() throws Exception {
        CoreVisitorManagementEngine engine = new CoreVisitorManagementEngine("unit-test-hmac-secret-key-2026");

        AdminUser admin = new AdminUser(1L, "Kavya Admin", "kavya@hcl.com", "9876543210");
        SecurityOfficer security = new SecurityOfficer(2L, "Vikram Gate", "vikram@hcl.com", "9876543211", "SEC-01");
        HostEmployee host = new HostEmployee(3L, "Priya Host", "priya@hcl.com", "9876543212", "Eng", "EMP-103");
        engine.registerUser(admin);
        engine.registerUser(security);
        engine.registerUser(host);

        LocalDateTime now = LocalDateTime.of(2026, 12, 4, 10, 0);
        Visitor v1 = engine.registerVisitor(
                new Visitor(10L, "Arjun", "arjun@vendor.com", "9123456789", "Acme", "ID-1122"),
                "img".getBytes(StandardCharsets.UTF_8),
                now.minusDays(30));
        Visitor v2 = engine.registerVisitor(
                new Visitor(11L, "Meera", "meera@partner.com", "9123456780", "Partner", "ID-3344"),
                null,
                now);
        Visitor v3 = engine.registerVisitor(
                new Visitor(12L, "Banned", "banned@risk.com", "9000000001", "Risk", "ID-9999"),
                null,
                now);

        // FR1 & FR2
        Visit preReg = engine.preRegisterVisit(host.getId(), v1.getId(), "Design review", now, now.plusHours(2));
        Visit walkIn = engine.registerWalkInVisit(security.getId(), host.getId(), v2.getId(), "Delivery", now, now.plusHours(1));
        assertEquals(1, engine.getPendingWalkInQueueSize());

        // FR7 & FR3: Admin blacklists v3, blocking approval
        assertThrows(UnauthorizedOperationException.class, () -> engine.addBlacklistEntry(host.getId(), "banned@risk.com"));
        engine.addBlacklistEntry(admin.getId(), "banned@risk.com");
        Visit blockedVisit = engine.preRegisterVisit(host.getId(), v3.getId(), "Blocked", now, now.plusHours(1));
        assertThrows(BlacklistedVisitorException.class,
                () -> engine.approveVisitAndIssuePass(blockedVisit.getId(), host.getId(), now, new ArrayList<>()));

        // FR4: Issue signed QR passes
        SignedVisitorPass pass1 = engine.approveVisitAndIssuePass(preReg.getId(), host.getId(), now, new ArrayList<>());
        SignedVisitorPass pass2 = engine.approveVisitAndIssuePass(walkIn.getId(), host.getId(), now, new ArrayList<>());

        // FR5 negative cases: forged signature & exit before entry
        assertThrows(InvalidPassException.class, () -> engine.scanGatePass(
                security.getId(), pass1.getPassCode(), "forged-sig", GateEventRecord.EventKind.ENTRY, now));
        assertThrows(InvalidPassException.class, () -> engine.scanGatePass(
                security.getId(), pass1.getPassCode(), pass1.getSignature(), GateEventRecord.EventKind.EXIT, now));

        // FR5 happy path & duplicate entry block
        engine.scanGatePass(security.getId(), pass1.getPassCode(), pass1.getSignature(),
                GateEventRecord.EventKind.ENTRY, now.plusMinutes(5));
        assertThrows(InvalidPassException.class, () -> engine.scanGatePass(
                security.getId(), pass1.getPassCode(), pass1.getSignature(),
                GateEventRecord.EventKind.ENTRY, now.plusMinutes(6)));
        engine.scanGatePass(security.getId(), pass1.getPassCode(), pass1.getSignature(),
                GateEventRecord.EventKind.EXIT, now.plusMinutes(45));

        // FR6: Overstay alert on pass2
        engine.scanGatePass(security.getId(), pass2.getPassCode(), pass2.getSignature(),
                GateEventRecord.EventKind.ENTRY, now.plusMinutes(10));
        List<GateEventRecord> alerts = engine.detectOverstayAlerts(security.getId(), now.plusHours(2));
        assertEquals(1, alerts.size());
        assertTrue(engine.detectOverstayAlerts(security.getId(), now.plusHours(3)).isEmpty());

        // FR8: Admin report (non-admin denied)
        assertThrows(UnauthorizedOperationException.class, () -> engine.generateVisitReport(security.getId()));
        Map<LocalDate, Map<VisitStatus, Integer>> report = engine.generateVisitReport(admin.getId());
        Map<VisitStatus, Integer> dayCounts = report.get(now.toLocalDate());
        assertEquals(1, dayCounts.get(VisitStatus.CHECKED_OUT));
        assertEquals(1, dayCounts.get(VisitStatus.CHECKED_IN));
        assertEquals(1, dayCounts.get(VisitStatus.PENDING));

        // NFR-P1: 30-day purge
        assertEquals(1, engine.runThirtyDayIdPurge(now));
    }

    @Test
    void shouldRunConsoleApplicationWithoutErrors() {
        assertDoesNotThrow(() -> VmsConsoleApplication.main(new String[0]));
    }
}
