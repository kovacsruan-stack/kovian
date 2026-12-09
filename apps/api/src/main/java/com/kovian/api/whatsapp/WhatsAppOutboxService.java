package com.kovian.api.whatsapp;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reliable Outbox queue service for WhatsApp messages.
 * Prevents synchronous network blocking on user transactions,
 * guarantees idempotency and handles progressive backoff retries.
 */
@Service
public class WhatsAppOutboxService {
    private static final Logger log = LoggerFactory.getLogger(WhatsAppOutboxService.class);
    private static final int MAX_RETRIES = 3;

    private final JdbcTemplate jdbcTemplate;
    private final EvolutionApiClient apiClient;
    private final WhatsAppConversationService conversationService;
    private final WhatsAppInstanceService instanceService;

    @Value("${kovian.whatsapp.evolution.send-enabled:false}")
    private boolean sendEnabled;

    public WhatsAppOutboxService(
            JdbcTemplate jdbcTemplate,
            EvolutionApiClient apiClient,
            WhatsAppConversationService conversationService,
            WhatsAppInstanceService instanceService
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.apiClient = apiClient;
        this.conversationService = conversationService;
        this.instanceService = instanceService;
    }

    public record OutboxItem(
            UUID id,
            UUID tenantId,
            UUID instanceId,
            UUID messageId,
            String phoneNumber,
            String messageText,
            String category,
            String status,
            int retryCount,
            int maxRetries,
            Instant nextAttemptAt,
            String errorMessage,
            String idempotencyKey,
            Instant createdAt
    ) {}

    @Transactional
    public OutboxItem enqueueMessage(
            UUID tenantId,
            String recipientPhone,
            String messageText,
            String category,
            String idempotencyKey
    ) {
        String safeIdem = (idempotencyKey != null && !idempotencyKey.isBlank())
                ? idempotencyKey.trim()
                : UUID.randomUUID().toString();

        // Check if message with this idempotency key already exists for tenant
        List<OutboxItem> existing = jdbcTemplate.query("""
            SELECT id, tenant_id, instance_id, message_id, phone_number, message_text,
                   category, status, retry_count, max_retries, next_attempt_at, error_message,
                   idempotency_key, created_at
              FROM public.whatsapp_outbox
             WHERE tenant_id = ? AND idempotency_key = ?
            """,
            (rs, rowNum) -> new OutboxItem(
                rs.getObject("id", UUID.class),
                rs.getObject("tenant_id", UUID.class),
                rs.getObject("instance_id", UUID.class),
                rs.getObject("message_id", UUID.class),
                rs.getString("phone_number"),
                rs.getString("message_text"),
                rs.getString("category"),
                rs.getString("status"),
                rs.getInt("retry_count"),
                rs.getInt("max_retries"),
                rs.getTimestamp("next_attempt_at").toInstant(),
                rs.getString("error_message"),
                rs.getString("idempotency_key"),
                rs.getTimestamp("created_at").toInstant()
            ),
            tenantId, safeIdem
        );

        if (!existing.isEmpty()) {
            return existing.get(0);
        }

        var instance = instanceService.getOrCreateTenantInstance(tenantId, null);
        String remoteJid = EvolutionApiClient.normalizeBrazilianPhone(recipientPhone) + "@s.whatsapp.net";
        UUID conversationId = conversationService.findOrCreateConversation(
            tenantId, instance.id(), remoteJid, recipientPhone, null
        );

        var message = conversationService.recordMessage(
            tenantId, conversationId, "OUTBOUND", instance.phoneNumber(), recipientPhone,
            messageText, null, "PENDING", category, safeIdem
        );

        UUID outboxId = UUID.randomUUID();
        Instant now = Instant.now();

        jdbcTemplate.update("""
            INSERT INTO public.whatsapp_outbox (
                id, tenant_id, instance_id, message_id, phone_number, message_text,
                category, status, retry_count, max_retries, next_attempt_at,
                idempotency_key, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, 'PENDING', 0, ?, now(), ?, now(), now())
            """,
            outboxId, tenantId, instance.id(), message.id(), recipientPhone, messageText,
            category != null ? category : "MANUAL", MAX_RETRIES, safeIdem
        );

        return new OutboxItem(
            outboxId, tenantId, instance.id(), message.id(), recipientPhone, messageText,
            category != null ? category : "MANUAL", "PENDING", 0, MAX_RETRIES, now, null, safeIdem, now
        );
    }

