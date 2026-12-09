package com.kovian.api.membership;

import com.kovian.api.tenant.TenantScoped;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.ResponseStatus;

@RestController
@RequestMapping("/api/tenants/{tenantSlug}/memberships")
@TenantScoped
public class MembershipController {
    private final JdbcTemplate jdbc;
    private final TenantAccessService tenantAccess;

    public MembershipController(JdbcTemplate jdbc, TenantAccessService tenantAccess) {
        this.jdbc = jdbc;
        this.tenantAccess = tenantAccess;
    }

    @GetMapping
    public List<MembershipView> list(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        return jdbc.query("""
            SELECT mc.id, mc.customer_id, c.full_name AS customer_name, mc.plan_name,
                   mc.status, mc.billing_interval, mc.agreed_price, mc.currency,
                   mc.starts_on, mc.ends_on, mc.monthly_class_target
              FROM membership_contracts mc
              JOIN customers c ON c.tenant_id = mc.tenant_id AND c.id = mc.customer_id
             WHERE mc.tenant_id = ?
             ORDER BY mc.starts_on DESC, mc.created_at DESC
            """, (rs, row) -> new MembershipView(
                rs.getObject("id", UUID.class),
                rs.getObject("customer_id", UUID.class),
                rs.getString("customer_name"),
                rs.getString("plan_name"),
                rs.getString("status"),
                rs.getString("billing_interval"),
                rs.getBigDecimal("agreed_price"),
                rs.getString("currency").trim(),
                rs.getObject("starts_on", LocalDate.class),
                rs.getObject("ends_on", LocalDate.class),
                rs.getObject("monthly_class_target", Integer.class)
            ), tenant.tenantId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public MembershipView create(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @Valid @RequestBody CreateMembershipRequest request) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        if (!Set.of("OWNER", "ADMIN", "MANAGER").contains(tenant.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Manager role is required to create contracts");
        }
        if (request.endsOn() != null && request.endsOn().isBefore(request.startsOn())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "endsOn must not be before startsOn");
        }

        List<String> customerMatches = jdbc.query("""
            SELECT full_name FROM customers
             WHERE tenant_id = ? AND id = ? AND status <> 'ARCHIVED'
            """, (rs, row) -> rs.getString(1), tenant.tenantId(), request.customerId());
        if (customerMatches.size() != 1) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer was not found in this tenant");
        }

        UUID id = UUID.randomUUID();
        jdbc.update("""
            INSERT INTO membership_contracts
                (id, tenant_id, customer_id, plan_name, status, billing_interval,
                 agreed_price, currency, starts_on, ends_on, monthly_class_target, created_by_membership_id)
            VALUES (?, ?, ?, ?, 'ACTIVE', ?, ?, ?, ?, ?, ?, ?)
            """,
            id, tenant.tenantId(), request.customerId(), request.planName().trim(),
            request.billingInterval(), request.agreedPrice(), request.currency().toUpperCase(),
            request.startsOn(), request.endsOn(), request.monthlyClassTarget(), tenant.membershipId()
        );
        jdbc.update("""
            INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, 'MEMBERSHIP_CONTRACT_CREATED', 'MEMBERSHIP_CONTRACT', ?, '{}'::jsonb)
            """, tenant.tenantId(), tenant.membershipId(), id);
        // This endpoint records a contract only. It does not create a payment or mutate the finance ledger.
        return new MembershipView(id, request.customerId(), customerMatches.get(0),
            request.planName().trim(), "ACTIVE", request.billingInterval(), request.agreedPrice(),
            request.currency().toUpperCase(), request.startsOn(), request.endsOn(), request.monthlyClassTarget());
    }


    @PatchMapping("/{membershipId}/status")
    @Transactional
    public MembershipView updateStatus(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @PathVariable UUID membershipId,
            @Valid @RequestBody UpdateMembershipStatusRequest request) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        if (!Set.of("OWNER", "ADMIN", "MANAGER").contains(tenant.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Manager role is required to change contracts");
        }
        // Enforce terminal states in the UPDATE predicate itself. A separate read followed
        // by an unconditional UPDATE can race and accidentally reactivate a cancelled contract.
        int changed = jdbc.update("""
            UPDATE membership_contracts
               SET status = ?, updated_at = now()
             WHERE tenant_id = ? AND id = ?
               AND status NOT IN ('CANCELLED', 'EXPIRED')
            """, request.status(), tenant.tenantId(), membershipId);
        if (changed != 1) {
            List<String> currentStatuses = jdbc.query(
                "SELECT status FROM membership_contracts WHERE tenant_id = ? AND id = ?",
                (rs, row) -> rs.getString("status"), tenant.tenantId(), membershipId);
            if (currentStatuses.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Contract not found in this tenant");
            }
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cancelled or expired contracts are terminal");
        }
        jdbc.update("""
            INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, 'MEMBERSHIP_CONTRACT_STATUS_CHANGED', 'MEMBERSHIP_CONTRACT', ?, CAST(? AS jsonb))
            """, tenant.tenantId(), tenant.membershipId(), membershipId,
            "{\"status\":\"" + request.status() + "\"}");
        return jdbc.queryForObject("""
            SELECT mc.id, mc.customer_id, c.full_name AS customer_name, mc.plan_name,
                   mc.status, mc.billing_interval, mc.agreed_price, mc.currency, mc.starts_on, mc.ends_on,
                   mc.monthly_class_target
              FROM membership_contracts mc
              JOIN customers c ON c.tenant_id = mc.tenant_id AND c.id = mc.customer_id
             WHERE mc.tenant_id = ? AND mc.id = ?
            """, (rs, row) -> new MembershipView(
                rs.getObject("id", UUID.class), rs.getObject("customer_id", UUID.class),
                rs.getString("customer_name"), rs.getString("plan_name"), rs.getString("status"),
                rs.getString("billing_interval"), rs.getBigDecimal("agreed_price"), rs.getString("currency").trim(),
                rs.getObject("starts_on", LocalDate.class), rs.getObject("ends_on", LocalDate.class),
                rs.getObject("monthly_class_target", Integer.class)
            ), tenant.tenantId(), membershipId);
    }

    public record UpdateMembershipStatusRequest(
        @NotBlank @Pattern(regexp = "ACTIVE|FROZEN|CANCELLED") String status
    ) {}

    public record CreateMembershipRequest(
        @NotNull UUID customerId,
        @NotBlank String planName,
        @NotBlank @Pattern(regexp = "ONE_TIME|WEEKLY|MONTHLY|QUARTERLY|YEARLY") String billingInterval,
        @NotNull @DecimalMin("0.00") BigDecimal agreedPrice,
        @NotBlank @Pattern(regexp = "[A-Za-z]{3}") String currency,
        @NotNull LocalDate startsOn,
        LocalDate endsOn,
        @jakarta.validation.constraints.Min(1) @jakarta.validation.constraints.Max(500) Integer monthlyClassTarget
    ) {}

    public record MembershipView(
        UUID id, UUID customerId, String customerName, String planName, String status,
        String billingInterval, BigDecimal agreedPrice, String currency, LocalDate startsOn, LocalDate endsOn,
        Integer monthlyClassTarget
    ) {}
}
