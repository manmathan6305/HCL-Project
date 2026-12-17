package com.hcl.vms.visitor.service.strategy;

import com.hcl.vms.core.enums.VisitType;
import com.hcl.vms.core.exception.BlacklistedVisitorException;
import com.hcl.vms.visitor.dto.VisitDecisionRequest;
import com.hcl.vms.visitor.entity.VisitEntity;
import com.hcl.vms.visitor.validation.VisitBusinessValidator;
import org.springframework.stereotype.Component;

/**
 * Approval strategy for gate walk-in visits, requiring blacklist verification and desk verification remarks.
 */
@Component
public class WalkInVisitApprovalStrategy implements VisitApprovalStrategy {

    private final VisitBusinessValidator businessValidator;

    public WalkInVisitApprovalStrategy(VisitBusinessValidator businessValidator) {
        this.businessValidator = businessValidator;
    }

    @Override
    public VisitType supportedType() {
        return VisitType.WALK_IN;
    }

    @Override
    public void validateApproval(VisitEntity visit, VisitDecisionRequest request)
            throws BlacklistedVisitorException {
        businessValidator.validateVisitorNotBlacklisted(visit.getVisitor());
        if (request.remarks() == null || request.remarks().isBlank()) {
            throw new IllegalArgumentException("Walk-in approval requires verification remarks");
        }
    }
}
