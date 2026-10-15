package com.kovian.api.customers;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

@RestController
@RequestMapping("/api/tenants/{tenantSlug}/customers")
public class CustomerController {
    private static final Set<String> WRITE_ROLES = Set.of("OWNER", "ADMIN", "MANAGER", "STAFF");

    private final JdbcTemplate jdbc;
    private final TenantAccessService tenantAccess;

    public CustomerController(JdbcTemplate jdbc, TenantAccessService tenantAccess) {
        this.jdbc = jdbc;
        this.tenantAccess = tenantAccess;
    }

    public List<CustomerView> list(JwtAuthenticationToken authentication, String tenantSlug) {
        return listFiltered(authentication, tenantSlug, null, null, 100, 0);
    }

    @GetMapping
    public List<CustomerView> listFiltered(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "100") int limit,
            @RequestParam(defaultValue = "0") int offset) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        if (limit < 1 || limit > 200 || offset < 0 || offset > 10_000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be 1..200 and offset must be 0..10000");
        }
        String normalizedStatus = status == null || status.isBlank() ? null : status.trim().toUpperCase(java.util.Locale.ROOT);
        if (normalizedStatus != null && !Set.of("LEAD", "ACTIVE", "INACTIVE", "ARCHIVED").contains(normalizedStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported customer status filter");
        }
        String query = q == null || q.isBlank() ? null : q.trim().toLowerCase(java.util.Locale.ROOT);
        if (query != null && query.length() > 160) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "q must not exceed 160 characters");
        }
        String escapedQuery = query == null ? null : query.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        String phoneQuery = query == null ? null : query.replaceAll("[^0-9]", "");
        return jdbc.query("""
            SELECT id, full_name, email, phone, status, notes
              FROM customers
             WHERE tenant_id = ?
               AND (CAST(? AS varchar) IS NOT NULL OR status <> 'ARCHIVED')
               AND (CAST(? AS varchar) IS NULL OR status = CAST(? AS varchar))
               AND (CAST(? AS varchar) IS NULL OR lower(full_name) LIKE CAST(? AS varchar) OR lower(coalesce(email, '')) LIKE CAST(? AS varchar)
                    OR (CAST(? AS varchar) <> '' AND regexp_replace(coalesce(phone, ''), '[^0-9]', '', 'g') LIKE CAST(? AS varchar)))
             ORDER BY full_name, id
             LIMIT ? OFFSET ?
            """, (rs, row) -> new CustomerView(
                rs.getObject("id", UUID.class), rs.getString("full_name"), rs.getString("email"),
                rs.getString("phone"), rs.getString("status"), rs.getString("notes")
            ), tenant.tenantId(), normalizedStatus, normalizedStatus, normalizedStatus,
            query, escapedQuery == null ? null : "%" + escapedQuery + "%", escapedQuery == null ? null : "%" + escapedQuery + "%",
            phoneQuery == null ? null : phoneQuery, phoneQuery == null ? null : "%" + phoneQuery + "%", limit, offset);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public CustomerView create(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @Valid @RequestBody CreateCustomerRequest request) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        if (!WRITE_ROLES.contains(tenant.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Staff role is required to create customers");
        }
        UUID id = UUID.randomUUID();
        jdbc.update("""
            INSERT INTO customers (id, tenant_id, full_name, email, phone, status, notes)
            VALUES (?, ?, ?, ?, ?, 'LEAD', ?)
            """, id, tenant.tenantId(), request.fullName().trim(),
            normalizeOptional(request.email()), normalizeOptional(request.phone()),
            normalizeOptional(request.notes()));
        jdbc.update("""
            INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, 'CUSTOMER_CREATED', 'CUSTOMER', ?, '{}'::jsonb)
            """, tenant.tenantId(), tenant.membershipId(), id);
        return new CustomerView(id, request.fullName().trim(), normalizeOptional(request.email()),
            normalizeOptional(request.phone()), "LEAD", normalizeOptional(request.notes()));
    }

    @org.springframework.web.bind.annotation.PatchMapping("/{customerId}")
    @Transactional
    public CustomerView update(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @PathVariable UUID customerId,
            @Valid @RequestBody UpdateCustomerRequest request) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        if (!WRITE_ROLES.contains(tenant.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Staff role is required to update customers");
        }
        int changed = jdbc.update("""
            UPDATE customers
               SET full_name = ?, email = ?, phone = ?, status = ?, notes = ?, updated_at = now()
             WHERE tenant_id = ? AND id = ?
            """, request.fullName().trim(), normalizeOptional(request.email()),
            normalizeOptional(request.phone()), request.status(), normalizeOptional(request.notes()),
            tenant.tenantId(), customerId);
        if (changed != 1) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer was not found in this tenant");
        }
        jdbc.update("""
            INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, 'CUSTOMER_UPDATED', 'CUSTOMER', ?, CAST(? AS jsonb))
            """, tenant.tenantId(), tenant.membershipId(), customerId,
            "{\"status\":\"" + request.status() + "\"}");
        return jdbc.queryForObject("""
            SELECT id, full_name, email, phone, status, notes
              FROM customers
             WHERE tenant_id = ? AND id = ?
            """, (rs, row) -> new CustomerView(
                rs.getObject("id", UUID.class), rs.getString("full_name"), rs.getString("email"),
                rs.getString("phone"), rs.getString("status"), rs.getString("notes")
            ), tenant.tenantId(), customerId);
    }

    private static String normalizeOptional(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }

    public record CreateCustomerRequest(
        @NotBlank @Size(max = 180) String fullName,
        @Email @Size(max = 320) String email,
        @Size(max = 40) String phone,
        @Size(max = 2000) String notes
    ) {}

    public record UpdateCustomerRequest(
        @NotBlank @Size(max = 180) String fullName,
        @Email @Size(max = 320) String email,
        @Size(max = 40) String phone,
        @NotBlank @Pattern(regexp = "^(LEAD|ACTIVE|INACTIVE|ARCHIVED)$") String status,
        @Size(max = 2000) String notes
    ) {}

    public record CustomerView(UUID id, String fullName, String email, String phone, String status, String notes) {}
}
