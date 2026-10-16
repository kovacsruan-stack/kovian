package com.kovian.api.errors;

import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

/** Centralized error mapping that avoids leaking stack traces or infrastructure details. */
@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> handleStatus(ResponseStatusException exception) {
        HttpStatus status = HttpStatus.valueOf(exception.getStatusCode().value());
        return ResponseEntity.status(status).body(Map.of(
            "code", status.name(),
            "message", safeMessage(exception, status),
            "requestId", UUID.randomUUID().toString()
        ));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> handleAccessDenied(AccessDeniedException exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
            "code", "FORBIDDEN",
            "message", "You do not have permission to perform this action.",
            "requestId", UUID.randomUUID().toString()
        ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException exception) {
        var fields = exception.getBindingResult().getFieldErrors().stream()
            .map(this::safeFieldError)
            .toList();
        return ResponseEntity.badRequest().body(Map.of(
            "code", "VALIDATION_ERROR",
            "message", "One or more fields are invalid.",
            "fieldErrors", fields,
            "requestId", UUID.randomUUID().toString()
        ));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleUnexpected(Exception exception) {
        String requestId = UUID.randomUUID().toString();
        log.error("Unhandled API exception; requestId={}", requestId, exception);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
            "code", "INTERNAL_ERROR",
            "message", "An unexpected error occurred. Please retry.",
            "requestId", requestId
        ));
    }

    private Map<String, String> safeFieldError(FieldError error) {
        return Map.of(
            "field", error.getField(),
            "message", "Invalid value."
        );
    }

    private String safeMessage(ResponseStatusException exception, HttpStatus status) {
        if (status.is5xxServerError()) return "Service is temporarily unavailable.";
        String reason = exception.getReason();
        if (reason == null || reason.isBlank()) return status.getReasonPhrase();
        return reason.length() > 240 ? reason.substring(0, 240) : reason;
    }
}
