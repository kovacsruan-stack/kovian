package com.kovian.api.whatsapp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.test.util.ReflectionTestUtils;

class WhatsAppServiceTest {
    private JdbcTemplate jdbcTemplate;
    private EvolutionApiClient apiClient;
    private ObjectMapper objectMapper;

    private WhatsAppInstanceService instanceService;
    private WhatsAppConversationService conversationService;
    private WhatsAppOutboxService outboxService;
    private WhatsAppAutomationService automationService;
    private WhatsAppWebhookService webhookService;

    private final UUID tenantId = UUID.randomUUID();
    private WhatsAppInstanceService.InstanceView instanceView;

    @BeforeEach
    void setUp() {
        jdbcTemplate = mock(JdbcTemplate.class);
        apiClient = mock(EvolutionApiClient.class);
        objectMapper = new ObjectMapper();

        instanceService = new WhatsAppInstanceService(jdbcTemplate, apiClient);
        conversationService = new WhatsAppConversationService(jdbcTemplate);
        outboxService = new WhatsAppOutboxService(jdbcTemplate, apiClient, conversationService, instanceService);
        automationService = new WhatsAppAutomationService(outboxService);
        webhookService = new WhatsAppWebhookService(
            jdbcTemplate, instanceService, conversationService, objectMapper,
            "secret-apikey", "webhook-secret-token"
        );

        instanceView = new WhatsAppInstanceService.InstanceView(
            UUID.randomUUID(), tenantId, "studio-rk", "CONNECTED", null, "5538999998888", "Studio RK",
            Instant.now(), null, true
        );

        when(apiClient.isConfigured()).thenReturn(true);
        when(apiClient.getDefaultInstance()).thenReturn("studio-rk");

        when(jdbcTemplate.query(contains("whatsapp_instances"), any(RowMapper.class), eq(tenantId), anyString()))
            .thenReturn(List.of(instanceView));
        when(jdbcTemplate.query(contains("whatsapp_outbox"), any(RowMapper.class), eq(tenantId), anyString()))
            .thenReturn(List.of());
    }

    @Test
    void validatesWebhookAuthCorrectly() {
        assertTrue(webhookService.validateWebhookAuth("secret-apikey", null));
        assertTrue(webhookService.validateWebhookAuth(null, "webhook-secret-token"));
        assertTrue(webhookService.validateWebhookAuth("secret-apikey", "webhook-secret-token"));
        assertFalse(webhookService.validateWebhookAuth("wrong-key", "wrong-secret"));
        assertFalse(webhookService.validateWebhookAuth(null, null));

        WhatsAppWebhookService unconfiguredWebhook = new WhatsAppWebhookService(
            jdbcTemplate, instanceService, conversationService, objectMapper, "", ""
        );
        assertFalse(unconfiguredWebhook.validateWebhookAuth(null, null));
        assertFalse(unconfiguredWebhook.validateWebhookAuth("attacker", "attacker"));
    }

    @Test
    void generatesBookingConfirmationMessageWithSafeFormat() {
        UUID bookingId = UUID.randomUUID();
        var item = automationService.scheduleBookingConfirmation(
            tenantId, bookingId, "(38) 99999-8888", "Carlos Silva", "Treino Personalizado", Instant.now()
        );

        assertNotNull(item);
        assertEquals("BOOKING_CONFIRMATION", item.category());
        assertTrue(item.idempotencyKey().contains(bookingId.toString()));
    }

    @Test
    void generatesSessionReminderWithIdempotentKey() {
        UUID sessionId = UUID.randomUUID();
        Instant sessionTime = Instant.now();
        var item = automationService.scheduleSessionReminder(
            tenantId, sessionId, "(38) 99999-8888", "Mariana", "Funcional Kids", sessionTime
        );

        assertNotNull(item);
        assertEquals("SCHEDULE_REMINDER", item.category());
        assertTrue(item.idempotencyKey().contains(sessionId.toString()));
    }

    @Test
    void generatesPaymentReminderWithDueDetails() {
        UUID docId = UUID.randomUUID();
        var item = automationService.schedulePaymentReminder(
            tenantId, docId, "(38) 99999-8888", "Rodrigo", "R$ 250,00", "15/11/2026"
        );

        assertNotNull(item);
        assertEquals("PAYMENT_REMINDER", item.category());
        assertTrue(item.idempotencyKey().contains(docId.toString()));
    }

