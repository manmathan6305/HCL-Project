package com.hcl.vms.visitor.dto;

import java.time.LocalDateTime;

/**
 * Partial-update PATCH request DTO for rescheduling a pending visit window.
 */
public record RescheduleVisitRequest(
        LocalDateTime scheduledStart,
        LocalDateTime scheduledEnd) {
}
