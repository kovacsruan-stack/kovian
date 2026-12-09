package com.kovian.api.whatsapp;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages WhatsApp conversations and message threads, with automatic customer linking.
 */
@Service
public class WhatsAppConversationService {
    private final JdbcTemplate jdbcTemplate;

    public WhatsAppConversationService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public record ConversationSummary(
            UUID id,
            UUID tenantId,
            UUID instanceId,
            UUID customerId,
            String customerName,
            String remoteJid,
            String contactName,
            String contactPhone,
            int unreadCount,
            String lastMessageText,
            Instant lastMessageAt,
            Instant createdAt
    ) {}

    public record MessageItem(
            UUID id,
            UUID tenantId,
            UUID conversationId,
            String direction,
            String senderPhone,
            String recipientPhone,
            String messageText,
            String externalMessageId,
            String deliveryStatus,
            String category,
            String errorMessage,
            Instant sentAt,
            Instant deliveredAt,
            Instant readAt,
            Instant createdAt
    ) {}

    @Transactional(readOnly = true)
    public List<ConversationSummary> listConversations(UUID tenantId, int limit, int offset) {
        int boundedLimit = Math.max(1, Math.min(limit, 100));
        int boundedOffset = Math.max(0, offset);

        return jdbcTemplate.query("""
            SELECT c.id, c.tenant_id, c.instance_id, c.customer_id, cust.full_name AS customer_name,
                   c.remote_jid, c.contact_name, c.contact_phone, c.unread_count,
                   c.last_message_text, c.last_message_at, c.created_at
              FROM public.whatsapp_conversations c
         LEFT JOIN public.customers cust ON cust.id = c.customer_id
             WHERE c.tenant_id = ?
             ORDER BY c.last_message_at DESC
             LIMIT ? OFFSET ?
            """,
            (rs, rowNum) -> new ConversationSummary(
                rs.getObject("id", UUID.class),
                rs.getObject("tenant_id", UUID.class),
                rs.getObject("instance_id", UUID.class),
                rs.getObject("customer_id", UUID.class),
                rs.getString("customer_name"),
                rs.getString("remote_jid"),
                rs.getString("contact_name"),
                rs.getString("contact_phone"),
                rs.getInt("unread_count"),
                rs.getString("last_message_text"),
                rs.getTimestamp("last_message_at").toInstant(),
                rs.getTimestamp("created_at").toInstant()
            ),
            tenantId, boundedLimit, boundedOffset
        );
    }

    @Transactional(readOnly = true)
    public List<MessageItem> listMessages(UUID tenantId, UUID conversationId, int limit, int offset) {
        int boundedLimit = Math.max(1, Math.min(limit, 100));
        int boundedOffset = Math.max(0, offset);

        return jdbcTemplate.query("""
            SELECT id, tenant_id, conversation_id, direction, sender_phone, recipient_phone,
                   message_text, external_message_id, delivery_status, category, error_message,
                   sent_at, delivered_at, read_at, created_at
              FROM public.whatsapp_messages
             WHERE tenant_id = ? AND conversation_id = ?
             ORDER BY created_at ASC
             LIMIT ? OFFSET ?
            """,
            (rs, rowNum) -> new MessageItem(
                rs.getObject("id", UUID.class),
                rs.getObject("tenant_id", UUID.class),
                rs.getObject("conversation_id", UUID.class),
                rs.getString("direction"),
                rs.getString("sender_phone"),
                rs.getString("recipient_phone"),
                rs.getString("message_text"),
                rs.getString("external_message_id"),
                rs.getString("delivery_status"),
                rs.getString("category"),
                rs.getString("error_message"),
                rs.getTimestamp("sent_at") != null ? rs.getTimestamp("sent_at").toInstant() : null,
                rs.getTimestamp("delivered_at") != null ? rs.getTimestamp("delivered_at").toInstant() : null,
                rs.getTimestamp("read_at") != null ? rs.getTimestamp("read_at").toInstant() : null,
                rs.getTimestamp("created_at").toInstant()
            ),
            tenantId, conversationId, boundedLimit, boundedOffset
        );
    }

