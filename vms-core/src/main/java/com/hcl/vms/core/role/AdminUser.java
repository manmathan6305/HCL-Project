package com.hcl.vms.core.role;

import com.hcl.vms.core.constant.Constants;
import com.hcl.vms.core.enums.UserRole;
import com.hcl.vms.core.model.User;
import com.hcl.vms.core.util.ValidationSupport;

/**
 * Administrator role specialization with full blacklist, reporting, user management,
 * and audit privileges.
 */
public class AdminUser extends User {

    private final String securityClearanceLevel;

    public AdminUser(long id, String fullName, String email, String phone) {
        this(id, fullName, email, phone, "Administration", "L3-GLOBAL");
    }

    public AdminUser(
            long id,
            String fullName,
            String email,
            String phone,
            String department,
            String securityClearanceLevel) {
        super(id, fullName, email, phone, department, UserRole.ADMIN, true, java.time.LocalDateTime.now());
        this.securityClearanceLevel = ValidationSupport.requireNonBlank(
                securityClearanceLevel, "securityClearanceLevel", Constants.MAX_NAME_LENGTH);
    }

    public String getSecurityClearanceLevel() {
        return securityClearanceLevel;
    }

    public boolean canManageBlacklist() {
        return isActive();
    }

    public boolean canManageUsersAndRoles() {
        return isActive();
    }

    @Override
    public String getAllowedOperationsSummary() {
        return "ADMIN: Manage users/roles, manage blacklist (FR7), view daily/weekly reports (FR8), monitor overstay alerts";
    }

    @Override
    public String entitySummary() {
        return "AdminUser#" + getId() + " (" + getFullName() + ", clearance=" + securityClearanceLevel + ")";
    }
}
