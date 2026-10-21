package com.kovian.api.booking;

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
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/tenants/{tenantSlug}/customers/{customerId}/makeup-credits")
@TenantScoped
public class MakeupCreditController {
    private static final String REDEMPTION_REASON = "Make-up appointment reserved";
    private final JdbcTemplate jdbc;
    private final TenantAccessService tenantAccess;

    public MakeupCreditController(JdbcTemplate jdbc, TenantAccessService tenantAccess) {
        this.jdbc = jdbc;
        this.tenantAccess = tenantAccess;
    }

    @GetMapping
    public CreditLedgerView list(
            @PathVariable String tenantSlug,
            @PathVariable UUID customerId,
            @RequestParam(defaultValue = "100") int limit,
            @RequestParam(defaultValue = "0") int offset) {
        if (limit < 1 || limit > 200 || offset < 0 || offset > 10000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid credit-ledger pagination.");
        }
        TenantMembership membership = membership(tenantSlug);
        requireCustomer(membership.tenantId(), customerId, false);
        Long balance = jdbc.queryForObject("""
            SELECT COALESCE(SUM(direction::bigint * quantity), 0)::bigint
              FROM customer_makeup_credit_entries
             WHERE tenant_id = ? AND customer_id = ?
            """, Long.class, membership.tenantId(), customerId);
        List<CreditEntry> entries = jdbc.query("""
            SELECT id, customer_id, booking_id, entry_type, direction, quantity,
                   reason, idempotency_key, actor_membership_id, created_at
              FROM customer_makeup_credit_entries
             WHERE tenant_id = ? AND customer_id = ?
             ORDER BY created_at DESC, id DESC
             LIMIT ? OFFSET ?
            """, MakeupCreditController::mapEntry, membership.tenantId(), customerId, limit, offset);
        return new CreditLedgerView(balance == null ? 0 : balance, entries, limit, offset);
    }

    /**
     * Grants replacement-session entitlement. This is deliberately separate
     * from cancelling an appointment: cancellation policy and timing must be
     * decided by the business before a staff member grants the credit.
     */
    @PostMapping("/grants")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public CreditEntry grant(
            @PathVariable String tenantSlug,
            @PathVariable UUID customerId,
            @Valid @RequestBody GrantRequest request) {
        TenantMembership membership = membership(tenantSlug);
        requireStaff(membership);
        requireCustomer(membership.tenantId(), customerId, true);
        String reason = request.reason().trim();
        CreditEntry replay = findByIdempotencyKey(membership.tenantId(), request.idempotencyKey().trim());
        if (replay != null) {
            if (!sameGrant(replay, customerId, request.quantity(), reason)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Idempotency key was already used for a different credit event.");
            }
            return replay;
        }

        UUID eventId = UUID.randomUUID();
        int inserted;
        try {
            inserted = jdbc.update("""
                INSERT INTO customer_makeup_credit_entries
                    (id, tenant_id, customer_id, entry_type, direction, quantity,
                     reason, idempotency_key, actor_membership_id)
                VALUES (?, ?, ?, 'GRANT', 1, ?, ?, ?, ?)
                ON CONFLICT (tenant_id, idempotency_key) DO NOTHING
                """, eventId, membership.tenantId(), customerId, request.quantity(), reason,
                request.idempotencyKey().trim(), actorMembershipId(membership.tenantId()));
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Credit grant conflicts with an existing record.");
        }
        if (inserted == 0) {
            CreditEntry raced = findByIdempotencyKey(membership.tenantId(), request.idempotencyKey().trim());
            if (raced == null || !sameGrant(raced, customerId, request.quantity(), reason)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Idempotency key was already used for a different credit event.");
            }
            return raced;
        }
        return getEntry(membership.tenantId(), eventId);
    }

