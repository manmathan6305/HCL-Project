package com.hcl.vms.core.policy;

import com.hcl.vms.core.enums.VisitType;
import com.hcl.vms.core.model.User;
import com.hcl.vms.core.model.Visit;
import com.hcl.vms.core.model.Visitor;

import java.time.LocalDateTime;

/**
 * Strategy interface governing how pre-registered (FR1) and walk-in (FR2) visits
 * are evaluated prior to pass issuance.
 */
public interface ApprovalPolicy {

    VisitType supportedVisitType();

    /**
     * Evaluates a visit using the current system timestamp.
     */
    default ApprovalDecision evaluate(Visit visit, Visitor visitor, User approver) {
        return evaluate(visit, visitor, approver, LocalDateTime.now());
    }

    /**
     * Overloaded evaluation method accepting an explicit reference timestamp for deterministic checks.
     */
    ApprovalDecision evaluate(Visit visit, Visitor visitor, User approver, LocalDateTime evaluationTime);
}
