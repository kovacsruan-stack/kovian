package com.kovian.api.errors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;

class ApiExceptionHandlerTest {
    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @Test
    void statusErrorsHaveStableCodeAndPropagateSafeRequestId() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Request-Id", "123e4567-e89b-42d3-a456-426614174000");
        ResponseEntity<ApiErrorResponse> response = handler.handleResponseStatus(
            new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer was not found in this tenant"), request);
        assertEquals(404, response.getStatusCode().value());
        assertEquals("NOT_FOUND", response.getBody().code());
        assertEquals("123e4567-e89b-42d3-a456-426614174000", response.getBody().requestId());
        assertEquals(List.of(), response.getBody().fieldErrors());
    }

    @Test
    void serverErrorsDoNotExposeInternalExceptionReasons() {
        HttpServletRequest request = new MockHttpServletRequest();
        ResponseEntity<ApiErrorResponse> response = handler.handleResponseStatus(
            new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "password=secret SQL stack trace"), request);
        assertEquals(500, response.getStatusCode().value());
        assertEquals("INTERNAL_ERROR", response.getBody().code());
        assertTrue(response.getBody().message().contains("could not complete"));
        assertTrue(!response.getBody().message().contains("secret"));
        assertNull(response.getBody().requestId());
    }

    @Test
    void databaseConstraintErrorsNeverExposeSqlOrConstraintNames() {
        ResponseEntity<ApiErrorResponse> response = handler.handleConstraintConflict(
            new DataIntegrityViolationException("duplicate key violates secret_constraint at customers_email_idx"),
            new MockHttpServletRequest());
        assertEquals(409, response.getStatusCode().value());
        assertEquals("DATA_CONFLICT", response.getBody().code());
        assertTrue(!response.getBody().message().contains("secret_constraint"));
        assertTrue(!response.getBody().message().contains("customers_email_idx"));
    }

    @Test
    void unexpectedErrorsReturnGenericMessageAndSafeRequestId() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Request-Id", "123e4567-e89b-42d3-a456-426614174000");
        ResponseEntity<ApiErrorResponse> response = handler.handleUnexpected(
            new IllegalStateException("database password=secret; SELECT * FROM private_table"), request);
        assertEquals(500, response.getStatusCode().value());
        assertEquals("INTERNAL_ERROR", response.getBody().code());
        assertEquals("123e4567-e89b-42d3-a456-426614174000", response.getBody().requestId());
        assertTrue(!response.getBody().message().contains("secret"));
        assertTrue(!response.getBody().message().contains("private_table"));
    }

    @Test
    void validationErrorsReturnSortedFieldDetails() {
        BeanPropertyBindingResult binding = new BeanPropertyBindingResult(new Object(), "request");
        binding.addError(new FieldError("request", "zeta", "invalid", false, null, null, "Must be valid"));
        binding.addError(new FieldError("request", "alpha", "invalid", false, null, null, "Must not be blank"));
        MethodArgumentNotValidException exception = new MethodArgumentNotValidException((MethodParameter) null, binding);
        ResponseEntity<ApiErrorResponse> response = handler.handleValidation(exception, new MockHttpServletRequest());
        assertEquals(400, response.getStatusCode().value());
        assertEquals("VALIDATION_FAILED", response.getBody().code());
        assertEquals("alpha", response.getBody().fieldErrors().get(0).field());
        assertEquals("zeta", response.getBody().fieldErrors().get(1).field());
    }

    @Test
    void accessDeniedIsReturnedAsForbiddenRatherThanAnInternalServerError() {
        ResponseEntity<ApiErrorResponse> response = handler.handleAccessDenied(
            new org.springframework.security.access.AccessDeniedException("cross-tenant access"),
            new MockHttpServletRequest());
        assertEquals(403, response.getStatusCode().value());
        assertEquals("FORBIDDEN", response.getBody().code());
        assertTrue(!response.getBody().message().contains("cross-tenant"));
    }

    @Test
    void noResourceFoundReturnsNotFoundRatherThanInternalServerError() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/non-existent-endpoint");
        ResponseEntity<ApiErrorResponse> response = handler.handleNoResourceFound(
            new org.springframework.web.servlet.resource.NoResourceFoundException(
                org.springframework.http.HttpMethod.GET, "/non-existent-endpoint"),
            request);
        assertEquals(404, response.getStatusCode().value());
        assertEquals("NOT_FOUND", response.getBody().code());
        assertEquals("The requested resource was not found.", response.getBody().message());
    }

    @Test
    void databaseAccessFailureReturnsServiceUnavailableWithoutExposingSql() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        ResponseEntity<ApiErrorResponse> response = handler.handleDatabaseUnavailable(
            new org.springframework.dao.DataAccessResourceFailureException("Connection refused to postgresql://admin:secret@10.0.0.1:5432/kovian"),
            request);
        assertEquals(503, response.getStatusCode().value());
        assertEquals("DATABASE_UNAVAILABLE", response.getBody().code());
        assertTrue(!response.getBody().message().contains("secret"));
        assertTrue(!response.getBody().message().contains("10.0.0.1"));
        assertTrue(!response.getBody().message().contains("Connection refused"));
    }

    @Test
    void servletExceptionWrappingNoResourceFoundReturnsNotFound() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/actuator/missing");
        jakarta.servlet.ServletException ex = new jakarta.servlet.ServletException(
            "Request processing failed",
            new org.springframework.web.servlet.resource.NoResourceFoundException(
                org.springframework.http.HttpMethod.GET, "/actuator/missing"));
        ResponseEntity<ApiErrorResponse> response = handler.handleServletException(ex, request);
        assertEquals(404, response.getStatusCode().value());
        assertEquals("NOT_FOUND", response.getBody().code());
        assertEquals("The requested resource was not found.", response.getBody().message());
    }

    @Test
    void servletExceptionWrappingResponseStatusReturnsStatus() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        jakarta.servlet.ServletException ex = new jakarta.servlet.ServletException(
            "Nested status",
            new ResponseStatusException(HttpStatus.FORBIDDEN, "Custom forbidden message"));
        ResponseEntity<ApiErrorResponse> response = handler.handleServletException(ex, request);
        assertEquals(403, response.getStatusCode().value());
        assertEquals("FORBIDDEN", response.getBody().code());
        assertEquals("Custom forbidden message", response.getBody().message());
    }
}