    /**
     * Reserves exactly one credit for a confirmed make-up booking of the same customer.
     * The customer row lock serializes redemptions and grants so concurrent
     * requests cannot overspend the ledger balance.
     */
    @PostMapping("/redemptions")
    @Transactional
    public CreditEntry redeem(
            @PathVariable String tenantSlug,
            @PathVariable UUID customerId,
            @Valid @RequestBody RedeemRequest request) {
        TenantMembership membership = membership(tenantSlug);
        requireStaff(membership);
        requireCustomer(membership.tenantId(), customerId, true);
        String idempotencyKey = request.idempotencyKey().trim();
        CreditEntry replay = findByIdempotencyKey(membership.tenantId(), idempotencyKey);
        if (replay != null) {
            if (!sameRedemption(replay, customerId, request.bookingId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Idempotency key was already used for a different credit event.");
            }
            return replay;
        }

        List<BookingOwner> bookings = jdbc.query("""
            SELECT id, customer_id FROM bookings
             WHERE tenant_id = ? AND id = ? AND customer_id = ? AND status = 'CONFIRMED' AND starts_at > now()
             FOR UPDATE
            """, (rs, row) -> new BookingOwner(
                rs.getObject("id", UUID.class), rs.getObject("customer_id", UUID.class)),
            membership.tenantId(), request.bookingId(), customerId);
        if (bookings.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "A make-up credit can only be redeemed for a future confirmed booking of this customer.");
        }

        Long balance = jdbc.queryForObject("""
            SELECT COALESCE(SUM(direction::bigint * quantity), 0)::bigint
              FROM customer_makeup_credit_entries
             WHERE tenant_id = ? AND customer_id = ?
            """, Long.class, membership.tenantId(), customerId);
        if (balance == null || balance < 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The customer has no make-up credits available.");
        }

        UUID eventId = UUID.randomUUID();
        try {
            int inserted = jdbc.update("""
                INSERT INTO customer_makeup_credit_entries
                    (id, tenant_id, customer_id, booking_id, entry_type, direction,
                     quantity, reason, idempotency_key, actor_membership_id)
                VALUES (?, ?, ?, ?, 'REDEMPTION', -1, 1, ?, ?, ?)
                ON CONFLICT (tenant_id, idempotency_key) DO NOTHING
                """, eventId, membership.tenantId(), customerId, request.bookingId(),
                REDEMPTION_REASON, idempotencyKey, actorMembershipId(membership.tenantId()));
            if (inserted == 0) {
                CreditEntry raced = findByIdempotencyKey(membership.tenantId(), idempotencyKey);
                if (raced == null || !sameRedemption(raced, customerId, request.bookingId())) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Idempotency key was already used for a different credit event.");
                }
                return raced;
            }
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "This booking already has a make-up credit redemption.");
        }
        return getEntry(membership.tenantId(), eventId);
    }


    /**
     * Restores a previously redeemed credit for a cancelled booking only when
     * staff confirm that the cancellation policy permits it. The database
     * enforces at most one restoration for the appointment.
     */
    @PostMapping("/restores")
    @Transactional
    public CreditEntry restore(
            @PathVariable String tenantSlug,
            @PathVariable UUID customerId,
            @Valid @RequestBody RestoreRequest request) {
        TenantMembership membership = membership(tenantSlug);
        requireStaff(membership);
        requireCustomer(membership.tenantId(), customerId, true);
        String reason = request.reason().trim();
        String idempotencyKey = request.idempotencyKey().trim();
        CreditEntry replay = findByIdempotencyKey(membership.tenantId(), idempotencyKey);
        if (replay != null) {
            if (!sameRestoration(replay, customerId, request.bookingId(), reason)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Idempotency key was already used for a different credit event.");
            }
            return replay;
        }

        List<BookingOwner> bookings = jdbc.query("""
            SELECT id, customer_id FROM bookings
             WHERE tenant_id = ? AND id = ? AND customer_id = ? AND status = 'CANCELLED'
             FOR UPDATE
            """, (rs, row) -> new BookingOwner(
                rs.getObject("id", UUID.class), rs.getObject("customer_id", UUID.class)),
            membership.tenantId(), request.bookingId(), customerId);
        if (bookings.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "A credit can only be restored for a cancelled booking of this customer.");
        }

        Boolean redeemed = jdbc.queryForObject("""
            SELECT EXISTS (
                SELECT 1 FROM customer_makeup_credit_entries
                 WHERE tenant_id = ? AND customer_id = ? AND booking_id = ?
                   AND entry_type = 'REDEMPTION'
            )
            """, Boolean.class, membership.tenantId(), customerId, request.bookingId());
        if (!Boolean.TRUE.equals(redeemed)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "This cancelled booking has no make-up credit redemption to restore.");
        }

        UUID eventId = UUID.randomUUID();
        try {
            int inserted = jdbc.update("""
                INSERT INTO customer_makeup_credit_entries
                    (id, tenant_id, customer_id, booking_id, entry_type, direction,
                     quantity, reason, idempotency_key, actor_membership_id)
                VALUES (?, ?, ?, ?, 'RESTORE', 1, 1, ?, ?, ?)
                ON CONFLICT (tenant_id, idempotency_key) DO NOTHING
                """, eventId, membership.tenantId(), customerId, request.bookingId(),
                reason, idempotencyKey, actorMembershipId(membership.tenantId()));
            if (inserted == 0) {
                CreditEntry raced = findByIdempotencyKey(membership.tenantId(), idempotencyKey);
                if (raced == null || !sameRestoration(raced, customerId, request.bookingId(), reason)) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Idempotency key was already used for a different credit event.");
                }
                return raced;
            }
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "This booking already has a restored make-up credit.");
        }
        return getEntry(membership.tenantId(), eventId);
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

    private void requireCustomer(UUID tenantId, UUID customerId, boolean activeOnly) {
        String sql = activeOnly
            ? "SELECT id FROM customers WHERE tenant_id = ? AND id = ? AND status = 'ACTIVE' FOR UPDATE"
            : "SELECT id FROM customers WHERE tenant_id = ? AND id = ?";
        List<UUID> customers = jdbc.query(sql,
            (rs, row) -> rs.getObject(1, UUID.class), tenantId, customerId);
        if (customers.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found.");
    }

    private static void requireStaff(TenantMembership membership) {
        if (!Set.of("OWNER", "ADMIN", "MANAGER", "STAFF").contains(membership.role())) {
            throw new AccessDeniedException("This workspace role cannot modify make-up credits.");
        }
    }

    private CreditEntry findByIdempotencyKey(UUID tenantId, String key) {
        return jdbc.query("""
            SELECT id, customer_id, booking_id, entry_type, direction, quantity,
                   reason, idempotency_key, actor_membership_id, created_at
              FROM customer_makeup_credit_entries
             WHERE tenant_id = ? AND idempotency_key = ?
            """, MakeupCreditController::mapEntry, tenantId, key).stream().findFirst().orElse(null);
    }

    private CreditEntry getEntry(UUID tenantId, UUID eventId) {
        return jdbc.query("""
            SELECT id, customer_id, booking_id, entry_type, direction, quantity,
                   reason, idempotency_key, actor_membership_id, created_at
              FROM customer_makeup_credit_entries
             WHERE tenant_id = ? AND id = ?
            """, MakeupCreditController::mapEntry, tenantId, eventId).stream().findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                "Credit event could not be read after creation."));
    }

    private static CreditEntry mapEntry(java.sql.ResultSet rs, int row) throws java.sql.SQLException {
        return new CreditEntry(rs.getObject("id", UUID.class), rs.getObject("customer_id", UUID.class),
            rs.getObject("booking_id", UUID.class), rs.getString("entry_type"), rs.getInt("direction"),
            rs.getInt("quantity"), rs.getString("reason"), rs.getString("idempotency_key"),
            rs.getObject("actor_membership_id", UUID.class),
            rs.getObject("created_at", OffsetDateTime.class));
    }

    private static boolean sameGrant(CreditEntry entry, UUID customerId, int quantity, String reason) {
        return entry.customerId().equals(customerId) && entry.entryType().equals("GRANT")
            && entry.quantity() == quantity && entry.direction() == 1 && entry.bookingId() == null
            && entry.reason().equals(reason);
    }

    private static boolean sameRedemption(CreditEntry entry, UUID customerId, UUID bookingId) {
        return entry.customerId().equals(customerId) && entry.bookingId() != null
            && entry.bookingId().equals(bookingId) && entry.entryType().equals("REDEMPTION")
            && entry.quantity() == 1 && entry.direction() == -1;
    }

    private static boolean sameRestoration(CreditEntry entry, UUID customerId, UUID bookingId, String reason) {
        return entry.customerId().equals(customerId) && entry.bookingId() != null
            && entry.bookingId().equals(bookingId) && entry.entryType().equals("RESTORE")
            && entry.quantity() == 1 && entry.direction() == 1 && entry.reason().equals(reason);
    }

    private record BookingOwner(UUID id, UUID customerId) {}

    public record GrantRequest(
        @Min(1) @Max(1000) int quantity,
        @NotBlank @Size(min = 2, max = 240) String reason,
        @NotBlank @Size(min = 16, max = 160)
        @Pattern(regexp = "[A-Za-z0-9._:-]{16,160}") String idempotencyKey
    ) {}

    public record RedeemRequest(
        @NotNull UUID bookingId,
        @NotBlank @Size(min = 16, max = 160)
        @Pattern(regexp = "[A-Za-z0-9._:-]{16,160}") String idempotencyKey
    ) {}

    public record RestoreRequest(
        @NotNull UUID bookingId,
        @NotBlank @Size(min = 2, max = 240) String reason,
        @NotBlank @Size(min = 16, max = 160)
        @Pattern(regexp = "[A-Za-z0-9._:-]{16,160}") String idempotencyKey
    ) {}

    public record CreditEntry(UUID id, UUID customerId, UUID bookingId, String entryType, int direction,
        int quantity, String reason, String idempotencyKey, UUID actorMembershipId, OffsetDateTime createdAt) {}

    public record CreditLedgerView(long balance, List<CreditEntry> entries, int limit, int offset) {}
}
