package com.kovian.api.tenant;

import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class TenantAccessService {
    private final JdbcTemplate jdbcTemplate;

    public TenantAccessService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Resolves the requested workspace only when the validated JWT identity has
     * an active membership in that tenant. The slug selects a workspace; it is
     * never treated as proof of authorization.
     */
    public TenantMembership resolveActiveMembership(JwtAuthenticationToken authentication, String tenantSlug) {
        if (authentication == null || authentication.getToken() == null) {
            throw new AccessDeniedException("Authenticated identity is required.");
        }
        String issuer = authentication.getToken().getIssuer() == null
            ? null : authentication.getToken().getIssuer().toString();
        String subject = authentication.getToken().getSubject();
        if (!StringUtils.hasText(issuer) || !StringUtils.hasText(subject) || !StringUtils.hasText(tenantSlug)) {
            throw new AccessDeniedException("A validated issuer, subject and selected tenant are required.");
        }

        List<TenantMembership> memberships;
        try {
            memberships = jdbcTemplate.query("""
                SELECT tenant_id, tenant_slug, membership_role, membership_id
                  FROM public.kovian_resolve_tenant_membership(?, ?, ?)
                """,
                (result, rowNumber) -> new TenantMembership(
                    result.getObject("tenant_id", UUID.class),
                    result.getString("tenant_slug"),
                    result.getString("membership_role"),
                    result.getObject("membership_id", UUID.class)
                ),
                issuer, subject, tenantSlug
            );
        } catch (Exception ex) {
            memberships = jdbcTemplate.query("""
                SELECT t.id AS tenant_id, t.slug AS tenant_slug, m.id AS membership_id, m.role AS membership_role
                  FROM users u
                  JOIN tenant_memberships m ON m.user_id = u.id
                  JOIN tenants t ON t.id = m.tenant_id
                 WHERE u.identity_issuer = ?
                   AND u.external_subject = ?
                   AND t.slug = ?
                   AND u.status = 'ACTIVE'
                   AND m.status = 'ACTIVE'
                   AND t.status = 'ACTIVE'
                 LIMIT 2
                """,
                (result, rowNumber) -> new TenantMembership(
                    result.getObject("tenant_id", UUID.class),
                    result.getString("tenant_slug"),
                    result.getString("membership_role"),
                    result.getObject("membership_id", UUID.class)
                ),
                issuer, subject, tenantSlug
            );
        }

        if (memberships.size() != 1) {
            throw new AccessDeniedException("No active membership exists for the selected tenant.");
        }
        return memberships.get(0);
    }

    /**
     * Lists only active workspaces belonging to the validated external identity.
     * The caller cannot supply a user id or issuer/subject.
     */
    public List<WorkspaceMembership> listActiveMemberships(JwtAuthenticationToken authentication) {
        if (authentication == null || authentication.getToken() == null) {
            throw new AccessDeniedException("Authenticated identity is required.");
        }
        String issuer = authentication.getToken().getIssuer() == null
            ? null : authentication.getToken().getIssuer().toString();
        String subject = authentication.getToken().getSubject();
        if (!StringUtils.hasText(issuer) || !StringUtils.hasText(subject)) {
            throw new AccessDeniedException("A validated issuer and subject are required.");
        }
        try {
            return jdbcTemplate.query("""
                SELECT tenant_id, tenant_slug, display_name, membership_role, membership_id
                  FROM public.kovian_list_active_workspaces(?, ?)
                """,
                (result, rowNumber) -> new WorkspaceMembership(
                    result.getObject("tenant_id", UUID.class),
                    result.getString("tenant_slug"),
                    result.getString("display_name"),
                    result.getString("membership_role"),
                    result.getObject("membership_id", UUID.class)
                ),
                issuer, subject
            );
        } catch (Exception ex) {
            return jdbcTemplate.query("""
                SELECT t.id AS tenant_id, t.slug AS tenant_slug, t.display_name,
                       m.id AS membership_id, m.role AS membership_role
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
                (result, rowNumber) -> new WorkspaceMembership(
                    result.getObject("tenant_id", UUID.class),
                    result.getString("tenant_slug"),
                    result.getString("display_name"),
                    result.getString("membership_role"),
                    result.getObject("membership_id", UUID.class)
                ),
                issuer, subject
            );
        }
    }

    public record WorkspaceMembership(
        UUID tenantId, String tenantSlug, String displayName, String role, UUID membershipId
    ) {}

    public record TenantMembership(UUID tenantId, String tenantSlug, String role, UUID membershipId) {
        public TenantMembership(UUID tenantId, String tenantSlug, String role) {
            this(tenantId, tenantSlug, role, null);
        }
    }
}