    @Test
    void outboxDispatchesPendingItemAndMarksSent() {
        UUID outboxId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        var item = new WhatsAppOutboxService.OutboxItem(
            outboxId, tenantId, UUID.randomUUID(), messageId, "5538999998888",
            "OlÃ¡ do Studio RK", "MANUAL", "PENDING", 0, 3, Instant.now(), null, "idem-1", Instant.now()
        );

        when(apiClient.sendText("5538999998888", "OlÃ¡ do Studio RK"))
            .thenReturn(new EvolutionApiClient.SendResult(true, Map.of("key", Map.of("id", "msg-ext-123"))));

        when(jdbcTemplate.update(contains("UPDATE public.whatsapp_outbox"), eq(outboxId))).thenReturn(1);
        ReflectionTestUtils.setField(outboxService, "sendEnabled", true);

        outboxService.dispatchSingleOutboxItem(item);

        verify(jdbcTemplate, atLeastOnce()).update(
            contains("UPDATE public.whatsapp_outbox"),
            eq(outboxId)
        );
        verify(jdbcTemplate).update(
            contains("UPDATE public.whatsapp_messages"),
            eq("msg-ext-123"), eq(messageId)
        );
    }    @Test
    void doesNotSendWhenAnotherWorkerAlreadyClaimedOutboxItem() {
        UUID outboxId = UUID.randomUUID();
        var item = new WhatsAppOutboxService.OutboxItem(
            outboxId, tenantId, UUID.randomUUID(), UUID.randomUUID(), "5538999998888",
            "Mensagem", "MANUAL", "PENDING", 0, 3, Instant.now(), null, "idem-race", Instant.now()
        );
        when(jdbcTemplate.update(contains("UPDATE public.whatsapp_outbox"), eq(outboxId))).thenReturn(0);
        ReflectionTestUtils.setField(outboxService, "sendEnabled", true);

        outboxService.dispatchSingleOutboxItem(item);

        verify(apiClient, never()).sendText(anyString(), anyString());
    }

    @Test
    void generatesPaymentConfirmationWithStableIdempotencyKey() {
        UUID chargeId = UUID.randomUUID();
        var item = automationService.schedulePaymentConfirmation(
            tenantId, chargeId, "5538999998888", "Mariana", "R$ 180,00", "10/11/2026 09:00"
        );
        assertEquals("PAYMENT_CONFIRMATION", item.category());
        assertEquals("payment-confirm-" + chargeId, item.idempotencyKey());
    }

    @Test
    void separatesPaymentReminderIdempotencyByReminderStage() {
        UUID chargeId = UUID.randomUUID();
        var beforeDue = automationService.schedulePaymentReminder(
            tenantId, chargeId, "5538999998888", "Mariana", "R$ 180,00", "12/11/2026", "D_MINUS_2"
        );
        var dueDate = automationService.schedulePaymentReminder(
            tenantId, chargeId, "5538999998888", "Mariana", "R$ 180,00", "12/11/2026", "DUE_DATE"
        );
        assertEquals("payment-rem-" + chargeId + "-D_MINUS_2", beforeDue.idempotencyKey());
        assertEquals("payment-rem-" + chargeId + "-DUE_DATE", dueDate.idempotencyKey());
    }

    @Test
    void rejectsPayloadInstanceMismatchBeforeResolvingTenant() {
        String payload = "{\"event\":\"CONNECTION_UPDATE\",\"instance\":\"other-tenant\",\"data\":{\"state\":\"open\"}}";
        assertThrows(IllegalArgumentException.class, () -> webhookService.processWebhook(payload, "studio-rk"));
        verify(jdbcTemplate, never()).queryForObject(contains("kovian_resolve_whatsapp_tenant"), eq(UUID.class), anyString());
    }

    @Test
    void rejectsMissingInstanceInRouteAndPayloadBeforeResolvingTenant() {
        assertThrows(IllegalArgumentException.class, () -> webhookService.processWebhook("{\"event\":\"CONNECTION_UPDATE\"}", null));
        verify(jdbcTemplate, never()).queryForObject(contains("kovian_resolve_whatsapp_tenant"), eq(UUID.class), anyString());
    }
@Test
    void processesConnectionUpdateWebhookCorrectly() {
        String payload = """
            {
                "event": "CONNECTION_UPDATE",
                "instance": "studio-rk",
                "data": {
                    "state": "open"
                }
            }
            """;

        when(jdbcTemplate.queryForObject(eq("SELECT public.kovian_resolve_whatsapp_tenant(?)"), eq(UUID.class), eq("studio-rk"))).thenReturn(tenantId);
        when(jdbcTemplate.queryForObject(contains("set_config('kovian.tenant_id'"), eq(String.class), eq(tenantId.toString()))).thenReturn(tenantId.toString());

        webhookService.processWebhook(payload, "studio-rk");

        verify(jdbcTemplate).update(
            contains("INSERT INTO public.whatsapp_webhook_events"),
            any(UUID.class), eq(tenantId), eq("CONNECTION_UPDATE"), eq("studio-rk"), eq(payload)
        );
        verify(jdbcTemplate).queryForObject(eq("SELECT public.kovian_resolve_whatsapp_tenant(?)"), eq(UUID.class), eq("studio-rk"));
        verify(jdbcTemplate).queryForObject(contains("set_config('kovian.tenant_id'"), eq(String.class), eq(tenantId.toString()));
        verify(jdbcTemplate).update(
            contains("UPDATE public.whatsapp_instances"),
            eq("CONNECTED"), eq(null), eq(null), eq("CONNECTED"), eq("CONNECTED"), eq("CONNECTED"), eq("studio-rk")
        );
    }
}
