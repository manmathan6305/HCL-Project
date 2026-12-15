package com.hcl.vms.auth.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Externalized JWT configuration properties loaded from environment variables.
 */
@ConfigurationProperties(prefix = "vms.jwt")
public record JwtProperties(
        String secret,
        long accessExpirationMs,
        long refreshExpirationMs,
        String issuer) {
}
