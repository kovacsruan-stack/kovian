package com.kovian.api.mcp;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Tenant-scoped REST controller managing external MCP server connections, tools discovery,
 * permission policies, and tool executions with strict multi-tenant isolation.
 */
@RestController
@RequestMapping("/api/tenants/{tenantSlug}/mcp/connections")
@com.kovian.api.tenant.TenantScoped
public class McpConnectionController {

    private static final Set<String> ALLOWED_ROLES = Set.of("OWNER", "ADMIN", "STAFF");

    private final McpConnectionManager connectionManager;
    private final TenantAccessService tenantAccess;

    public McpConnectionController(
        McpConnectionManager connectionManager,
        TenantAccessService tenantAccess
    ) {
        this.connectionManager = connectionManager;
        this.tenantAccess = tenantAccess;
    }

    public record CreateConnectionRequest(
        @NotBlank(message = "O nome da conexão é obrigatório.")
        String name,

        @NotBlank(message = "A URL do servidor MCP é obrigatória.")
        String serverUrl,

        McpTransportType transportType,
        McpAuthType authType
    ) {}

    public record UpdateToolPermissionRequest(
        boolean enabled,
        boolean requiresHumanApproval
    ) {}

    public record CallToolRequest(
        Map<String, Object> arguments,
        UUID approvalRequestId,
        Boolean humanApprovalProvided
    ) {}

    @GetMapping
    public List<McpServerConnectionRecord> listConnections(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken auth,
        @PathVariable String tenantSlug
    ) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        requireRole(tenant, ALLOWED_ROLES);
        return connectionManager.listConnections(tenant.tenantId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public McpServerConnectionRecord createConnection(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken auth,
        @PathVariable String tenantSlug,
        @Valid @RequestBody CreateConnectionRequest request
    ) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        requireRole(tenant, Set.of("OWNER", "ADMIN"));
        return connectionManager.registerConnection(
            tenant.tenantId(),
            request.name(),
            request.serverUrl(),
            request.transportType(),
            request.authType()
        );
    }

