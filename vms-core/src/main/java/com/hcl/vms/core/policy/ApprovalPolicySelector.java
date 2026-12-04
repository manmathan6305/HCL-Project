package com.hcl.vms.core.policy;

import com.hcl.vms.core.enums.VisitType;
import com.hcl.vms.core.model.User;
import com.hcl.vms.core.model.Visit;
import com.hcl.vms.core.model.Visitor;
import com.hcl.vms.core.util.ValidationSupport;

import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Selects and executes the matching {@link ApprovalPolicy} strategy by {@link VisitType},
 * programming strictly against the {@link ApprovalPolicy} interface.
 */
public class ApprovalPolicySelector {

    private final Map<VisitType, ApprovalPolicy> policies = new EnumMap<>(VisitType.class);

    public ApprovalPolicySelector() {
        this(List.of(new PreRegisteredApprovalPolicy(), new WalkInApprovalPolicy()));
    }

    public ApprovalPolicySelector(List<ApprovalPolicy> registeredPolicies) {
        ValidationSupport.requireNonNullValue(registeredPolicies, "registeredPolicies");
        for (ApprovalPolicy policy : registeredPolicies) {
            policies.put(policy.supportedVisitType(), policy);
        }
    }

    public ApprovalPolicy resolvePolicy(VisitType visitType) {
        ApprovalPolicy policy = policies.get(ValidationSupport.requireNonNullValue(visitType, "visitType"));
        if (policy == null) {
            throw new IllegalStateException("No ApprovalPolicy registered for visitType: " + visitType);
        }
        return policy;
    }

    public ApprovalDecision evaluateVisit(Visit visit, Visitor visitor, User approver) {
        ApprovalPolicy policy = resolvePolicy(visit.getVisitType());
        return policy.evaluate(visit, visitor, approver);
    }

    public ApprovalDecision evaluateVisit(
            Visit visit,
            Visitor visitor,
            User approver,
            LocalDateTime evaluationTime) {
        ApprovalPolicy policy = resolvePolicy(visit.getVisitType());
        return policy.evaluate(visit, visitor, approver, evaluationTime);
    }
}
