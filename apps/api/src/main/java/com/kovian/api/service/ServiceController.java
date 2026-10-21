package com.kovian.api.service;

import com.kovian.api.tenant.TenantScoped;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/tenants/{tenantSlug}/services")
@TenantScoped
public class ServiceController {
    private static final RowMapper<ServiceView> SERVICE_ROW = (rs, row) -> new ServiceView(
        rs.getObject("id", UUID.class).toString(),
        rs.getString("name"),
        rs.getString("description"),
        rs.getInt("duration_minutes"),
        rs.getBigDecimal("price"),
        rs.getString("currency").trim(),
        rs.getBoolean("active")
    );

    private final JdbcTemplate jdbc;
    private final TenantAccessService tenantAccess;

    public ServiceController(JdbcTemplate jdbc, TenantAccessService tenantAccess) {
        this.jdbc = jdbc;
        this.tenantAccess = tenantAccess;
    }

    @GetMapping
    public List<ServiceView> list(
        @PathVariable String tenantSlug,
        @RequestParam(required = false) String q,
        @RequestParam(defaultValue = "100") int limit,
        @RequestParam(defaultValue = "0") int offset
    ) {
        TenantMembership membership = membership(tenantSlug);
        if (limit < 1 || limit > 100 || offset < 0 || offset > 10_000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid pagination.");
        }
        if (q != null && q.length() > 160) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Search text is too long.");
        }
        boolean canViewInactive = canManage(membership.role());
        String pattern = q == null || q.isBlank() ? null : "%" + q.trim() + "%";
        return jdbc.query("""
            SELECT id, name, description, duration_minutes, price, currency, active
              FROM services
             WHERE tenant_id = ?
               AND (? OR active = TRUE)
               AND (?::varchar IS NULL OR name ILIKE ? OR description ILIKE ?)
             ORDER BY active DESC, name, id
             LIMIT ? OFFSET ?
            """, SERVICE_ROW, membership.tenantId(), canViewInactive, pattern, pattern, pattern, limit, offset);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ServiceView create(@PathVariable String tenantSlug, @Valid @RequestBody ServiceRequest input) {
        TenantMembership membership = membership(tenantSlug);
        requireManage(membership);
        UUID id = UUID.randomUUID();
        try {
            jdbc.update("""
                INSERT INTO services (id, tenant_id, name, description, duration_minutes, price, currency, active)
                VALUES (?, ?, ?, ?, ?, ?, ?, TRUE)
                """, id, membership.tenantId(), input.name().trim(), clean(input.description()),
                input.durationMinutes(), input.price(), input.currency().trim().toUpperCase(java.util.Locale.ROOT));
            if (membership.membershipId() != null) {
                jdbc.update("""
                    INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
                    VALUES (?, ?, 'SERVICE_CREATED', 'SERVICE', ?, '{}'::jsonb)
                    """, membership.tenantId(), membership.membershipId(), id);
            }
        } catch (DataIntegrityViolationException conflict) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A service with this name already exists in this workspace.");
        }
        return getOne(membership.tenantId(), id);
    }

    @PatchMapping("/{serviceId}")
    public ServiceView update(
        @PathVariable String tenantSlug,
        @PathVariable UUID serviceId,
        @Valid @RequestBody ServiceUpdateRequest input
    ) {
        TenantMembership membership = membership(tenantSlug);
        requireManage(membership);
        try {
            int changed = jdbc.update("""
                UPDATE services
                   SET name = ?, description = ?, duration_minutes = ?, price = ?, currency = ?, active = ?, updated_at = now()
                 WHERE tenant_id = ? AND id = ?
                """, input.name().trim(), clean(input.description()), input.durationMinutes(), input.price(),
                input.currency().trim().toUpperCase(java.util.Locale.ROOT), input.active(), membership.tenantId(), serviceId);
            if (changed == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found.");
            if (membership.membershipId() != null) {
                jdbc.update("""
                    INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
                    VALUES (?, ?, 'SERVICE_UPDATED', 'SERVICE', ?, CAST(? AS jsonb))
                    """, membership.tenantId(), membership.membershipId(), serviceId, "{\"active\":" + input.active() + "}");
            }
        } catch (DataIntegrityViolationException conflict) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A service with this name already exists in this workspace.");
        }
        return getOne(membership.tenantId(), serviceId);
    }

    private TenantMembership membership(String tenantSlug) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)) {
            throw new AccessDeniedException("Validated bearer identity is required.");
        }
        return tenantAccess.resolveActiveMembership(jwtAuthentication, tenantSlug);
    }

    private static void requireManage(TenantMembership membership) {
        if (!canManage(membership.role())) {
            throw new AccessDeniedException("Only workspace owners, admins or managers can change services.");
        }
    }

    private static boolean canManage(String role) {
        return List.of("OWNER", "ADMIN", "MANAGER").contains(role);
    }

    private ServiceView getOne(UUID tenantId, UUID serviceId) {
        return jdbc.query("""
            SELECT id, name, description, duration_minutes, price, currency, active
              FROM services WHERE tenant_id = ? AND id = ?
            """, SERVICE_ROW, tenantId, serviceId).stream().findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found."));
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public record ServiceView(String id, String name, String description, int durationMinutes, BigDecimal price, String currency, boolean active) {}
    public record ServiceRequest(
        @NotBlank @Size(max = 180) String name,
        @Size(max = 10_000) String description,
        @jakarta.validation.constraints.Min(5) @jakarta.validation.constraints.Max(1440) int durationMinutes,
        @NotNull @DecimalMin("0.00") BigDecimal price,
        @NotBlank @Pattern(regexp = "[A-Za-z]{3}") String currency
    ) {}
    public record ServiceUpdateRequest(
        @NotBlank @Size(max = 180) String name,
        @Size(max = 10_000) String description,
        @jakarta.validation.constraints.Min(5) @jakarta.validation.constraints.Max(1440) int durationMinutes,
        @NotNull @DecimalMin("0.00") BigDecimal price,
        @NotBlank @Pattern(regexp = "[A-Za-z]{3}") String currency,
        boolean active
    ) {}
}
