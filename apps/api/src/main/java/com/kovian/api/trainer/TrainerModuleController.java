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
                "KOVI AI já documenta a ferramenta federada Student 360 somente leitura. A autorização do aluno é revalidada pelo domínio Fitness; a validação ponta a ponta do runtime e o mapeamento de identidade entre tenant/usuário KOVIAN e workspace/usuário KOVI permanecem pendentes."
            ),
            new KoviAiIntegrationView(
                "NOT_CONNECTED",
                "DRAFT_PR",
                9,
                "https://github.com/kovacsruan-stack/kovi-ai/pull/49",
                "Nove especialistas Treinador Ruan foram preparados no KOVI AI, mas a alteração ainda está em PR Draft e não foi integrada ao runtime principal nem conectada ao workspace KOVIAN."
            ),
            new MfitIntegrationView(
                "NOT_CONNECTED",
                "MCP_UNVERIFIED_TRANSPORT",
                "mcp.mfitpersonal.com.br",
                "PENDING_SERVER_AUTHORIZATION_AND_SCHEMA_VALIDATION",
                "O endpoint MCP MFIT foi identificado, mas o backend KOVIAN ainda não possui uma sessão autorizada servidor-a-servidor. A sessão do ChatGPT não é compartilhada com o backend; esta consulta é somente informativa e não chama serviços externos."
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
        KoviAiIntegrationView koviAi,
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

    public record KoviAiIntegrationView(String connectionStatus, String agentCatalogStatus, int agentCount, String reviewUrl, String message) {}

    public record MfitIntegrationView(
        String connectionStatus,
        String transport,
        String endpointHost,
        String adapterStatus,
        String message
    ) {}
}
