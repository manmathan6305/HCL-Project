package com.hcl.vms.core.model;

import com.hcl.vms.core.enums.UserRole;

/**
 * Polymorphic capability contract for system users across the four JFS-50 roles.
 */
public interface RolePrincipal extends Identifiable {

    String getFullName();

    UserRole getRole();

    boolean isActive();

    boolean canViewUnmaskedVisitorPii();

    String getAllowedOperationsSummary();
}
