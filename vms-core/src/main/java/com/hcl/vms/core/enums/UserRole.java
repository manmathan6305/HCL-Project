package com.hcl.vms.core.enums;

/**
 * Authorized system roles matching the four JFS-50 user personas.
 */
public enum UserRole {
    ADMIN("Administrator", true),
    SECURITY("Security Officer", true),
    HOST("Host Employee", false),
    VISITOR("Visitor", false);

    private final String displayName;
    private final boolean privilegedPiiAccess;

    UserRole(String displayName, boolean privilegedPiiAccess) {
        this.displayName = displayName;
        this.privilegedPiiAccess = privilegedPiiAccess;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * NFR-P4: Only ADMIN and SECURITY roles may inspect unmasked visitor PII.
     */
    public boolean canAccessFullPii() {
        return privilegedPiiAccess;
    }
}
