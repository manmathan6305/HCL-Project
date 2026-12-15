package com.hcl.vms.auth.exception;

import com.hcl.vms.core.exception.ResourceNotFoundException;
import com.hcl.vms.core.exception.UnauthorizedOperationException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.List;

@RestControllerAdvice
public class AuthExceptionHandler {

    public record AuthErrorResponse(
            Instant timestamp,
            int status,
            String errorCode,
            String message,
            String path,
            List<String> details) {
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<AuthErrorResponse> handleValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {
        List<String> details = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .toList();
        return build(HttpStatus.BAD_REQUEST, "VMS-VALIDATION-400", "Request validation failed",
                request.getRequestURI(), details);
    }

    @ExceptionHandler({BadCredentialsException.class, DisabledException.class})
    public ResponseEntity<AuthErrorResponse> handleAuthFailure(
            Exception ex,
            HttpServletRequest request) {
        return build(HttpStatus.UNAUTHORIZED, "VMS-AUTH-401", ex.getMessage(),
                request.getRequestURI(), List.of());
    }

    @ExceptionHandler({UnauthorizedOperationException.class, AccessDeniedException.class})
    public ResponseEntity<AuthErrorResponse> handleForbidden(
            Exception ex,
            HttpServletRequest request) {
        return build(HttpStatus.FORBIDDEN, "VMS-AUTH-403", ex.getMessage(),
                request.getRequestURI(), List.of());
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<AuthErrorResponse> handleNotFound(
            ResourceNotFoundException ex,
            HttpServletRequest request) {
        return build(HttpStatus.NOT_FOUND, ex.getErrorCode(), ex.getMessage(),
                request.getRequestURI(), List.of());
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<AuthErrorResponse> handleConflict(
            IllegalStateException ex,
            HttpServletRequest request) {
        return build(HttpStatus.CONFLICT, "VMS-CONFLICT-409", ex.getMessage(),
                request.getRequestURI(), List.of());
    }

    private ResponseEntity<AuthErrorResponse> build(
            HttpStatus status,
            String errorCode,
            String message,
            String path,
            List<String> details) {
        return ResponseEntity.status(status).body(new AuthErrorResponse(
                Instant.now(), status.value(), errorCode, message, path, details));
    }
}
