package com.hcl.vms.core.exception;

/**
 * Base unchecked exception for runtime domain invariant, lookup, and authorization errors.
 */
public class VmsRuntimeException extends RuntimeException {

    private final String errorCode;

    public VmsRuntimeException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public VmsRuntimeException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
