package com.hcl.vms.visitor.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Strongly typed externalized configuration for visitor-service profiles.
 */
@ConfigurationProperties(prefix = "vms.visitor")
public record VisitorServiceProperties(
        int idRetentionDays,
        int defaultPageSize,
        String environmentMode) {
}
