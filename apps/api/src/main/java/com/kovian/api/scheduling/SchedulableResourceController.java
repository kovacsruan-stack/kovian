package com.kovian.api.scheduling;

import com.kovian.api.tenant.TenantScoped;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/tenants/{tenantSlug}/resources")
@TenantScoped
public class SchedulableResourceController {
    private static final Set<String> WRITE_ROLES = Set.of("OWNER", "ADMIN", "MANAGER", "STAFF");
    private final JdbcTemplate jdbc;
    private final TenantAccessService tenantAccess;

    public SchedulableResourceController(JdbcTemplate jdbc, TenantAccessService tenantAccess) {
        this.jdbc = jdbc;
        this.tenantAccess = tenantAccess;
    }

    @GetMapping
    public List<ResourceView> list(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @RequestParam(required = false) String type,
            @RequestParam(defaultValue = "false") boolean includeInactive) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        String normalizedType = normalizeType(type);
        if (includeInactive && !Set.of("OWNER", "ADMIN", "MANAGER").contains(tenant.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Manager role is required to include inactive resources");
        }
        return jdbc.query("""
            SELECT id, name, resource_type, unit_name, active, created_at, updated_at
              FROM schedulable_resources
             WHERE tenant_id = ?
               AND (CAST(? AS varchar) IS NULL OR resource_type = CAST(? AS varchar))
               AND (? = TRUE OR active = TRUE)
             ORDER BY resource_type, name, id
            """, (rs, row) -> new ResourceView(rs.getObject("id", UUID.class), rs.getString("name"),
                rs.getString("resource_type"), rs.getString("unit_name"), rs.getBoolean("active"),
                rs.getObject("created_at", OffsetDateTime.class), rs.getObject("updated_at", OffsetDateTime.class)),
            tenant.tenantId(), normalizedType, normalizedType, includeInactive);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public ResourceView create(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @Valid @RequestBody CreateResourceRequest request) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireWriteRole(tenant);
        String name = request.name().trim();
        String type = normalizeType(request.type());
        String unitName = normalizeOptional(request.unitName());
        jdbc.query("SELECT id FROM tenants WHERE id = ? FOR UPDATE", (rs, row) -> rs.getObject(1), tenant.tenantId());
        new com.kovian.api.billing.SaasPlanEntitlements(jdbc)
            .requireUnitAvailableForResource(tenant.tenantId(), unitName);
        UUID id = UUID.randomUUID();
        try {
            jdbc.update("""
                INSERT INTO schedulable_resources (id, tenant_id, name, resource_type, unit_name)
                VALUES (?, ?, ?, ?, ?)
                """, id, tenant.tenantId(), name, type, normalizeOptional(request.unitName()));
        } catch (org.springframework.dao.DuplicateKeyException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A resource with this name and type already exists");
        }
        audit(tenant, "SCHEDULABLE_RESOURCE_CREATED", id, type);
        return findResource(tenant.tenantId(), id);
    }

    @PutMapping("/{resourceId}/active")
    @Transactional
    public ResourceView setActive(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug, @PathVariable UUID resourceId,
            @Valid @RequestBody SetActiveRequest request) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        if (!Set.of("OWNER", "ADMIN", "MANAGER").contains(tenant.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Manager role is required to change resource availability");
        }
        if (!request.active()) {
            Integer futureAssignments = jdbc.queryForObject("""
                SELECT COUNT(*) FROM booking_resource_assignments a JOIN bookings b
                  ON b.tenant_id = a.tenant_id AND b.id = a.booking_id
                 WHERE a.tenant_id = ? AND a.resource_id = ?
                   AND b.status IN ('PENDING','CONFIRMED') AND b.ends_at > now()
                """, Integer.class, tenant.tenantId(), resourceId);
            if (futureAssignments != null && futureAssignments > 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Resource has future active bookings; reassign or cancel them before deactivation");
            }
        }
        int changed = jdbc.update("UPDATE schedulable_resources SET active = ?, updated_at = now() WHERE tenant_id = ? AND id = ?",
            request.active(), tenant.tenantId(), resourceId);
        if (changed != 1) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Resource not found in this tenant");
        audit(tenant, request.active() ? "SCHEDULABLE_RESOURCE_ACTIVATED" : "SCHEDULABLE_RESOURCE_DEACTIVATED", resourceId, "");
        return findResource(tenant.tenantId(), resourceId);
    }

