package com.hcl.vms.core.role;

import com.hcl.vms.core.constant.Constants;
import com.hcl.vms.core.enums.UserRole;
import com.hcl.vms.core.model.User;
import com.hcl.vms.core.util.ValidationSupport;

/**
 * Security officer role specialization responsible for walk-in registration (FR2)
 * and gate QR verification/logging (FR5).
 */
public class SecurityOfficer extends User {

    private final String badgeNumber;
    private String assignedGate;

    public SecurityOfficer(long id, String fullName, String email, String phone, String badgeNumber) {
        this(id, fullName, email, phone, badgeNumber, "MAIN-GATE");
    }

    public SecurityOfficer(
            long id,
            String fullName,
            String email,
            String phone,
            String badgeNumber,
            String assignedGate) {
        super(id, fullName, email, phone, "Security", UserRole.SECURITY, true, java.time.LocalDateTime.now());
        this.badgeNumber = ValidationSupport.requireNonBlank(badgeNumber, "badgeNumber", Constants.MAX_NAME_LENGTH);
        this.assignedGate = ValidationSupport.requireNonBlank(assignedGate, "assignedGate", Constants.MAX_NAME_LENGTH);
    }

    public String getBadgeNumber() {
        return badgeNumber;
    }

    public String getAssignedGate() {
        return assignedGate;
    }

    public void reassignGate(String newGate) {
        this.assignedGate = ValidationSupport.requireNonBlank(newGate, "assignedGate", Constants.MAX_NAME_LENGTH);
        markUpdated();
    }

    /**
     * Overloaded check: verifies whether the active officer can operate any gate.
     */
    public boolean canOperateGate() {
        return isActive();
    }

    /**
     * Overloaded check: verifies whether the active officer is assigned to a specific gate.
     */
    public boolean canOperateGate(String gateCode) {
        return isActive() && gateCode != null && assignedGate.equalsIgnoreCase(gateCode.trim());
    }

    @Override
    public String getAllowedOperationsSummary() {
        return "SECURITY: Register walk-ins (FR2), scan QR passes (FR5), record entry/exit, inspect blacklist/overstay warnings";
    }

    @Override
    public String entitySummary() {
        return "SecurityOfficer#" + getId() + " (badge=" + badgeNumber + ", gate=" + assignedGate + ")";
    }
}
