package com.kovian.api.trainer;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import java.util.List;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Read-only entry point for the native Treinador Ruan module.
 * Every request is resolved against the authenticated workspace membership.
 */
@RestController
@RequestMapping("/api/tenants/{tenantSlug}/trainer")
public class TrainerModuleController {
    private final TenantAccessService tenantAccess;
    private final MfitCapabilityCatalog capabilityCatalog;

    public TrainerModuleController(
        TenantAccessService tenantAccess,
        MfitCapabilityCatalog capabilityCatalog
    ) {
        this.tenantAccess = tenantAccess;
        this.capabilityCatalog = capabilityCatalog;
    }

    @GetMapping("/overview")
    public TrainerModuleOverview overview(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
        @PathVariable String tenantSlug
    ) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(authentication, tenantSlug);

        return new TrainerModuleOverview(
            "trainer-ruan",
            "Treinador Ruan IA",
            "FOUNDATION_AVAILABLE",
            membership.tenantSlug(),
            new FitnessFederationView(
                "DOCUMENTED_IMPLEMENTED_RUNTIME_UNVERIFIED",
                "fitness.get_student_context",
                "READ_ONLY",
                "EXPLICIT_STUDENT_UUID_REQUIRED",
                "kovian-fitness",
                "KOVI AI já documenta a ferramenta federada Student 360 somente leitura. A autorização do aluno é revalidada pelo domínio Fitness; a validação ponta a ponta do runtime permanece pendente."
            ),
            new MfitIntegrationView(
                "NOT_CONNECTED",
                "AVAILABLE_IN_CHATGPT",
                List.of("mfit_clients", "mfit_groups", "mfit_exercises", "mfit_workouts",
                    "mfit_evaluations", "mfit_notifications", "mfit_confirm_change", "mfit_cancel_send"),
                "MCP_UNVERIFIED_TRANSPORT",
                "mcp.mfitpersonal.com.br",
                "PENDING_SERVER_AUTHORIZATION_AND_SCHEMA_VALIDATION",
                "O conector MFIT está disponível diretamente no ChatGPT por ferramentas MCP, mas essa sessão não é compartilhada com o backend KOVIAN. O backend ainda não possui autorização servidor-a-servidor validada; esta consulta é somente informativa e não chama serviços externos."
            ),
            capabilityCatalog.list()
        );
    }

    public record TrainerModuleOverview(
        String moduleKey,
        String moduleName,
        String moduleStatus,
        String workspaceSlug,
        FitnessFederationView fitnessFederation,
        MfitIntegrationView mfit,
        List<MfitCapabilityCatalog.MfitCapability> capabilities
    ) {}

    public record FitnessFederationView(
        String status,
        String tool,
        String accessMode,
        String studentScope,
        String domainOwner,
        String message
    ) {}

    public record MfitIntegrationView(
        String connectionStatus,
        String chatConnectorStatus,
        List<String> chatTools,
        String transport,
        String endpointHost,
        String adapterStatus,
        String message
    ) {}
}
