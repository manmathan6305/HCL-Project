package com.hcl.vms.visitor.dto;

import java.time.LocalDateTime;

/**
 * Request DTO for self-registered visitor visit requests.
 */
public record VisitorSelfVisitRequest(
        Long visitorId,
        Long hostId,
        Long creatorUserId,
        String purpose,
        LocalDateTime scheduledStart,
        LocalDateTime scheduledEnd) {
}
