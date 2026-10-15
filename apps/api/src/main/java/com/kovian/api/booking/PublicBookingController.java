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
        UUID tenantId = publicTenant(tenantSlug);
        rateLimit(tenantId, request, 60);
        return jdbc.query("""
            SELECT id, name, description, duration_minutes, price, currency
              FROM services WHERE tenant_id = ? AND active = TRUE ORDER BY name, id LIMIT 100
            """, (rs, row) -> new PublicServiceView(rs.getObject("id", UUID.class), rs.getString("name"),
                rs.getString("description"), rs.getInt("duration_minutes"), rs.getBigDecimal("price"),
                rs.getString("currency")), tenantId);
    }

    @GetMapping("/api/public/booking/{tenantSlug}/slots")
    public List<PublicSlotView> slots(@PathVariable String tenantSlug, @RequestParam LocalDate date,
            @RequestParam UUID serviceId, HttpServletRequest request) {
        UUID tenantId = publicTenant(tenantSlug);
        rateLimit(tenantId, request, 60);
        PublicSettings settings = settings(tenantId);
        ZoneId zone = zone(tenantId);
        LocalDate today = LocalDate.now(zone);
        if (date.isBefore(today) || date.isAfter(today.plusDays(settings.maxDaysAhead()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Date is outside the public booking window");
        }
        List<Integer> durations = jdbc.query("SELECT duration_minutes FROM services WHERE tenant_id = ? AND id = ? AND active = TRUE",
            (rs, row) -> rs.getInt(1), tenantId, serviceId);
        if (durations.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found");
        Hours hours = hours(tenantId, date, zone);
        if (hours == null) return List.of();
        List<PublicSlotView> result = new java.util.ArrayList<>();
        OffsetDateTime candidate = date.atTime(hours.opens()).atZone(zone).toOffsetDateTime();
        OffsetDateTime endOfDay = date.atTime(hours.closes()).atZone(zone).toOffsetDateTime();
        OffsetDateTime minimum = OffsetDateTime.now(zone).plusMinutes(settings.minimumNoticeMinutes());
        while (!candidate.plusMinutes(durations.get(0)).isAfter(endOfDay) && result.size() < 200) {
            OffsetDateTime end = candidate.plusMinutes(durations.get(0));
            if (!candidate.isBefore(minimum)) {
                UUID resourceId = freeResource(tenantId, candidate, end, hours.bufferMinutes());
                boolean available = resourceId != null || noProfessionalCapacityAvailable(tenantId, candidate, end, hours.bufferMinutes());
                if (available) result.add(new PublicSlotView(candidate, end, resourceId));
            }
            candidate = candidate.plusMinutes(hours.intervalMinutes());
        }
        return result;
    }

    @PostMapping("/api/public/booking/{tenantSlug}/holds")
    @Transactional
    public HoldCreatedView createHold(@PathVariable String tenantSlug, @Valid @RequestBody CreateHoldRequest input,
            HttpServletRequest request) {
        UUID tenantId = publicTenant(tenantSlug);
        rateLimit(tenantId, request, 10);
        jdbc.query("SELECT id FROM tenants WHERE id = ? FOR UPDATE", (rs, row) -> rs.getObject(1), tenantId);
        PublicSettings settings = settings(tenantId);
        String key = input.idempotencyKey().trim();
        List<HoldCreatedView> prior = jdbc.query("""
            SELECT id, expires_at, status FROM public_booking_holds WHERE tenant_id = ? AND idempotency_key = ?
            """, (rs, row) -> new HoldCreatedView(rs.getObject("id", UUID.class), null,
                rs.getObject("expires_at", OffsetDateTime.class), rs.getString("status")), tenantId, key);
        if (!prior.isEmpty()) throw new ResponseStatusException(HttpStatus.CONFLICT,
            "This idempotency key has already been used; restart the booking flow");
        ZoneId zone = zone(tenantId);
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        if (!input.startsAt().isAfter(now.plusMinutes(settings.minimumNoticeMinutes()))
                || input.startsAt().isAfter(now.atZoneSameInstant(zone).plusDays(settings.maxDaysAhead()).toOffsetDateTime())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Requested time is outside the booking window");
        }
        List<Integer> duration = jdbc.query("SELECT duration_minutes FROM services WHERE tenant_id = ? AND id = ? AND active = TRUE",
            (rs, row) -> rs.getInt(1), tenantId, input.serviceId());
        if (duration.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found");
        OffsetDateTime endsAt = input.startsAt().plusMinutes(duration.get(0));
        Integer customerConflicts = jdbc.queryForObject("""
            SELECT COUNT(*) FROM bookings b JOIN customers c ON c.tenant_id = b.tenant_id AND c.id = b.customer_id
             WHERE b.tenant_id = ? AND b.status IN ('PENDING','CONFIRMED')
               AND b.starts_at < ? AND b.ends_at > ?
               AND ((? IS NOT NULL AND lower(c.email) = lower(?)) OR c.phone = ?)
            """, Integer.class, tenantId, endsAt, input.startsAt(), normalize(input.customerEmail()),
            normalize(input.customerEmail()), input.customerPhone().trim());
        if (customerConflicts != null && customerConflicts > 0) throw new ResponseStatusException(HttpStatus.CONFLICT, "Customer already has an overlapping booking");
        LocalDate localDate = input.startsAt().atZoneSameInstant(zone).toLocalDate();
        java.time.LocalDateTime localStart = input.startsAt().atZoneSameInstant(zone).toLocalDateTime();
        java.time.LocalDateTime localEnd = endsAt.atZoneSameInstant(zone).toLocalDateTime();
        Hours hours = hours(tenantId, localDate, zone);
        if (hours == null || localStart.isBefore(localDate.atTime(hours.opens()))
                || localEnd.isAfter(localDate.atTime(hours.closes()))
                || java.time.Duration.between(localDate.atTime(hours.opens()), localStart).toMinutes() % hours.intervalMinutes() != 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Requested time is outside business hours or does not align to a slot");
        }
        UUID resourceId = input.resourceId();
        if (resourceId == null) resourceId = freeResource(tenantId, input.startsAt(), endsAt, hours.bufferMinutes());
        if (resourceId != null) {
            jdbc.query("SELECT id FROM schedulable_resources WHERE tenant_id = ? AND id = ? AND active = TRUE AND resource_type = 'PROFESSIONAL' FOR UPDATE", (rs, row) -> rs.getObject(1, UUID.class), tenantId, resourceId);
            Integer validResource = jdbc.queryForObject("SELECT COUNT(*) FROM schedulable_resources WHERE tenant_id = ? AND id = ? AND active = TRUE AND resource_type = 'PROFESSIONAL'",
                Integer.class, tenantId, resourceId);
            if (validResource == null || validResource != 1) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Professional resource is not available");
            if (resourceConflicts(tenantId, resourceId, input.startsAt(), endsAt, hours.bufferMinutes()))
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Requested time is no longer available");
        } else if (!noProfessionalCapacityAvailable(tenantId, input.startsAt(), endsAt, hours.bufferMinutes())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Requested time is no longer available");
        }
        String token = randomToken();
        UUID holdId = UUID.randomUUID();
        OffsetDateTime expires = now.plusMinutes(settings.holdMinutes());
        jdbc.update("""
            UPDATE public_booking_holds SET status = 'EXPIRED', updated_at = now()
             WHERE tenant_id = ? AND status = 'HELD' AND expires_at <= now()
            """, tenantId);
        jdbc.update("""
            INSERT INTO public_booking_holds (id, tenant_id, service_id, resource_id, starts_at, ends_at,
                customer_name, customer_email, customer_phone, idempotency_key, token_hash, expires_at)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """, holdId, tenantId, input.serviceId(), resourceId, input.startsAt(), endsAt,
            input.customerName().trim(), normalize(input.customerEmail()), input.customerPhone().trim(), key,
            sha256(token), expires);
        return new HoldCreatedView(holdId, token, expires, "HELD");
    }

    @PostMapping("/api/public/booking/{tenantSlug}/holds/{holdId}/confirm")
    @Transactional(noRollbackFor = ExpiredHoldException.class)
    public HoldConfirmedView confirmHold(@PathVariable String tenantSlug, @PathVariable UUID holdId,
            @Valid @RequestBody ConfirmHoldRequest input, HttpServletRequest request) {
        UUID tenantId = publicTenant(tenantSlug);
        rateLimit(tenantId, request, 10);
        jdbc.query("SELECT id FROM tenants WHERE id = ? FOR UPDATE", (rs, row) -> rs.getObject(1), tenantId);
        List<HoldRow> holds = jdbc.query("""
            SELECT id, service_id, resource_id, starts_at, ends_at, customer_name, customer_email,
                   customer_phone, token_hash, status, expires_at, booking_id
              FROM public_booking_holds WHERE tenant_id = ? AND id = ? FOR UPDATE
            """, (rs, row) -> new HoldRow(rs.getObject("id", UUID.class), rs.getObject("service_id", UUID.class),
                rs.getObject("resource_id", UUID.class), rs.getObject("starts_at", OffsetDateTime.class),
                rs.getObject("ends_at", OffsetDateTime.class), rs.getString("customer_name"), rs.getString("customer_email"),
                rs.getString("customer_phone"), rs.getString("token_hash"), rs.getString("status"),
                rs.getObject("expires_at", OffsetDateTime.class), rs.getObject("booking_id", UUID.class)), tenantId, holdId);
        if (holds.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking hold not found");
        HoldRow hold = holds.get(0);
        if (!MessageDigest.isEqual(hold.tokenHash().getBytes(StandardCharsets.US_ASCII),
                sha256(input.confirmationToken()).getBytes(StandardCharsets.US_ASCII)))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking hold not found");
        if ("CONFIRMED".equals(hold.status()) && hold.bookingId() != null)
            return new HoldConfirmedView(hold.bookingId(), "CONFIRMED");
        if (!"HELD".equals(hold.status())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Booking hold is no longer active");
        if (!hold.expiresAt().isAfter(OffsetDateTime.now(ZoneOffset.UTC))) {
            jdbc.update("UPDATE public_booking_holds SET status = 'EXPIRED', updated_at = now() WHERE tenant_id = ? AND id = ?", tenantId, holdId);
            // Commit the terminal hold state even though the API returns HTTP 410.
            throw new ExpiredHoldException();
        }
        UUID customerId = findOrCreateCustomer(tenantId, hold);
        UUID bookingId = UUID.randomUUID();
        jdbc.update("""
            INSERT INTO bookings (id, tenant_id, customer_id, service_id, starts_at, ends_at, status, notes, idempotency_key)
            VALUES (?, ?, ?, ?, ?, ?, 'CONFIRMED', 'Created through public booking', ?)
            """, bookingId, tenantId, customerId, hold.serviceId(), hold.startsAt(), hold.endsAt(), "public-hold:" + hold.id());
        if (hold.resourceId() != null) jdbc.update("INSERT INTO booking_resource_assignments (tenant_id, booking_id, resource_id) VALUES (?, ?, ?)", tenantId, bookingId, hold.resourceId());
        jdbc.update("UPDATE public_booking_holds SET status = 'CONFIRMED', booking_id = ?, updated_at = now() WHERE tenant_id = ? AND id = ?",
            bookingId, tenantId, holdId);
        jdbc.update("""
            INSERT INTO tenant_audit_events (tenant_id, action, resource_type, resource_id, metadata)
            VALUES (?, 'PUBLIC_BOOKING_CONFIRMED', 'BOOKING', ?, CAST(? AS jsonb))
            """, tenantId, bookingId, "{\"holdId\":\"" + holdId + "\"}");
        return new HoldConfirmedView(bookingId, "CONFIRMED");
    }

    @PostMapping("/api/public/booking/{tenantSlug}/holds/{holdId}/cancel")
    @Transactional
    public HoldCancelledView cancelHold(@PathVariable String tenantSlug, @PathVariable UUID holdId,
            @Valid @RequestBody ConfirmHoldRequest input, HttpServletRequest request) {
        UUID tenantId = publicTenant(tenantSlug);
        rateLimit(tenantId, request, 10);
        jdbc.query("SELECT id FROM tenants WHERE id = ? FOR UPDATE", (rs, row) -> rs.getObject(1), tenantId);
        List<HoldRow> holds = jdbc.query("""
            SELECT id, service_id, resource_id, starts_at, ends_at, customer_name, customer_email,
                   customer_phone, token_hash, status, expires_at, booking_id
              FROM public_booking_holds WHERE tenant_id = ? AND id = ? FOR UPDATE
            """, (rs, row) -> new HoldRow(rs.getObject("id", UUID.class), rs.getObject("service_id", UUID.class),
                rs.getObject("resource_id", UUID.class), rs.getObject("starts_at", OffsetDateTime.class),
                rs.getObject("ends_at", OffsetDateTime.class), rs.getString("customer_name"), rs.getString("customer_email"),
                rs.getString("customer_phone"), rs.getString("token_hash"), rs.getString("status"),
                rs.getObject("expires_at", OffsetDateTime.class), rs.getObject("booking_id", UUID.class)), tenantId, holdId);
        if (holds.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking hold not found");
        HoldRow hold = holds.get(0);
        if (!MessageDigest.isEqual(hold.tokenHash().getBytes(StandardCharsets.US_ASCII),
                sha256(input.confirmationToken()).getBytes(StandardCharsets.US_ASCII)))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking hold not found");
        if ("CANCELLED".equals(hold.status())) return new HoldCancelledView(holdId, "CANCELLED");
        if (!"HELD".equals(hold.status())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Only an active hold can be cancelled");
        jdbc.update("UPDATE public_booking_holds SET status = 'CANCELLED', updated_at = now() WHERE tenant_id = ? AND id = ? AND status = 'HELD'",
            tenantId, holdId);
        return new HoldCancelledView(holdId, "CANCELLED");
    }
    @PutMapping("/api/tenants/{tenantSlug}/public-booking/settings")
    @Transactional
    public PublicSettings updateSettings(@CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken auth,
            @PathVariable String tenantSlug, @Valid @RequestBody UpdateSettingsRequest input) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(auth, tenantSlug);
        if (!ADMIN_ROLES.contains(tenant.role())) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Manager, admin or owner role is required");
        jdbc.update("""
            INSERT INTO tenant_public_booking_settings (tenant_id, enabled, max_days_ahead, minimum_notice_minutes, hold_minutes, updated_at)
            VALUES (?, ?, ?, ?, ?, now()) ON CONFLICT (tenant_id) DO UPDATE SET enabled = EXCLUDED.enabled,
                max_days_ahead = EXCLUDED.max_days_ahead, minimum_notice_minutes = EXCLUDED.minimum_notice_minutes,
                hold_minutes = EXCLUDED.hold_minutes, updated_at = now()
            """, tenant.tenantId(), input.enabled(), input.maxDaysAhead(), input.minimumNoticeMinutes(), input.holdMinutes());
        jdbc.update("""
            INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, 'PUBLIC_BOOKING_SETTINGS_UPDATED', 'PUBLIC_BOOKING_SETTINGS', ?, CAST(? AS jsonb))
            """, tenant.tenantId(), tenant.membershipId(), tenant.tenantId(), "{\"enabled\":" + input.enabled() + "}");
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
        List<UUID> ids = jdbc.query("SELECT t.id FROM tenants t JOIN tenant_public_booking_settings s ON s.tenant_id = t.id WHERE t.slug = ? AND t.status = 'ACTIVE' AND s.enabled = TRUE",
            (rs, row) -> rs.getObject(1, UUID.class), slug);
        if (ids.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Public booking is not available");
        return ids.get(0);
    }
    private PublicSettings settings(UUID tenantId) {
        return jdbc.query("SELECT enabled, max_days_ahead, minimum_notice_minutes, hold_minutes FROM tenant_public_booking_settings WHERE tenant_id = ?",
            (rs, row) -> new PublicSettings(rs.getBoolean(1), rs.getInt(2), rs.getInt(3), rs.getInt(4)), tenantId)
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