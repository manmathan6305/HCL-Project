package com.hcl.vms.visitor.dto;

import java.time.LocalDateTime;

/**
 * Request DTO for security walk-in visitor registration routed for host approval (FR2).
 */
public record WalkInVisitRequest(
        Long visitorId,
        Long hostId,
        Long securityUserId,
        String purpose,
        LocalDateTime scheduledStart,
        LocalDateTime scheduledEnd) {
}