    @GetMapping("/availability")
    public List<ResourceAvailabilityView> availability(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @RequestParam OffsetDateTime from,
            @RequestParam OffsetDateTime to,
            @RequestParam(required = false) String type) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        if (from == null || to == null || !to.isAfter(from) || java.time.Duration.between(from, to).toDays() > 31) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A valid interval of at most 31 days is required");
        }
        String normalizedType = normalizeType(type);
        return jdbc.query("""
            SELECT r.id, r.name, r.resource_type, r.unit_name,
                   NOT EXISTS (
                     SELECT 1 FROM booking_resource_assignments a JOIN bookings b
                       ON b.tenant_id = a.tenant_id AND b.id = a.booking_id
                      WHERE a.tenant_id = r.tenant_id AND a.resource_id = r.id
                        AND b.status IN ('PENDING','CONFIRMED')
                        AND b.starts_at < ? AND b.ends_at > ?
                   ) AS available
              FROM schedulable_resources r
             WHERE r.tenant_id = ? AND r.active = TRUE
               AND (CAST(? AS varchar) IS NULL OR r.resource_type = CAST(? AS varchar))
             ORDER BY r.resource_type, r.name, r.id
            """, (rs, row) -> new ResourceAvailabilityView(rs.getObject("id", UUID.class), rs.getString("name"),
                rs.getString("resource_type"), rs.getString("unit_name"), rs.getBoolean("available"), from, to),
            to, from, tenant.tenantId(), normalizedType, normalizedType);
    }

    @PostMapping("/bookings/{bookingId}/assignments")
    @Transactional
    public List<ResourceView> assignResources(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug, @PathVariable UUID bookingId,
            @Valid @RequestBody AssignResourcesRequest request) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireWriteRole(tenant);
        if (request.resourceIds() == null || request.resourceIds().isEmpty() || request.resourceIds().size() > 20
                || new HashSet<>(request.resourceIds()).size() != request.resourceIds().size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Provide 1 to 20 unique resource IDs");
        }
        List<BookingInterval> bookings = jdbc.query("""
            SELECT starts_at, ends_at, status FROM bookings WHERE tenant_id = ? AND id = ? FOR UPDATE
            """, (rs, row) -> new BookingInterval(rs.getObject("starts_at", OffsetDateTime.class),
                rs.getObject("ends_at", OffsetDateTime.class), rs.getString("status")), tenant.tenantId(), bookingId);
        if (bookings.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found in this tenant");
        BookingInterval booking = bookings.get(0);
        if (!Set.of("PENDING", "CONFIRMED").contains(booking.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending or confirmed bookings can reserve resources");
        }
        List<UUID> orderedIds = new ArrayList<>(request.resourceIds());
        orderedIds.sort(Comparator.comparing(UUID::toString));
        List<UUID> lockedResources = new ArrayList<>();
        for (UUID resourceId : orderedIds) {
            List<UUID> found = jdbc.query("""
                SELECT id FROM schedulable_resources WHERE tenant_id = ? AND id = ? AND active = TRUE FOR UPDATE
                """, (rs, row) -> rs.getObject("id", UUID.class), tenant.tenantId(), resourceId);
            if (found.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                "An active resource was not found in this tenant");
            lockedResources.add(resourceId);
        }
        ZoneId tenantZone = jdbc.query("SELECT timezone_id FROM tenant_timezone_settings WHERE tenant_id = ?",
            (rs, row) -> ZoneId.of(rs.getString("timezone_id")), tenant.tenantId())
            .stream().findFirst().orElse(booking.startsAt().getOffset());
        int tenantWeekday = booking.startsAt().atZoneSameInstant(tenantZone).getDayOfWeek().getValue();
        List<Integer> configuredBuffers = jdbc.query("""
            SELECT buffer_minutes FROM tenant_business_hours
             WHERE tenant_id = ? AND weekday = ?
            """, (rs, row) -> rs.getInt("buffer_minutes"), tenant.tenantId(), tenantWeekday);
        int bufferMinutes = configuredBuffers.isEmpty() ? 0 : Math.max(0, configuredBuffers.get(0));
        OffsetDateTime conflictStart = booking.startsAt().minusMinutes(bufferMinutes);
        OffsetDateTime conflictEnd = booking.endsAt().plusMinutes(bufferMinutes);
        for (UUID resourceId : lockedResources) {
            Integer overlaps = jdbc.queryForObject("""
                SELECT (SELECT COUNT(*) FROM booking_resource_assignments a JOIN bookings b
                  ON b.tenant_id = a.tenant_id AND b.id = a.booking_id
                 WHERE a.tenant_id = ? AND a.resource_id = ? AND b.id <> ?
                   AND b.status IN ('PENDING','CONFIRMED')
                   AND b.starts_at < ? AND b.ends_at > ?)
                 + (SELECT COUNT(*) FROM public_booking_holds h
                     WHERE h.tenant_id = ? AND h.resource_id = ? AND h.status = 'HELD'
                       AND h.expires_at > now() AND h.starts_at < ? AND h.ends_at > ?)
                """, Integer.class, tenant.tenantId(), resourceId, bookingId, conflictEnd, conflictStart,
                tenant.tenantId(), resourceId, conflictEnd, conflictStart);
            if (overlaps != null && overlaps > 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "A selected resource is already reserved during this interval");
            }
        }
        jdbc.update("DELETE FROM booking_resource_assignments WHERE tenant_id = ? AND booking_id = ?",
            tenant.tenantId(), bookingId);
        for (UUID resourceId : lockedResources) {
            jdbc.update("INSERT INTO booking_resource_assignments (tenant_id, booking_id, resource_id) VALUES (?, ?, ?)",
                tenant.tenantId(), bookingId, resourceId);
        }
        audit(tenant, "BOOKING_RESOURCES_ASSIGNED", bookingId, "count=" + lockedResources.size());
        return jdbc.query("""
            SELECT r.id, r.name, r.resource_type, r.unit_name, r.active, r.created_at, r.updated_at
              FROM schedulable_resources r JOIN booking_resource_assignments a
                ON a.tenant_id = r.tenant_id AND a.resource_id = r.id
             WHERE a.tenant_id = ? AND a.booking_id = ? ORDER BY r.resource_type, r.name
            """, (rs, row) -> new ResourceView(rs.getObject("id", UUID.class), rs.getString("name"),
                rs.getString("resource_type"), rs.getString("unit_name"), rs.getBoolean("active"),
                rs.getObject("created_at", OffsetDateTime.class), rs.getObject("updated_at", OffsetDateTime.class)),
            tenant.tenantId(), bookingId);
    }

    @GetMapping("/bookings/{bookingId}/assignments")
    public List<ResourceView> listAssignments(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug, @PathVariable UUID bookingId) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        Integer bookingCount = jdbc.queryForObject("SELECT COUNT(*) FROM bookings WHERE tenant_id = ? AND id = ?",
            Integer.class, tenant.tenantId(), bookingId);
        if (bookingCount == null || bookingCount != 1) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found in this tenant");
        return jdbc.query("""
            SELECT r.id, r.name, r.resource_type, r.unit_name, r.active, r.created_at, r.updated_at
              FROM schedulable_resources r JOIN booking_resource_assignments a
                ON a.tenant_id = r.tenant_id AND a.resource_id = r.id
             WHERE a.tenant_id = ? AND a.booking_id = ? ORDER BY r.resource_type, r.name
            """, (rs, row) -> new ResourceView(rs.getObject("id", UUID.class), rs.getString("name"),
                rs.getString("resource_type"), rs.getString("unit_name"), rs.getBoolean("active"),
                rs.getObject("created_at", OffsetDateTime.class), rs.getObject("updated_at", OffsetDateTime.class)),
            tenant.tenantId(), bookingId);
    }

    @DeleteMapping("/bookings/{bookingId}/assignments")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void clearAssignments(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug, @PathVariable UUID bookingId) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireWriteRole(tenant);
        List<BookingInterval> bookings = jdbc.query("""
            SELECT starts_at, ends_at, status FROM bookings WHERE tenant_id = ? AND id = ? FOR UPDATE
            """, (rs, row) -> new BookingInterval(rs.getObject("starts_at", OffsetDateTime.class),
                rs.getObject("ends_at", OffsetDateTime.class), rs.getString("status")), tenant.tenantId(), bookingId);
        if (bookings.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found in this tenant");
        if (!Set.of("PENDING", "CONFIRMED").contains(bookings.get(0).status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending or confirmed bookings can change resource assignments");
        }
        int removed = jdbc.update("DELETE FROM booking_resource_assignments WHERE tenant_id = ? AND booking_id = ?",
            tenant.tenantId(), bookingId);
        audit(tenant, "BOOKING_RESOURCES_CLEARED", bookingId, "count=" + removed);
    }

    private ResourceView findResource(UUID tenantId, UUID resourceId) {
        List<ResourceView> result = jdbc.query("""
            SELECT id, name, resource_type, unit_name, active, created_at, updated_at
              FROM schedulable_resources WHERE tenant_id = ? AND id = ?
            """, (rs, row) -> new ResourceView(rs.getObject("id", UUID.class), rs.getString("name"),
                rs.getString("resource_type"), rs.getString("unit_name"), rs.getBoolean("active"),
                rs.getObject("created_at", OffsetDateTime.class), rs.getObject("updated_at", OffsetDateTime.class)), tenantId, resourceId);
        if (result.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Resource not found in this tenant");
        return result.get(0);
    }

    private void audit(TenantMembership tenant, String action, UUID resourceId, String detail) {
        String safeDetail = detail == null ? "" : detail.replace("\\", "\\\\").replace("\"", "\\\"");
        String resourceType = "BOOKING_RESOURCES_ASSIGNED".equals(action) ? "BOOKING" : "SCHEDULABLE_RESOURCE";
        jdbc.update("""
            INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, ?, ?, ?, CAST(? AS jsonb))
            """, tenant.tenantId(), tenant.membershipId(), action, resourceType, resourceId,
            "{\"detail\":\"" + safeDetail + "\"}");
    }

    private static void requireWriteRole(TenantMembership tenant) {
        if (!WRITE_ROLES.contains(tenant.role())) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Staff role is required for scheduling operations");
    }

    private static String normalizeType(String type) {
        if (type == null || type.isBlank()) return null;
        String normalized = type.trim().toUpperCase(Locale.ROOT);
        if (!Set.of("PROFESSIONAL", "ROOM", "CHAIR", "EQUIPMENT", "VEHICLE", "COURT", "CUSTOM").contains(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported resource type");
        }
        return normalized;
    }

    private static String normalizeOptional(String value) { return value == null || value.isBlank() ? null : value.trim(); }

    public record CreateResourceRequest(@NotBlank @Size(max = 160) String name,
        @NotBlank @Pattern(regexp = "(?i)^(PROFESSIONAL|ROOM|CHAIR|EQUIPMENT|VEHICLE|COURT|CUSTOM)$") String type,
        @Size(max = 120) String unitName) {}
    public record SetActiveRequest(@NotNull Boolean active) {}
    public record AssignResourcesRequest(@NotNull List<@NotNull UUID> resourceIds) {}
    public record ResourceView(UUID id, String name, String type, String unitName, boolean active,
        OffsetDateTime createdAt, OffsetDateTime updatedAt) {}
    public record ResourceAvailabilityView(UUID id, String name, String type, String unitName,
        boolean available, OffsetDateTime from, OffsetDateTime to) {}
    private record BookingInterval(OffsetDateTime startsAt, OffsetDateTime endsAt, String status) {}
}
