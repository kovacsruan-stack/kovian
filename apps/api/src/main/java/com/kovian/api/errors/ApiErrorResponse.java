package com.kovian.api.errors;

import java.util.List;

/** Stable, non-sensitive error contract for API clients. */
public record ApiErrorResponse(
    int status,
    String code,
    String message,
    String requestId,
    List<FieldError> fieldErrors
) {
    public record FieldError(String field, String message) {}
}
