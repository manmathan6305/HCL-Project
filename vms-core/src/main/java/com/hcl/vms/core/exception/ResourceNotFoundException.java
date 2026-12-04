package com.hcl.vms.core.exception;

/**
 * Unchecked exception thrown when a requested domain record (Visitor, Visit, User, or Pass) is missing.
 */
public class ResourceNotFoundException extends VmsRuntimeException {

    private final String resourceType;
    private final String resourceId;

    public ResourceNotFoundException(String resourceType, Object resourceId) {
        super("VMS-NOT-FOUND-404", resourceType + " not found with id: " + resourceId);
        this.resourceType = resourceType;
        this.resourceId = String.valueOf(resourceId);
    }

    public String getResourceType() {
        return resourceType;
    }

    public String getResourceId() {
        return resourceId;
    }
}
