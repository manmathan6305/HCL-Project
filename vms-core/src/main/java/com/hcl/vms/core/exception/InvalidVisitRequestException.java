package com.hcl.vms.core.exception;

/**
 * Checked exception thrown when a pre-registered (FR1) or walk-in (FR2) visit request
 * violates domain validation rules.
 */
public class InvalidVisitRequestException extends VmsCheckedException {

    public InvalidVisitRequestException(String message) {
        super("VMS-VISIT-400", message);
    }

    public InvalidVisitRequestException(String message, Throwable cause) {
        super("VMS-VISIT-400", message, cause);
    }
}
