package com.hcl.vms.visitor.exception;

import java.time.Instant;
import java.util.List;

/**
 * Standardized API error envelope returned by {@link GlobalExceptionHandler}.
 */
public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String errorCode,
        String message,
        String path,
        List<FieldValidationError> fieldErrors) {

    public record FieldValidationError(String field, String message) {
    }
}
