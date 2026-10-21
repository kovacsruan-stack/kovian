package com.kovian.api.scheduling;

import com.kovian.api.tenant.TenantScoped;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.DayOfWeek;
import java.time.ZoneId;
import java.time.DateTimeException;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/tenants/{tenantSlug}/availability")
@TenantScoped
public class TenantAvailabilityController {
    private static final Set<String> ADMIN_ROLES = Set.of("OWNER", "ADMIN", "MANAGER");
    private final JdbcTemplate jdbc;
    private final TenantAccessService tenantAccess;

    public TenantAvailabilityController(JdbcTemplate jdbc, TenantAccessService tenantAccess) {
        this.jdbc = jdbc;
        this.tenantAccess = tenantAccess;
    }

    @GetMapping("/timezone")
    public TenantTimezoneView getTimezone(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        return new TenantTimezoneView(configuredZone(tenant.tenantId()).getId());
    }

    @PutMapping("/timezone")
    @Transactional
    public TenantTimezoneView setTimezone(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @Valid @RequestBody TenantTimezoneInput request) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireAdmin(tenant);
        ZoneId zone;
        try { zone = ZoneId.of(request.timezoneId().trim()); }
        catch (DateTimeException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "timezoneId must be a valid IANA timezone", ex);
        }
        jdbc.update("""
            INSERT INTO tenant_timezone_settings (tenant_id, timezone_id, updated_at)
            VALUES (?, ?, now())
            ON CONFLICT (tenant_id) DO UPDATE SET timezone_id = EXCLUDED.timezone_id, updated_at = now()
            """, tenant.tenantId(), zone.getId());
        audit(tenant, "TENANT_TIMEZONE_UPDATED");
        return new TenantTimezoneView(zone.getId());
    }

    private ZoneId configuredZone(UUID tenantId) {
        List<String> zones = jdbc.query("""
            SELECT timezone_id FROM tenant_timezone_settings WHERE tenant_id = ?
            """, (rs, row) -> rs.getString("timezone_id"), tenantId);
        if (zones.isEmpty()) return java.time.ZoneOffset.UTC;
        try { return ZoneId.of(zones.get(0)); }
        catch (DateTimeException ex) { return java.time.ZoneOffset.UTC; }
    }

    @GetMapping("/slots")
    public List<AvailableSlotView> availableSlots(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @RequestParam LocalDate date,
            @RequestParam UUID serviceId,
            @RequestParam(required = false) UUID resourceId) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        ZoneId tenantZone = configuredZone(tenant.tenantId());
        LocalDate tenantToday = LocalDate.now(tenantZone);
        if (date.isBefore(tenantToday)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Availability date cannot be in the past");
        }
        if (date.isAfter(tenantToday.plusDays(366))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Availability date must be within the next 366 days");
        }
        List<Integer> durations = jdbc.query("""
            SELECT duration_minutes FROM services WHERE tenant_id = ? AND id = ? AND active = TRUE
            """, (rs, row) -> rs.getInt("duration_minutes"), tenant.tenantId(), serviceId);
        if (durations.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Active service not found in this tenant");
        List<BusinessHoursView> hours = jdbc.query("""
            SELECT weekday, is_open, opens_at, closes_at, slot_interval_minutes, buffer_minutes
              FROM tenant_business_hours WHERE tenant_id = ? AND weekday = ?
            """, (rs, row) -> new BusinessHoursView(rs.getInt("weekday"), rs.getBoolean("is_open"),
                rs.getObject("opens_at", LocalTime.class), rs.getObject("closes_at", LocalTime.class),
                rs.getInt("slot_interval_minutes"), rs.getInt("buffer_minutes")),
            tenant.tenantId(), date.getDayOfWeek().getValue());
        List<CalendarExceptionView> exceptions = jdbc.query("""
            SELECT id, exception_date, is_closed, opens_at, closes_at, reason
              FROM tenant_calendar_exceptions WHERE tenant_id = ? AND exception_date = ?
            """, (rs, row) -> new CalendarExceptionView(rs.getObject("id", UUID.class),
                rs.getObject("exception_date", LocalDate.class), rs.getBoolean("is_closed"),
                rs.getObject("opens_at", LocalTime.class), rs.getObject("closes_at", LocalTime.class),
                rs.getString("reason")), tenant.tenantId(), date);
        LocalTime opensAt;
        LocalTime closesAt;
        int intervalMinutes;
        int bufferMinutes;
        if (!exceptions.isEmpty()) {
            CalendarExceptionView exception = exceptions.get(0);
            if (exception.isClosed()) return List.of();
            opensAt = exception.opensAt();
            closesAt = exception.closesAt();
            if (hours.isEmpty()) { intervalMinutes = 30; bufferMinutes = 0; }
            else { intervalMinutes = hours.get(0).slotIntervalMinutes(); bufferMinutes = hours.get(0).bufferMinutes(); }
        } else {
            if (hours.isEmpty() || !hours.get(0).isOpen()) return List.of();
            opensAt = hours.get(0).opensAt();
            closesAt = hours.get(0).closesAt();
            intervalMinutes = hours.get(0).slotIntervalMinutes();
            bufferMinutes = hours.get(0).bufferMinutes();
        }
        if (opensAt == null || closesAt == null || intervalMinutes < 1) return List.of();
        OffsetDateTime windowStart = date.atTime(opensAt).atZone(tenantZone).toOffsetDateTime();
        OffsetDateTime windowEnd = date.atTime(closesAt).atZone(tenantZone).toOffsetDateTime();
        if (resourceId != null) {
            Integer activeResource = jdbc.queryForObject("""
                SELECT COUNT(*) FROM schedulable_resources
                 WHERE tenant_id = ? AND id = ? AND active = TRUE
                """, Integer.class, tenant.tenantId(), resourceId);
            if (activeResource == null || activeResource != 1) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Active resource not found in this tenant");
            }
        }
        Integer activeProfessionals = null;
        if (resourceId == null) {
            activeProfessionals = jdbc.queryForObject("""
                SELECT COUNT(*) FROM schedulable_resources
                 WHERE tenant_id = ? AND resource_type = 'PROFESSIONAL' AND active = TRUE
                """, Integer.class, tenant.tenantId());
        }
        List<AvailableSlotView> slots = new java.util.ArrayList<>();
        OffsetDateTime candidate = windowStart;
        OffsetDateTime nowTenant = OffsetDateTime.now(tenantZone);
        while (!candidate.plusMinutes(durations.get(0)).isAfter(windowEnd)) {
            OffsetDateTime candidateEnd = candidate.plusMinutes(durations.get(0));
            boolean resourceAvailable;
            UUID resolvedResourceId = resourceId;
            if (resourceId != null) {
                Integer resourceConflicts = jdbc.queryForObject("""
                    SELECT (SELECT COUNT(*) FROM booking_resource_assignments a JOIN bookings b
                      ON b.tenant_id = a.tenant_id AND b.id = a.booking_id
                     WHERE a.tenant_id = ? AND a.resource_id = ? AND b.status IN ('PENDING','CONFIRMED')
                       AND b.starts_at < ? AND b.ends_at > ?)
                     + (SELECT COUNT(*) FROM public_booking_holds h WHERE h.tenant_id = ? AND h.resource_id = ?
                         AND h.status = 'HELD' AND h.expires_at > now() AND h.starts_at < ? AND h.ends_at > ?)
                    """, Integer.class, tenant.tenantId(), resourceId,
                    candidateEnd.plusMinutes(bufferMinutes), candidate.minusMinutes(bufferMinutes),
                    tenant.tenantId(), resourceId, candidateEnd.plusMinutes(bufferMinutes), candidate.minusMinutes(bufferMinutes));
                resourceAvailable = resourceConflicts == null || resourceConflicts == 0;
            } else {
                if (activeProfessionals != null && activeProfessionals > 0) {
                    List<UUID> freeProfessionals = jdbc.query("""
                        SELECT r.id FROM schedulable_resources r
                         WHERE r.tenant_id = ? AND r.resource_type = 'PROFESSIONAL' AND r.active = TRUE
                           AND NOT EXISTS (
                             SELECT 1 FROM booking_resource_assignments a JOIN bookings b
                               ON b.tenant_id = a.tenant_id AND b.id = a.booking_id
                              WHERE a.tenant_id = r.tenant_id AND a.resource_id = r.id
                                AND b.status IN ('PENDING','CONFIRMED')
                                AND b.starts_at < ? AND b.ends_at > ?
                           ) AND NOT EXISTS (
                             SELECT 1 FROM public_booking_holds h WHERE h.tenant_id = r.tenant_id AND h.resource_id = r.id
                               AND h.status = 'HELD' AND h.expires_at > now()
                               AND h.starts_at < ? AND h.ends_at > ?
                           )
                         ORDER BY r.name, r.id
                         LIMIT 1
                        """, (rs, row) -> rs.getObject("id", UUID.class), tenant.tenantId(),
                        candidateEnd.plusMinutes(bufferMinutes), candidate.minusMinutes(bufferMinutes),
                        candidateEnd.plusMinutes(bufferMinutes), candidate.minusMinutes(bufferMinutes));
                    resourceAvailable = !freeProfessionals.isEmpty();
                    if (resourceAvailable) resolvedResourceId = freeProfessionals.get(0);
                } else {
                    // With no modeled professional resources, preserve the legacy single-capacity schedule.
                    Integer bookingConflicts = jdbc.queryForObject("""
                        SELECT (SELECT COUNT(*) FROM bookings WHERE tenant_id = ? AND status IN ('PENDING','CONFIRMED')
                                  AND starts_at < ? AND ends_at > ?)
                             + (SELECT COUNT(*) FROM public_booking_holds WHERE tenant_id = ? AND resource_id IS NULL
                                  AND status = 'HELD' AND expires_at > now() AND starts_at < ? AND ends_at > ?)
                        """, Integer.class, tenant.tenantId(), candidateEnd.plusMinutes(bufferMinutes),
                        candidate.minusMinutes(bufferMinutes), tenant.tenantId(), candidateEnd.plusMinutes(bufferMinutes),
                        candidate.minusMinutes(bufferMinutes));
                    resourceAvailable = bookingConflicts == null || bookingConflicts == 0;
                }
            }
            if (resourceAvailable && candidate.isAfter(nowTenant)) {
                slots.add(new AvailableSlotView(candidate, candidateEnd, resolvedResourceId));
            }
            candidate = candidate.plusMinutes(intervalMinutes);
            if (slots.size() >= 200) break;
        }
        return slots;
    }

    @GetMapping("/hours")
    public List<BusinessHoursView> listHours(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        return jdbc.query("""
            SELECT weekday, is_open, opens_at, closes_at, slot_interval_minutes, buffer_minutes
              FROM tenant_business_hours WHERE tenant_id = ? ORDER BY weekday
            """, (rs, row) -> new BusinessHoursView(rs.getInt("weekday"), rs.getBoolean("is_open"),
                rs.getObject("opens_at", LocalTime.class), rs.getObject("closes_at", LocalTime.class),
                rs.getInt("slot_interval_minutes"), rs.getInt("buffer_minutes")), tenant.tenantId());
    }

    @PutMapping("/hours")
    @Transactional
    public List<BusinessHoursView> replaceHours(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @Valid @RequestBody ReplaceBusinessHoursRequest request) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireAdmin(tenant);
        if (request.hours().stream().map(BusinessHoursInput::weekday).distinct().count() != request.hours().size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Each weekday may appear only once");
        }
        for (BusinessHoursInput h : request.hours()) {
            if (h.isOpen() && (h.opensAt() == null || h.closesAt() == null || !h.closesAt().isAfter(h.opensAt()))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Open intervals require end time after start time");
            }
            if (!h.isOpen() && (h.opensAt() != null || h.closesAt() != null)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Closed intervals cannot include open or close times");
            }
        }
        for (BusinessHoursInput h : request.hours()) {
            jdbc.update("""
                INSERT INTO tenant_business_hours
                    (tenant_id, weekday, is_open, opens_at, closes_at, slot_interval_minutes, buffer_minutes, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, now())
                ON CONFLICT (tenant_id, weekday) DO UPDATE SET
                    is_open = EXCLUDED.is_open, opens_at = EXCLUDED.opens_at, closes_at = EXCLUDED.closes_at,
                    slot_interval_minutes = EXCLUDED.slot_interval_minutes, buffer_minutes = EXCLUDED.buffer_minutes,
                    updated_at = now()
                """, tenant.tenantId(), h.weekday(), h.isOpen(), h.isOpen() ? h.opensAt() : null,
                h.isOpen() ? h.closesAt() : null, h.slotIntervalMinutes(), h.bufferMinutes());
        }
        audit(tenant, "TENANT_BUSINESS_HOURS_UPDATED");
        return listHours(authentication, tenantSlug);
    }

    @GetMapping("/exceptions")
    public List<CalendarExceptionView> listExceptions(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        return jdbc.query("""
            SELECT id, exception_date, is_closed, opens_at, closes_at, reason
              FROM tenant_calendar_exceptions WHERE tenant_id = ? ORDER BY exception_date
            """, (rs, row) -> new CalendarExceptionView(rs.getObject("id", UUID.class),
                rs.getObject("exception_date", LocalDate.class), rs.getBoolean("is_closed"),
                rs.getObject("opens_at", LocalTime.class), rs.getObject("closes_at", LocalTime.class),
                rs.getString("reason")), tenant.tenantId());
    }

    @PutMapping("/exceptions")
    @Transactional
    public CalendarExceptionView upsertException(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @Valid @RequestBody CalendarExceptionInput request) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireAdmin(tenant);
        if (!request.isClosed() && (request.opensAt() == null || request.closesAt() == null
                || !request.closesAt().isAfter(request.opensAt()))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Open exception requires end time after start time");
        }
        if (request.isClosed() && (request.opensAt() != null || request.closesAt() != null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Closed exception cannot include open or close times");
        }
        jdbc.update("""
            INSERT INTO tenant_calendar_exceptions
                (tenant_id, exception_date, is_closed, opens_at, closes_at, reason, updated_at)
            VALUES (?, ?, ?, ?, ?, ?, now())
            ON CONFLICT (tenant_id, exception_date) DO UPDATE SET
                is_closed = EXCLUDED.is_closed, opens_at = EXCLUDED.opens_at,
                closes_at = EXCLUDED.closes_at, reason = EXCLUDED.reason, updated_at = now()
            """, tenant.tenantId(), request.date(), request.isClosed(),
            request.isClosed() ? null : request.opensAt(), request.isClosed() ? null : request.closesAt(),
            request.reason() == null ? null : request.reason().trim());
        audit(tenant, "TENANT_CALENDAR_EXCEPTION_UPDATED");
        return jdbc.queryForObject("""
            SELECT id, exception_date, is_closed, opens_at, closes_at, reason
              FROM tenant_calendar_exceptions WHERE tenant_id = ? AND exception_date = ?
            """, (rs, row) -> new CalendarExceptionView(rs.getObject("id", UUID.class),
                rs.getObject("exception_date", LocalDate.class), rs.getBoolean("is_closed"),
                rs.getObject("opens_at", LocalTime.class), rs.getObject("closes_at", LocalTime.class),
                rs.getString("reason")), tenant.tenantId(), request.date());
    }

    private void audit(TenantMembership tenant, String action) {
        jdbc.update("""
            INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, ?, 'SCHEDULING_AVAILABILITY', ?, '{}'::jsonb)
            """, tenant.tenantId(), tenant.membershipId(), action, tenant.tenantId());
    }

    private static void requireAdmin(TenantMembership tenant) {
        if (!ADMIN_ROLES.contains(tenant.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Manager, admin or owner role is required");
        }
    }

    public record TenantTimezoneInput(@NotNull @Size(min = 1, max = 80) String timezoneId) {}
    public record TenantTimezoneView(String timezoneId) {}
    public record AvailableSlotView(OffsetDateTime startsAt, OffsetDateTime endsAt, UUID resourceId) {}
    public record BusinessHoursInput(@Min(1) @Max(7) int weekday, boolean isOpen,
        LocalTime opensAt, LocalTime closesAt, @Min(5) @Max(480) int slotIntervalMinutes,
        @Min(0) @Max(240) int bufferMinutes) {}
    public record ReplaceBusinessHoursRequest(@NotNull @Size(min = 1, max = 7) List<@Valid BusinessHoursInput> hours) {}
    public record BusinessHoursView(int weekday, boolean isOpen, LocalTime opensAt, LocalTime closesAt,
        int slotIntervalMinutes, int bufferMinutes) {}
    public record CalendarExceptionInput(@NotNull LocalDate date, boolean isClosed, LocalTime opensAt,
        LocalTime closesAt, @Size(max = 240) String reason) {}
    public record CalendarExceptionView(UUID id, LocalDate date, boolean isClosed, LocalTime opensAt,
        LocalTime closesAt, String reason) {}
}
