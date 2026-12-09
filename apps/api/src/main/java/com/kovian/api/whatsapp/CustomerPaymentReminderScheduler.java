package com.kovian.api.whatsapp;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Enqueues the three customer-payment reminders advertised by the product.
 * Outbox idempotency keys are scoped to charge + reminder stage, so hourly
 * recovery runs cannot create duplicate notifications.
 */
@Component
public class CustomerPaymentReminderScheduler {
    private static final Logger log = LoggerFactory.getLogger(CustomerPaymentReminderScheduler.class);
    private static final DateTimeFormatter DUE_DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private final JdbcTemplate jdbc;
    private final WhatsAppAutomationService automation;

    public CustomerPaymentReminderScheduler(JdbcTemplate jdbc, WhatsAppAutomationService automation) {
        this.jdbc = jdbc;
        this.automation = automation;
    }

    @Scheduled(cron = "${kovian.payments.reminders.cron:0 0 * * * *}")
    public void enqueueDueReminders() {
        enqueueForDueDateOffset(2, "D_MINUS_2");
        enqueueForDueDateOffset(0, "DUE_DATE");
        enqueueForDueDateOffset(-3, "D_PLUS_3");
    }

    private void enqueueForDueDateOffset(int dueDateOffset, String stage) {
        List<ReminderCandidate> candidates = jdbc.query("""
            SELECT c.id AS charge_id, c.tenant_id, c.amount_minor, c.currency,
                   c.due_at, customer.full_name, customer.phone,
                   COALESCE(tz.timezone_id, 'America/Sao_Paulo') AS timezone_id
              FROM customer_payment_charges c
              JOIN customers customer
                ON customer.tenant_id = c.tenant_id AND customer.id = c.customer_id
              LEFT JOIN tenant_timezone_settings tz ON tz.tenant_id = c.tenant_id
             WHERE c.due_at IS NOT NULL
               AND c.status IN ('PENDING', 'OVERDUE')
               AND customer.status = 'ACTIVE'
               AND customer.phone IS NOT NULL AND btrim(customer.phone) <> ''
               AND (c.due_at AT TIME ZONE COALESCE(tz.timezone_id, 'America/Sao_Paulo'))::date
                   = ((now() AT TIME ZONE COALESCE(tz.timezone_id, 'America/Sao_Paulo'))::date + ?)
             ORDER BY c.tenant_id, c.due_at, c.id
             LIMIT 1000
            """, (rs, row) -> new ReminderCandidate(
                rs.getObject("charge_id", UUID.class),
                rs.getObject("tenant_id", UUID.class),
                rs.getLong("amount_minor"),
                rs.getString("currency").trim(),
                rs.getTimestamp("due_at").toInstant(),
                rs.getString("full_name"),
                rs.getString("phone"),
                rs.getString("timezone_id")
            ), dueDateOffset);

        for (ReminderCandidate candidate : candidates) {
            try {
                ZoneId zone = ZoneId.of(candidate.timezoneId());
                java.text.NumberFormat money = java.text.NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"));
                money.setCurrency(java.util.Currency.getInstance(candidate.currency()));
                String amount = money.format(BigDecimal.valueOf(candidate.amountMinor(), 2));
                String dueDate = DUE_DATE_FORMAT.withZone(zone).format(candidate.dueAt());
                automation.schedulePaymentReminder(candidate.tenantId(), candidate.chargeId(),
                    candidate.phone(), candidate.customerName(), amount, dueDate, stage);
            } catch (RuntimeException ex) {
                log.warn("Could not enqueue payment reminder for charge {} at stage {}: {}",
                    candidate.chargeId(), stage, ex.getMessage());
            }
        }
    }

    private record ReminderCandidate(
        UUID chargeId,
        UUID tenantId,
        long amountMinor,
        String currency,
        java.time.Instant dueAt,
        String customerName,
        String phone,
        String timezoneId
    ) {}
}
