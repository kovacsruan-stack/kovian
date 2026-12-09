package com.kovian.api.tenant;

import com.kovian.api.tenant.TenantAccessService.WorkspaceMembership;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lists only workspaces resolved by the database's security-definer membership function.
 * Direct table joins are intentionally avoided because tenant RLS hides memberships
 * when no tenant context has been selected yet.
 */
@RestController
@RequestMapping("/api/me")
public class TenantWorkspaceController {
    private final TenantAccessService tenantAccess;

    public TenantWorkspaceController(TenantAccessService tenantAccess) {
        this.tenantAccess = tenantAccess;
    }

    @GetMapping("/workspaces")
    public List<WorkspaceMembershipView> listWorkspaces() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken jwt) || jwt.getToken() == null) {
            throw new AccessDeniedException("Validated bearer identity is required.");
        }

        String issuer = jwt.getToken().getIssuer() == null
            ? null : jwt.getToken().getIssuer().toString();
        String subject = jwt.getToken().getSubject();
        if (!StringUtils.hasText(issuer) || !StringUtils.hasText(subject)) {
            throw new AccessDeniedException("A validated issuer and subject are required.");
        }

        return tenantAccess.listActiveMemberships(jwt).stream()
            .map(workspace -> new WorkspaceMembershipView(
                workspace.tenantId(),
                workspace.tenantSlug(),
                workspace.displayName(),
                workspace.role(),
                workspace.membershipId()
            ))
            .toList();
    }

    public record WorkspaceMembershipView(
        UUID tenantId,
        String tenantSlug,
        String displayName,
        String role,
        UUID membershipId
    ) {}
}
