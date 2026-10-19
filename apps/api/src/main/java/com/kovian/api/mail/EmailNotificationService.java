package com.kovian.api.mail;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Transactional email service supporting Resend and safe local fallback.
 *
 * When RESEND_API_KEY or RESEND_FROM_EMAIL is unconfigured, operations
 * succeed safely without throwing unhandled exceptions, returning an
 * UNCONFIGURED status. Secrets are never logged or leaked in error responses.
 */
@Service
public class EmailNotificationService {
    private static final Logger LOGGER = LoggerFactory.getLogger(EmailNotificationService.class);
    private static final String RESEND_API_ENDPOINT = "https://api.resend.com/emails";

    private final String resendApiKey;
    private final String fromEmail;
    private final boolean emailEnabled;
    private final HttpClient httpClient;

    @org.springframework.beans.factory.annotation.Autowired
    public EmailNotificationService(
            @Value("${kovian.email.resend-api-key:${RESEND_API_KEY:}}") String resendApiKey,
            @Value("${kovian.email.from-email:${RESEND_FROM_EMAIL:${RESEND_FROM:}}}") String fromEmail,
            @Value("${kovian.email.enabled:${KOVIAN_EMAIL_ENABLED:false}}") boolean emailEnabled
    ) {
        this(resendApiKey, fromEmail, emailEnabled, HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
    }

    public EmailNotificationService(
            String resendApiKey,
            String fromEmail,
            boolean emailEnabled,
            HttpClient httpClient
    ) {
        this.resendApiKey = resendApiKey == null ? "" : resendApiKey.trim();
        this.fromEmail = fromEmail == null ? "" : fromEmail.trim();
        this.emailEnabled = emailEnabled;
        this.httpClient = httpClient;
    }

    public boolean isConfigured() {
        return emailEnabled && !resendApiKey.isBlank() && !fromEmail.isBlank();
    }

    public EmailDispatchResult sendEmail(String toEmail, EmailTemplateBuilder.EmailContent content) {
        if (toEmail == null || toEmail.isBlank()) {
            return EmailDispatchResult.failed("Destinatário de e-mail não informado.");
        }
        String recipient = toEmail.trim().toLowerCase();

        if (!isConfigured()) {
            LOGGER.info("Email dispatch to [{}] skipped: provider unconfigured or disabled.", maskEmail(recipient));
            return EmailDispatchResult.unconfigured(
                "Provedor de e-mail (Resend) não configurado ou desabilitado. O link seguro deve ser compartilhado manualmente."
            );
        }

        try {
            String jsonPayload = String.format(
                "{\"from\":%s,\"to\":[%s],\"subject\":%s,\"html\":%s,\"text\":%s}",
                escapeJson(fromEmail),
                escapeJson(recipient),
                escapeJson(content.subject()),
                escapeJson(content.htmlBody()),
                escapeJson(content.textBody())
            );

            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(RESEND_API_ENDPOINT))
                .timeout(Duration.ofSeconds(6))
                .header("Authorization", "Bearer " + resendApiKey)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                LOGGER.info("Email dispatched successfully to [{}] via Resend.", maskEmail(recipient));
                return EmailDispatchResult.sent(response.body());
            } else {
                LOGGER.warn("Resend API rejected email to [{}] with HTTP {}.", maskEmail(recipient), response.statusCode());
                return EmailDispatchResult.failed("O provedor Resend recusou o envio (HTTP " + response.statusCode() + ").");
            }
        } catch (Exception e) {
            LOGGER.error("Failed to dispatch email to [{}] due to network/provider error.", maskEmail(recipient));
            return EmailDispatchResult.failed("Falha de comunicação com o provedor de e-mail.");
        }
    }

    public EmailDispatchResult sendCustomerPortalActivation(
            String toEmail,
            String customerName,
            String companyName,
            String activationUrl
    ) {
        EmailTemplateBuilder.EmailContent content = EmailTemplateBuilder.buildCustomerActivationEmail(
            customerName, companyName, activationUrl
        );
        return sendEmail(toEmail, content);
    }

    public EmailDispatchResult sendPasswordReset(
            String toEmail,
            String customerName,
            String resetUrl
    ) {
        EmailTemplateBuilder.EmailContent content = EmailTemplateBuilder.buildPasswordResetEmail(
            customerName, resetUrl
        );
        return sendEmail(toEmail, content);
    }

    public EmailDispatchResult sendTeamInvitation(
            String toEmail,
            String inviterName,
            String companyName,
            String role,
            String inviteUrl
    ) {
        EmailTemplateBuilder.EmailContent content = EmailTemplateBuilder.buildTeamInvitationEmail(
            inviterName, companyName, role, inviteUrl
        );
        return sendEmail(toEmail, content);
    }

    private static String maskEmail(String email) {
        if (email == null || !email.contains("@")) return "***";
        int atIndex = email.indexOf('@');
        if (atIndex <= 2) return "*@" + email.substring(atIndex + 1);
        return email.substring(0, 2) + "***@" + email.substring(atIndex + 1);
    }

    private static String escapeJson(String value) {
        if (value == null) return "\"\"";
        StringBuilder sb = new StringBuilder("\"");
        for (char c : value.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < ' ') {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append("\"");
        return sb.toString();
    }
}
