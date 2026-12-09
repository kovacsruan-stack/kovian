package com.kovian.api.billing;

import com.kovian.api.tenant.TenantScoped;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * Persistent, tenant-scoped charge ledger for offline payments received by a business.
 * This controller deliberately never reports online provider settlement.
 */
@RestController
@RequestMapping("/api/tenants/{tenantSlug}/customer-payments")
@TenantScoped
public class CustomerPaymentController {
    private static final List<String> STAFF_ROLES = List.of("OWNER", "ADMIN", "MANAGER", "STAFF");
    private static final List<String> CHARGE_STATUSES = List.of(
        "PENDING", "REQUIRES_ACTION", "AUTHORIZED", "PAID", "FAILED", "CANCELLED",
        "REFUNDED", "PARTIALLY_REFUNDED", "OVERDUE");

    private static final RowMapper<ChargeView> CHARGE_ROW = (rs, row) -> new ChargeView(
        rs.getObject("id", UUID.class).toString(),
        rs.getObject("customer_id", UUID.class).toString(),
        rs.getString("provider_code"),
        rs.getLong("amount_minor"),
        rs.getString("currency").trim(),
        rs.getString("status"),
        rs.getString("description"),
        instant(rs.getTimestamp("due_at")),
        instant(rs.getTimestamp("paid_at")),
        instant(rs.getTimestamp("created_at")),
        instant(rs.getTimestamp("updated_at"))
    );

    private final JdbcTemplate jdbc;
    private final TenantAccessService tenantAccess;
    private final com.kovian.api.whatsapp.WhatsAppAutomationService whatsappAutomation;

