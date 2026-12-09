package com.kovian.api.whatsapp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Validates, normalizes and idempotently processes Evolution API webhooks.
 */
@Service
public class WhatsAppWebhookService {
    private static final Logger log = LoggerFactory.getLogger(WhatsAppWebhookService.class);

    private final JdbcTemplate jdbcTemplate;
    private final WhatsAppInstanceService instanceService;
    private final WhatsAppConversationService conversationService;
    private final ObjectMapper objectMapper;
    private final String expectedApiKey;
    private final String expectedWebhookSecret;

    public WhatsAppWebhookService(
            JdbcTemplate jdbcTemplate,
            WhatsAppInstanceService instanceService,
            WhatsAppConversationService conversationService,
            ObjectMapper objectMapper,
            @Value("${kovian.whatsapp.evolution.api-key:}") String expectedApiKey,
            @Value("${kovian.whatsapp.evolution.webhook-secret:}") String expectedWebhookSecret
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.instanceService = instanceService;
        this.conversationService = conversationService;
        this.objectMapper = objectMapper;
        this.expectedApiKey = expectedApiKey != null ? expectedApiKey.trim() : "";
        this.expectedWebhookSecret = expectedWebhookSecret != null ? expectedWebhookSecret.trim() : "";
    }

    public boolean validateWebhookAuth(String apikeyHeader, String secretHeader) {
        // Fail closed: an unconfigured webhook must never become a public write endpoint.
        boolean apiKeyMatches = constantTimeEquals(expectedApiKey, apikeyHeader);
        boolean webhookSecretMatches = constantTimeEquals(expectedWebhookSecret, secretHeader);
        return apiKeyMatches || webhookSecretMatches;
    }

    private static boolean constantTimeEquals(String expected, String actual) {
        if (expected == null || expected.isBlank() || actual == null || actual.isBlank()) {
            return false;
        }
        return MessageDigest.isEqual(
            expected.getBytes(StandardCharsets.UTF_8),
            actual.getBytes(StandardCharsets.UTF_8)
        );
    }

    @Transactional
    public void processWebhook(String rawPayload, String instanceHeader) {
        UUID eventId = UUID.randomUUID();
        String eventType = "UNKNOWN";
        String instanceName = instanceHeader != null ? instanceHeader.trim() : "";
        boolean eventRecorded = false;

        try {
            JsonNode root = objectMapper.readTree(rawPayload);
            if (root.has("event")) {
                eventType = root.get("event").asText("UNKNOWN").toUpperCase(Locale.ROOT);
            } else if (root.has("type")) {
                eventType = root.get("type").asText("UNKNOWN").toUpperCase(Locale.ROOT);
            }
            String payloadInstance = root.has("instance") ? root.get("instance").asText("").trim() : "";
            if (instanceName.isBlank()) {
                instanceName = payloadInstance;
            } else if (!payloadInstance.isBlank() && !instanceName.equals(payloadInstance)) {
                throw new SecurityException("Webhook instance does not match the authenticated instance header.");
            }
            if (instanceName.isBlank()) {
                throw new IllegalArgumentException("Webhook instance is required in the route or provider payload.");
            }

            UUID tenantId = jdbcTemplate.queryForObject(
                "SELECT public.kovian_resolve_whatsapp_tenant(?)",
                UUID.class,
                instanceName
            );
            if (tenantId == null) {
                throw new SecurityException("Unknown or ambiguous WhatsApp instance.");
            }
            jdbcTemplate.queryForObject(
                "SELECT set_config('kovian.tenant_id', ?, true)",
                String.class,
                tenantId.toString()
            );

            // 1. Record raw telemetry
            jdbcTemplate.update("""
                INSERT INTO public.whatsapp_webhook_events (
                    id, tenant_id, provider, event_type, instance_name, payload_json, processed, created_at
                ) VALUES (?, ?, 'EVOLUTION', ?, ?, ?, FALSE, now())
                """,
                eventId, tenantId, eventType, instanceName, rawPayload
            );
            eventRecorded = true;

            // 2. Dispatch event handling
            switch (eventType) {
                case "CONNECTION_UPDATE" -> handleConnectionUpdate(root, instanceName);
                case "MESSAGES_UPSERT", "SEND_MESSAGE" -> handleMessagesUpsert(root, instanceName, tenantId);
                case "MESSAGES_UPDATE" -> handleMessagesUpdate(root);
                default -> log.debug("Unhandled WhatsApp webhook event type: {}", eventType);
            }

            // 3. Mark processed
            jdbcTemplate.update("""
                UPDATE public.whatsapp_webhook_events
                   SET processed = TRUE, processed_at = now()
                 WHERE id = ?
                """,
                eventId
            );
        } catch (Exception ex) {
            if (!eventRecorded) {
                throw new IllegalArgumentException("Webhook rejected: instance validation or persistence failed.", ex);
            }
            log.error("Failed to process WhatsApp webhook payload: {}", ex.getMessage(), ex);
            jdbcTemplate.update("""
                UPDATE public.whatsapp_webhook_events
                   SET error_message = ?, processed_at = now()
                 WHERE id = ?
                """,
                ex.getMessage(), eventId
            );
        }
    }

