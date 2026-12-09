package com.kovian.api.whatsapp;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public ingress controller for Evolution API webhooks.
 * Validates provider headers, protects against replay and processes asynchronously.
 */
@RestController
@RequestMapping("/api/public/whatsapp/webhook")
public class WhatsAppWebhookController {
    private static final Logger log = LoggerFactory.getLogger(WhatsAppWebhookController.class);

    private final WhatsAppWebhookService webhookService;

    public WhatsAppWebhookController(WhatsAppWebhookService webhookService) {
        this.webhookService = webhookService;
    }

    @PostMapping({"", "/{instance}"})
    public ResponseEntity<Map<String, String>> receiveWebhook(
            @PathVariable(value = "instance", required = false) String instance,
            @RequestHeader(value = "apikey", required = false) String apikey,
            @RequestHeader(value = "X-Webhook-Secret", required = false) String webhookSecret,
            @RequestBody String rawPayload
    ) {
        if (!webhookService.validateWebhookAuth(apikey, webhookSecret)) {
            log.warn("Unauthorized WhatsApp webhook attempt from provider.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Unauthorized webhook"));
        }

        webhookService.processWebhook(rawPayload, instance);
        return ResponseEntity.ok(Map.of("status", "received"));
    }
}
