package com.dev.quikkkk.modules.notification.service.impl;

import com.dev.quikkkk.modules.auth.enums.TokenType;
import com.dev.quikkkk.modules.notification.service.IEmailService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Service("resendEmailProvider")
public class ResendEmailProvider implements IEmailService {
    private final RestClient client = RestClient.builder().build();
    private final String apiKey;
    private final String from;
    private final String frontendUrl;

    public ResendEmailProvider(
            @Value("${app.email.resend.api-key:}") String apiKey,
            @Value("${app.email.resend.from:}") String from,
            @Value("${app.frontend.url:http://localhost:4200}") String frontendUrl) {
        this.apiKey = apiKey;
        this.from = from;
        this.frontendUrl = frontendUrl;
    }

    @Override @Async("emailTaskExecutor")
    public void sendVerificationEmail(String toEmail, String token) {
        send(toEmail, "KOVIAN - Confirmação de e-mail",
                "Bem-vindo ao KOVIAN!\n\nConfirme seu e-mail:\n" + frontendUrl + "/verify-email?token=" + token
                        + "\n\nEste link expira em " + TokenType.EMAIL_VERIFICATION.getTtlMinutes() + " minutos.");
    }

    @Override @Async("emailTaskExecutor")
    public void sendForgotPasswordEmail(String toEmail, String token) {
        send(toEmail, "KOVIAN - Redefinição de senha",
                "Recebemos uma solicitação para redefinir sua senha.\n\nAcesse:\n" + frontendUrl + "/reset-password?token=" + token
                        + "\n\nEste link expira em " + TokenType.PASSWORD_RESET.getTtlMinutes() + " minutos.");
    }

    @Override @Async("emailTaskExecutor")
    public void sendStudentAccessEmail(String toEmail, String studentName, String temporaryPassword) {
        send(toEmail, "KOVIAN - Seu acesso",
                "Olá, " + studentName + "!\n\nSeu acesso foi criado pelo seu treinador.\n\nE-mail: " + toEmail
                        + "\nSenha temporária: " + temporaryPassword + "\n\nAcesse: " + frontendUrl + "/login\n\nAltere sua senha após o primeiro acesso.");
    }

    private void send(String toEmail, String subject, String text) {
        if (apiKey.isBlank() || from.isBlank()) throw new IllegalStateException("Resend email provider is not configured.");
        client.post().uri("https://api.resend.com/emails")
                .header("Authorization", "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("from", from, "to", new String[]{toEmail}, "subject", subject, "text", text))
                .retrieve().toBodilessEntity();
    }
}
