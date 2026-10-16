package com.kovian.api.tenant;

import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Resolves only workspaces already granted to the authenticated identity. */
@RestController
@RequestMapping("/api/me")
public class TenantWorkspaceController {
    private final JdbcTemplate jdbc;

    public TenantWorkspaceController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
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

        return jdbc.query("""
            SELECT t.id AS tenant_id, t.slug AS tenant_slug, t.display_name,
                   m.role AS membership_role, m.id AS membership_id
              FROM users u
              JOIN tenant_memberships m ON m.user_id = u.id
              JOIN tenants t ON t.id = m.tenant_id
             WHERE u.identity_issuer = ?
               AND u.external_subject = ?
               AND u.status = 'ACTIVE'
               AND m.status = 'ACTIVE'
               AND t.status = 'ACTIVE'
             ORDER BY t.display_name, t.slug
            """,
            (result, rowNumber) -> new WorkspaceMembershipView(
                result.getObject("tenant_id", UUID.class),
                result.getString("tenant_slug"),
                result.getString("display_name"),
                result.getString("membership_role"),
                result.getObject("membership_id", UUID.class)
            ),
            issuer, subject);
    }

    public record WorkspaceMembershipView(
        UUID tenantId,
        String tenantSlug,
        String displayName,
        String role,
        UUID membershipId
    ) {}
}
