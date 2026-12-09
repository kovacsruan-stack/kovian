package com.kovian.api.whatsapp;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Automations linking WhatsApp messaging with CRM, Scheduling, Kids and Finance.
 */
@Service
public class WhatsAppAutomationService {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM 'às' HH:mm")
            .withZone(ZoneId.of("America/Sao_Paulo"));

    private final WhatsAppOutboxService outboxService;

    public WhatsAppAutomationService(WhatsAppOutboxService outboxService) {
        this.outboxService = outboxService;
    }

    public WhatsAppOutboxService.OutboxItem scheduleBookingConfirmation(
            UUID tenantId,
            UUID bookingId,
            String customerPhone,
            String customerName,
            String serviceName,
            Instant startTime
    ) {
        String formattedTime = startTime != null ? TIME_FORMAT.format(startTime) : "no horário combinado";
        String message = String.format(
            "Olá, %s! Seu agendamento para '%s' no Studio RK foi confirmado para %s. Estamos ansiosos para te receber! Qualquer dúvida, responda por aqui. 💪",
            customerName != null ? customerName : "Aluno",
            serviceName != null ? serviceName : "Treino",
            formattedTime
        );
        String idempotencyKey = "booking-conf-" + bookingId;
        return outboxService.enqueueMessage(tenantId, customerPhone, message, "BOOKING_CONFIRMATION", idempotencyKey);
    }

    public WhatsAppOutboxService.OutboxItem scheduleSessionReminder(
            UUID tenantId,
            UUID sessionId,
            String customerPhone,
            String customerName,
            String sessionTitle,
            Instant sessionTime
    ) {
        String formattedTime = sessionTime != null ? TIME_FORMAT.format(sessionTime) : "hoje";
        String message = String.format(
            "Lembrete Studio RK: Olá, %s! Lembramos que sua sessão de '%s' está marcada para %s. Prepare sua água e venha focado! Até logo! 🏋️‍♂️",
            customerName != null ? customerName : "Aluno",
            sessionTitle != null ? sessionTitle : "Treino Personalizado",
            formattedTime
        );
        String idempotencyKey = "session-rem-" + sessionId + "-" + (sessionTime != null ? sessionTime.getEpochSecond() : "0");
        return outboxService.enqueueMessage(tenantId, customerPhone, message, "SCHEDULE_REMINDER", idempotencyKey);
    }

    public WhatsAppOutboxService.OutboxItem schedulePaymentReminder(
            UUID tenantId,
            UUID documentId,
            String customerPhone,
            String customerName,
            String amountFormatted,
            String dueDate
    ) {
        String message = String.format(
            "Olá, %s! Passando para lembrar da renovação da sua mensalidade no Studio RK (%s) com vencimento em %s. Para sua comodidade, você pode solicitar a chave PIX ou o link de pagamento por aqui. Agradecemos a parceria! 🙏",
            customerName != null ? customerName : "Aluno",
            amountFormatted != null ? amountFormatted : "plano atual",
            dueDate != null ? dueDate : "breve"
        );
        String idempotencyKey = "payment-rem-" + documentId;
        return outboxService.enqueueMessage(tenantId, customerPhone, message, "PAYMENT_REMINDER", idempotencyKey);
    }

    public WhatsAppOutboxService.OutboxItem schedulePaymentReminder(
            UUID tenantId, UUID chargeId, String customerPhone, String customerName,
            String amountFormatted, String dueDate, String reminderStage
    ) {
        String message = String.format(
            "OlÃ¡, %s! Lembramos que sua cobranÃ§a no Studio RK (%s) vence em %s. Para sua comodidade, solicite a chave PIX ou o link de pagamento por aqui.",
            customerName != null ? customerName : "Aluno",
            amountFormatted != null ? amountFormatted : "plano atual",
            dueDate != null ? dueDate : "breve"
        );
        String stage = reminderStage == null || reminderStage.isBlank() ? "manual" : reminderStage.trim();
        return outboxService.enqueueMessage(tenantId, customerPhone, message, "PAYMENT_REMINDER",
            "payment-rem-" + chargeId + "-" + stage);
    }

    public WhatsAppOutboxService.OutboxItem schedulePaymentConfirmation(
            UUID tenantId, UUID chargeId, String customerPhone, String customerName,
            String amountFormatted, String paidAt
    ) {
        String message = String.format(
            "OlÃ¡, %s! Confirmamos o recebimento de %s no Studio RK em %s. Obrigado!",
            customerName != null ? customerName : "Aluno",
            amountFormatted != null ? amountFormatted : "seu pagamento",
            paidAt != null ? paidAt : "hoje"
        );
        return outboxService.enqueueMessage(tenantId, customerPhone, message,
            "PAYMENT_CONFIRMATION", "payment-confirm-" + chargeId);
    }

    public WhatsAppOutboxService.OutboxItem scheduleFuncionalKidsNotice(
            UUID tenantId,
            String guardianPhone,
            String childName,
            String customNotice
    ) {
        String message = String.format(
            "Studio RK · Funcional Kids 🌟: Olá! Comunicado sobre o(a) aluno(a) %s: %s Qualquer dúvida, estamos à disposição!",
            childName != null ? childName : "aluno",
            customNotice != null ? customNotice : "A aula de hoje foi excelente!"
        );
        String idempotencyKey = "kids-notice-" + UUID.randomUUID();
        return outboxService.enqueueMessage(tenantId, guardianPhone, message, "FUNCIONAL_KIDS", idempotencyKey);
    }
}
