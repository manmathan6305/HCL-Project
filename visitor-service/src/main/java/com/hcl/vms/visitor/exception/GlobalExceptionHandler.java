package com.hcl.vms.visitor.exception;

import com.hcl.vms.core.exception.BlacklistedVisitorException;
import com.hcl.vms.core.exception.InvalidPassException;
import com.hcl.vms.core.exception.InvalidVisitRequestException;
import com.hcl.vms.core.exception.ResourceNotFoundException;
import com.hcl.vms.core.exception.UnauthorizedOperationException;
import com.hcl.vms.visitor.exception.ApiErrorResponse.FieldValidationError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Global exception translator converting Bean Validation, business validation,
 * and domain exceptions into consistent HTTP status codes without leaking internals.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleBeanValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {
        List<FieldValidationError> errors = new ArrayList<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(fe -> errors.add(new FieldValidationError(fe.getField(), fe.getDefaultMessage())));
        ex.getBindingResult().getGlobalErrors()
                .forEach(ge -> errors.add(new FieldValidationError(ge.getObjectName(), ge.getDefaultMessage())));

        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "VMS-VALIDATION-400",
                "Request validation failed",
                request.getRequestURI(),
                errors);
    }

    @ExceptionHandler({
            ConstraintViolationException.class,
            HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class,
            IllegalArgumentException.class
    })
    public ResponseEntity<ApiErrorResponse> handleBadRequest(
            Exception ex,
            HttpServletRequest request) {
        return buildResponse(
                HttpStatus.BAD_REQUEST,
                "VMS-BAD-REQUEST-400",
                ex.getMessage(),
                request.getRequestURI(),
                List.of());
    }

    @ExceptionHandler(InvalidVisitRequestException.class)
    public ResponseEntity<ApiErrorResponse> handleInvalidVisitRequest(
            InvalidVisitRequestException ex,
            HttpServletRequest request) {
        return buildResponse(
                HttpStatus.BAD_REQUEST,
                ex.getErrorCode(),
                ex.getMessage(),
                request.getRequestURI(),
                List.of());
    }

    @ExceptionHandler({UnauthorizedOperationException.class, AccessDeniedException.class})
    public ResponseEntity<ApiErrorResponse> handleForbidden(
            Exception ex,
            HttpServletRequest request) {
        String code = ex instanceof UnauthorizedOperationException uoe ? uoe.getErrorCode() : "VMS-AUTH-403";
        return buildResponse(
                HttpStatus.FORBIDDEN,
                code,
                ex.getMessage(),
                request.getRequestURI(),
                List.of());
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(
            ResourceNotFoundException ex,
            HttpServletRequest request) {
        return buildResponse(
                HttpStatus.NOT_FOUND,
                ex.getErrorCode(),
                ex.getMessage(),
                request.getRequestURI(),
                List.of());
    }

    @ExceptionHandler(BlacklistedVisitorException.class)
    public ResponseEntity<ApiErrorResponse> handleBlacklisted(
            BlacklistedVisitorException ex,
            HttpServletRequest request) {
        return buildResponse(
                HttpStatus.CONFLICT,
                ex.getErrorCode(),
                ex.getMessage(),
                request.getRequestURI(),
                List.of());
    }

    @ExceptionHandler({
            InvalidPassException.class,
            IllegalStateException.class,
            DataIntegrityViolationException.class
    })
    public ResponseEntity<ApiErrorResponse> handleConflict(
            Exception ex,
            HttpServletRequest request) {
        String errorCode = ex instanceof InvalidPassException ipe ? ipe.getErrorCode() : "VMS-CONFLICT-409";
        String message = ex instanceof DataIntegrityViolationException
                ? "Database integrity constraint violated"
                : ex.getMessage();
        return buildResponse(HttpStatus.CONFLICT, errorCode, message, request.getRequestURI(), List.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpected(
            Exception ex,
            HttpServletRequest request) {
        log.error("Unhandled exception at {}: {}", request.getRequestURI(), ex.getMessage());
        return buildResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "VMS-INTERNAL-500",
                "Unexpected internal server error",
                request.getRequestURI(),
                List.of());
    }

    private ResponseEntity<ApiErrorResponse> buildResponse(
            HttpStatus status,
            String errorCode,
            String message,
            String path,
            List<FieldValidationError> fieldErrors) {
        ApiErrorResponse body = new ApiErrorResponse(
                Instant.now(),
                status.value(),
                errorCode,
                message,
                path,
                fieldErrors);
        return ResponseEntity.status(status).body(body);
    }
}
