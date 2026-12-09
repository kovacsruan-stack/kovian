package com.dev.quikkkk.modules.membership.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.dev.quikkkk.modules.commercial.service.CommercialMarketplaceService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ExternalEventRecoveryScheduler {
    private final NamedParameterJdbcTemplate jdbc;
    private final PaymentGatewayService paymentGatewayService;
    private final ObjectMapper mapper;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Value("${MERCADOPAGO_ACCESS_TOKEN:}")
    private String mercadoPagoToken;

    @Value("${MERCADOPAGO_WEBHOOK_SECRET:}")
    private String mercadoPagoWebhookSecret;

    @Value("${app.external-event-recovery.batch-size:50}")
    private int batchSize;

    @Value("${app.external-event-recovery.max-attempts:8}")
    private int maxAttempts;

    @Scheduled(fixedDelayString="${app.external-event-recovery.poll-ms:30000}")
    public void recover() {
        recoverPaymentWebhooks();
        recoverCommercialCheckoutEvents();
    }

    @Transactional
    protected void recoverPaymentWebhooks() {
        List<Map<String,Object>> rows = claimPaymentRows();
        for (Map<String,Object> row : rows) {
            String eventId = String.valueOf(row.get("event_id"));
            String resourceId = row.get("resource_id") == null ? null : String.valueOf(row.get("resource_id"));
            try {
                if (resourceId == null || resourceId.isBlank()) throw new IllegalStateException("Missing resource id");
                String paymentId = jdbc.query(
                    "SELECT payment_id FROM payment_gateway_transactions WHERE provider='MERCADO_PAGO' AND provider_payment_id=:resource LIMIT 1",
                    Map.of("resource", resourceId),
                    rs -> rs.next() ? rs.getString(1) : null
                );
                if (paymentId == null) throw new IllegalStateException("Payment transaction not linked yet");
                paymentGatewayService.reconcilePayment(paymentId);
                markPaymentProcessed(eventId);
            } catch (Exception ex) {
                markPaymentRetry(eventId, ex);
            }
        }
    }

    @Transactional
    protected void recoverCommercialCheckoutEvents() {
        List<Map<String,Object>> rows = claimCommercialRows();
        for (Map<String,Object> row : rows) {
            String eventId = String.valueOf(row.get("event_id"));
            String resourceId = row.get("resource_id") == null ? null : String.valueOf(row.get("resource_id"));
            try {
                if (resourceId == null || resourceId.isBlank()) throw new IllegalStateException("Missing resource id");
                JsonNode payment = mercadoPayment(resourceId);
                String external = payment.path("external_reference").asText("");
                if (!external.startsWith("PUBLIC_INTENT:")) {
                    markCommercialProcessed(eventId, null);
                    continue;
                }
                String intentId = external.substring("PUBLIC_INTENT:".length());
                String status = payment.path("status").asText("unknown");
                jdbc.update("""
                    UPDATE commercial_checkout_intents
                    SET gateway_status=:status,
                        status=CASE WHEN :status='approved' THEN 'PAID'
                                    WHEN :status IN ('rejected','cancelled') THEN 'FAILED'
                                    ELSE status END,
                        paid_at=CASE WHEN :status='approved' THEN COALESCE(paid_at,CURRENT_TIMESTAMP)
                                     ELSE paid_at END
                    WHERE id=:intent
                    """, Map.of("status", status, "intent", intentId));
                markCommercialProcessed(eventId, intentId);
            } catch (Exception ex) {
                markCommercialRetry(eventId, ex);
            }
        }
    }

    private List<Map<String,Object>> claimPaymentRows() {
        int limit = Math.max(1, Math.min(batchSize, 200));
        return jdbc.queryForList("""
            UPDATE payment_gateway_webhook_events
            SET processing_at=CURRENT_TIMESTAMP, processing_by=:worker, attempts=attempts+1
            WHERE id IN (
                SELECT id FROM payment_gateway_webhook_events
                WHERE processed=false AND signature_valid=true
                  AND next_attempt_at<=CURRENT_TIMESTAMP
                  AND (processing_at IS NULL OR processing_at<CURRENT_TIMESTAMP-INTERVAL '10 minutes')
                ORDER BY created_date ASC LIMIT :limit
                FOR UPDATE SKIP LOCKED
            )
            RETURNING event_id,resource_id
            """, new MapSqlParameterSource().addValue("worker", UUID.randomUUID().toString()).addValue("limit", limit));
    }

    private List<Map<String,Object>> claimCommercialRows() {
        int limit = Math.max(1, Math.min(batchSize, 200));
        return jdbc.queryForList("""
            UPDATE commercial_checkout_events
            SET processing_at=CURRENT_TIMESTAMP, processing_by=:worker, attempts=attempts+1
            WHERE id IN (
                SELECT id FROM commercial_checkout_events
                WHERE processed=false AND signature_valid=true
                  AND next_attempt_at<=CURRENT_TIMESTAMP
                  AND (processing_at IS NULL OR processing_at<CURRENT_TIMESTAMP-INTERVAL '10 minutes')
                ORDER BY created_date ASC LIMIT :limit
                FOR UPDATE SKIP LOCKED
            )
            RETURNING event_id,resource_id
            """, new MapSqlParameterSource().addValue("worker", UUID.randomUUID().toString()).addValue("limit", limit));
    }

    private void markPaymentProcessed(String eventId) {
        jdbc.update("""
            UPDATE payment_gateway_webhook_events
            SET processed=true,processed_date=CURRENT_TIMESTAMP,processing_at=NULL,processing_by=NULL,error_message=NULL
            WHERE provider='MERCADO_PAGO' AND event_id=:event
            """, Map.of("event", eventId));
    }

    private void markCommercialProcessed(String eventId, String intentId) {
        jdbc.update("""
            UPDATE commercial_checkout_events
            SET processed=true,intent_id=COALESCE(:intent,intent_id),processing_at=NULL,processing_by=NULL,error_message=NULL
            WHERE provider='MERCADO_PAGO' AND event_id=:event
            """, new MapSqlParameterSource().addValue("event", eventId).addValue("intent", intentId));
    }

    private void markPaymentRetry(String eventId, Exception ex) {
        jdbc.update("""
            UPDATE payment_gateway_webhook_events
            SET processing_at=NULL,processing_by=NULL,error_message=:error,
                next_attempt_at=CURRENT_TIMESTAMP +
                    CASE WHEN attempts >= :max THEN INTERVAL '1 day'
                         ELSE make_interval(secs => LEAST(3600,30 * power(2, GREATEST(attempts-1,0)))) END
            WHERE provider='MERCADO_PAGO' AND event_id=:event
            """, new MapSqlParameterSource().addValue("event",eventId)
                .addValue("error",trim(ex.getMessage())).addValue("max",Math.max(1,maxAttempts)));
    }

    private void markCommercialRetry(String eventId, Exception ex) {
        jdbc.update("""
            UPDATE commercial_checkout_events
            SET processing_at=NULL,processing_by=NULL,error_message=:error,
                next_attempt_at=CURRENT_TIMESTAMP +
                    CASE WHEN attempts >= :max THEN INTERVAL '1 day'
                         ELSE make_interval(secs => LEAST(3600,30 * power(2, GREATEST(attempts-1,0)))) END
            WHERE provider='MERCADO_PAGO' AND event_id=:event
            """, new MapSqlParameterSource().addValue("event",eventId)
                .addValue("error",trim(ex.getMessage())).addValue("max",Math.max(1,maxAttempts)));
    }

    private JsonNode mercadoPayment(String resourceId) {
        if (mercadoPagoToken == null || mercadoPagoToken.isBlank()) throw new IllegalStateException("Mercado Pago token not configured");
        try {
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://api.mercadopago.com/v1/payments/"+resourceId))
                .header("Authorization","Bearer "+mercadoPagoToken)
                .GET().build();
            HttpResponse<String> response = httpClient.send(request,HttpResponse.BodyHandlers.ofString());
            if (response.statusCode()/100 != 2) throw new IllegalStateException("Mercado Pago lookup HTTP "+response.statusCode());
            return mapper.readTree(response.body());
        } catch (Exception e) {
            throw new IllegalStateException("Mercado Pago lookup failed", e);
        }
    }

    private String trim(String value) {
        if (value == null || value.isBlank()) return "RECOVERY_ERROR";
        return value.length() > 2000 ? value.substring(0,2000) : value;
    }
}
