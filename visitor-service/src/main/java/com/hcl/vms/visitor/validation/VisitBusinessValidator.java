package com.hcl.vms.visitor.validation;

import com.hcl.vms.core.enums.VisitStatus;
import com.hcl.vms.core.exception.BlacklistedVisitorException;
import com.hcl.vms.core.exception.InvalidVisitRequestException;
import com.hcl.vms.visitor.entity.HostEntity;
import com.hcl.vms.visitor.entity.VisitEntity;
import com.hcl.vms.visitor.entity.VisitorEntity;
import com.hcl.vms.visitor.repository.VisitRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Set;

/**
 * Custom domain business validator enforcing host availability, FR3 blacklist blocks,
 * and overlapping visit conflicts beyond syntactic Bean Validation.
 */
@Component
public class VisitBusinessValidator {

    private static final Set<VisitStatus> ACTIVE_CONFLICT_STATUSES = EnumSet.of(
            VisitStatus.PENDING,
            VisitStatus.APPROVED,
            VisitStatus.CHECKED_IN);

    private final VisitRepository visitRepository;

    public VisitBusinessValidator(VisitRepository visitRepository) {
        this.visitRepository = visitRepository;
    }

    public void validateHostAvailable(HostEntity host) throws InvalidVisitRequestException {
        if (!host.isAvailable()) {
            throw new InvalidVisitRequestException(
                    "Host #" + host.getId() + " (" + host.getFullName() + ") is currently unavailable");
        }
    }

    public void validateVisitorNotBlacklisted(VisitorEntity visitor) throws BlacklistedVisitorException {
        if (visitor.isBlacklisted()) {
            throw new BlacklistedVisitorException(
                    visitor.getId(),
                    "Visitor is blacklisted and cannot be approved (FR3)");
        }
    }

    public void validateNoOverlappingActiveVisit(
            Long visitorId,
            LocalDateTime scheduledStart,
            LocalDateTime scheduledEnd,
            Long excludeVisitId) throws InvalidVisitRequestException {
        boolean hasOverlap = visitRepository.findAllWithDetails().stream()
                .filter(v -> v.getVisitor().getId().equals(visitorId))
                .filter(v -> excludeVisitId == null || !v.getId().equals(excludeVisitId))
                .filter(v -> ACTIVE_CONFLICT_STATUSES.contains(v.getStatus()))
                .anyMatch(existing -> overlaps(existing, scheduledStart, scheduledEnd));

        if (hasOverlap) {
            throw new InvalidVisitRequestException(
                    "Visitor #" + visitorId + " already has an overlapping active visit in this window");
        }
    }

    private boolean overlaps(VisitEntity existing, LocalDateTime start, LocalDateTime end) {
        return existing.getScheduledStart().isBefore(end) && start.isBefore(existing.getScheduledEnd());
    }
}
