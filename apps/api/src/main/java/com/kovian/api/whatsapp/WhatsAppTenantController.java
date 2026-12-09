package com.kovian.api.whatsapp;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import com.kovian.api.tenant.TenantScoped;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Tenant-scoped WhatsApp management controller for KOVIAN 2.0 (Studio RK).
 * Provides instance connection lifecycle, conversation threads, manual messaging and CRM automations.
 */
@RestController
@RequestMapping("/api/tenants/{tenantSlug}/whatsapp")
public class WhatsAppTenantController {
    private final TenantAccessService tenantAccessService;
    private final WhatsAppInstanceService instanceService;
    private final WhatsAppConversationService conversationService;
    private final WhatsAppOutboxService outboxService;
    private final WhatsAppAutomationService automationService;

    public WhatsAppTenantController(
            TenantAccessService tenantAccessService,
            WhatsAppInstanceService instanceService,
            WhatsAppConversationService conversationService,
            WhatsAppOutboxService outboxService,
            WhatsAppAutomationService automationService
    ) {
        this.tenantAccessService = tenantAccessService;
        this.instanceService = instanceService;
        this.conversationService = conversationService;
        this.outboxService = outboxService;
        this.automationService = automationService;
    }

    public record SendMessagePayload(
            @NotBlank @Size(min = 8, max = 32) String recipientPhone,
            @NotBlank @Size(min = 1, max = 4096) String message,
            String category,
            String idempotencyKey
    ) {}

    public record AutomateReminderPayload(
            @NotBlank String type, // BOOKING, SESSION, PAYMENT, KIDS
            UUID entityId,
            @NotBlank String phone,
            String name,
            String detail,
            String dueOrTime
    ) {}

    @GetMapping("/status")
    @TenantScoped
    public ResponseEntity<WhatsAppInstanceService.InstanceView> getStatus(
            @PathVariable String tenantSlug,
            @RequestParam(required = false) String instance,
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication
    ) {
        TenantMembership membership = tenantAccessService.resolveActiveMembership(authentication, tenantSlug);
        var view = instanceService.getStatus(membership.tenantId(), instance);
        return ResponseEntity.ok(view);
    }

    @PostMapping("/connect")
    @TenantScoped
    public ResponseEntity<WhatsAppInstanceService.InstanceView> connectInstance(
            @PathVariable String tenantSlug,
            @RequestParam(required = false) String instance,
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication
    ) {
        TenantMembership membership = tenantAccessService.resolveActiveMembership(authentication, tenantSlug);
        var view = instanceService.connect(membership.tenantId(), instance);
        return ResponseEntity.ok(view);
    }

    @PostMapping("/disconnect")
    @TenantScoped
    public ResponseEntity<WhatsAppInstanceService.InstanceView> disconnectInstance(
            @PathVariable String tenantSlug,
            @RequestParam(required = false) String instance,
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication
    ) {
        TenantMembership membership = tenantAccessService.resolveActiveMembership(authentication, tenantSlug);
        var view = instanceService.disconnect(membership.tenantId(), instance);
        return ResponseEntity.ok(view);
    }

    @GetMapping("/conversations")
    @TenantScoped
    public ResponseEntity<List<WhatsAppConversationService.ConversationSummary>> listConversations(
            @PathVariable String tenantSlug,
            @RequestParam(defaultValue = "30") int limit,
            @RequestParam(defaultValue = "0") int offset,
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication
    ) {
        TenantMembership membership = tenantAccessService.resolveActiveMembership(authentication, tenantSlug);
        var list = conversationService.listConversations(membership.tenantId(), limit, offset);
        return ResponseEntity.ok(list);
    }

    @GetMapping("/conversations/{conversationId}/messages")
    @TenantScoped
    public ResponseEntity<List<WhatsAppConversationService.MessageItem>> listMessages(
            @PathVariable String tenantSlug,
            @PathVariable UUID conversationId,
            @RequestParam(defaultValue = "50") int limit,
            @RequestParam(defaultValue = "0") int offset,
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication
    ) {
        TenantMembership membership = tenantAccessService.resolveActiveMembership(authentication, tenantSlug);
        var list = conversationService.listMessages(membership.tenantId(), conversationId, limit, offset);
        return ResponseEntity.ok(list);
    }

    @PostMapping("/send")
    @TenantScoped
    public ResponseEntity<WhatsAppOutboxService.OutboxItem> sendMessage(
            @PathVariable String tenantSlug,
            @Valid @RequestBody SendMessagePayload payload,
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication
    ) {
        TenantMembership membership = tenantAccessService.resolveActiveMembership(authentication, tenantSlug);
        var item = outboxService.enqueueMessage(
            membership.tenantId(),
            payload.recipientPhone(),
            payload.message(),
            payload.category() != null ? payload.category() : "MANUAL",
            payload.idempotencyKey()
        );
        return ResponseEntity.ok(item);
    }

    @PostMapping("/automations/reminder")
    @TenantScoped
    public ResponseEntity<WhatsAppOutboxService.OutboxItem> triggerReminder(
            @PathVariable String tenantSlug,
            @Valid @RequestBody AutomateReminderPayload payload,
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication
    ) {
        TenantMembership membership = tenantAccessService.resolveActiveMembership(authentication, tenantSlug);
        WhatsAppOutboxService.OutboxItem item = switch (payload.type().toUpperCase()) {
            case "BOOKING" -> automationService.scheduleBookingConfirmation(
                membership.tenantId(), payload.entityId() != null ? payload.entityId() : UUID.randomUUID(),
                payload.phone(), payload.name(), payload.detail(), Instant.now()
            );
            case "SESSION" -> automationService.scheduleSessionReminder(
                membership.tenantId(), payload.entityId() != null ? payload.entityId() : UUID.randomUUID(),
                payload.phone(), payload.name(), payload.detail(), Instant.now()
            );
            case "PAYMENT" -> automationService.schedulePaymentReminder(
                membership.tenantId(), payload.entityId() != null ? payload.entityId() : UUID.randomUUID(),
                payload.phone(), payload.name(), payload.detail(), payload.dueOrTime()
            );
            case "KIDS" -> automationService.scheduleFuncionalKidsNotice(
                membership.tenantId(), payload.phone(), payload.name(), payload.detail()
            );
            default -> outboxService.enqueueMessage(
                membership.tenantId(), payload.phone(), payload.detail() != null ? payload.detail() : "Lembrete Studio RK",
                "AUTOMATION", UUID.randomUUID().toString()
            );
        };
        return ResponseEntity.ok(item);
    }
}