    public CustomerPaymentController(JdbcTemplate jdbc, TenantAccessService tenantAccess) {
        this(jdbc, tenantAccess, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public CustomerPaymentController(JdbcTemplate jdbc, TenantAccessService tenantAccess,
            com.kovian.api.whatsapp.WhatsAppAutomationService whatsappAutomation) {
        this.jdbc = jdbc;
        this.tenantAccess = tenantAccess;
        this.whatsappAutomation = whatsappAutomation;
    }

    @GetMapping("/charges")
    public List<ChargeView> listCharges(
        @PathVariable String tenantSlug,
        @RequestParam(required = false) UUID customerId,
        @RequestParam(required = false) String status,
        @RequestParam(defaultValue = "100") int limit,
        @RequestParam(defaultValue = "0") int offset
    ) {
        TenantMembership membership = membership(tenantSlug);
        if (limit < 1 || limit > 200 || offset < 0 || offset > 10_000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid payment pagination.");
        }
        if (status != null && !CHARGE_STATUSES.contains(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid payment status.");
        }
        return jdbc.query("""
            SELECT id, customer_id, provider_code, amount_minor, currency, status,
                   description, due_at, paid_at, created_at, updated_at
              FROM customer_payment_charges
             WHERE tenant_id = ?
               AND (?::uuid IS NULL OR customer_id = ?)
               AND (?::varchar IS NULL OR status = ?)
             ORDER BY created_at DESC, id DESC
             LIMIT ? OFFSET ?
            """, CHARGE_ROW, membership.tenantId(), customerId, customerId,
            status, status, limit, offset);
    }

    @PostMapping("/charges")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ChargeView createManualCharge(
        @PathVariable String tenantSlug,
        @Valid @RequestBody CreateChargeRequest input
    ) {
        TenantMembership membership = membership(tenantSlug);
        requireStaff(membership);
        String idempotencyKey = input.idempotencyKey().trim();
        String description = input.description().trim();

        ChargeView replay = findByIdempotencyKey(membership.tenantId(), idempotencyKey);
        if (replay != null) {
            if (!sameCharge(replay, input, description)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Idempotency key was already used for a different charge.");
            }
            return replay;
        }

        PaymentSettings settings = paymentSettings(membership.tenantId());
        if (settings == null || !settings.provider().equals("MANUAL") || !settings.chargesEnabled()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Configure manual payments before creating offline customer charges.");
        }
        Boolean activeCustomer = jdbc.queryForObject("""
            SELECT EXISTS (SELECT 1 FROM customers WHERE tenant_id = ? AND id = ? AND status = 'ACTIVE')
            """, Boolean.class, membership.tenantId(), input.customerId());
        if (!Boolean.TRUE.equals(activeCustomer)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Active customer not found in this workspace.");
        }

        UUID actorId = actorMembershipId(membership.tenantId());
        UUID chargeId = UUID.randomUUID();
        try {
            int inserted = jdbc.update("""
                INSERT INTO customer_payment_charges
                    (id, tenant_id, customer_id, provider_code, idempotency_key,
                     amount_minor, currency, status, description, due_at)
                VALUES (?, ?, ?, 'MANUAL', ?, ?, ?, 'PENDING', ?, ?)
                ON CONFLICT (tenant_id, idempotency_key) DO NOTHING
                """, chargeId, membership.tenantId(), input.customerId(), idempotencyKey,
                input.amountMinor(), settings.currency(), description, timestamp(input.dueAt()));
            if (inserted == 0) {
                ChargeView raced = findByIdempotencyKey(membership.tenantId(), idempotencyKey);
                if (raced == null || !sameCharge(raced, input, description)) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Idempotency key was already used for a different charge.");
                }
                return raced;
            }
            jdbc.update("""
                INSERT INTO customer_payment_events
                    (tenant_id, charge_id, event_type, from_status, to_status,
                     idempotency_key, actor_membership_id)
                VALUES (?, ?, 'CHARGE_CREATED', NULL, 'PENDING', ?, ?)
                """, membership.tenantId(), chargeId, idempotencyKey, actorId);
        } catch (DataIntegrityViolationException conflict) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Charge conflicts with an existing payment record.");
        }
        return getOne(membership.tenantId(), chargeId);
    }

    @PostMapping("/charges/{chargeId}/manual-payment")
    @Transactional
    public ChargeView recordManualPayment(
        @PathVariable String tenantSlug,
        @PathVariable UUID chargeId,
        @Valid @RequestBody RecordManualPaymentRequest input
    ) {
        TenantMembership membership = membership(tenantSlug);
        requireStaff(membership);
        String idempotencyKey = input.idempotencyKey().trim();
        String reference = clean(input.reference());

        PaymentEvent replay = findEvent(membership.tenantId(), idempotencyKey);
        if (replay != null) {
            if (!replay.chargeId().equals(chargeId)
                || !replay.eventType().equals("MANUAL_PAYMENT_RECORDED")
                || !java.util.Objects.equals(replay.reference(), reference)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Idempotency key was already used for a different payment event.");
            }
            return getOne(membership.tenantId(), chargeId);
        }

        ChargeView charge = jdbc.query("""
            SELECT id, customer_id, provider_code, amount_minor, currency, status,
                   description, due_at, paid_at, created_at, updated_at
              FROM customer_payment_charges
             WHERE tenant_id = ? AND id = ?
             FOR UPDATE
            """, CHARGE_ROW, membership.tenantId(), chargeId).stream().findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Charge not found."));
        if (!charge.providerCode().equals("MANUAL")
            || !List.of("PENDING", "OVERDUE").contains(charge.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Only an unpaid manual charge can be marked as received.");
        }

        UUID actorId = actorMembershipId(membership.tenantId());
        int updated = jdbc.update("""
            UPDATE customer_payment_charges
               SET status = 'PAID', paid_at = now(), updated_at = now()
             WHERE tenant_id = ? AND id = ? AND provider_code = 'MANUAL'
               AND status IN ('PENDING', 'OVERDUE')
            """, membership.tenantId(), chargeId);
        if (updated != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Charge status changed; reload and try again.");
        }
        try {
            jdbc.update("""
                INSERT INTO customer_payment_events
                    (tenant_id, charge_id, event_type, from_status, to_status,
                     idempotency_key, actor_membership_id, reference)
                VALUES (?, ?, 'MANUAL_PAYMENT_RECORDED', ?, 'PAID', ?, ?, ?)
                """, membership.tenantId(), chargeId, charge.status(), idempotencyKey, actorId, reference);
        } catch (DataIntegrityViolationException conflict) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Payment event conflicts with an existing audit record.");
        }

        // Enqueue the confirmation in the same transaction as the PAID transition.
        // A missing phone skips messaging; an outbox failure rolls back the payment update.
        if (whatsappAutomation != null) {
            List<CustomerContact> contacts = jdbc.query("""
                SELECT full_name, phone FROM customers
                 WHERE tenant_id = ? AND id = ? AND status = 'ACTIVE'
                """, (rs, row) -> new CustomerContact(rs.getString("full_name"), rs.getString("phone")),
                membership.tenantId(), charge.customerId());
            if (!contacts.isEmpty() && contacts.get(0).phone() != null && !contacts.get(0).phone().isBlank()) {
                CustomerContact contact = contacts.get(0);
                String amount = java.text.NumberFormat.getCurrencyInstance(java.util.Locale.forLanguageTag("pt-BR"))
                    .format(charge.amountMinor() / 100.0);
                String paidAt = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
                    .withZone(java.time.ZoneId.of("America/Sao_Paulo")).format(java.time.Instant.now());
                whatsappAutomation.schedulePaymentConfirmation(membership.tenantId(), chargeId,
                    contact.phone(), contact.fullName(), amount, paidAt);
            }
        }
        return getOne(membership.tenantId(), chargeId);
    }

    private PaymentSettings paymentSettings(UUID tenantId) {
        return jdbc.query("""
            SELECT provider_code, currency, charges_enabled
              FROM tenant_payment_settings WHERE tenant_id = ?
            """, (rs, row) -> new PaymentSettings(
                rs.getString("provider_code"), rs.getString("currency").trim(), rs.getBoolean("charges_enabled")),
            tenantId).stream().findFirst().orElse(null);
    }

    private ChargeView findByIdempotencyKey(UUID tenantId, String key) {
        return jdbc.query("""
            SELECT id, customer_id, provider_code, amount_minor, currency, status,
                   description, due_at, paid_at, created_at, updated_at
              FROM customer_payment_charges
             WHERE tenant_id = ? AND idempotency_key = ?
            """, CHARGE_ROW, tenantId, key).stream().findFirst().orElse(null);
    }

    private PaymentEvent findEvent(UUID tenantId, String key) {
        return jdbc.query("""
            SELECT charge_id, event_type, reference
              FROM customer_payment_events
             WHERE tenant_id = ? AND idempotency_key = ?
            """, (rs, row) -> new PaymentEvent(
                rs.getObject("charge_id", UUID.class), rs.getString("event_type"), rs.getString("reference")),
            tenantId, key).stream().findFirst().orElse(null);
    }

    private ChargeView getOne(UUID tenantId, UUID chargeId) {
        return jdbc.query("""
            SELECT id, customer_id, provider_code, amount_minor, currency, status,
                   description, due_at, paid_at, created_at, updated_at
              FROM customer_payment_charges
             WHERE tenant_id = ? AND id = ?
            """, CHARGE_ROW, tenantId, chargeId).stream().findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Charge not found."));
    }

    private UUID actorMembershipId(UUID tenantId) {
        JwtAuthenticationToken jwt = (JwtAuthenticationToken) SecurityContextHolder.getContext().getAuthentication();
        String issuer = jwt.getToken().getIssuer() == null ? null : jwt.getToken().getIssuer().toString();
        String subject = jwt.getToken().getSubject();
        List<UUID> ids = jdbc.query("""
            SELECT m.id
              FROM users u
              JOIN tenant_memberships m ON m.user_id = u.id
             WHERE m.tenant_id = ? AND u.identity_issuer = ? AND u.external_subject = ?
               AND u.status = 'ACTIVE' AND m.status = 'ACTIVE'
            """, (rs, row) -> rs.getObject(1, UUID.class), tenantId, issuer, subject);
        if (ids.size() != 1) throw new AccessDeniedException("Active tenant membership is required.");
        return ids.get(0);
    }

    private TenantMembership membership(String tenantSlug) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken jwt)) {
            throw new AccessDeniedException("Validated bearer identity is required.");
        }
        return tenantAccess.resolveActiveMembership(jwt, tenantSlug);
    }

    private static void requireStaff(TenantMembership membership) {
        if (!STAFF_ROLES.contains(membership.role())) {
            throw new AccessDeniedException("This workspace role cannot manage customer payments.");
        }
    }

    private static boolean sameCharge(ChargeView existing, CreateChargeRequest input, String description) {
        boolean sameDueAt;
        if (existing.dueAt() == null || input.dueAt() == null) {
            sameDueAt = existing.dueAt() == null && input.dueAt() == null;
        } else {
            sameDueAt = OffsetDateTime.parse(existing.dueAt()).toInstant().equals(input.dueAt().toInstant());
        }
        return existing.customerId().equals(input.customerId().toString())
            && existing.providerCode().equals("MANUAL")
            && existing.amountMinor() == input.amountMinor()
            && existing.description().equals(description)
            && sameDueAt;
    }

    private static Timestamp timestamp(OffsetDateTime value) {
        return value == null ? null : Timestamp.from(value.toInstant());
    }

    private static String instant(Timestamp value) {
        return value == null ? null : value.toInstant().toString();
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public record ChargeView(
        String id, String customerId, String providerCode, long amountMinor, String currency,
        String status, String description, String dueAt, String paidAt, String createdAt, String updatedAt
    ) {}
    private record PaymentSettings(String provider, String currency, boolean chargesEnabled) {}
    private record PaymentEvent(UUID chargeId, String eventType, String reference) {}

    private record CustomerContact(String fullName, String phone) {}

    public record CreateChargeRequest(
        @NotNull UUID customerId,
        @Min(1) @Max(1_000_000_000L) long amountMinor,
        @NotBlank @Size(max = 500) String description,
        OffsetDateTime dueAt,
        @NotBlank @Size(min = 16, max = 160)
            @Pattern(regexp = "[A-Za-z0-9._:-]+") String idempotencyKey
    ) {}
    public record RecordManualPaymentRequest(
        @NotBlank @Size(min = 16, max = 160)
            @Pattern(regexp = "[A-Za-z0-9._:-]+") String idempotencyKey,
        @Size(max = 500) String reference
    ) {}
}
