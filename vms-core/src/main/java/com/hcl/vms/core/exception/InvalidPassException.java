package com.hcl.vms.core.exception;

/**
 * Unchecked exception thrown when a gate QR pass is expired, revoked, forged, or scanned out of order.
 */
public class InvalidPassException extends VmsRuntimeException {

    public InvalidPassException(String message) {
        super("VMS-PASS-409", message);
    }

    public InvalidPassException(String message, Throwable cause) {
        super("VMS-PASS-409", message, cause);
    }
}
