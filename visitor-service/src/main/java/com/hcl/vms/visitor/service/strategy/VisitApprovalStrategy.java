package com.hcl.vms.visitor.service.strategy;

import com.hcl.vms.core.enums.VisitType;
import com.hcl.vms.core.exception.BlacklistedVisitorException;
import com.hcl.vms.visitor.dto.VisitDecisionRequest;
import com.hcl.vms.visitor.entity.VisitEntity;

/**
 * Strategy contract encapsulating type-specific visit approval checks (OCP / DIP).
 */
public interface VisitApprovalStrategy {

    VisitType supportedType();

    void validateApproval(VisitEntity visit, VisitDecisionRequest request)
            throws BlacklistedVisitorException;
}
