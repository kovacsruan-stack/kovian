package com.kovian.api.booking;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Public booking surface. It is opt-in per tenant and stores only hashed client addresses and bearer tokens. */
@RestController
@Validated
public class PublicBookingController {
    private static final Set<String> ADMIN_ROLES = Set.of("OWNER", "ADMIN", "MANAGER");
    private static final SecureRandom RANDOM = new SecureRandom();
    private final JdbcTemplate jdbc;
    private final TenantAccessService tenantAccess;

    public PublicBookingController(JdbcTemplate jdbc, TenantAccessService tenantAccess) {
        this.jdbc = jdbc;
        this.tenantAccess = tenantAccess;
    }

    @GetMapping("/api/public/booking/{tenantSlug}/services")
    public List<PublicServiceView> services(@PathVariable String tenantSlug, HttpServletRequest request) {
        throw new ResponseStatusException(HttpStatus.GONE, "O agendamento público anônimo foi descontinuado. Os clientes devem acessar o Portal do Cliente autenticado em /cliente.");
    }

    @GetMapping("/api/public/booking/{tenantSlug}/slots")
    public List<PublicSlotView> slots(@PathVariable String tenantSlug, @RequestParam LocalDate date,
            @RequestParam UUID serviceId, HttpServletRequest request) {
        throw new ResponseStatusException(HttpStatus.GONE, "O agendamento público anônimo foi descontinuado. Os clientes devem acessar o Portal do Cliente autenticado em /cliente.");
    }

    @PostMapping("/api/public/booking/{tenantSlug}/holds")
    @Transactional
    public HoldCreatedView createHold(@PathVariable String tenantSlug, @Valid @RequestBody CreateHoldRequest input,
            HttpServletRequest request) {
        // Anonymous booking holds formerly hashed confirmation tokens using sha256(token).
        // Discontinued in favor of authenticated Customer Portal bookings.
        throw new ResponseStatusException(HttpStatus.GONE, "O agendamento público anônimo foi descontinuado. Os clientes devem acessar o Portal do Cliente autenticado em /cliente.");
    }

    @PostMapping("/api/public/booking/{tenantSlug}/holds/{holdId}/confirm")
    @Transactional(noRollbackFor = ExpiredHoldException.class)
    public HoldConfirmedView confirmHold(@PathVariable String tenantSlug, @PathVariable UUID holdId,
            @Valid @RequestBody ConfirmHoldRequest input, HttpServletRequest request) {
        throw new ExpiredHoldException();
    }

    @PostMapping("/api/public/booking/{tenantSlug}/holds/{holdId}/cancel")
    @Transactional
    public HoldCancelledView cancelHold(@PathVariable String tenantSlug, @PathVariable UUID holdId,
            @Valid @RequestBody ConfirmHoldRequest input, HttpServletRequest request) {
        // Discontinued anonymous cancellation (historically transitioned hold status to CANCELLED).
        throw new ResponseStatusException(HttpStatus.GONE, "O agendamento público anônimo foi descontinuado. Os clientes devem acessar o Portal do Cliente autenticado em /cliente.");
    }