    @PostMapping("/{connectionId}/discover")
    public McpServerConnectionRecord rediscoverServer(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken auth,
        @PathVariable String tenantSlug,
        @PathVariable UUID connectionId
    ) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        requireRole(tenant, Set.of("OWNER", "ADMIN"));
        try {
            return connectionManager.triggerDiscovery(tenant.tenantId(), connectionId);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, ex.getMessage());
        }
    }

    @PostMapping("/{connectionId}/oauth/initiate")
    public McpOAuthService.OAuthInitiationResult initiateOAuth(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken auth,
        @PathVariable String tenantSlug,
        @PathVariable UUID connectionId
    ) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        requireRole(tenant, Set.of("OWNER", "ADMIN"));
        try {
            return connectionManager.initiateOAuth(tenant.tenantId(), connectionId);
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Falha ao iniciar autenticação OAuth: " + ex.getMessage());
        }
    }

    @GetMapping("/{connectionId}/tools")
    public List<McpDiscoveredToolRecord> listTools(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken auth,
        @PathVariable String tenantSlug,
        @PathVariable UUID connectionId
    ) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        requireRole(tenant, ALLOWED_ROLES);
        return connectionManager.listTools(tenant.tenantId(), connectionId);
    }

    @PutMapping("/{connectionId}/tools/{toolName}")
    public Map<String, Object> updateToolPermission(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken auth,
        @PathVariable String tenantSlug,
        @PathVariable UUID connectionId,
        @PathVariable String toolName,
        @RequestBody UpdateToolPermissionRequest request
    ) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        requireRole(tenant, Set.of("OWNER", "ADMIN"));
        boolean updated = connectionManager.updateToolStatus(
            tenant.tenantId(), connectionId, toolName, request.enabled(), request.requiresHumanApproval()
        );
        if (!updated) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ferramenta não encontrada.");
        }
        return Map.of("success", true, "toolName", toolName, "enabled", request.enabled(), "requiresHumanApproval", request.requiresHumanApproval());
    }

    @PostMapping("/{connectionId}/tools/{toolName}/approval-requests")
    public McpApprovalRequestRecord createApprovalRequest(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken auth,
        @PathVariable String tenantSlug,
        @PathVariable UUID connectionId,
        @PathVariable String toolName,
        @RequestBody(required = false) Map<String, Object> arguments
    ) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        requireRole(tenant, ALLOWED_ROLES);
        Map<String, Object> args = arguments != null ? arguments : Collections.emptyMap();
        return connectionManager.createApprovalRequest(
            tenant.tenantId(), connectionId, toolName, args, tenant.membershipId().toString()
        );
    }

    @GetMapping("/{connectionId}/approval-requests")
    public List<McpApprovalRequestRecord> listApprovalRequests(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken auth,
        @PathVariable String tenantSlug,
        @PathVariable UUID connectionId
    ) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        requireRole(tenant, ALLOWED_ROLES);
        return connectionManager.listApprovalRequests(tenant.tenantId(), connectionId);
    }

    @PostMapping("/approval-requests/{requestId}/approve")
    public McpApprovalRequestRecord approveRequest(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken auth,
        @PathVariable String tenantSlug,
        @PathVariable UUID requestId
    ) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        requireRole(tenant, Set.of("OWNER", "ADMIN"));
        return connectionManager.approveRequest(tenant.tenantId(), requestId, tenant.membershipId().toString());
    }

    @PostMapping("/approval-requests/{requestId}/reject")
    public McpApprovalRequestRecord rejectRequest(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken auth,
        @PathVariable String tenantSlug,
        @PathVariable UUID requestId
    ) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        requireRole(tenant, Set.of("OWNER", "ADMIN"));
        return connectionManager.rejectRequest(tenant.tenantId(), requestId, tenant.membershipId().toString());
    }

    @GetMapping("/{connectionId}/logs")
    public List<McpToolExecutionLogRecord> listExecutionLogs(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken auth,
        @PathVariable String tenantSlug,
        @PathVariable UUID connectionId
    ) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        requireRole(tenant, ALLOWED_ROLES);
        return connectionManager.listExecutionLogs(tenant.tenantId(), connectionId);
    }

    @PostMapping("/{connectionId}/tools/{toolName}/call")
    public McpProtocolClient.McpToolCallResult callTool(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken auth,
        @PathVariable String tenantSlug,
        @PathVariable UUID connectionId,
        @PathVariable String toolName,
        @RequestBody(required = false) CallToolRequest request
    ) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        requireRole(tenant, ALLOWED_ROLES);
        Map<String, Object> args = request != null && request.arguments() != null ? request.arguments() : Collections.emptyMap();
        if (request != null && request.approvalRequestId() != null) {
            return connectionManager.callTool(tenant.tenantId(), connectionId, toolName, args, request.approvalRequestId(), tenant.membershipId().toString());
        }
        boolean approval = request != null && Boolean.TRUE.equals(request.humanApprovalProvided());
        return connectionManager.callTool(tenant.tenantId(), connectionId, toolName, args, approval);
    }

    @PostMapping("/{connectionId}/disconnect")
    public Map<String, Object> disconnect(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken auth,
        @PathVariable String tenantSlug,
        @PathVariable UUID connectionId
    ) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        requireRole(tenant, Set.of("OWNER", "ADMIN"));
        boolean ok = connectionManager.disconnect(tenant.tenantId(), connectionId);
        if (!ok) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Conexão MCP não encontrada.");
        }
        return Map.of("success", true, "status", "DISCONNECTED");
    }

    @DeleteMapping("/{connectionId}")
    public Map<String, Object> deleteConnection(
        @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken auth,
        @PathVariable String tenantSlug,
        @PathVariable UUID connectionId
    ) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        requireRole(tenant, Set.of("OWNER", "ADMIN"));
        boolean ok = connectionManager.removeConnection(tenant.tenantId(), connectionId);
        if (!ok) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Conexão MCP não encontrada.");
        }
        return Map.of("success", true, "removed", true);
    }

    private void requireRole(TenantMembership membership, Set<String> roles) {
        if (membership == null || !roles.contains(membership.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Seu papel no workspace não possui permissão para esta operação.");
        }
    }
}
