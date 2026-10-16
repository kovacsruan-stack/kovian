package com.kovian.api.booking;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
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

@RestController
@RequestMapping("/api/tenants/{tenantSlug}/bookings")
public class BookingController {
    private static final RowMapper<BookingView> BOOKING_ROW = (rs, row) -> new BookingView(
        rs.getObject("id", UUID.class).toString(),
        rs.getObject("customer_id", UUID.class).toString(),
        rs.getString("customer_name"),
        rs.getObject("service_id", UUID.class).toString(),
        rs.getString("service_name"),
        rs.getTimestamp("starts_at").toInstant().toString(),
        rs.getTimestamp("ends_at").toInstant().toString(),
        rs.getString("status"),
        rs.getString("notes"),
        rs.getTimestamp("created_at").toInstant().toString(),
        rs.getTimestamp("updated_at").toInstant().toString()
    );

    private final JdbcTemplate jdbc;
    private final TenantAccessService tenantAccess;

    public BookingController(JdbcTemplate jdbc, TenantAccessService tenantAccess) {
        this.jdbc = jdbc;
        this.tenantAccess = tenantAccess;
    }

    @GetMapping
    public List<BookingView> list(
        @PathVariable String tenantSlug,
        @RequestParam(required = false) String from,
        @RequestParam(required = false) String to,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) UUID customerId,
        @RequestParam(defaultValue = "100") int limit,
        @RequestParam(defaultValue = "0") int offset
    ) {
        TenantMembership membership = membership(tenantSlug);
        validateQuery(from, to, status, limit, offset);
        Instant fromInstant = from == null ? null : Instant.parse(from);
        Instant toInstant = to == null ? null : Instant.parse(to);
        return jdbc.query("""
            SELECT b.id, b.customer_id, c.full_name AS customer_name,
                   b.service_id, s.name AS service_name, b.starts_at, b.ends_at,
                   b.status, b.notes, b.created_at, b.updated_at
              FROM bookings b
              JOIN customers c ON c.tenant_id = b.tenant_id AND c.id = b.customer_id
              JOIN services s ON s.tenant_id = b.tenant_id AND s.id = b.service_id
             WHERE b.tenant_id = ?
               AND (?::timestamptz IS NULL OR b.starts_at >= ?)
               AND (?::timestamptz IS NULL OR b.starts_at < ?)
               AND (?::varchar IS NULL OR b.status = ?)
               AND (?::uuid IS NULL OR b.customer_id = ?)
             ORDER BY b.starts_at, b.id
             LIMIT ? OFFSET ?
            """, BOOKING_ROW, membership.tenantId(),
            fromInstant, fromInstant, toInstant, toInstant,
            status, status, customerId, customerId, limit, offset);
    }

    @GetMapping("/monthly-summary")
    public List<MonthlyBookingSummary> monthlySummary(
        @PathVariable String tenantSlug,
        @RequestParam String from,
        @RequestParam String to
    ) {
        TenantMembership membership = membership(tenantSlug);
        Instant start;
        Instant end;
        try {
            start = Instant.parse(from);
            end = Instant.parse(to);
        } catch (RuntimeException invalid) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Summary bounds must be ISO-8601 instants.");
        }
        if (!end.isAfter(start) || java.time.Duration.between(start, end).compareTo(java.time.Duration.ofDays(32)) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Summary range must be positive and no longer than 32 days.");
        }
        return jdbc.query("""
            SELECT b.customer_id, c.full_name AS customer_name,
                   COUNT(*) AS scheduled_count,
                   COUNT(*) FILTER (WHERE b.status = 'COMPLETED') AS completed_count,
                   COUNT(*) FILTER (WHERE b.status = 'NO_SHOW') AS absent_count,
                   COUNT(*) FILTER (WHERE b.status = 'CANCELLED') AS cancelled_count,
                   COUNT(*) FILTER (WHERE b.status IN ('PENDING', 'CONFIRMED')) AS upcoming_count
              FROM bookings b
              JOIN customers c ON c.tenant_id = b.tenant_id AND c.id = b.customer_id
             WHERE b.tenant_id = ? AND b.starts_at >= ? AND b.starts_at < ?
             GROUP BY b.customer_id, c.full_name
             ORDER BY c.full_name, b.customer_id
            """, (rs, row) -> new MonthlyBookingSummary(
                rs.getObject("customer_id", UUID.class).toString(),
                rs.getString("customer_name"),
                rs.getLong("scheduled_count"),
                rs.getLong("completed_count"),
                rs.getLong("absent_count"),
                rs.getLong("cancelled_count"),
                rs.getLong("upcoming_count")
            ), membership.tenantId(), start, end);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public BookingView create(@PathVariable String tenantSlug, @Valid @RequestBody CreateBookingRequest input) {
        TenantMembership membership = membership(tenantSlug);
        requireStaff(membership);
        // PostgreSQL timestamptz stores microsecond precision. Normalize before
        // comparing idempotent retries so nanoseconds cannot turn a safe retry into 409.
        Instant startsAt = input.startsAt() == null ? null : input.startsAt().truncatedTo(ChronoUnit.MICROS);
        if (startsAt == null || !startsAt.isAfter(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Booking start must be in the future.");
        }
        if (input.idempotencyKey().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "An idempotency key is required.");
        }

        // Serialize booking writes per tenant so concurrent requests cannot both pass
        // the overlap check. This is intentionally scoped to one tenant, not globally.
        Boolean locked = jdbc.query(
            "SELECT 1 FROM tenants WHERE id = ? AND status = 'ACTIVE' FOR UPDATE",
            resultSet -> resultSet.next(), membership.tenantId());
        if (!Boolean.TRUE.equals(locked)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Workspace not found.");
        }

        List<BookingView> replay = jdbc.query("""
            SELECT b.id, b.customer_id, c.full_name AS customer_name,
                   b.service_id, s.name AS service_name, b.starts_at, b.ends_at,
                   b.status, b.notes, b.created_at, b.updated_at
              FROM bookings b
              JOIN customers c ON c.tenant_id = b.tenant_id AND c.id = b.customer_id
              JOIN services s ON s.tenant_id = b.tenant_id AND s.id = b.service_id
             WHERE b.tenant_id = ? AND b.idempotency_key = ?
            """, BOOKING_ROW, membership.tenantId(), input.idempotencyKey().trim());
        if (!replay.isEmpty()) {
            BookingView existing = replay.get(0);
            if (!existing.customerId().equals(input.customerId().toString())
                || !existing.serviceId().equals(input.serviceId().toString())
                || !Instant.parse(existing.startsAt()).equals(startsAt)
                || !java.util.Objects.equals(existing.notes(), clean(input.notes()))) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Idempotency key was already used for a different booking.");
            }
            return existing;
        }

        Integer duration = jdbc.query("""
            SELECT duration_minutes FROM services
             WHERE tenant_id = ? AND id = ? AND active = TRUE
            """, rs -> rs.next() ? rs.getInt(1) : null, membership.tenantId(), input.serviceId());
        if (duration == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Active service not found in this workspace.");
        Boolean activeCustomer = jdbc.query("""
            SELECT status = 'ACTIVE' FROM customers
             WHERE tenant_id = ? AND id = ?
            """, rs -> rs.next() ? rs.getBoolean(1) : null, membership.tenantId(), input.customerId());
        if (!Boolean.TRUE.equals(activeCustomer)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Active customer not found in this workspace.");
        }

        Instant endsAt = startsAt.plusSeconds(duration.longValue() * 60L);
        Integer overlaps = jdbc.queryForObject("""
            SELECT COUNT(*) FROM bookings
             WHERE tenant_id = ?
               AND status IN ('PENDING', 'CONFIRMED')
               AND starts_at < ? AND ends_at > ?
            """, Integer.class, membership.tenantId(), endsAt, startsAt);
        if (overlaps != null && overlaps > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This time overlaps another active booking in the workspace.");
        }

        UUID id = UUID.randomUUID();
        try {
            jdbc.update("""
                INSERT INTO bookings (id, tenant_id, customer_id, service_id, starts_at, ends_at,
                                      status, notes, idempotency_key)
                VALUES (?, ?, ?, ?, ?, ?, 'CONFIRMED', ?, ?)
                """, id, membership.tenantId(), input.customerId(), input.serviceId(),
                startsAt, endsAt, clean(input.notes()), input.idempotencyKey().trim());
        } catch (DataIntegrityViolationException conflict) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Booking conflicts with an existing record.");
        }
        return getOne(membership.tenantId(), id);
    }

    @PatchMapping("/{bookingId}/status")
    @Transactional
    public BookingView changeStatus(
        @PathVariable String tenantSlug,
        @PathVariable UUID bookingId,
        @Valid @RequestBody BookingStatusRequest input
    ) {
        TenantMembership membership = membership(tenantSlug);
        requireStaff(membership);
        String next = input.status();
        if (!List.of("CONFIRMED", "COMPLETED", "CANCELLED", "NO_SHOW").contains(next)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported booking status.");
        }
        int changed = jdbc.update("""
            UPDATE bookings
               SET status = ?, updated_at = now()
             WHERE tenant_id = ? AND id = ?
               AND ((status = 'PENDING' AND ? IN ('CONFIRMED', 'CANCELLED'))
                 OR (status = 'CONFIRMED' AND ? IN ('COMPLETED', 'CANCELLED', 'NO_SHOW')))
            """, next, membership.tenantId(), bookingId, next, next);
        if (changed == 0) {
            boolean exists = !jdbc.query("SELECT id FROM bookings WHERE tenant_id = ? AND id = ?",
                (rs, row) -> rs.getObject(1, UUID.class), membership.tenantId(), bookingId).isEmpty();
            if (!exists) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found.");
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This booking status transition is not allowed.");
        }
        return getOne(membership.tenantId(), bookingId);
    }

    private BookingView getOne(UUID tenantId, UUID id) {
        return jdbc.query("""
            SELECT b.id, b.customer_id, c.full_name AS customer_name,
                   b.service_id, s.name AS service_name, b.starts_at, b.ends_at,
                   b.status, b.notes, b.created_at, b.updated_at
              FROM bookings b
              JOIN customers c ON c.tenant_id = b.tenant_id AND c.id = b.customer_id
              JOIN services s ON s.tenant_id = b.tenant_id AND s.id = b.service_id
             WHERE b.tenant_id = ? AND b.id = ?
            """, BOOKING_ROW, tenantId, id).stream().findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found."));
    }

    private TenantMembership membership(String tenantSlug) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken jwt)) {
            throw new AccessDeniedException("Validated bearer identity is required.");
        }
        return tenantAccess.resolveActiveMembership(jwt, tenantSlug);
    }

    private static void requireStaff(TenantMembership membership) {
        if (!List.of("OWNER", "ADMIN", "MANAGER", "STAFF").contains(membership.role())) {
            throw new AccessDeniedException("This workspace role cannot modify bookings.");
        }
    }

    private static void validateQuery(String from, String to, String status, int limit, int offset) {
        if (limit < 1 || limit > 100 || offset < 0 || offset > 10_000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid pagination.");
        }
        try {
            if (from != null) Instant.parse(from);
            if (to != null) Instant.parse(to);
        } catch (RuntimeException invalid) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Date filters must be ISO-8601 instants.");
        }
        if (from != null && to != null && !Instant.parse(to).isAfter(Instant.parse(from))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The end of the date range must be after its start.");
        }
        if (status != null && !List.of("PENDING", "CONFIRMED", "COMPLETED", "CANCELLED", "NO_SHOW").contains(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid booking status.");
        }
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public record BookingView(String id, String customerId, String customerName, String serviceId,
        String serviceName, String startsAt, String endsAt, String status, String notes,
        String createdAt, String updatedAt) {}
    public record MonthlyBookingSummary(String customerId, String customerName, long scheduledCount,
        long completedCount, long absentCount, long cancelledCount, long upcomingCount) {}
    public record CreateBookingRequest(
        @NotNull UUID customerId, @NotNull UUID serviceId, @NotNull Instant startsAt,
        @NotBlank @Size(min = 16, max = 160) @jakarta.validation.constraints.Pattern(regexp = "[A-Za-z0-9_-]+") String idempotencyKey, @Size(max = 10_000) String notes
    ) {}
    public record BookingStatusRequest(
        @NotBlank @jakarta.validation.constraints.Pattern(regexp = "CONFIRMED|COMPLETED|CANCELLED|NO_SHOW") String status
    ) {}
}
