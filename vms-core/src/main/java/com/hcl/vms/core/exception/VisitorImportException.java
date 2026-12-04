package com.hcl.vms.core.exception;

/**
 * Checked exception thrown when importing or parsing visitor records fails due to I/O or malformed rows.
 */
public class VisitorImportException extends VmsCheckedException {

    private final int lineNumber;

    public VisitorImportException(int lineNumber, String message) {
        super("VMS-IMPORT-422", "Line " + lineNumber + ": " + message);
        this.lineNumber = lineNumber;
    }

    public VisitorImportException(int lineNumber, String message, Throwable cause) {
        super("VMS-IMPORT-422", "Line " + lineNumber + ": " + message, cause);
        this.lineNumber = lineNumber;
    }

    public int getLineNumber() {
        return lineNumber;
    }
}
