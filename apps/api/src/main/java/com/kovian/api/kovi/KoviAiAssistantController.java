package com.kovian.api.kovi;

import com.kovian.api.ai.InternalBusinessToolsService;
import com.kovian.api.ai.InternalBusinessToolsService.InternalToolDefinition;
import com.kovian.api.ai.InternalBusinessToolsService.ToolExecutionResult;
import com.kovian.api.billing.SaasPlanEntitlements;
import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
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
 * Tenant-scoped assistant endpoints powered by KOVIAN AI and Google AI Studio (Gemini).
 *
 * <p>Integrates natural language processing with KOVI's governed internal business tools
 * (Agenda, Alunos, Treinos, Financeiro, Comunicação).
 */
@RestController
@RequestMapping("/api/tenants/{tenantSlug}/kovi/assistant")
@com.kovian.api.tenant.TenantScoped
public class KoviAiAssistantController {
    private static final Set<String> ALLOWED_ROLES = Set.of("OWNER", "ADMIN", "MANAGER", "STAFF");

    private final GeminiService geminiService;
    private final TenantAccessService tenantAccess;
    private final JdbcTemplate jdbc;
    private final SaasPlanEntitlements entitlements;
    private final InternalBusinessToolsService businessToolsService;

    @Autowired
    public KoviAiAssistantController(
            GeminiService geminiService,
            TenantAccessService tenantAccess,
            JdbcTemplate jdbc,
            SaasPlanEntitlements entitlements,
            InternalBusinessToolsService businessToolsService
    ) {
        this.geminiService = geminiService;
        this.tenantAccess = tenantAccess;
        this.jdbc = jdbc;
        this.entitlements = entitlements;
        this.businessToolsService = businessToolsService != null ? businessToolsService : new InternalBusinessToolsService(jdbc, null);
    }

    public KoviAiAssistantController(
            GeminiService geminiService,
            TenantAccessService tenantAccess,
            JdbcTemplate jdbc,
            SaasPlanEntitlements entitlements
    ) {
        this(geminiService, tenantAccess, jdbc, entitlements, new InternalBusinessToolsService(jdbc, null));
    }

    public KoviAiAssistantController(GeminiService geminiService, TenantAccessService tenantAccess, JdbcTemplate jdbc) {
        this(geminiService, tenantAccess, jdbc, null, new InternalBusinessToolsService(jdbc, null));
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
                "Google Generative Language API (" + geminiService.getModel() + ") + Ferramentas Internas do Studio RK"
        );
    }

    @GetMapping("/tools")
    public List<InternalToolDefinition> listInternalTools(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken auth,
            @PathVariable String tenantSlug
    ) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        requireRole(tenant, ALLOWED_ROLES, "An active workspace membership is required");
        return businessToolsService.listAvailableTools();
    }

    @PostMapping("/chat")
    public ChatResponse chat(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken auth,
            @PathVariable String tenantSlug,
            @Valid @RequestBody ChatRequest request
    ) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        requireRole(tenant, ALLOWED_ROLES, "Seu papel no workspace não possui permissão para consultar o assistente");

        String prompt = request.prompt().toLowerCase(Locale.ROOT);
        String selectedTool = null;
        Map<String, Object> toolArgs = Collections.emptyMap();

        if (prompt.contains("agenda") || prompt.contains("atendimento") || prompt.contains("hoje")) {
            selectedTool = "agenda.get_today";
        } else if (prompt.contains("livre") || prompt.contains("horário") || prompt.contains("vaga")) {
            selectedTool = "agenda.get_free_slots";
        } else if (prompt.contains("atrasad") || prompt.contains("inadimpl") || prompt.contains("devendo") || prompt.contains("vencid")) {
            selectedTool = "finance.get_overdue_receivables";
        } else if (prompt.contains("faturam") || prompt.contains("financeir") || prompt.contains("receita") || prompt.contains("saldo")) {
            selectedTool = "finance.get_monthly_summary";
        } else if (prompt.contains("faltand") || prompt.contains("ausente") || prompt.contains("acompanha")) {
            selectedTool = "students.get_pending_followup";
        } else if (prompt.contains("infantil") || prompt.contains("kids")) {
            selectedTool = "communication.generate_message";
            toolArgs = Map.of("type", "TURMA_INFANTIL", "time", "16:00");
        } else if (prompt.contains("treino") && prompt.contains("lembrete")) {
            selectedTool = "communication.generate_message";
            toolArgs = Map.of("type", "LEMBRETE_TREINO", "studentName", "Aluno", "time", "18:00");
        }

        if (selectedTool != null) {
            ToolExecutionResult res = businessToolsService.executeTool(tenant.tenantId(), selectedTool, toolArgs);
            auditAiInteraction(tenant, "KOVI_AI_TOOL_EXECUTED", selectedTool);
            return new ChatResponse(res.summary(), selectedTool, res.data());
        }

        // Fallback or generic intent extraction
        GeminiExtractionResult extraction = geminiService.extractCustomerIntent(request.prompt());
        if (extraction.status() == GeminiExtractionResult.Status.SUCCESS && extraction.customerDraft() != null) {
            auditAiInteraction(tenant, "KOVI_AI_INTENT_EXTRACTED", "SUCCESS");
            return new ChatResponse(
                "Identifiquei a intenção de cadastro de cliente: " + extraction.customerDraft().fullName() + ". Deseja prosseguir com o cadastro no Studio RK?",
                "customer.create",
                Map.of("customerDraft", extraction.customerDraft())
            );
        }

        return new ChatResponse(
            "Olá Ruan! Como posso ajudar na gestão do Studio RK hoje? Você pode perguntar sobre 'minha agenda de hoje', 'horários livres', 'mensalidades em atraso', 'resumo financeiro do mês' ou 'alunos que estão faltando'.",
            null,
            Collections.emptyMap()
        );
    }

    @PostMapping("/tools/execute")
    public ToolExecutionResult executeTool(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken auth,
            @PathVariable String tenantSlug,
            @Valid @RequestBody ExecuteToolRequest request
    ) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        requireRole(tenant, ALLOWED_ROLES, "Your role cannot request internal tool execution");

        Map<String, Object> args = request.arguments() != null ? request.arguments() : Collections.emptyMap();
        ToolExecutionResult result = businessToolsService.executeTool(tenant.tenantId(), request.toolName(), args);

        auditAiInteraction(tenant, "KOVI_AI_TOOL_DIRECT_RUN", request.toolName());
        return result;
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
                "{\"provider\":\"internal_or_gemini\",\"outcome\":\"" + outcome + "\"}");
        } catch (Exception ignored) {
            // Audit failure does not break the assistant response
        }
    }

    private static void requireRole(TenantMembership tenant, Set<String> roles, String message) {
        if (!roles.contains(tenant.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, message);
        }
    }

    public record ChatRequest(
            @NotBlank @Size(max = 2000) String prompt
    ) {}

    public record ChatResponse(
            String reply,
            String toolUsed,
            Map<String, Object> data
    ) {}

    public record ExecuteToolRequest(
            @NotBlank String toolName,
            Map<String, Object> arguments
    ) {}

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
