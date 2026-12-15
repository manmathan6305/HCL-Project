package com.hcl.vms.visitor.security;

import com.hcl.vms.core.enums.UserRole;

/**
 * Authenticated JWT principal extracted by {@link VisitorJwtAuthenticationFilter}.
 */
public record VmsAuthenticatedUser(
        Long userId,
        String email,
        String fullName,
        UserRole role) {
}
