package com.hcl.vms.core.policy;

import com.hcl.vms.core.constant.Constants;
import com.hcl.vms.core.enums.VisitType;
import com.hcl.vms.core.model.Visit;
import com.hcl.vms.core.model.Visitor;
import com.hcl.vms.core.role.AdminUser;
import com.hcl.vms.core.role.HostEmployee;
import com.hcl.vms.core.role.SecurityOfficer;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApprovalPolicyTest {

    private final LocalDateTime windowStart = LocalDateTime.of(2026, 12, 4, 9, 0);
    private final LocalDateTime windowEnd = LocalDateTime.of(2026, 12, 4, 19, 0);

    private final HostEmployee assignedHost =
            new HostEmployee(101L, "Priya Host", "priya@hcl.com", "9876543210", "Engineering", "EMP-101");
    private final HostEmployee otherHost =
            new HostEmployee(102L, "Other Host", "other@hcl.com", "9876543211", "HR", "EMP-102");
    private final SecurityOfficer securityOfficer =
            new SecurityOfficer(201L, "Gate Officer", "gate@hcl.com", "9876543212", "SEC-01");
    private final AdminUser adminUser =
            new AdminUser(301L, "Admin", "admin@hcl.com", "9876543213");

    @Test
    void shouldApprovePreRegisteredVisitAndCapWalkInPassDuration() {
        ApprovalPolicySelector selector = new ApprovalPolicySelector();
        Visitor visitor = new Visitor(10L, "Meera", "meera@partner.com", "9123456789", "Partner", "PASS9988");

        Visit preReg = new Visit(
                1L, 10L, 101L, "Design workshop", VisitType.PRE_REGISTERED, windowStart, windowEnd, 101L);
        ApprovalDecision preRegDecision = selector.evaluateVisit(preReg, visitor, assignedHost, windowStart.minusHours(1));

        assertTrue(preRegDecision.isApproved());
        assertEquals(VisitType.PRE_REGISTERED, preRegDecision.getPolicyType());
        assertEquals(600, preRegDecision.getAllowedPassMinutes());

        Visit walkIn = new Visit(
                2L, 10L, 101L, "Urgent hardware drop", VisitType.WALK_IN, windowStart, windowEnd, 201L);
        ApprovalDecision walkInDecision = selector.evaluateVisit(walkIn, visitor, assignedHost, windowStart.plusMinutes(5));

        assertTrue(walkInDecision.isApproved());
        assertEquals(VisitType.WALK_IN, walkInDecision.getPolicyType());
        assertEquals(Constants.DEFAULT_PASS_EXPIRY_MINUTES, walkInDecision.getAllowedPassMinutes());
    }

    @Test
    void shouldBlockBlacklistedVisitorAndUnauthorizedApprovers() {
        ApprovalPolicySelector selector = new ApprovalPolicySelector();
        Visitor blacklisted = new Visitor(11L, "Blocked User", "blocked@mail.com", "9123456780", "Org", "ID7766");
        blacklisted.markBlacklisted();

        Visit walkIn = new Visit(
                3L, 11L, 101L, "Walk-in inquiry", VisitType.WALK_IN, windowStart, windowStart.plusHours(2), 201L);

        ApprovalDecision securityAttempt = selector.evaluateVisit(walkIn, blacklisted, securityOfficer, windowStart);
        assertFalse(securityAttempt.isApproved());
        assertTrue(securityAttempt.getReason().contains("not authorized"));

        ApprovalDecision wrongHostAttempt = selector.evaluateVisit(walkIn, blacklisted, otherHost, windowStart);
        assertFalse(wrongHostAttempt.isApproved());

        ApprovalDecision blacklistBlocked = selector.evaluateVisit(walkIn, blacklisted, assignedHost, windowStart);
        assertFalse(blacklistBlocked.isApproved());
        assertTrue(blacklistBlocked.getReason().contains("Blacklist"));

        blacklisted.clearBlacklist();
        ApprovalDecision adminOverride = selector.evaluateVisit(walkIn, blacklisted, adminUser, windowStart);
        assertTrue(adminOverride.isApproved());
    }

    @Test
    void shouldRejectElapsedOrMismatchedVisitInOverloadedPolicyMethod() {
        ApprovalPolicy preRegPolicy = new PreRegisteredApprovalPolicy();
        Visitor visitor = new Visitor(12L, "Ravi", "ravi@mail.com", "9123456781", "Org", "ID1122");

        Visit walkIn = new Visit(
                4L, 12L, 101L, "Mismatched type", VisitType.WALK_IN, windowStart, windowStart.plusHours(2), 201L);
        assertFalse(preRegPolicy.evaluate(walkIn, visitor, assignedHost).isApproved());

        Visit expiredPreReg = new Visit(
                5L, 12L, 101L, "Late check", VisitType.PRE_REGISTERED, windowStart, windowStart.plusHours(2), 101L);
        ApprovalDecision lateDecision = preRegPolicy.evaluate(
                expiredPreReg, visitor, assignedHost, windowStart.plusHours(3));
        assertFalse(lateDecision.isApproved());
        assertTrue(lateDecision.getReason().contains("elapsed"));
    }
}
