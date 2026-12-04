package com.hcl.vms.core.exception;

/**
 * Checked exception thrown when an FR3 blacklist verification detects a barred visitor.
 */
public class BlacklistedVisitorException extends VmsCheckedException {

    private final long visitorId;

    public BlacklistedVisitorException(long visitorId, String reason) {
        super("VMS-BLACKLIST-001", "Visitor #" + visitorId + " is blacklisted: " + reason);
        this.visitorId = visitorId;
    }

    public long getVisitorId() {
        return visitorId;
    }
}