    private void handleConnectionUpdate(JsonNode root, String instanceName) {
        JsonNode data = root.has("data") ? root.get("data") : root;
        String state = data.has("state") ? data.get("state").asText("DISCONNECTED") : "DISCONNECTED";
        String mappedStatus = "open".equalsIgnoreCase(state) ? "CONNECTED" : ("connecting".equalsIgnoreCase(state) ? "CONNECTING" : "DISCONNECTED");

        instanceService.updateInstanceStatusFromWebhook(instanceName, mappedStatus, null, null);
    }

    private void handleMessagesUpsert(JsonNode root, String instanceName, UUID tenantId) {
        JsonNode data = root.has("data") ? root.get("data") : root;
        JsonNode key = data.has("key") ? data.get("key") : null;
        if (key == null) return;

        boolean fromMe = key.has("fromMe") && key.get("fromMe").asBoolean();
        String remoteJid = key.has("remoteJid") ? key.get("remoteJid").asText("") : "";
        String externalMessageId = key.has("id") ? key.get("id").asText("") : "";

        if (remoteJid.isBlank() || remoteJid.contains("@g.us") || remoteJid.equals("status@broadcast")) {
            // Ignore group messages and broadcast status updates
            return;
        }

        String phone = remoteJid.split("@")[0].replaceAll("[^0-9]", "");
        String text = "";
        if (data.has("message")) {
            JsonNode msgNode = data.get("message");
            if (msgNode.has("conversation")) {
                text = msgNode.get("conversation").asText();
            } else if (msgNode.has("extendedTextMessage") && msgNode.get("extendedTextMessage").has("text")) {
                text = msgNode.get("extendedTextMessage").get("text").asText();
            }
        }
        if (text.isBlank() && data.has("text")) {
            text = data.get("text").asText();
        }

        var instance = instanceService.getOrCreateTenantInstance(tenantId, instanceName);

        UUID conversationId = conversationService.findOrCreateConversation(
            tenantId, instance.id(), remoteJid, phone, data.has("pushName") ? data.get("pushName").asText() : null
        );

        String direction = fromMe ? "OUTBOUND" : "INBOUND";
        String status = fromMe ? "SENT" : "DELIVERED";

        conversationService.recordMessage(
            tenantId, conversationId, direction,
            fromMe ? instance.phoneNumber() : phone,
            fromMe ? phone : instance.phoneNumber(),
            text, externalMessageId, status, "WEBHOOK", null
        );
    }

    private void handleMessagesUpdate(JsonNode root) {
        JsonNode data = root.has("data") ? root.get("data") : root;
        if (data.isArray()) {
            for (JsonNode item : data) {
                applyStatusUpdateItem(item);
            }
        } else {
            applyStatusUpdateItem(data);
        }
    }

    private void applyStatusUpdateItem(JsonNode node) {
        if (!node.has("key") || !node.get("key").has("id")) return;
        String externalId = node.get("key").get("id").asText();
        String updateType = node.has("update") ? node.get("update").asText("") : (node.has("status") ? node.get("status").asText("") : "");

        String mappedStatus = switch (updateType.toUpperCase(Locale.ROOT)) {
            case "READ" -> "READ";
            case "DELIVERY_ACK", "DELIVERED" -> "DELIVERED";
            case "SERVER_ACK", "SENT" -> "SENT";
            default -> null;
        };

        if (mappedStatus != null) {
            conversationService.updateMessageDeliveryStatus(externalId, mappedStatus);
        }
    }
}
