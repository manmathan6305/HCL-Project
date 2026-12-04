package com.hcl.vms.core.exception;

/**
 * Unchecked exception thrown when a user attempts an action outside their role or resource ownership.
 */
public class UnauthorizedOperationException extends VmsRuntimeException {

    public UnauthorizedOperationException(String message) {
        super("VMS-AUTH-403", message);
    }
}
