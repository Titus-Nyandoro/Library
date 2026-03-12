package com.library.exception.handler;

import com.library.exception.*;
import com.library.model.dto.response.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Single place where ALL exceptions are converted to HTTP responses.
 * No try/catch in service or controller layer.
 * No stack traces ever reach the client.
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    // ── 400 Bad Request ─────────────────────────────────────────────────────

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(
            MethodArgumentNotValidException ex, HttpServletRequest request) {

        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError err : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(err.getField(), err.getDefaultMessage());
        }

        log.warn("Validation failed on {}: {}", request.getRequestURI(), fieldErrors);

        return ResponseEntity.badRequest().body(
            ApiError.withFields(400, "VALIDATION_FAILED",
                "Request validation failed", request.getRequestURI(), fieldErrors));
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ApiError> handleDuplicate(
            DuplicateResourceException ex, HttpServletRequest request) {
        log.warn("Duplicate resource: {}", ex.getMessage());
        return ResponseEntity.badRequest().body(
            ApiError.of(400, "DUPLICATE_RESOURCE", ex.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(BookNotAvailableException.class)
    public ResponseEntity<ApiError> handleNotAvailable(
            BookNotAvailableException ex, HttpServletRequest request) {
        return ResponseEntity.badRequest().body(
            ApiError.of(400, "BOOK_NOT_AVAILABLE", ex.getMessage(), request.getRequestURI()));
    }

    @ExceptionHandler(ActiveLoanException.class)
    public ResponseEntity<ApiError> handleActiveLoan(
            ActiveLoanException ex, HttpServletRequest request) {
        return ResponseEntity.badRequest().body(
            ApiError.of(400, "ACTIVE_LOAN_EXISTS", ex.getMessage(), request.getRequestURI()));
    }

    // ── 401 Unauthorized ────────────────────────────────────────────────────

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiError> handleAuth(
            AuthenticationException ex, HttpServletRequest request) {
        return ResponseEntity.status(401).body(
            ApiError.of(401, "UNAUTHORIZED", "Authentication required", request.getRequestURI()));
    }

    // ── 403 Forbidden ───────────────────────────────────────────────────────

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleForbidden(
            AccessDeniedException ex, HttpServletRequest request) {
        log.warn("Access denied for {} on {}", request.getRemoteUser(), request.getRequestURI());
        return ResponseEntity.status(403).body(
            ApiError.of(403, "FORBIDDEN", "Insufficient permissions", request.getRequestURI()));
    }

    // ── 404 Not Found ───────────────────────────────────────────────────────

    @ExceptionHandler({BookNotFoundException.class, UserNotFoundException.class})
    public ResponseEntity<ApiError> handleNotFound(
            RuntimeException ex, HttpServletRequest request) {
        return ResponseEntity.status(404).body(
            ApiError.of(404, "NOT_FOUND", ex.getMessage(), request.getRequestURI()));
    }

    // ── 500 Internal Server Error ────────────────────────────────────────────

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(
            Exception ex, HttpServletRequest request) {
        // Log the full stacktrace internally — never send it to the client
        log.error("Unexpected error on {}: {}", request.getRequestURI(), ex.getMessage(), ex);
        return ResponseEntity.status(500).body(
            ApiError.of(500, "INTERNAL_SERVER_ERROR",
                "An unexpected error occurred. Reference: " + System.currentTimeMillis(),
                request.getRequestURI()));
    }
}
