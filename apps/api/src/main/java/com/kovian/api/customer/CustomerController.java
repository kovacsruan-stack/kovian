package com.kovian.api.customer;

import com.kovian.api.tenant.TenantScoped;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/tenants/{tenantSlug}/customers")
@TenantScoped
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
               AND (?::varchar IS NULL OR full_name ILIKE ? OR email ILIKE ? OR phone ILIKE ?)
               AND (?::varchar IS NULL OR status = ?)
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
        if (membership.membershipId() != null) {
            jdbc.update("""
                INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
                VALUES (?, ?, 'CUSTOMER_CREATED', 'CUSTOMER', ?, '{}'::jsonb)
                """, membership.tenantId(), membership.membershipId(), id);
        }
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
        if (membership.membershipId() != null) {
            jdbc.update("""
                INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
                VALUES (?, ?, 'CUSTOMER_UPDATED', 'CUSTOMER', ?, CAST(? AS jsonb))
                """, membership.tenantId(), membership.membershipId(), customerId, "{\"status\":\"" + input.status() + "\"}");
        }
        return getOne(membership.tenantId(), customerId);
    }

    @PostMapping("/import-csv")
    @Transactional
    public CustomerBatchImportResult importBatch(
        @PathVariable String tenantSlug,
        @Valid @RequestBody CustomerBatchImportRequest input
    ) {
        TenantMembership membership = membership(tenantSlug);
        requireWrite(membership);

        if (input.items() == null || input.items().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A lista de importação não pode ser vazia.");
        }
        if (input.items().size() > 1000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O lote de importação excede o limite de 1000 registros por envio.");
        }

        // Fetch existing emails, phones, and names within this tenant scope to guard against duplicates
        Set<String> existingEmails = new HashSet<>(jdbc.query(
            "SELECT lower(email) FROM customers WHERE tenant_id = ? AND email IS NOT NULL AND status <> 'ARCHIVED'",
            (rs, row) -> rs.getString(1), membership.tenantId()));

        Set<String> existingPhones = new HashSet<>(jdbc.query(
            "SELECT regexp_replace(phone, '[^0-9]', '', 'g') FROM customers WHERE tenant_id = ? AND phone IS NOT NULL AND status <> 'ARCHIVED'",
            (rs, row) -> rs.getString(1), membership.tenantId()));

        List<CustomerView> imported = new ArrayList<>();
        List<CustomerImportError> errors = new ArrayList<>();
        Set<String> batchEmails = new HashSet<>();
        Set<String> batchPhones = new HashSet<>();

        int duplicateCount = 0;
        int rejectedCount = 0;

        for (int i = 0; i < input.items().size(); i++) {
            CustomerImportItem item = input.items().get(i);
            int lineNumber = i + 2;

            String name = item.fullName() == null ? "" : item.fullName().trim();
            if (name.length() < 2 || name.length() > 180) {
                errors.add(new CustomerImportError(lineNumber, "Nome completo inválido (2 a 180 caracteres)."));
                rejectedCount++;
                continue;
            }

            String cleanEmail = clean(item.email());
            String lowerEmail = cleanEmail == null ? null : cleanEmail.toLowerCase();
            if (lowerEmail != null) {
                if (!lowerEmail.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$") || lowerEmail.length() > 320) {
                    errors.add(new CustomerImportError(lineNumber, "Formato de e-mail inválido."));
                    rejectedCount++;
                    continue;
                }
            }

            String cleanPhone = clean(item.phone());
            String digitsPhone = cleanPhone == null ? null : cleanPhone.replaceAll("[^0-9]", "");
            if (digitsPhone != null && digitsPhone.length() < 8) {
                errors.add(new CustomerImportError(lineNumber, "Telefone inválido (mínimo 8 dígitos)."));
                rejectedCount++;
                continue;
            }

            // Duplicate checks
            boolean isDuplicate = false;
            if (lowerEmail != null && (existingEmails.contains(lowerEmail) || batchEmails.contains(lowerEmail))) {
                isDuplicate = true;
            } else if (digitsPhone != null && (existingPhones.contains(digitsPhone) || batchPhones.contains(digitsPhone))) {
                isDuplicate = true;
            }

            if (isDuplicate) {
                duplicateCount++;
                if (!input.ignoreDuplicates()) {
                    errors.add(new CustomerImportError(lineNumber, "Cliente já cadastrado na empresa ou duplicado no lote."));
                    rejectedCount++;
                }
                continue;
            }

            // Status resolution
            String status = "ACTIVE";
            if (item.status() != null && List.of("ACTIVE", "INACTIVE", "LEAD", "ARCHIVED").contains(item.status().toUpperCase())) {
                status = item.status().toUpperCase();
            }

            UUID id = UUID.randomUUID();
            jdbc.update("""
                INSERT INTO customers (id, tenant_id, full_name, email, phone, status, notes)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, id, membership.tenantId(), name, lowerEmail, cleanPhone, status, clean(item.notes()));

            if (lowerEmail != null) {
                batchEmails.add(lowerEmail);
                existingEmails.add(lowerEmail);
            }
            if (digitsPhone != null) {
                batchPhones.add(digitsPhone);
                existingPhones.add(digitsPhone);
            }

            imported.add(new CustomerView(id.toString(), name, lowerEmail, cleanPhone, status, clean(item.notes())));
        }

        if (membership.membershipId() != null && !imported.isEmpty()) {
            jdbc.update("""
                INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
                VALUES (?, ?, 'CUSTOMER_IMPORT_COMPLETED', 'CUSTOMER_BATCH', ?, CAST(? AS jsonb))
                """, membership.tenantId(), membership.membershipId(), membership.tenantId(),
                String.format("{\"imported\":%d,\"duplicates\":%d,\"rejected\":%d}", imported.size(), duplicateCount, rejectedCount));
        }

        return new CustomerBatchImportResult(imported.size(), duplicateCount, rejectedCount, imported, errors);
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
    public record CustomerImportItem(
        @NotBlank @Size(max = 180) String fullName,
        String email,
        String phone,
        String status,
        String notes
    ) {}
    public record CustomerBatchImportRequest(
        List<CustomerImportItem> items,
        boolean ignoreDuplicates
    ) {}
    public record CustomerImportError(int lineNumber, String reason) {}
    public record CustomerBatchImportResult(
        int importedCount,
        int duplicateCount,
        int rejectedCount,
        List<CustomerView> importedCustomers,
        List<CustomerImportError> errors
    ) {}
}
