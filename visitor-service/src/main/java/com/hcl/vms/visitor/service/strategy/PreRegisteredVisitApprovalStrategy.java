package com.hcl.vms.visitor.service.strategy;

import com.hcl.vms.core.enums.VisitType;
import com.hcl.vms.core.exception.BlacklistedVisitorException;
import com.hcl.vms.visitor.dto.VisitDecisionRequest;
import com.hcl.vms.visitor.entity.VisitEntity;
import com.hcl.vms.visitor.validation.VisitBusinessValidator;
import org.springframework.stereotype.Component;

/**
 * Approval strategy for host pre-registered visits.
 */
@Component
public class PreRegisteredVisitApprovalStrategy implements VisitApprovalStrategy {

    private final VisitBusinessValidator businessValidator;

    public PreRegisteredVisitApprovalStrategy(VisitBusinessValidator businessValidator) {
        this.businessValidator = businessValidator;
    }

    @Override
    public VisitType supportedType() {
        return VisitType.PRE_REGISTERED;
    }

    @Override
    public void validateApproval(VisitEntity visit, VisitDecisionRequest request)
            throws BlacklistedVisitorException {
        businessValidator.validateVisitorNotBlacklisted(visit.getVisitor());
    }
}
