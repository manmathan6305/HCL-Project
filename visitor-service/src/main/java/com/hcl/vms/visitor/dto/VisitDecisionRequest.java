package com.hcl.vms.visitor.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Validated request DTO for host approval or rejection of a visit request.
 */
public record VisitDecisionRequest(
        @NotNull(message = "approverUserId is required")
        @Positive(message = "approverUserId must be positive")
        Long approverUserId,

        @Size(max = 250, message = "remarks must not exceed 250 characters")
        String remarks) {
}
