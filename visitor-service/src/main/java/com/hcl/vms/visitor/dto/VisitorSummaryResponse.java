package com.hcl.vms.visitor.dto;

import java.time.LocalDateTime;

/**
 * Masked visitor summary DTO conforming to NFR-P4 PII protection.
 */
public record VisitorSummaryResponse(
        Long id,
        String fullName,
        String email,
        String company,
        String maskedGovernmentId,
        boolean blacklisted,
        LocalDateTime createdAt) {
}
