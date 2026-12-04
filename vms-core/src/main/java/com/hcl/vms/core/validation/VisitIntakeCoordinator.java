package com.hcl.vms.core.validation;

import com.hcl.vms.core.exception.BlacklistedVisitorException;
import com.hcl.vms.core.exception.InvalidVisitRequestException;
import com.hcl.vms.core.model.User;
import com.hcl.vms.core.model.Visit;
import com.hcl.vms.core.model.Visitor;
import com.hcl.vms.core.policy.ApprovalDecision;
import com.hcl.vms.core.policy.ApprovalPolicySelector;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Coordinates visit validation, audit session lifecycle ({@code try-with-resources}),
 * and strategy evaluation while propagating checked exceptions cleanly.
 */
public class VisitIntakeCoordinator {

    private final VisitRequestValidator requestValidator;
    private final ApprovalPolicySelector policySelector;

    public VisitIntakeCoordinator() {
        this(new VisitRequestValidator(), new ApprovalPolicySelector());
    }

    public VisitIntakeCoordinator(
            VisitRequestValidator requestValidator,
            ApprovalPolicySelector policySelector) {
        this.requestValidator = requestValidator;
        this.policySelector = policySelector;
    }

    public ApprovalDecision submitAndEvaluate(
            Visitor visitor,
            User host,
            User creator,
            Visit visit,
            LocalDateTime referenceTime,
            List<String> auditSink) throws InvalidVisitRequestException, BlacklistedVisitorException {

        try (GateAuditSession audit = new GateAuditSession(auditSink)) {
            audit.recordEvent("VALIDATE_VISIT_" + (visit != null ? visit.getId() : "UNKNOWN"));
            requestValidator.validateSubmission(visitor, host, creator, visit, referenceTime);

            ApprovalDecision decision = policySelector.evaluateVisit(visit, visitor, host, referenceTime);
            audit.recordEvent("DECISION_" + (decision.isApproved() ? "ALLOWED" : "DENIED"));
            return decision;
        }
    }
}
