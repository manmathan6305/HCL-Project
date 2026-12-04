package com.hcl.vms.core.policy;

import com.hcl.vms.core.enums.UserRole;
import com.hcl.vms.core.enums.VisitStatus;
import com.hcl.vms.core.model.User;
import com.hcl.vms.core.model.Visit;
import com.hcl.vms.core.model.Visitor;
import com.hcl.vms.core.util.ValidationSupport;

import java.time.LocalDateTime;

/**
 * Shared template implementation of {@link ApprovalPolicy} enforcing common security,
 * FR3 blacklist, status, and host ownership invariants before delegating to policy-specific rules.
 */
public abstract class AbstractApprovalPolicy implements ApprovalPolicy {

    @Override
    public final ApprovalDecision evaluate(
            Visit visit,
            Visitor visitor,
            User approver,
            LocalDateTime evaluationTime) {
        ValidationSupport.requireNonNullValue(visit, "visit");
        ValidationSupport.requireNonNullValue(visitor, "visitor");
        ValidationSupport.requireNonNullValue(approver, "approver");
        ValidationSupport.requireNonNullValue(evaluationTime, "evaluationTime");

        if (visit.getVisitType() != supportedVisitType()) {
            return ApprovalDecision.deny(
                    supportedVisitType(),
                    "Policy " + supportedVisitType() + " cannot evaluate visit type " + visit.getVisitType());
        }
        if (!approver.isActive()) {
            return ApprovalDecision.deny(supportedVisitType(), "Approver account is inactive");
        }
        if (!isAuthorizedApprover(visit, approver)) {
            return ApprovalDecision.deny(
                    supportedVisitType(),
                    "User role " + approver.getRole() + " is not authorized to approve this visit");
        }
        if (visitor.isBlacklisted()) {
            return ApprovalDecision.deny(
                    supportedVisitType(),
                    "FR3 Blacklist Block: Visitor is currently blacklisted");
        }
        if (visit.getStatus() != VisitStatus.PENDING) {
            return ApprovalDecision.deny(
                    supportedVisitType(),
                    "Visit must be PENDING for approval; current status: " + visit.getStatus());
        }
        if (evaluationTime.isAfter(visit.getScheduledEnd())) {
            return ApprovalDecision.deny(supportedVisitType(), "Scheduled visit window has already elapsed");
        }
        return evaluateSpecificRules(visit, visitor, approver, evaluationTime);
    }

    protected boolean isAuthorizedApprover(Visit visit, User approver) {
        if (approver.getRole() == UserRole.ADMIN) {
            return true;
        }
        return approver.getRole() == UserRole.HOST && approver.getId() == visit.getHostUserId();
    }

    protected abstract ApprovalDecision evaluateSpecificRules(
            Visit visit,
            Visitor visitor,
            User approver,
            LocalDateTime evaluationTime);
}
