package com.hcl.vms.visitor.dto;

import com.hcl.vms.core.enums.VisitStatus;
import com.hcl.vms.core.enums.VisitType;

import java.time.LocalDateTime;

/**
 * Read-only visit contract DTO decouples HTTP responses from JPA entities.
 */
public record VisitSummaryResponse(
        Long id,
        Long visitorId,
        String visitorName,
        Long hostId,
        String hostName,
        VisitType visitType,
        VisitStatus status,
        String purpose,
        LocalDateTime scheduledStart,
        LocalDateTime scheduledEnd) {
}
