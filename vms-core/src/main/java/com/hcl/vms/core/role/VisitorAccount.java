package com.hcl.vms.core.role;

import com.hcl.vms.core.enums.UserRole;
import com.hcl.vms.core.model.User;
import com.hcl.vms.core.util.ValidationSupport;

/**
 * Visitor portal account specialization linked to a {@code Visitor} profile ID.
 */
public class VisitorAccount extends User {

    private final long linkedVisitorId;

    public VisitorAccount(long id, String fullName, String email, String phone, long linkedVisitorId) {
        super(id, fullName, email, phone, "External", UserRole.VISITOR, true, java.time.LocalDateTime.now());
        this.linkedVisitorId = ValidationSupport.requirePositiveId(linkedVisitorId, "linkedVisitorId");
    }

    public long getLinkedVisitorId() {
        return linkedVisitorId;
    }

    @Override
    public boolean canViewUnmaskedVisitorPii() {
        return false;
    }

    @Override
    public String getAllowedOperationsSummary() {
        return "VISITOR: Submit visit requests, track approval status, view approved QR pass";
    }

    @Override
    public String entitySummary() {
        return "VisitorAccount#" + getId() + " (visitorId=" + linkedVisitorId + ")";
    }
}
