package com.hcl.vms.core.validation;

import com.hcl.vms.core.enums.UserRole;
import com.hcl.vms.core.enums.VisitType;
import com.hcl.vms.core.exception.BlacklistedVisitorException;
import com.hcl.vms.core.exception.InvalidVisitRequestException;
import com.hcl.vms.core.exception.ResourceNotFoundException;
import com.hcl.vms.core.exception.UnauthorizedOperationException;
import com.hcl.vms.core.model.User;
import com.hcl.vms.core.model.Visit;
import com.hcl.vms.core.model.Visitor;

import java.time.LocalDateTime;

/**
 * Validates visit requests (FR1/FR2) and propagates checked domain exceptions cleanly.
 */
public class VisitRequestValidator {

    private final VisitorValidator visitorValidator;

    public VisitRequestValidator() {
        this(new VisitorValidator());
    }

    public VisitRequestValidator(VisitorValidator visitorValidator) {
        this.visitorValidator = visitorValidator;
    }

    public void validateSubmission(
            Visitor visitor,
            User host,
            User creator,
            Visit visit,
            LocalDateTime referenceTime) throws InvalidVisitRequestException, BlacklistedVisitorException {
        if (host == null) {
            throw new ResourceNotFoundException("Host", "null");
        }
        if (creator == null) {
            throw new ResourceNotFoundException("Creator", "null");
        }
        if (visit == null) {
            throw new ResourceNotFoundException("Visit", "null");
        }
        if (referenceTime == null) {
            throw new InvalidVisitRequestException("referenceTime must not be null");
        }

        // Propagates BlacklistedVisitorException (checked) and ResourceNotFoundException (unchecked)
        visitorValidator.validateForVisit(visitor);

        validateHostEligibility(host, visit);
        validateCreatorRole(creator, visit.getVisitType());

        if (!visit.getScheduledEnd().isAfter(referenceTime)) {
            throw new InvalidVisitRequestException(
                    "Cannot submit visit #" + visit.getId() + " with an already elapsed scheduledEnd");
        }
    }

    private void validateHostEligibility(User host, Visit visit) throws InvalidVisitRequestException {
        if (!host.isActive()) {
            throw new InvalidVisitRequestException("Host user #" + host.getId() + " is inactive");
        }
        if (host.getRole() != UserRole.HOST && host.getRole() != UserRole.ADMIN) {
            throw new InvalidVisitRequestException(
                    "Assigned host #" + host.getId() + " has invalid role: " + host.getRole());
        }
        if (host.getId() != visit.getHostUserId()) {
            throw new InvalidVisitRequestException(
                    "Host #" + host.getId() + " does not match visit.hostUserId #" + visit.getHostUserId());
        }
    }

    private void validateCreatorRole(User creator, VisitType visitType) {
        if (!creator.isActive()) {
            throw new UnauthorizedOperationException("Creator account #" + creator.getId() + " is inactive");
        }
        if (visitType == VisitType.WALK_IN
                && creator.getRole() != UserRole.SECURITY
                && creator.getRole() != UserRole.ADMIN) {
            throw new UnauthorizedOperationException(
                    "Only SECURITY or ADMIN may register walk-in visitors; found " + creator.getRole());
        }
        if (visitType == VisitType.PRE_REGISTERED
                && creator.getRole() != UserRole.HOST
                && creator.getRole() != UserRole.ADMIN) {
            throw new UnauthorizedOperationException(
                    "Only HOST or ADMIN may pre-register visits; found " + creator.getRole());
        }
    }
}
