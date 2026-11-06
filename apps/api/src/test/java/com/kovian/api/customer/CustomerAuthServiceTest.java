package com.kovian.api.customer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.server.ResponseStatusException;

class CustomerAuthServiceTest {
    private JdbcTemplate jdbc;
    private CustomerAuthService service;

    @BeforeEach
    void setUp() {
        jdbc = mock(JdbcTemplate.class);
        // Default with no email provider configured
        service = new CustomerAuthService(jdbc, "", "");
    }

    @Test
    void unconfiguredEmailProviderSetsPendingDeliveryWithoutFakingSent() {
        assertFalse(service.isEmailProviderConfigured());
        CustomerAuthService.DeliveryResult result = service.evaluateEmailDelivery("cliente@example.com", "Assunto", "corpo");
        assertEquals("PENDING", result.status());
        assertNotNull(result.error());
        assertTrue(result.error().contains("Provedor de e-mail não configurado"));
        assertNull(result.attemptedAt());
    }

    @Test
    void configuredEmailProviderIsNotReportedAsSentWithoutDispatch() {
        CustomerAuthService configuredService = new CustomerAuthService(jdbc, "resend", "");
        assertTrue(configuredService.isEmailProviderConfigured());

        CustomerAuthService.DeliveryResult result = configuredService.evaluateEmailDelivery(
            "cliente@example.com", "Assunto", "corpo"
        );

        assertEquals("PENDING", result.status());
        assertNull(result.attemptedAt());
        assertTrue(result.error().contains("não está integrado"));
    }

    @Test
    void forgotPasswordNeverReturnsBearerTokenOrRevealsAccountExistence() {
        CustomerAuthService.ForgotPasswordResponse response = service.forgotPassword("cliente@example.com");

        assertTrue(response.success());
        assertNull(response.recoveryToken());
        assertTrue(response.message().startsWith("Se o e-mail estiver cadastrado"));
        verifyNoInteractions(jdbc);
    }

    @Test
    void validateInvitationRejectsMalformedToken() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
            () -> service.validateInvitation("short"));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void validateInvitationRejectsUnknownDigest() {
        when(jdbc.query(anyString(), any(RowMapper.class), any(byte[].class)))
            .thenReturn(List.of());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
            () -> service.validateInvitation("a".repeat(43)));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void activateInvitationEnforcesMinPasswordLength() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
            () -> service.activateInvitation("a".repeat(43), "short", "Nome"));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void loginWithWrongPasswordThrowsUnauthorized() {
        when(jdbc.query(anyString(), any(RowMapper.class), anyString()))
            .thenReturn(List.of());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
            () -> service.login("cliente@example.com", "senha123", "127.0.0.1", "Agent"));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }

    @Test
    void resetPasswordWithShortPasswordThrowsBadRequest() {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
            () -> service.resetPassword("a".repeat(43), "123"));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }
}
