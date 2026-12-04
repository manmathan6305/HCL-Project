package com.hcl.vms.core.policy;

import com.hcl.vms.core.enums.VisitType;
import com.hcl.vms.core.util.ValidationSupport;

/**
 * Immutable outcome produced by an {@link ApprovalPolicy} evaluation.
 */
public final class ApprovalDecision {

    private final boolean approved;
    private final String reason;
    private final int allowedPassMinutes;
    private final VisitType policyType;

    private ApprovalDecision(boolean approved, String reason, int allowedPassMinutes, VisitType policyType) {
        this.approved = approved;
        this.reason = ValidationSupport.requireNonBlank(reason, "reason", 250);
        this.allowedPassMinutes = Math.max(0, allowedPassMinutes);
        this.policyType = ValidationSupport.requireNonNullValue(policyType, "policyType");
    }

    public static ApprovalDecision allow(VisitType policyType, int allowedPassMinutes, String reason) {
        return new ApprovalDecision(true, reason, allowedPassMinutes, policyType);
    }

    public static ApprovalDecision deny(VisitType policyType, String reason) {
        return new ApprovalDecision(false, reason, 0, policyType);
    }

    public boolean isApproved() {
        return approved;
    }

    public String getReason() {
        return reason;
    }

    public int getAllowedPassMinutes() {
        return allowedPassMinutes;
    }

    public VisitType getPolicyType() {
        return policyType;
    }

    @Override
    public String toString() {
        return "ApprovalDecision{approved=" + approved
                + ", policyType=" + policyType
                + ", allowedPassMinutes=" + allowedPassMinutes
                + ", reason='" + reason + '\''
                + '}';
    }
}
