package com.hcl.vms.visitor.dto;

import com.hcl.vms.visitor.validation.TimeWindowed;
import com.hcl.vms.visitor.validation.ValidTimeWindow;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * Validated partial-update PATCH request DTO for rescheduling a pending visit window.
 */
@ValidTimeWindow
public record RescheduleVisitRequest(
        @NotNull(message = "scheduledStart is required")
        LocalDateTime scheduledStart,

        @NotNull(message = "scheduledEnd is required")
        LocalDateTime scheduledEnd) implements TimeWindowed {
}