    /**
     * Dispatches pending outbox messages periodically.
     */
    @Scheduled(fixedDelay = 5000)
    public void processOutboxQueue() {
        if (!sendEnabled || !apiClient.isConfigured()) return;

        List<OutboxItem> pending = jdbcTemplate.query("""
            SELECT id, tenant_id, instance_id, message_id, phone_number, message_text,
                   category, status, retry_count, max_retries, next_attempt_at, error_message,
                   idempotency_key, created_at
              FROM public.whatsapp_outbox
             WHERE status = 'PENDING' AND next_attempt_at <= now()
             ORDER BY created_at ASC
             LIMIT 10
            """,
            (rs, rowNum) -> new OutboxItem(
                rs.getObject("id", UUID.class),
                rs.getObject("tenant_id", UUID.class),
                rs.getObject("instance_id", UUID.class),
                rs.getObject("message_id", UUID.class),
                rs.getString("phone_number"),
                rs.getString("message_text"),
                rs.getString("category"),
                rs.getString("status"),
                rs.getInt("retry_count"),
                rs.getInt("max_retries"),
                rs.getTimestamp("next_attempt_at").toInstant(),
                rs.getString("error_message"),
                rs.getString("idempotency_key"),
                rs.getTimestamp("created_at").toInstant()
            )
        );

        for (OutboxItem item : pending) {
            dispatchSingleOutboxItem(item);
        }
    }

    public void dispatchSingleOutboxItem(OutboxItem item) {
        if (!sendEnabled || !apiClient.isConfigured()) {
            log.info("WhatsApp outbound dispatch is disabled; outbox item {} remains queued.", item.id());
            return;
        }
        // Mark as PROCESSING
        int claimed = jdbcTemplate.update("""
            UPDATE public.whatsapp_outbox
               SET status = 'PROCESSING', updated_at = now()
             WHERE id = ? AND status = 'PENDING'
            """,
            item.id()
        );
        if (claimed != 1) {
            log.debug("WhatsApp outbox item {} was claimed by another worker or is no longer pending.", item.id());
            return;
        }

        try {
            EvolutionApiClient.SendResult sendResult = apiClient.sendText(
                item.phoneNumber(), item.messageText()
            );

            // Extract external message ID if present in response
            String externalId = null;
            if (sendResult.providerResponse() != null) {
                Object keyObj = sendResult.providerResponse().get("key");
                if (keyObj instanceof java.util.Map<?, ?> keyMap && keyMap.get("id") instanceof String extId) {
                    externalId = extId;
                } else if (sendResult.providerResponse().get("id") instanceof String extId) {
                    externalId = extId;
                }
            }

            // Mark outbox as SENT
            jdbcTemplate.update("""
                UPDATE public.whatsapp_outbox
                   SET status = 'SENT', updated_at = now()
                 WHERE id = ?
                """,
                item.id()
            );

            // Update message record
            jdbcTemplate.update("""
                UPDATE public.whatsapp_messages
                   SET delivery_status = 'SENT',
                       external_message_id = COALESCE(?, external_message_id),
                       sent_at = now(),
                       updated_at = now()
                 WHERE id = ?
                """,
                externalId, item.messageId()
            );
        } catch (Exception ex) {
            int newRetry = item.retryCount() + 1;
            boolean willRetry = newRetry < item.maxRetries();
            String newStatus = willRetry ? "PENDING" : "FAILED";
            // Exponential backoff: 30s, 2m, 8m
            long backoffSeconds = (long) Math.pow(4, newRetry) * 10;
            Instant nextAttempt = Instant.now().plus(Duration.ofSeconds(backoffSeconds));

            log.warn("Failed to dispatch WhatsApp outbox item {}: {}. Will retry? {}", item.id(), ex.getMessage(), willRetry);

            jdbcTemplate.update("""
                UPDATE public.whatsapp_outbox
                   SET status = ?,
                       retry_count = ?,
                       next_attempt_at = ?,
                       error_message = ?,
                       updated_at = now()
                 WHERE id = ?
                """,
                newStatus, newRetry, Timestamp.from(nextAttempt), ex.getMessage(), item.id()
            );

            if (!willRetry) {
                jdbcTemplate.update("""
                    UPDATE public.whatsapp_messages
                       SET delivery_status = 'FAILED',
                           error_message = ?,
                           updated_at = now()
                     WHERE id = ?
                    """,
                    ex.getMessage(), item.messageId()
                );
            }
        }
    }
}
