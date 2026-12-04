package com.hcl.vms.core.exception;

/**
 * Base checked exception for recoverable business and I/O failures in the Visitor Management System.
 */
public class VmsCheckedException extends Exception {

    private final String errorCode;

    public VmsCheckedException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public VmsCheckedException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
