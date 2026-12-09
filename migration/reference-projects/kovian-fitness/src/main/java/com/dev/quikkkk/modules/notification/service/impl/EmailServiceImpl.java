package com.dev.quikkkk.modules.notification.service.impl;

import com.dev.quikkkk.modules.notification.entity.EmailFailureLog;
import com.dev.quikkkk.modules.notification.enums.EmailType;
import com.dev.quikkkk.modules.auth.enums.TokenType;
import com.dev.quikkkk.core.exception.InvalidEmailAddressException;
import com.dev.quikkkk.modules.notification.repository.IEmailFailureLogRepository;
import com.dev.quikkkk.modules.notification.service.IEmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.regex.Pattern;

@Service("smtpEmailProvider") @RequiredArgsConstructor @Slf4j
public class EmailServiceImpl implements IEmailService {
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+[.][A-Za-z]{2,}$");
    private final JavaMailSender mailSender;
    private final IEmailFailureLogRepository failureLogRepository;
    @Value("${app.frontend.url:http://localhost:4200}") private String frontendUrl;
    @Value("${spring.mail.username:}") private String fromEmail;
    @Value("${app.email.retry-delay-minutes:5}") private int retryDelayMinutes;
    @Value("${app.email.max-retry-attempts}") private int retryAttempts;
    @Override @Async("emailTaskExecutor") public void sendVerificationEmail(String toEmail,String token){send(toEmail,EmailType.VERIFICATION,buildVerificationMessage(toEmail,token));}
    @Override @Async("emailTaskExecutor") public void sendForgotPasswordEmail(String toEmail,String token){send(toEmail,EmailType.PASSWORD_RESET,buildForgotPasswordMessage(toEmail,token));}
    @Override @Async("emailTaskExecutor") public void sendStudentAccessEmail(String toEmail,String studentName,String temporaryPassword){send(toEmail,EmailType.WELCOME,buildStudentAccessMessage(toEmail,studentName,temporaryPassword));}
    private void send(String toEmail,EmailType type,SimpleMailMessage message){validateEmailAddress(toEmail);try{mailSender.send(message);log.info("Email sent: type={}, recipient={}",type,toEmail);}catch(MailException ex){log.error("Email send failed: type={}, recipient={}",type,toEmail,ex);handleEmailFailure(toEmail,type,"Mail send failed",ex);}catch(Exception ex){log.error("Unexpected email error: type={}, recipient={}",type,toEmail,ex);handleEmailFailure(toEmail,type,"Unexpected error",ex);}}
    private SimpleMailMessage buildVerificationMessage(String toEmail,String token){SimpleMailMessage m=new SimpleMailMessage();setFromIfConfigured(m);m.setTo(toEmail);m.setSubject("FitHub - Confirmação de e-mail");m.setText(String.format("Bem-vindo ao FitHub!\n\nConfirme seu e-mail:\n%s\n\nEste link expira em %d minutos.\n\nAtenciosamente,\nTeam RK",frontendUrl+"/verify-email?token="+token,TokenType.EMAIL_VERIFICATION.getTtlMinutes()));return m;}
    private SimpleMailMessage buildForgotPasswordMessage(String toEmail,String token){SimpleMailMessage m=new SimpleMailMessage();setFromIfConfigured(m);m.setTo(toEmail);m.setSubject("FitHub - Redefinição de senha");m.setText(String.format("Recebemos uma solicitação para redefinir sua senha.\n\nAcesse:\n%s\n\nEste link expira em %d minutos.\n\nAtenciosamente,\nTeam RK",frontendUrl+"/reset-password?token="+token,TokenType.PASSWORD_RESET.getTtlMinutes()));return m;}
    private SimpleMailMessage buildStudentAccessMessage(String toEmail,String studentName,String temporaryPassword){SimpleMailMessage m=new SimpleMailMessage();setFromIfConfigured(m);m.setTo(toEmail);m.setSubject("Team RK - Seu acesso");m.setText(String.format("Olá, %s!\n\nSeu acesso ao aplicativo Team RK foi criado pelo seu treinador.\n\nE-mail: %s\nSenha temporária: %s\n\nAcesse: %s/login\n\nPor segurança, altere sua senha após o primeiro acesso.\n\nAtenciosamente,\nTreinador Ruan\nTeam RK",studentName,toEmail,temporaryPassword,frontendUrl));return m;}
    private void setFromIfConfigured(SimpleMailMessage message){if(fromEmail!=null&&!fromEmail.isBlank())message.setFrom(fromEmail.trim());}
    private void validateEmailAddress(String email){if(email==null||email.isBlank()||!EMAIL_PATTERN.matcher(email.trim()).matches())throw new InvalidEmailAddressException(email);}
    private void handleEmailFailure(String toEmail,EmailType emailType,String reason,Throwable cause){try{failureLogRepository.save(EmailFailureLog.builder().recipientEmail(toEmail).emailType(emailType).failureReason(reason).errorMessage(cause.getMessage()).attemptCount(1).retryScheduled(true).nextRetryAt(LocalDateTime.now().plusMinutes(Math.min((long)Math.pow(2,retryAttempts)*retryDelayMinutes,60))).lastAttemptAt(LocalDateTime.now()).createdBy("SYSTEM").build());}catch(Exception ex){log.error("Failed to save email failure log",ex);}}
}