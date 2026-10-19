package com.kovian.api.mail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;

class EmailNotificationServiceTest {

    @Test
    void unconfiguredServiceFailsGracefullyWithoutNetworkCalls() {
        HttpClient httpClient = mock(HttpClient.class);
        EmailNotificationService service = new EmailNotificationService("", "", false, httpClient);

        assertFalse(service.isConfigured());

        EmailDispatchResult result = service.sendCustomerPortalActivation(
            "cliente@exemplo.com", "João Silva", "Studio Wellness", "https://kovian.app/ativar?t=xyz"
        );

        assertEquals("UNCONFIGURED", result.status());
        assertTrue(result.isSuccessfulOrExpected());
        assertTrue(result.detail().contains("não configurado"));
        verifyNoInteractions(httpClient);
    }

    @Test
    void configuredServiceDispatchesCorrectPayloadViaResend() throws IOException, InterruptedException {
        HttpClient httpClient = mock(HttpClient.class);
        @SuppressWarnings("unchecked")
        HttpResponse<String> mockResponse = mock(HttpResponse.class);
        when(mockResponse.statusCode()).thenReturn(200);
        when(mockResponse.body()).thenReturn("{\"id\":\"msg_12345\"}");
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
            .thenReturn(mockResponse);

        EmailNotificationService service = new EmailNotificationService(
            "re_test_key_abc123", "KOVIAN <notificacoes@kovian.com.br>", true, httpClient
        );

        assertTrue(service.isConfigured());

        EmailDispatchResult result = service.sendPasswordReset(
            "usuario@exemplo.com", "Maria Santos", "https://kovian.app/reset?t=abc"
        );

        assertEquals("SENT", result.status());
        assertEquals("{\"id\":\"msg_12345\"}", result.providerMessageId());
    }

    @Test
    void providerRejectionReturnsFailedStatusWithoutCrashing() throws IOException, InterruptedException {
        HttpClient httpClient = mock(HttpClient.class);
        @SuppressWarnings("unchecked")
        HttpResponse<String> mockResponse = mock(HttpResponse.class);
        when(mockResponse.statusCode()).thenReturn(422);
        when(mockResponse.body()).thenReturn("{\"message\":\"Domain not verified\"}");
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
            .thenReturn(mockResponse);

        EmailNotificationService service = new EmailNotificationService(
            "re_test_key_abc123", "noreply@unverified.test", true, httpClient
        );

        EmailDispatchResult result = service.sendTeamInvitation(
            "colega@exemplo.com", "Ruan Kovacs", "Clinica Beta", "MANAGER", "https://kovian.app/convite?t=123"
        );

        assertEquals("FAILED", result.status());
        assertTrue(result.detail().contains("recusou o envio"));
    }

    @Test
    void templateBuilderGeneratesSanitizedAndResponsiveContent() {
        EmailTemplateBuilder.EmailContent activation = EmailTemplateBuilder.buildCustomerActivationEmail(
            "Carlos & Amigos <script>", "Barbearia Nova", "https://kovian.app/cliente/ativar?token=safe"
        );

        assertNotNull(activation.subject());
        assertTrue(activation.subject().contains("Barbearia Nova"));
        // HTML escaping
        assertTrue(activation.htmlBody().contains("Carlos &amp; Amigos &lt;script&gt;"));
        assertFalse(activation.htmlBody().contains("<script>"));
        assertTrue(activation.htmlBody().contains("https://kovian.app/cliente/ativar?token=safe"));
        assertTrue(activation.textBody().contains("https://kovian.app/cliente/ativar?token=safe"));

        EmailTemplateBuilder.EmailContent reset = EmailTemplateBuilder.buildPasswordResetEmail(
            "Ana Clara", "https://kovian.app/reset?token=xyz"
        );
        assertTrue(reset.subject().contains("Redefinição de senha"));
        assertTrue(reset.htmlBody().contains("Ana Clara"));
        assertTrue(reset.htmlBody().contains("2 horas"));

        EmailTemplateBuilder.EmailContent team = EmailTemplateBuilder.buildTeamInvitationEmail(
            "Dra. Marina", "Consultório Central", "STAFF", "https://kovian.app/team/accept"
        );
        assertTrue(team.subject().contains("Consultório Central"));
        assertTrue(team.htmlBody().contains("Profissional / Atendimento"));
    }
}
