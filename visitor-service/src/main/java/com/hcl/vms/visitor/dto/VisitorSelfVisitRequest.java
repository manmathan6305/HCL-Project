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
 * Validated request DTO for self-registered visitor visit requests.
 */
@ValidTimeWindow
public record VisitorSelfVisitRequest(
        @NotNull(message = "visitorId is required")
        @Positive(message = "visitorId must be positive")
        Long visitorId,

        @NotNull(message = "hostId is required")
        @Positive(message = "hostId must be positive")
        Long hostId,

        @NotNull(message = "creatorUserId is required")
        @Positive(message = "creatorUserId must be positive")
        Long creatorUserId,

        @NotBlank(message = "purpose is required")
        @Size(max = Constants.MAX_PURPOSE_LENGTH, message = "purpose must not exceed 250 characters")
        String purpose,

        @NotNull(message = "scheduledStart is required")
        LocalDateTime scheduledStart,

        @NotNull(message = "scheduledEnd is required")
        LocalDateTime scheduledEnd) implements TimeWindowed {
}
