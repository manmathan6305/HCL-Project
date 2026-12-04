package com.hcl.vms.core.policy;

import com.hcl.vms.core.constant.Constants;
import com.hcl.vms.core.enums.VisitType;
import com.hcl.vms.core.model.User;
import com.hcl.vms.core.model.Visit;
import com.hcl.vms.core.model.Visitor;

import java.time.LocalDateTime;

/**
 * Approval strategy for host pre-registered visits (FR1).
 */
public class PreRegisteredApprovalPolicy extends AbstractApprovalPolicy {

    @Override
    public VisitType supportedVisitType() {
        return VisitType.PRE_REGISTERED;
    }

    @Override
    protected ApprovalDecision evaluateSpecificRules(
            Visit visit,
            Visitor visitor,
            User approver,
            LocalDateTime evaluationTime) {
        long maxAllowedMinutes = (long) Constants.MAX_VISIT_DURATION_HOURS * 60L;
        int passMinutes = (int) Math.min(visit.getDurationMinutes(), maxAllowedMinutes);
        return ApprovalDecision.allow(
                VisitType.PRE_REGISTERED,
                passMinutes,
                "Pre-registered visit approved for visitor " + visitor.getFullName());
    }
}
