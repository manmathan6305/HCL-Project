package com.hcl.vms.core.validation;

import com.hcl.vms.core.enums.VisitType;
import com.hcl.vms.core.exception.BlacklistedVisitorException;
import com.hcl.vms.core.exception.InvalidPassException;
import com.hcl.vms.core.exception.InvalidVisitRequestException;
import com.hcl.vms.core.exception.ResourceNotFoundException;
import com.hcl.vms.core.exception.UnauthorizedOperationException;
import com.hcl.vms.core.model.Visit;
import com.hcl.vms.core.model.Visitor;
import com.hcl.vms.core.policy.ApprovalDecision;
import com.hcl.vms.core.role.HostEmployee;
import com.hcl.vms.core.role.SecurityOfficer;
import com.hcl.vms.core.role.VisitorAccount;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExceptionAndValidationTest {

    private final LocalDateTime start = LocalDateTime.of(2026, 12, 4, 10, 0);
    private final LocalDateTime end = LocalDateTime.of(2026, 12, 4, 12, 0);

    private final HostEmployee host =
            new HostEmployee(101L, "Priya Host", "priya@hcl.com", "9876543210", "Engineering", "EMP-101");
    private final SecurityOfficer security =
            new SecurityOfficer(201L, "Vikram Gate", "vikram@hcl.com", "9876543211", "SEC-01");
    private final VisitorAccount visitorUser =
            new VisitorAccount(301L, "Arjun Visitor", "arjun@vendor.com", "9876543212", 10L);

    @Test
    void shouldPropagateBlacklistedVisitorExceptionAndCloseAuditSession() {
        Visitor blacklisted = new Visitor(10L, "Arjun", "arjun@vendor.com", "9876543212", "Vendor", "ID9988");
        blacklisted.markBlacklisted();
        Visit visit = new Visit(1L, 10L, 101L, "Demo", VisitType.PRE_REGISTERED, start, end, 101L);

        VisitIntakeCoordinator coordinator = new VisitIntakeCoordinator();
        List<String> auditEvents = new ArrayList<>();

        BlacklistedVisitorException ex = assertThrows(
                BlacklistedVisitorException.class,
                () -> coordinator.submitAndEvaluate(blacklisted, host, host, visit, start, auditEvents));

        assertEquals("VMS-BLACKLIST-001", ex.getErrorCode());
        assertEquals(10L, ex.getVisitorId());
        assertEquals(
                List.of("AUDIT_SESSION_OPENED", "VALIDATE_VISIT_1", "AUDIT_SESSION_CLOSED"),
                auditEvents);
    }

    @Test
    void shouldApproveValidVisitAndCloseAuditSession() throws Exception {
        Visitor visitor = new Visitor(10L, "Arjun", "arjun@vendor.com", "9876543212", "Vendor", "ID9988");
        Visit walkIn = new Visit(2L, 10L, 101L, "Hardware drop", VisitType.WALK_IN, start, end, 201L);

        VisitIntakeCoordinator coordinator = new VisitIntakeCoordinator();
        List<String> auditEvents = new ArrayList<>();

        ApprovalDecision decision = coordinator.submitAndEvaluate(
                visitor, host, security, walkIn, start, auditEvents);

        assertTrue(decision.isApproved());
        assertEquals(
                List.of("AUDIT_SESSION_OPENED", "VALIDATE_VISIT_2", "DECISION_ALLOWED", "AUDIT_SESSION_CLOSED"),
                auditEvents);
    }

    @Test
    void shouldThrowCheckedInvalidVisitAndUncheckedExceptionsAppropriately() {
        Visitor visitor = new Visitor(10L, "Arjun", "arjun@vendor.com", "9876543212", "Vendor", "ID9988");
        Visit visit = new Visit(3L, 10L, 101L, "Sync", VisitType.PRE_REGISTERED, start, end, 101L);

        VisitIntakeCoordinator coordinator = new VisitIntakeCoordinator();
        List<String> auditEvents = new ArrayList<>();

        InvalidVisitRequestException elapsedEx = assertThrows(
                InvalidVisitRequestException.class,
                () -> coordinator.submitAndEvaluate(visitor, host, host, visit, end.plusMinutes(5), auditEvents));
        assertEquals("VMS-VISIT-400", elapsedEx.getErrorCode());
        assertTrue(auditEvents.contains("AUDIT_SESSION_CLOSED"));

        ResourceNotFoundException missingVisitor = assertThrows(
                ResourceNotFoundException.class,
                () -> coordinator.submitAndEvaluate(null, host, host, visit, start, new ArrayList<>()));
        assertEquals("VMS-NOT-FOUND-404", missingVisitor.getErrorCode());
        assertEquals("Visitor", missingVisitor.getResourceType());

        UnauthorizedOperationException unauthorizedCreator = assertThrows(
                UnauthorizedOperationException.class,
                () -> coordinator.submitAndEvaluate(visitor, host, visitorUser, visit, start, new ArrayList<>()));
        assertEquals("VMS-AUTH-403", unauthorizedCreator.getErrorCode());

        VisitorValidator validator = new VisitorValidator();
        assertThrows(UnauthorizedOperationException.class, () -> validator.assertAuthorizedPiiViewer(host));
        validator.assertAuthorizedPiiViewer(security);

        InvalidPassException passEx = new InvalidPassException("QR pass expired");
        assertEquals("VMS-PASS-409", passEx.getErrorCode());
    }
}
