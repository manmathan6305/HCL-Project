package com.hcl.vms.visitor.dto;

import java.time.Instant;

/**
 * Service architecture & active profile metadata returned by health/info endpoints.
 */
public record ServiceArchitectureInfoResponse(
        String serviceName,
        String environmentMode,
        int idRetentionDays,
        int defaultPageSize,
        Instant timestamp) {
}
