package com.hcl.vms.core.policy;

import com.hcl.vms.core.constant.Constants;
import com.hcl.vms.core.enums.VisitType;
import com.hcl.vms.core.model.User;
import com.hcl.vms.core.model.Visit;
import com.hcl.vms.core.model.Visitor;

import java.time.LocalDateTime;

/**
 * Approval strategy for walk-in visitors registered at the gate (FR2).
 *
 * <p>Requires explicit Host (or Admin) authorization and caps pass duration to
 * {@link Constants#DEFAULT_PASS_EXPIRY_MINUTES}.
 */
public class WalkInApprovalPolicy extends AbstractApprovalPolicy {

    @Override
    public VisitType supportedVisitType() {
        return VisitType.WALK_IN;
    }

    @Override
    protected ApprovalDecision evaluateSpecificRules(
            Visit visit,
            Visitor visitor,
            User approver,
            LocalDateTime evaluationTime) {
        if (visitor.getGovernmentIdNumber().length() < Constants.MIN_GOV_ID_LENGTH) {
            return ApprovalDecision.deny(VisitType.WALK_IN, "Walk-in visitor requires verified government ID");
        }
        int cappedMinutes = (int) Math.min(visit.getDurationMinutes(), Constants.DEFAULT_PASS_EXPIRY_MINUTES);
        return ApprovalDecision.allow(
                VisitType.WALK_IN,
                cappedMinutes,
                "Walk-in visit approved by host " + approver.getFullName());
    }
}
