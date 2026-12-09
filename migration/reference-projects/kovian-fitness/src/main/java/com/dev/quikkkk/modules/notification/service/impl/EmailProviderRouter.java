package com.dev.quikkkk.modules.notification.service.impl;

import com.dev.quikkkk.modules.notification.service.IEmailService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

@Service
@Primary
public class EmailProviderRouter implements IEmailService {
    private final IEmailService smtp;
    private final IEmailService resend;
    private final String provider;

    public EmailProviderRouter(
            @Qualifier("smtpEmailProvider") IEmailService smtp,
            @Qualifier("resendEmailProvider") IEmailService resend,
            @Value("${app.email.provider:SMTP}") String provider) {
        this.smtp = smtp;
        this.resend = resend;
        this.provider = provider == null ? "SMTP" : provider.trim().toUpperCase();
    }

    private IEmailService selected() {
        return switch (provider) {
            case "RESEND" -> resend;
            case "SMTP" -> smtp;
            default -> throw new IllegalStateException("Unsupported email provider: " + provider);
        };
    }

    @Override
    public void sendVerificationEmail(String toEmail, String token) {
        selected().sendVerificationEmail(toEmail, token);
    }

    @Override
    public void sendForgotPasswordEmail(String toEmail, String token) {
        selected().sendForgotPasswordEmail(toEmail, token);
    }

    @Override
    public void sendStudentAccessEmail(String toEmail, String studentName, String temporaryPassword) {
        selected().sendStudentAccessEmail(toEmail, studentName, temporaryPassword);
    }
}
