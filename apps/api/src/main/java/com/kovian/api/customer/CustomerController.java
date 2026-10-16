package com.kovian.api.customer;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/tenants/{tenantSlug}/customers")
public class CustomerController {
    private static final RowMapper<CustomerView> CUSTOMER_ROW = (rs, row) -> new CustomerView(
        rs.getObject("id", UUID.class).toString(),
        rs.getString("full_name"),
        rs.getString("email"),
        rs.getString("phone"),
        rs.getString("status"),
        rs.getString("notes")
    );

    private final JdbcTemplate jdbc;
    private final TenantAccessService tenantAccess;

    public CustomerController(JdbcTemplate jdbc, TenantAccessService tenantAccess) {
        this.jdbc = jdbc;
        this.tenantAccess = tenantAccess;
    }

    @GetMapping
    public List<CustomerView> list(
        @PathVariable String tenantSlug,
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String status,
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
        if (status != null && !List.of("LEAD", "ACTIVE", "INACTIVE", "ARCHIVED").contains(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid customer status.");
        }
        String pattern = q == null || q.isBlank() ? null : "%" + q.trim() + "%";
        return jdbc.query("""
            SELECT id, full_name, email, phone, status, notes
              FROM customers
             WHERE tenant_id = ?
               AND (? IS NULL OR full_name ILIKE ? OR email ILIKE ? OR phone ILIKE ?)
               AND (? IS NULL OR status = ?)
             ORDER BY full_name, id
             LIMIT ? OFFSET ?
            """, CUSTOMER_ROW, membership.tenantId(), pattern, pattern, pattern, pattern, status, status, limit, offset);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerView create(@PathVariable String tenantSlug, @Valid @RequestBody CustomerRequest input) {
        TenantMembership membership = membership(tenantSlug);
        requireWrite(membership);
        UUID id = UUID.randomUUID();
        jdbc.update("""
            INSERT INTO customers (id, tenant_id, full_name, email, phone, status, notes)
            VALUES (?, ?, ?, ?, ?, 'ACTIVE', ?)
            """, id, membership.tenantId(), input.fullName().trim(), clean(input.email()), clean(input.phone()), clean(input.notes()));
        return getOne(membership.tenantId(), id);
    }

    @PatchMapping("/{customerId}")
    public CustomerView update(
        @PathVariable String tenantSlug,
        @PathVariable UUID customerId,
        @Valid @RequestBody CustomerUpdateRequest input
    ) {
        TenantMembership membership = membership(tenantSlug);
        requireWrite(membership);
        int changed = jdbc.update("""
            UPDATE customers
               SET full_name = ?, email = ?, phone = ?, status = ?, notes = ?, updated_at = now()
             WHERE tenant_id = ? AND id = ?
            """, input.fullName().trim(), clean(input.email()), clean(input.phone()), input.status(),
            clean(input.notes()), membership.tenantId(), customerId);
        if (changed == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found.");
        return getOne(membership.tenantId(), customerId);
    }

    private TenantMembership membership(String tenantSlug) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)) {
            throw new org.springframework.security.access.AccessDeniedException("Validated bearer identity is required.");
        }
        return tenantAccess.resolveActiveMembership(jwtAuthentication, tenantSlug);
    }

    private static void requireWrite(TenantMembership membership) {
        if (!List.of("OWNER", "ADMIN", "MANAGER", "STAFF").contains(membership.role())) {
            throw new org.springframework.security.access.AccessDeniedException("This workspace role is not allowed to modify customers.");
        }
    }

    private CustomerView getOne(UUID tenantId, UUID customerId) {
        return jdbc.query("""
            SELECT id, full_name, email, phone, status, notes
              FROM customers WHERE tenant_id = ? AND id = ?
            """, CUSTOMER_ROW, tenantId, customerId).stream().findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found."));
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public record CustomerView(String id, String fullName, String email, String phone, String status, String notes) {}
    public record CustomerRequest(
        @NotBlank @Size(max = 180) String fullName,
        @Email @Size(max = 320) String email,
        @Size(max = 40) String phone,
        @Size(max = 10_000) String notes
    ) {}
    public record CustomerUpdateRequest(
        @NotBlank @Size(max = 180) String fullName,
        @Email @Size(max = 320) String email,
        @Size(max = 40) String phone,
        @NotBlank @jakarta.validation.constraints.Pattern(regexp = "LEAD|ACTIVE|INACTIVE|ARCHIVED") String status,
        @Size(max = 10_000) String notes
    ) {}
}
