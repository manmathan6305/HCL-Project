package com.hcl.vms.core.validation;

import com.hcl.vms.core.exception.BlacklistedVisitorException;
import com.hcl.vms.core.exception.ResourceNotFoundException;
import com.hcl.vms.core.exception.UnauthorizedOperationException;
import com.hcl.vms.core.model.User;
import com.hcl.vms.core.model.Visitor;

/**
 * Validates visitor eligibility (FR3) and PII viewing permissions (NFR-P4).
 */
public class VisitorValidator {

    public void validateForVisit(Visitor visitor) throws BlacklistedVisitorException {
        if (visitor == null) {
            throw new ResourceNotFoundException("Visitor", "null");
        }
        if (visitor.isBlacklisted()) {
            throw new BlacklistedVisitorException(
                    visitor.getId(),
                    "Active blacklist flag on visitor " + visitor.getFullName());
        }
    }

    public void assertAuthorizedPiiViewer(User viewer) {
        if (viewer == null) {
            throw new ResourceNotFoundException("User", "null");
        }
        if (!viewer.canViewUnmaskedVisitorPii()) {
            throw new UnauthorizedOperationException(
                    "Role " + viewer.getRole() + " is not permitted to view unmasked visitor PII");
        }
    }
}
