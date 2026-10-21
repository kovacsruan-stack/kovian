package com.kovian.api.tenant;

import com.kovian.api.tenant.TenantScoped;

import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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

/**
 * Read-only, tenant-scoped team directory. Membership provisioning and role
 * changes remain disabled until a trusted identity-provisioning workflow exists.
 */
@RestController
@RequestMapping("/api/tenants/{tenantSlug}/team")
@TenantScoped
public class TenantTeamController {
    private static final Set<String> READ_ROLES = Set.of("OWNER", "ADMIN");
    private static final Set<String> MEMBERSHIP_ROLES = Set.of("OWNER", "ADMIN", "MANAGER", "STAFF", "VIEWER");
    private static final Set<String> MEMBERSHIP_STATUSES = Set.of("ACTIVE", "INVITED");

    private final JdbcTemplate jdbc;
    private final TenantAccessService tenantAccess;

    public TenantTeamController(JdbcTemplate jdbc, TenantAccessService tenantAccess) {
        this.jdbc = jdbc;
        this.tenantAccess = tenantAccess;
    }

    /** Compatibility entry point for internal callers; HTTP requests use the filtered endpoint below. */
    public List<TeamMemberView> list(JwtAuthenticationToken authentication, String tenantSlug) {
        return list(authentication, tenantSlug, null, null, null, 100, 0);
    }

    @GetMapping
    public List<TeamMemberView> list(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "100") int limit,
            @RequestParam(defaultValue = "0") int offset) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        if (!READ_ROLES.contains(tenant.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "Only tenant owners and administrators can view the team directory");
        }
        if (limit < 1 || limit > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be between 1 and 100");
        }
        if (offset < 0 || offset > 10_000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "offset must be between 0 and 10000");
        }

        String normalizedRole = normalizeFilter(role, MEMBERSHIP_ROLES, "role");
        String normalizedStatus = normalizeFilter(status, MEMBERSHIP_STATUSES, "status");
        String normalizedQuery = q == null || q.isBlank() ? null : q.trim();
        if (normalizedQuery != null && normalizedQuery.length() > 160) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "q must not exceed 160 characters");
        }

        StringBuilder sql = new StringBuilder("""
            SELECT m.id AS membership_id, u.id AS user_id, u.display_name, u.email,
                   m.role AS membership_role, m.status AS membership_status,
                   u.status AS user_status, m.created_at
              FROM tenant_memberships m
              JOIN users u ON u.id = m.user_id
             WHERE m.tenant_id = ?
               AND m.status IN ('ACTIVE', 'INVITED')
               AND u.status IN ('ACTIVE', 'INVITED')
            """);
        List<Object> parameters = new ArrayList<>();
        parameters.add(tenant.tenantId());
        if (normalizedRole != null) {
            sql.append(" AND m.role = ?");
            parameters.add(normalizedRole);
        }
        if (normalizedStatus != null) {
            sql.append(" AND m.status = ?");
            parameters.add(normalizedStatus);
        }
        if (normalizedQuery != null) {
            sql.append(" AND (u.display_name ILIKE ? OR u.email ILIKE ?)");
            String pattern = "%" + escapeLike(normalizedQuery) + "%";
            parameters.add(pattern);
            parameters.add(pattern);
        }
        sql.append("""
             ORDER BY CASE m.role
                        WHEN 'OWNER' THEN 1 WHEN 'ADMIN' THEN 2 WHEN 'MANAGER' THEN 3
                        WHEN 'STAFF' THEN 4 ELSE 5 END,
                      u.display_name, u.email
             LIMIT ? OFFSET ?
            """);
        parameters.add(limit);
        parameters.add(offset);

        return jdbc.query(sql.toString(), (rs, row) -> new TeamMemberView(
            rs.getObject("membership_id", UUID.class),
            rs.getObject("user_id", UUID.class),
            rs.getString("display_name"),
            rs.getString("email"),
            rs.getString("membership_role"),
            rs.getString("membership_status"),
            rs.getString("user_status"),
            rs.getObject("created_at", OffsetDateTime.class)
        ), parameters.toArray());
    }

    private static String normalizeFilter(String value, Set<String> allowed, String name) {
        if (value == null || value.isBlank()) return null;
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!allowed.contains(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported team " + name + " filter");
        }
        return normalized;
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    public record TeamMemberView(
        UUID membershipId, UUID userId, String displayName, String email,
        String role, String membershipStatus, String userStatus, OffsetDateTime createdAt
    ) {}
}
