package com.kovian.api.kovi;

import com.kovian.api.billing.SaasPlanEntitlements;
import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Tenant-scoped assistant endpoints powered by Google AI Studio (Gemini).
 *
 * Integrates natural language processing with KOVI's governed tool execution ledger.
 */
@RestController
@RequestMapping("/api/tenants/{tenantSlug}/kovi/assistant")
public class KoviAiAssistantController {
    private static final Set<String> ALLOWED_ROLES = Set.of("OWNER", "ADMIN", "MANAGER", "STAFF");

    private final GeminiService geminiService;
    private final TenantAccessService tenantAccess;
    private final JdbcTemplate jdbc;
    private final SaasPlanEntitlements entitlements;

    @org.springframework.beans.factory.annotation.Autowired
    public KoviAiAssistantController(
            GeminiService geminiService,
            TenantAccessService tenantAccess,
            JdbcTemplate jdbc,
            SaasPlanEntitlements entitlements
    ) {
        this.geminiService = geminiService;
        this.tenantAccess = tenantAccess;
        this.jdbc = jdbc;
        this.entitlements = entitlements;
    }

    public KoviAiAssistantController(GeminiService geminiService, TenantAccessService tenantAccess, JdbcTemplate jdbc) {
        this(geminiService, tenantAccess, jdbc, null);
    }

    @GetMapping("/status")
    public AssistantStatusView status(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken auth,
            @PathVariable String tenantSlug
    ) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        requireRole(tenant, ALLOWED_ROLES, "An active workspace membership is required");

        return new AssistantStatusView(
                geminiService.isConfigured(),
                geminiService.getModel(),
                "Google Generative Language API (" + geminiService.getModel() + ")"
        );
    }

    @PostMapping("/extract-customer")
    public ExtractCustomerResponse extractCustomer(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken auth,
            @PathVariable String tenantSlug,
            @Valid @RequestBody ExtractCustomerRequest request
    ) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        requireRole(tenant, ALLOWED_ROLES, "Your role cannot request KOVI AI assistance");

        if (entitlements != null) {
            entitlements.requireAiAllowanceAvailable(tenant.tenantId());
        }

        GeminiExtractionResult result = geminiService.extractCustomerIntent(request.prompt());

        auditAiInteraction(tenant, "KOVI_AI_INTENT_EXTRACTED", result.status().name());

        return new ExtractCustomerResponse(
                result.status().name(),
                result.customerDraft(),
                result.errorMessage()
        );
    }

    private void auditAiInteraction(TenantMembership tenant, String action, String outcome) {
        try {
            jdbc.update("""
                INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, metadata)
                VALUES (?, ?, ?, 'KOVI_AI', CAST(? AS jsonb))
                """, tenant.tenantId(), tenant.membershipId(), action,
                "{\"provider\":\"gemini\",\"outcome\":\"" + outcome + "\"}");
        } catch (Exception ignored) {
            // Audit failure does not break the assistant response
        }
    }

    private static void requireRole(TenantMembership tenant, Set<String> roles, String message) {
        if (!roles.contains(tenant.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, message);
        }
    }

    public record ExtractCustomerRequest(
            @NotBlank @Size(max = 2000) String prompt
    ) {}

    public record ExtractCustomerResponse(
            String status,
            GeminiExtractionResult.CustomerDraft customerDraft,
            String message
    ) {}

    public record AssistantStatusView(
            boolean configured,
            String model,
            String providerDescription
    ) {}
}
