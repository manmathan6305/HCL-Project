package com.hcl.vms.visitor.dto;

import com.hcl.vms.core.constant.Constants;
import com.hcl.vms.visitor.validation.TimeWindowed;
import com.hcl.vms.visitor.validation.ValidTimeWindow;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * Validated request DTO for security walk-in visitor registration routed for host approval (FR2).
 */
@ValidTimeWindow
public record WalkInVisitRequest(
        @NotNull(message = "visitorId is required")
        @Positive(message = "visitorId must be positive")
        Long visitorId,

        @NotNull(message = "hostId is required")
        @Positive(message = "hostId must be positive")
        Long hostId,

        @NotNull(message = "securityUserId is required")
        @Positive(message = "securityUserId must be positive")
        Long securityUserId,

        @NotBlank(message = "purpose is required")
        @Size(max = Constants.MAX_PURPOSE_LENGTH, message = "purpose must not exceed 250 characters")
        String purpose,

        @NotNull(message = "scheduledStart is required")
        LocalDateTime scheduledStart,

        @NotNull(message = "scheduledEnd is required")
        LocalDateTime scheduledEnd) implements TimeWindowed {
}