    @Transactional
    public UUID findOrCreateConversation(
            UUID tenantId,
            UUID instanceId,
            String remoteJid,
            String contactPhone,
            String contactName
    ) {
        List<UUID> existing = jdbcTemplate.query("""
            SELECT id FROM public.whatsapp_conversations
             WHERE tenant_id = ? AND remote_jid = ?
            """,
            (rs, rowNum) -> rs.getObject("id", UUID.class),
            tenantId, remoteJid
        );

        if (!existing.isEmpty()) {
            return existing.get(0);
        }

        UUID conversationId = UUID.randomUUID();
        UUID customerId = lookupCustomerByPhone(tenantId, contactPhone);

        jdbcTemplate.update("""
            INSERT INTO public.whatsapp_conversations (
                id, tenant_id, instance_id, customer_id, remote_jid,
                contact_name, contact_phone, unread_count, last_message_text,
                last_message_at, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, 0, '', now(), now(), now())
            ON CONFLICT (tenant_id, remote_jid) DO UPDATE SET updated_at = now()
            """,
            conversationId, tenantId, instanceId, customerId, remoteJid,
            contactName != null ? contactName : contactPhone, contactPhone
        );

        return conversationId;
    }

    @Transactional
    public MessageItem recordMessage(
            UUID tenantId,
            UUID conversationId,
            String direction,
            String senderPhone,
            String recipientPhone,
            String messageText,
            String externalMessageId,
            String deliveryStatus,
            String category,
            String idempotencyKey
    ) {
        UUID messageId = UUID.randomUUID();
        Instant now = Instant.now();

        jdbcTemplate.update("""
            INSERT INTO public.whatsapp_messages (
                id, tenant_id, conversation_id, direction, sender_phone, recipient_phone,
                message_text, external_message_id, delivery_status, category,
                idempotency_key, sent_at, created_at, updated_at
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, now(), now())
            """,
            messageId, tenantId, conversationId, direction, senderPhone, recipientPhone,
            messageText, externalMessageId, deliveryStatus, category,
            idempotencyKey, "SENT".equalsIgnoreCase(deliveryStatus) ? Timestamp.from(now) : null
        );

        // Update conversation summary
        jdbcTemplate.update("""
            UPDATE public.whatsapp_conversations
               SET last_message_text = ?,
                   last_message_at = now(),
                   unread_count = CASE WHEN ? = 'INBOUND' THEN unread_count + 1 ELSE unread_count END,
                   updated_at = now()
             WHERE id = ?
            """,
            messageText.length() > 200 ? messageText.substring(0, 197) + "..." : messageText,
            direction,
            conversationId
        );

        return new MessageItem(
            messageId, tenantId, conversationId, direction, senderPhone, recipientPhone,
            messageText, externalMessageId, deliveryStatus, category, null,
            "SENT".equalsIgnoreCase(deliveryStatus) ? now : null, null, null, now
        );
    }

    @Transactional
    public void updateMessageDeliveryStatus(String externalMessageId, String status) {
        if (externalMessageId == null || externalMessageId.isBlank()) return;

        jdbcTemplate.update("""
            UPDATE public.whatsapp_messages
               SET delivery_status = ?,
                   delivered_at = CASE WHEN ? = 'DELIVERED' THEN now() ELSE delivered_at END,
                   read_at = CASE WHEN ? = 'READ' THEN now() ELSE read_at END,
                   updated_at = now()
             WHERE external_message_id = ?
            """,
            status, status, status, externalMessageId
        );
    }

    private UUID lookupCustomerByPhone(UUID tenantId, String phone) {
        if (phone == null || phone.isBlank()) return null;
        String digits = phone.replaceAll("[^0-9]", "");
        if (digits.length() > 8) {
            String suffix = digits.substring(Math.max(0, digits.length() - 8));
            List<UUID> matched = jdbcTemplate.query("""
                SELECT id FROM public.customers
                 WHERE tenant_id = ? AND phone LIKE ?
                 LIMIT 1
                """,
                (rs, rowNum) -> rs.getObject("id", UUID.class),
                tenantId, "%" + suffix
            );
            if (!matched.isEmpty()) return matched.get(0);
        }
        return null;
    }
}
