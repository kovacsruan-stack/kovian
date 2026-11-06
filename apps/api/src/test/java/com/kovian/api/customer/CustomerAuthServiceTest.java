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
        assertTrue(result.error().contains("não implementada"));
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
    void activationNeverResetsAnExistingCustomerAccountPassword() {
        String token = "a".repeat(43);
        UUID accountId = UUID.randomUUID();
        var invitation = new CustomerAuthService.ValidatedInvitation(
            UUID.randomUUID(), UUID.randomUUID(), "studio", "Studio", UUID.randomUUID(),
            "Cliente", "cliente@example.com", Instant.now().plus(1, ChronoUnit.HOURS).toString()
        );
        CustomerAuthService auth = spy(new CustomerAuthService(jdbc, "", ""));
        doReturn(invitation).when(auth).validateInvitation(token);
        when(jdbc.query(anyString(), any(RowMapper.class), eq("cliente@example.com")))
            .thenReturn(List.of(accountId));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
            () -> auth.activateInvitation(token, "NovaSenhaForte123!", "Cliente"));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(jdbc).query(anyString(), any(RowMapper.class), eq("cliente@example.com"));
        verifyNoMoreInteractions(jdbc);
    }


    @Test
    void activationNeverReassignsAnExistingTenantCustomerIdentity() {
        String token = "e".repeat(43);
        UUID tenantId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        var invitation = new CustomerAuthService.ValidatedInvitation(
            UUID.randomUUID(), tenantId, "studio", "Studio", customerId,
            "Cliente", "cliente@example.com", Instant.now().plus(1, ChronoUnit.HOURS).toString()
        );
        CustomerAuthService auth = spy(new CustomerAuthService(jdbc, "", ""));
        doReturn(invitation).when(auth).validateInvitation(token);
        when(jdbc.query(anyString(), any(RowMapper.class), eq("cliente@example.com")))
            .thenReturn(List.of());
        doReturn(1).when(jdbc).update(startsWith("INSERT INTO customer_accounts"), any(Object[].class));
        doReturn(0).when(jdbc).update(startsWith("INSERT INTO customer_portal_identities"), any(Object[].class));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
            () -> auth.activateInvitation(token, "NovaSenhaForte123!", "Cliente"));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(jdbc).query(anyString(), any(RowMapper.class), eq("cliente@example.com"));
        verify(jdbc).update(startsWith("INSERT INTO customer_accounts"), any(Object[].class));
        verify(jdbc).update(startsWith("INSERT INTO customer_portal_identities"), any(Object[].class));
        verifyNoMoreInteractions(jdbc);
    }

    @Test
    void existingAccountInvitationLinkRequiresTheAuthenticatedAccountEmail() {
        String token = "b".repeat(43);
        UUID accountId = UUID.randomUUID();
        var invitation = new CustomerAuthService.ValidatedInvitation(
            UUID.randomUUID(), UUID.randomUUID(), "studio", "Studio", UUID.randomUUID(),
            "Cliente", "cliente@example.com", Instant.now().plus(1, ChronoUnit.HOURS).toString()
        );
        CustomerAuthService auth = spy(new CustomerAuthService(jdbc, "", ""));
        doReturn(invitation).when(auth).validateInvitation(token);
        when(jdbc.query(anyString(), any(RowMapper.class), eq(accountId)))
            .thenReturn(List.of("outra-pessoa@example.com"));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
            () -> auth.linkInvitationToExistingAccount(token, accountId));

        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        verify(jdbc).query(anyString(), any(RowMapper.class), eq(accountId));
        verifyNoMoreInteractions(jdbc);
    }


    @Test
    void matchingAuthenticatedAccountCanConsumeInvitationWithoutChangingItsPassword() {
        String token = "d".repeat(43);
        UUID accountId = UUID.randomUUID();
        UUID tenantId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        var invitation = new CustomerAuthService.ValidatedInvitation(
            UUID.randomUUID(), tenantId, "studio", "Studio", customerId,
            "Cliente", "cliente@example.com", Instant.now().plus(1, ChronoUnit.HOURS).toString()
        );
        CustomerAuthService auth = spy(new CustomerAuthService(jdbc, "", ""));
        doReturn(invitation).when(auth).validateInvitation(token);
        when(jdbc.query(anyString(), any(RowMapper.class), eq(accountId)))
            .thenReturn(List.of("cliente@example.com"));
        doReturn(1).when(jdbc).update(startsWith("INSERT INTO customer_portal_identities"), any(Object[].class));
        doReturn(1).when(jdbc).update(startsWith("UPDATE customer_portal_invitations"), any(Object[].class));

        assertDoesNotThrow(() -> auth.linkInvitationToExistingAccount(token, accountId));

        verify(jdbc).query(anyString(), any(RowMapper.class), eq(accountId));
        verify(jdbc).update(startsWith("INSERT INTO customer_portal_identities"), any(Object[].class));
        verify(jdbc).update(startsWith("UPDATE customer_portal_invitations"), any(Object[].class));
        verifyNoMoreInteractions(jdbc);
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
