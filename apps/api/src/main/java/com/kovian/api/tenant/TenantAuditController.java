package com.kovian.api.tenant;

import com.kovian.api.tenant.TenantScoped;

import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/tenants/{tenantSlug}/audit-events")
@TenantScoped
public class TenantAuditController {
    private static final Set<String> READ_ROLES = Set.of("OWNER", "ADMIN");

    private final JdbcTemplate jdbc;
    private final TenantAccessService tenantAccess;

    public TenantAuditController(JdbcTemplate jdbc, TenantAccessService tenantAccess) {
        this.jdbc = jdbc;
        this.tenantAccess = tenantAccess;
    }

    /** Compatibility entry point for existing internal callers; HTTP requests use the fully filtered method below. */
    public List<AuditEventView> list(
            JwtAuthenticationToken authentication, String tenantSlug, int limit) {
        return list(authentication, tenantSlug, limit, 0, null, null, null, null);
    }

    @GetMapping
    public List<AuditEventView> list(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @RequestParam(defaultValue = "50") int limit,
            @RequestParam(defaultValue = "0") int offset,
            @RequestParam(required = false) String action,
            @RequestParam(required = false, name = "q") String query,
            @RequestParam(required = false) OffsetDateTime from,
            @RequestParam(required = false) OffsetDateTime to) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        if (!READ_ROLES.contains(tenant.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "Only tenant owners and administrators can read audit events");
        }
        if (limit < 1 || limit > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be between 1 and 100");
        }
        if (offset < 0 || offset > 10_000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "offset must be between 0 and 10000");
        }
        String normalizedAction = action == null ? null : action.trim();
        String normalizedQuery = query == null ? null : query.trim();
        if (normalizedAction != null && (normalizedAction.isEmpty() || normalizedAction.length() > 100)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "action must contain between 1 and 100 characters");
        }
        if (normalizedQuery != null && normalizedQuery.length() > 160) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "q must not exceed 160 characters");
        }
        if (from != null && to != null && !from.isBefore(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "from must be earlier than to");
        }

        StringBuilder sql = new StringBuilder("""
            SELECT id, actor_membership_id, action, resource_type, resource_id, metadata::text AS metadata,
                   occurred_at
              FROM tenant_audit_events
             WHERE tenant_id = ?
            """);
        java.util.List<Object> parameters = new java.util.ArrayList<>();
        parameters.add(tenant.tenantId());
        if (normalizedAction != null) {
            sql.append(" AND action = ?");
            parameters.add(normalizedAction);
        }
        if (normalizedQuery != null && !normalizedQuery.isEmpty()) {
            sql.append(" AND (action ILIKE ? OR resource_type ILIKE ? OR resource_id::text ILIKE ? OR metadata::text ILIKE ?)");
            String pattern = "%" + normalizedQuery.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
            parameters.add(pattern);
            parameters.add(pattern);
            parameters.add(pattern);
            parameters.add(pattern);
        }
        if (from != null) {
            sql.append(" AND occurred_at >= ?");
            parameters.add(from);
        }
        if (to != null) {
            sql.append(" AND occurred_at < ?");
            parameters.add(to);
        }
        sql.append(" ORDER BY occurred_at DESC, id DESC LIMIT ? OFFSET ?");
        parameters.add(limit);
        parameters.add(offset);
        return jdbc.query(sql.toString(), (rs, row) -> new AuditEventView(
            rs.getObject("id", UUID.class),
            rs.getObject("actor_membership_id", UUID.class),
            rs.getString("action"),
            rs.getString("resource_type"),
            rs.getObject("resource_id", UUID.class),
            rs.getString("metadata"),
            rs.getObject("occurred_at", OffsetDateTime.class)
        ), parameters.toArray());
    }

    public record AuditEventView(
        UUID id, UUID actorMembershipId, String action, String resourceType,
        UUID resourceId, String metadata, OffsetDateTime occurredAt
    ) {}
}
