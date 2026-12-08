package com.hcl.vms.core.modern;

import com.hcl.vms.core.app.GateEventRecord;
import com.hcl.vms.core.enums.VisitType;
import com.hcl.vms.core.model.Visit;
import com.hcl.vms.core.model.Visitor;
import com.hcl.vms.core.modern.VmsModernDtos.DailyAnalyticsRecord;
import com.hcl.vms.core.modern.VmsModernDtos.PassClaims;
import com.hcl.vms.core.modern.VmsModernDtos.VisitorSummaryDto;
import com.hcl.vms.core.role.HostEmployee;
import com.hcl.vms.core.role.SecurityOfficer;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModernJavaFeaturesTest {

    @Test
    void shouldUseSealedTypesPatternMatchingSwitchAndRecords() {
        Instant now = Instant.parse("2026-12-08T04:00:00Z");

        GateScanOutcome granted = new GateScanOutcome.AccessGranted(
                10L, 20L, "VMS-PASS-1", GateEventRecord.EventKind.ENTRY, now, 42L);
        GateScanOutcome denied = new GateScanOutcome.AccessDenied(
                "VMS-PASS-2", GateScanOutcome.DenyReason.EXPIRED, "Window elapsed", now);
        GateScanOutcome overstay = new GateScanOutcome.OverstayFlagged(
                11L, 21L, Duration.ofMinutes(35), now);

        assertTrue(GateScanOutcome.formatOutcome(granted).contains("GRANTED [ENTRY]"));
        assertTrue(GateScanOutcome.formatOutcome(denied).contains("DENIED [EXPIRED]"));
        assertTrue(GateScanOutcome.formatOutcome(overstay).contains("35 min"));

        PassClaims claims = new PassClaims(1L, 10L, 20L, "VMS-PASS-1", now, now.plusSeconds(3600), "sig");
        assertEquals("VMS-PASS-1", claims.passCode());
        assertThrows(IllegalArgumentException.class,
                () -> new PassClaims(1L, 10L, 20L, "BAD", now, now, "sig"));
    }

    @Test
    void shouldComputeStreamsReportsOptionalLookupAndPiiMasking() {
        ModernVisitAnalyticsService service = new ModernVisitAnalyticsService();
        LocalDateTime day1 = LocalDateTime.of(2026, 12, 8, 9, 0);
        LocalDateTime day2 = LocalDateTime.of(2026, 12, 9, 10, 0);

        Visit approvedSoon = new Visit(1L, 10L, 101L, "Sprint Demo", VisitType.PRE_REGISTERED, day1, day1.plusHours(2), 101L);
        approvedSoon.approve();

        Visit overdueCheckedIn = new Visit(2L, 11L, 101L, "Audit", VisitType.WALK_IN, day1, day1.plusHours(1), 201L);
        overdueCheckedIn.approve();
        overdueCheckedIn.checkIn(day1.plusMinutes(5));

        Visit nextDayApproved = new Visit(3L, 10L, 101L, "Follow-up", VisitType.PRE_REGISTERED, day2, day2.plusHours(1), 101L);
        nextDayApproved.approve();

        List<Visit> visits = List.of(nextDayApproved, overdueCheckedIn, approvedSoon);

        Optional<Visit> nextVisit = service.findNextUpcomingApprovedVisit(visits, 10L, day1.minusMinutes(10));
        assertTrue(nextVisit.isPresent());
        assertEquals(1L, nextVisit.get().getId());

        DailyAnalyticsRecord day1Report = service.buildDailyReport(visits, LocalDate.of(2026, 12, 8));
        assertEquals(2L, day1Report.totalVisits());
        assertEquals(1L, day1Report.preRegisteredCount());
        assertEquals(1L, day1Report.walkInCount());
        assertEquals(1L, day1Report.checkedInCount());

        Map<LocalDate, DailyAnalyticsRecord> weekly = service.buildWeeklyReport(visits, LocalDate.of(2026, 12, 8));
        assertEquals(2, weekly.size());

        List<String> sentNotifications = new ArrayList<>();
        List<GateScanOutcome.OverstayFlagged> overstays = service.notifyOverstays(
                visits,
                day1.plusHours(2),
                (to, subject, body) -> sentNotifications.add(to + "|" + subject));
        assertEquals(1, overstays.size());
        assertEquals(1, sentNotifications.size());

        Visitor visitor = new Visitor(10L, "Arjun", "arjun@vendor.com", "9123456789", "Acme", "AADHAR-9988");
        HostEmployee host = new HostEmployee(101L, "Priya", "priya@hcl.com", "9876543210", "Eng", "EMP-1");
        SecurityOfficer sec = new SecurityOfficer(201L, "Vikram", "vikram@hcl.com", "9876543211", "SEC-1");

        List<VisitorSummaryDto> hostView = service.summarizeVisitorsForViewer(List.of(visitor), host);
        List<VisitorSummaryDto> secView = service.summarizeVisitorsForViewer(List.of(visitor), sec);
        assertEquals("****9988", hostView.get(0).governmentIdDisplay());
        assertEquals("AADHAR-9988", secView.get(0).governmentIdDisplay());
    }
}
