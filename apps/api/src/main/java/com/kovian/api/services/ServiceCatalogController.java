package com.kovian.api.services;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

@RestController
@RequestMapping("/api/tenants/{tenantSlug}/services")
public class ServiceCatalogController {
    private static final Set<String> WRITE_ROLES = Set.of("OWNER", "ADMIN", "MANAGER");

    private final JdbcTemplate jdbc;
    private final TenantAccessService tenantAccess;

    public ServiceCatalogController(JdbcTemplate jdbc, TenantAccessService tenantAccess) {
        this.jdbc = jdbc;
        this.tenantAccess = tenantAccess;
    }

    public List<ServiceView> list(JwtAuthenticationToken authentication, String tenantSlug) {
        return listFiltered(authentication, tenantSlug, null, 100, 0);
    }

    @GetMapping
    public List<ServiceView> listFiltered(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "100") int limit,
            @RequestParam(defaultValue = "0") int offset) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        if (limit < 1 || limit > 200 || offset < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be 1..200 and offset must be non-negative");
        }
        boolean canManageCatalog = Set.of("OWNER", "ADMIN", "MANAGER").contains(tenant.role());
        String query = q == null || q.isBlank() ? null : q.trim().toLowerCase(Locale.ROOT);
        return jdbc.query("""
            SELECT id, name, description, duration_minutes, price, currency, active
              FROM services
             WHERE tenant_id = ? AND (? = TRUE OR active = TRUE)
               AND (CAST(? AS varchar) IS NULL OR lower(name) LIKE CAST(? AS varchar) OR lower(coalesce(description, '')) LIKE CAST(? AS varchar))
             ORDER BY name, id
             LIMIT ? OFFSET ?
            """, (rs, row) -> new ServiceView(
                rs.getObject("id", UUID.class), rs.getString("name"), rs.getString("description"),
                rs.getInt("duration_minutes"), rs.getBigDecimal("price"), rs.getString("currency").trim(),
                rs.getBoolean("active")
            ), tenant.tenantId(), canManageCatalog, query,
            query == null ? null : "%" + query + "%", query == null ? null : "%" + query + "%", limit, offset);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ServiceView create(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @Valid @RequestBody CreateServiceRequest request) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        if (!WRITE_ROLES.contains(tenant.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Manager role is required to manage services");
        }
        UUID id = UUID.randomUUID();
        String name = request.name().trim();
        String currency = request.currency().toUpperCase(Locale.ROOT);
        jdbc.update("""
            INSERT INTO services (id, tenant_id, name, description, duration_minutes, price, currency, active)
            VALUES (?, ?, ?, ?, ?, ?, ?, TRUE)
            """, id, tenant.tenantId(), name, normalizeOptional(request.description()),
            request.durationMinutes(), request.price(), currency);
        jdbc.update("""
            INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, 'SERVICE_CREATED', 'SERVICE', ?, '{}'::jsonb)
            """, tenant.tenantId(), tenant.membershipId(), id);
        return new ServiceView(id, name, normalizeOptional(request.description()),
            request.durationMinutes(), request.price(), currency, true);
    }

    @PatchMapping("/{serviceId}")
    @Transactional
    public ServiceView update(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @PathVariable UUID serviceId,
            @Valid @RequestBody UpdateServiceRequest request) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        if (!WRITE_ROLES.contains(tenant.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Manager role is required to manage services");
        }
        String name = request.name().trim();
        String currency = request.currency().toUpperCase(Locale.ROOT);
        int changed = jdbc.update("""
            UPDATE services
               SET name = ?, description = ?, duration_minutes = ?, price = ?, currency = ?, active = ?, updated_at = now()
             WHERE tenant_id = ? AND id = ?
            """, name, normalizeOptional(request.description()), request.durationMinutes(),
            request.price(), currency, request.active(), tenant.tenantId(), serviceId);
        if (changed != 1) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Service was not found in this tenant");
        }
        jdbc.update("""
            INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, 'SERVICE_UPDATED', 'SERVICE', ?, CAST(? AS jsonb))
            """, tenant.tenantId(), tenant.membershipId(), serviceId,
            "{\"active\":" + request.active() + "}");
        return jdbc.queryForObject("""
            SELECT id, name, description, duration_minutes, price, currency, active
              FROM services
             WHERE tenant_id = ? AND id = ?
            """, (rs, row) -> new ServiceView(
                rs.getObject("id", UUID.class), rs.getString("name"), rs.getString("description"),
                rs.getInt("duration_minutes"), rs.getBigDecimal("price"), rs.getString("currency").trim(),
                rs.getBoolean("active")
            ), tenant.tenantId(), serviceId);
    }

    private static String normalizeOptional(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }

    public record CreateServiceRequest(
        @NotBlank @Size(max = 180) String name,
        @Size(max = 2000) String description,
        @Min(5) @Max(1440) int durationMinutes,
        @NotNull @DecimalMin("0.00") BigDecimal price,
        @NotBlank @Pattern(regexp = "(?i)^[A-Z]{3}$") String currency
    ) {}

    public record UpdateServiceRequest(
        @NotBlank @Size(max = 180) String name,
        @Size(max = 2000) String description,
        @Min(5) @Max(1440) int durationMinutes,
        @NotNull @DecimalMin("0.00") BigDecimal price,
        @NotBlank @Pattern(regexp = "(?i)^[A-Z]{3}$") String currency,
        @NotNull Boolean active
    ) {}

    public record ServiceView(
        UUID id, String name, String description, int durationMinutes, BigDecimal price, String currency, boolean active
    ) {}
}
