package com.hcl.vms.core.app;

import com.hcl.vms.core.enums.VisitStatus;
import com.hcl.vms.core.exception.BlacklistedVisitorException;
import com.hcl.vms.core.model.Visit;
import com.hcl.vms.core.model.Visitor;
import com.hcl.vms.core.role.AdminUser;
import com.hcl.vms.core.role.HostEmployee;
import com.hcl.vms.core.role.SecurityOfficer;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Day 7 Core Java console application demonstrating FR1-FR8 end-to-end
 * across all four roles without framework or hardcoded demo shortcuts.
 */
public final class VmsConsoleApplication {

    private VmsConsoleApplication() {
    }

    public static void main(String[] args) throws Exception {
        CoreVisitorManagementEngine engine = new CoreVisitorManagementEngine("demo-local-core-java-signing-key-2026");

        AdminUser admin = new AdminUser(1L, "Kavya Admin", "kavya@hcl.com", "9876543210");
        SecurityOfficer security = new SecurityOfficer(2L, "Vikram Gate", "vikram@hcl.com", "9876543211", "SEC-01");
        HostEmployee host = new HostEmployee(3L, "Priya Host", "priya@hcl.com", "9876543212", "Engineering", "EMP-103");
        engine.registerUser(admin);
        engine.registerUser(security);
        engine.registerUser(host);

        LocalDateTime now = LocalDateTime.of(2026, 12, 4, 9, 30);
        Visitor preRegVisitor = engine.registerVisitor(
                new Visitor(10L, "Arjun Mehta", "arjun@vendor.com", "9123456789", "Acme Tech", "AADHAR-1234"),
                "sample-id-bytes".getBytes(StandardCharsets.UTF_8),
                now.minusDays(31));
        Visitor walkInVisitor = engine.registerVisitor(
                new Visitor(11L, "Meera Rao", "meera@partner.com", "9123456780", "PartnerCo", "DL-998877"),
                null,
                now);
        Visitor blockedVisitor = engine.registerVisitor(
                new Visitor(12L, "Restricted Guest", "blocked@risk.com", "9000000001", "Unknown", "ID-0000"),
                null,
                now);

        System.out.println("=== JFS-50 Visitor Management System (Phase 1 Core Java Demo) ===");

        // FR1: Host pre-registers visitor
        Visit fr1Visit = engine.preRegisterVisit(host.getId(), preRegVisitor.getId(),
                "Architecture review", now, now.plusHours(2));
        System.out.println("[FR1] Pre-registered: " + fr1Visit.entitySummary());

        // FR2: Security registers walk-in visitor
        Visit fr2Visit = engine.registerWalkInVisit(security.getId(), host.getId(), walkInVisitor.getId(),
                "Hardware delivery", now, now.plusHours(1));
        System.out.println("[FR2] Walk-in queued (queue size=" + engine.getPendingWalkInQueueSize() + "): "
                + fr2Visit.entitySummary());

        // FR7: Admin adds blacklist record
        engine.addBlacklistEntry(admin.getId(), "blocked@risk.com");
        Visit blockedVisit = engine.preRegisterVisit(host.getId(), blockedVisitor.getId(),
                "Unverified visit", now, now.plusHours(1));
        try {
            // FR3: Blacklist check blocks approval
            engine.approveVisitAndIssuePass(blockedVisit.getId(), host.getId(), now, new ArrayList<>());
        } catch (BlacklistedVisitorException ex) {
            System.out.println("[FR3/FR7] Blacklist blocked approval as expected: " + ex.getMessage());
        }

        // FR4: Approval issues signed time-bound QR pass
        List<String> auditEvents = new ArrayList<>();
        SignedVisitorPass pass1 = engine.approveVisitAndIssuePass(fr1Visit.getId(), host.getId(), now, auditEvents);
        SignedVisitorPass pass2 = engine.approveVisitAndIssuePass(fr2Visit.getId(), host.getId(), now, new ArrayList<>());
        System.out.println("[FR4] Signed QR Pass issued: " + pass1.entitySummary() + " | audit=" + auditEvents);

        // FR5: Security scans QR passes at entry and exit
        GateEventRecord entry1 = engine.scanGatePass(
                security.getId(), pass1.getPassCode(), pass1.getSignature(),
                GateEventRecord.EventKind.ENTRY, now.plusMinutes(10));
        GateEventRecord exit1 = engine.scanGatePass(
                security.getId(), pass1.getPassCode(), pass1.getSignature(),
                GateEventRecord.EventKind.EXIT, now.plusMinutes(50));
        System.out.println("[FR5] Entry: " + entry1.entitySummary());
        System.out.println("[FR5] Exit : " + exit1.entitySummary());

        // FR6: Overstay alert detection on overdue checked-in visitor
        engine.scanGatePass(security.getId(), pass2.getPassCode(), pass2.getSignature(),
                GateEventRecord.EventKind.ENTRY, now.plusMinutes(5));
        List<GateEventRecord> alerts = engine.detectOverstayAlerts(security.getId(), now.plusHours(2));
        System.out.println("[FR6] Overstay alerts raised: " + alerts.size() + " -> " + alerts.get(0).entitySummary());

        // FR8: Admin daily report
        Map<LocalDate, Map<VisitStatus, Integer>> report = engine.generateVisitReport(admin.getId());
        System.out.println("[FR8] Admin Daily Report: " + report);

        // NFR-P1: 30-day ID image purge
        int purgedIds = engine.runThirtyDayIdPurge(now);
        System.out.println("[NFR-P1] Expired ID images purged (>30 days): " + purgedIds);
    }
}