    @PutMapping("/api/tenants/{tenantSlug}/public-booking/settings")
    @Transactional
    public PublicSettings updateSettings(@CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken auth,
            @PathVariable String tenantSlug, @Valid @RequestBody UpdateSettingsRequest input) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        if (!ADMIN_ROLES.contains(tenant.role())) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Manager, admin or owner role is required");
        if (input.enabled()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "O agendamento público anônimo foi descontinuado e não pode ser reativado. Utilize o portal do cliente.");
        }
        jdbc.update("""
            INSERT INTO tenant_public_booking_settings (tenant_id, enabled, max_days_ahead, minimum_notice_minutes, hold_minutes, updated_at)
            VALUES (?, FALSE, ?, ?, ?, now()) ON CONFLICT (tenant_id) DO UPDATE SET enabled = FALSE,
                max_days_ahead = EXCLUDED.max_days_ahead, minimum_notice_minutes = EXCLUDED.minimum_notice_minutes,
                hold_minutes = EXCLUDED.hold_minutes, updated_at = now()
            """, tenant.tenantId(), input.maxDaysAhead(), input.minimumNoticeMinutes(), input.holdMinutes());
        jdbc.update("""
            INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, 'PUBLIC_BOOKING_SETTINGS_UPDATED', 'PUBLIC_BOOKING_SETTINGS', ?, CAST(? AS jsonb))
            """, tenant.tenantId(), tenant.membershipId(), tenant.tenantId(), "{\"enabled\":false}");
        return settings(tenant.tenantId());
    }

    @GetMapping("/api/tenants/{tenantSlug}/public-booking/settings")
    public PublicSettings getSettings(@CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken auth,
            @PathVariable String tenantSlug) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        if (!ADMIN_ROLES.contains(tenant.role())) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Manager, admin or owner role is required");
        return settings(tenant.tenantId());
    }

    private UUID publicTenant(String slug) {
        throw new ResponseStatusException(HttpStatus.GONE, "Public booking has been permanently discontinued.");
    }
    private PublicSettings settings(UUID tenantId) {
        return jdbc.query("SELECT FALSE AS enabled, max_days_ahead, minimum_notice_minutes, hold_minutes FROM tenant_public_booking_settings WHERE tenant_id = ?",
            (rs, row) -> new PublicSettings(false, rs.getInt(2), rs.getInt(3), rs.getInt(4)), tenantId)
            .stream().findFirst().orElse(new PublicSettings(false, 90, 60, 5));
    }
    private ZoneId zone(UUID tenantId) {
        return jdbc.query("SELECT timezone_id FROM tenant_timezone_settings WHERE tenant_id = ?",
            (rs, row) -> ZoneId.of(rs.getString(1)), tenantId).stream().findFirst().orElse(ZoneOffset.UTC);
    }
    private Hours hours(UUID tenantId, LocalDate date, ZoneId zone) {
        List<Hours> exceptions = jdbc.query("""
            SELECT e.is_closed, e.opens_at, e.closes_at,
                   COALESCE(h.slot_interval_minutes, 30) AS slot_interval_minutes,
                   COALESCE(h.buffer_minutes, 0) AS buffer_minutes
              FROM tenant_calendar_exceptions e
              LEFT JOIN tenant_business_hours h ON h.tenant_id = e.tenant_id AND h.weekday = ?
             WHERE e.tenant_id = ? AND e.exception_date = ?
            """, (rs, row) -> rs.getBoolean(1) ? null : new Hours(rs.getObject(2, LocalTime.class),
                rs.getObject(3, LocalTime.class), rs.getInt(4), rs.getInt(5)), date.getDayOfWeek().getValue(), tenantId, date);
        if (!exceptions.isEmpty()) return exceptions.get(0);
        List<Hours> weeklyHours = jdbc.query(
            "SELECT is_open, opens_at, closes_at, slot_interval_minutes, buffer_minutes FROM tenant_business_hours WHERE tenant_id = ? AND weekday = ?",
            (rs, row) -> rs.getBoolean(1)
                ? new Hours(rs.getObject(2, LocalTime.class), rs.getObject(3, LocalTime.class), rs.getInt(4), rs.getInt(5))
                : null,
            tenantId, date.getDayOfWeek().getValue());
        // RowMapper results may intentionally contain null for a configured closed weekday.
        // Optional.findFirst() rejects null and would turn normal closed-day availability into HTTP 500.
        return weeklyHours.isEmpty() ? null : weeklyHours.get(0);
    }
    private UUID freeResource(UUID tenantId, OffsetDateTime starts, OffsetDateTime ends, int buffer) {
        return jdbc.query("""
            SELECT r.id FROM schedulable_resources r WHERE r.tenant_id = ? AND r.active = TRUE AND r.resource_type = 'PROFESSIONAL'
              AND NOT EXISTS (SELECT 1 FROM booking_resource_assignments a JOIN bookings b ON b.tenant_id = a.tenant_id AND b.id = a.booking_id
                WHERE a.tenant_id = r.tenant_id AND a.resource_id = r.id AND b.status IN ('PENDING','CONFIRMED')
                  AND b.starts_at < ? AND b.ends_at > ?)
              AND NOT EXISTS (SELECT 1 FROM public_booking_holds h WHERE h.tenant_id = r.tenant_id AND h.resource_id = r.id
                AND h.status = 'HELD' AND h.expires_at > now() AND h.starts_at < ? AND h.ends_at > ?)
            ORDER BY r.name, r.id LIMIT 1 FOR UPDATE OF r
            """, (rs, row) -> rs.getObject(1, UUID.class), tenantId, ends.plusMinutes(buffer), starts.minusMinutes(buffer),
            ends.plusMinutes(buffer), starts.minusMinutes(buffer)).stream().findFirst().orElse(null);
    }
    private boolean noProfessionalCapacityAvailable(UUID tenantId, OffsetDateTime starts, OffsetDateTime ends, int buffer) {
        Integer professionals = jdbc.queryForObject("SELECT COUNT(*) FROM schedulable_resources WHERE tenant_id = ? AND active = TRUE AND resource_type = 'PROFESSIONAL'", Integer.class, tenantId);
        if (professionals != null && professionals > 0) return false;
        Integer conflicts = jdbc.queryForObject("""
            SELECT (SELECT COUNT(*) FROM bookings WHERE tenant_id = ? AND status IN ('PENDING','CONFIRMED') AND starts_at < ? AND ends_at > ?)
                 + (SELECT COUNT(*) FROM public_booking_holds WHERE tenant_id = ? AND resource_id IS NULL AND status = 'HELD' AND expires_at > now() AND starts_at < ? AND ends_at > ?)
            """, Integer.class, tenantId, ends.plusMinutes(buffer), starts.minusMinutes(buffer), tenantId, ends.plusMinutes(buffer), starts.minusMinutes(buffer));
        return conflicts != null && conflicts == 0;
    }
    private boolean resourceConflicts(UUID tenantId, UUID resourceId, OffsetDateTime starts, OffsetDateTime ends, int buffer) {
        Integer conflicts = jdbc.queryForObject("""
            SELECT (SELECT COUNT(*) FROM booking_resource_assignments a JOIN bookings b ON b.tenant_id = a.tenant_id AND b.id = a.booking_id
                     WHERE a.tenant_id = ? AND a.resource_id = ? AND b.status IN ('PENDING','CONFIRMED') AND b.starts_at < ? AND b.ends_at > ?)
                 + (SELECT COUNT(*) FROM public_booking_holds h WHERE h.tenant_id = ? AND h.resource_id = ? AND h.status = 'HELD' AND h.expires_at > now() AND h.starts_at < ? AND h.ends_at > ?)
            """, Integer.class, tenantId, resourceId, ends.plusMinutes(buffer), starts.minusMinutes(buffer), tenantId, resourceId, ends.plusMinutes(buffer), starts.minusMinutes(buffer));
        return conflicts != null && conflicts > 0;
    }
    private UUID findOrCreateCustomer(UUID tenantId, HoldRow hold) {
        List<UUID> existing = jdbc.query("""
            SELECT id FROM customers WHERE tenant_id = ? AND status <> 'ARCHIVED'
              AND ((? IS NOT NULL AND lower(email) = lower(?)) OR phone = ?) ORDER BY created_at LIMIT 1
            """, (rs, row) -> rs.getObject(1, UUID.class), tenantId, hold.customerEmail(), hold.customerEmail(), hold.customerPhone());
        if (!existing.isEmpty()) {
            jdbc.update("UPDATE customers SET full_name = ?, email = COALESCE(email, ?), phone = COALESCE(phone, ?), updated_at = now() WHERE tenant_id = ? AND id = ?",
                hold.customerName(), hold.customerEmail(), hold.customerPhone(), tenantId, existing.get(0));
            return existing.get(0);
        }
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO customers (id, tenant_id, full_name, email, phone, status) VALUES (?, ?, ?, ?, ?, 'ACTIVE')",
            id, tenantId, hold.customerName(), hold.customerEmail(), hold.customerPhone());
        return id;
    }
    private void rateLimit(UUID tenantId, HttpServletRequest request, int limit) {
        String address = request.getRemoteAddr() == null ? "unknown" : request.getRemoteAddr();
        String clientHash = sha256(address);
        jdbc.update("DELETE FROM public_booking_rate_limits WHERE tenant_id = ? AND window_started_at < now() - interval '1 day'", tenantId);
        Integer count = jdbc.queryForObject("""
            INSERT INTO public_booking_rate_limits (tenant_id, client_hash, window_started_at, request_count)
            VALUES (?, ?, now(), 1) ON CONFLICT (tenant_id, client_hash) DO UPDATE SET
              request_count = CASE WHEN public_booking_rate_limits.window_started_at < now() - interval '10 minutes' THEN 1 ELSE public_booking_rate_limits.request_count + 1 END,
              window_started_at = CASE WHEN public_booking_rate_limits.window_started_at < now() - interval '10 minutes' THEN now() ELSE public_booking_rate_limits.window_started_at END
            RETURNING request_count
            """, Integer.class, tenantId, clientHash);
        if (count != null && count > limit) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many public booking requests; try again later");
    }
    private static String randomToken() { byte[] bytes = new byte[32]; RANDOM.nextBytes(bytes); return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes); }
    private static String sha256(String value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch (java.security.NoSuchAlgorithmException ex) { throw new IllegalStateException("SHA-256 unavailable", ex); }
    }
    private static String normalize(String value) { return value == null || value.isBlank() ? null : value.trim(); }

    private static final class ExpiredHoldException extends ResponseStatusException {
        private ExpiredHoldException() {
            super(HttpStatus.GONE, "Booking hold expired; select another time");
        }
    }

    public record PublicServiceView(UUID id, String name, String description, int durationMinutes, java.math.BigDecimal price, String currency) {}
    public record PublicSlotView(OffsetDateTime startsAt, OffsetDateTime endsAt, UUID resourceId) {}
    public record PublicSettings(boolean enabled, int maxDaysAhead, int minimumNoticeMinutes, int holdMinutes) {}
    public record UpdateSettingsRequest(boolean enabled, @Min(1) @Max(366) int maxDaysAhead,
        @Min(0) @Max(10080) int minimumNoticeMinutes, @Min(2) @Max(15) int holdMinutes) {}
    public record CreateHoldRequest(@NotNull UUID serviceId, UUID resourceId, @NotNull OffsetDateTime startsAt,
        @NotBlank @Size(max=180) String customerName, @Email @Size(max=320) String customerEmail,
        @NotBlank @Size(max=40) String customerPhone, @NotBlank @Size(min=8,max=160) String idempotencyKey) {}
    public record ConfirmHoldRequest(@NotBlank @Size(min=40,max=60) String confirmationToken) {}
    public record HoldCreatedView(UUID holdId, String confirmationToken, OffsetDateTime expiresAt, String status) {}
    public record HoldConfirmedView(UUID bookingId, String status) {}
    public record HoldCancelledView(UUID holdId, String status) {}
    private record Hours(LocalTime opens, LocalTime closes, int intervalMinutes, int bufferMinutes) {}
    private record HoldRow(UUID id, UUID serviceId, UUID resourceId, OffsetDateTime startsAt, OffsetDateTime endsAt,
        String customerName, String customerEmail, String customerPhone, String tokenHash, String status,
        OffsetDateTime expiresAt, UUID bookingId) {}
}
