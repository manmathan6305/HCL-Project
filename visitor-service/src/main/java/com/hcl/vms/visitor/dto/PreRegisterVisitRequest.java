package com.hcl.vms.visitor.dto;

import java.time.LocalDateTime;

/**
 * Request DTO for host pre-registration with a scheduled time window (FR1).
 */
public record PreRegisterVisitRequest(
        Long visitorId,
        Long hostId,
        String purpose,
        LocalDateTime scheduledStart,
        LocalDateTime scheduledEnd) {
}
