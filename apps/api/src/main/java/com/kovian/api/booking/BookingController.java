package com.kovian.api.booking;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.DateTimeException;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.CurrentSecurityContext;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/tenants/{tenantSlug}/bookings")
public class BookingController {
    private static final Set<String> WRITE_ROLES = Set.of("OWNER", "ADMIN", "MANAGER", "STAFF");

    private final JdbcTemplate jdbc;
    private final TenantAccessService tenantAccess;

    public BookingController(JdbcTemplate jdbc, TenantAccessService tenantAccess) {
        this.jdbc = jdbc;
        this.tenantAccess = tenantAccess;
    }

    public List<BookingView> list(JwtAuthenticationToken authentication, String tenantSlug) {
        return listFiltered(authentication, tenantSlug, null, null, null, null, 100, 0);
    }

    @GetMapping
    public List<BookingView> listFiltered(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) OffsetDateTime from,
            @RequestParam(required = false) OffsetDateTime to,
            @RequestParam(defaultValue = "100") int limit,
            @RequestParam(defaultValue = "0") int offset) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        if (limit < 1 || limit > 200 || offset < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be 1..200 and offset must be non-negative");
        }
        if (from != null && to != null && !to.isAfter(from)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "to must be after from");
        }
        String normalizedStatus = status == null || status.isBlank() ? null : status.trim().toUpperCase(java.util.Locale.ROOT);
        if (normalizedStatus != null && !Set.of("PENDING", "CONFIRMED", "COMPLETED", "CANCELLED", "NO_SHOW").contains(normalizedStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported booking status filter");
        }
        String query = q == null || q.isBlank() ? null : q.trim().toLowerCase(java.util.Locale.ROOT);
        return jdbc.query("""
            SELECT b.id, b.customer_id, c.full_name AS customer_name, b.service_id,
                   s.name AS service_name, b.starts_at, b.ends_at, b.status, b.notes,
                   b.idempotency_key, b.created_at
              FROM bookings b
              JOIN customers c ON c.tenant_id = b.tenant_id AND c.id = b.customer_id
              JOIN services s ON s.tenant_id = b.tenant_id AND s.id = b.service_id
             WHERE b.tenant_id = ?
               AND (CAST(? AS varchar) IS NULL OR b.status = CAST(? AS varchar))
               AND (CAST(? AS timestamptz) IS NULL OR b.starts_at >= CAST(? AS timestamptz))
               AND (CAST(? AS timestamptz) IS NULL OR b.starts_at < CAST(? AS timestamptz))
               AND (CAST(? AS varchar) IS NULL OR lower(c.full_name) LIKE CAST(? AS varchar) OR lower(s.name) LIKE CAST(? AS varchar))
             ORDER BY b.starts_at, b.id
             LIMIT ? OFFSET ?
            """, (rs, row) -> new BookingView(
                rs.getObject("id", UUID.class), rs.getObject("customer_id", UUID.class),
                rs.getString("customer_name"), rs.getObject("service_id", UUID.class),
                rs.getString("service_name"), rs.getObject("starts_at", OffsetDateTime.class),
                rs.getObject("ends_at", OffsetDateTime.class), rs.getString("status"),
                rs.getString("notes"), rs.getString("idempotency_key"),
                rs.getObject("created_at", OffsetDateTime.class)
            ), tenant.tenantId(), normalizedStatus, normalizedStatus, from, from, to, to,
            query, query == null ? null : "%" + query + "%", query == null ? null : "%" + query + "%", limit, offset);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public BookingView create(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @Valid @RequestBody CreateBookingRequest request) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireWriteRole(tenant);
        if (!request.endsAt().isAfter(request.startsAt())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "endsAt must be after startsAt");
        }
        List<UUID> resourceIds = request.resourceIds() == null ? List.of() : request.resourceIds().stream()
            .filter(java.util.Objects::nonNull).distinct()
            .sorted(java.util.Comparator.comparing(UUID::toString)).toList();
        if (request.resourceIds() != null && resourceIds.size() != request.resourceIds().size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Resource IDs must be present and unique");
        }
        if (request.idempotencyKey() != null && !request.idempotencyKey().isBlank()) {
            List<BookingView> prior = findByIdempotencyKey(tenant.tenantId(), request.idempotencyKey().trim());
            if (!prior.isEmpty()) {
                return returnIfSameRequest(prior.get(0), request);
            }
        }

        if (!request.startsAt().isAfter(OffsetDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Booking start must be in the future");
        }
        List<Integer> serviceDurations = jdbc.query("""
            SELECT duration_minutes FROM services WHERE tenant_id = ? AND id = ? AND active = TRUE
            """, (rs, row) -> rs.getInt("duration_minutes"), tenant.tenantId(), request.serviceId());
        if (serviceDurations.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "An active service from this tenant is required");
        }
        if (!request.startsAt().plusMinutes(serviceDurations.get(0)).toInstant().equals(request.endsAt().toInstant())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Booking duration must match the active service duration");
        }
        validateTenantBusinessHours(tenant.tenantId(), request.startsAt(), request.endsAt());

        Integer activeProfessionals = jdbc.queryForObject("""
            SELECT COUNT(*) FROM schedulable_resources
             WHERE tenant_id = ? AND resource_type = 'PROFESSIONAL' AND active = TRUE
            """, Integer.class, tenant.tenantId());
        if (resourceIds.isEmpty() && activeProfessionals != null && activeProfessionals > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Select a professional resource before confirming this booking");
        }
        if (resourceIds.isEmpty() && (activeProfessionals == null || activeProfessionals == 0)) {
            // Legacy single-capacity scheduling has no resource row to lock. Lock the tenant row
            // so concurrent requests serialize before checking and consuming the same time slot.
            jdbc.query("SELECT id FROM tenants WHERE id = ? FOR UPDATE",
                (rs, row) -> rs.getObject("id", UUID.class), tenant.tenantId());
            ZoneId capacityZone = jdbc.query("SELECT timezone_id FROM tenant_timezone_settings WHERE tenant_id = ?",
                (rs, row) -> ZoneId.of(rs.getString("timezone_id")), tenant.tenantId())
                .stream().findFirst().orElse(request.startsAt().getOffset());
            int capacityWeekday = request.startsAt().atZoneSameInstant(capacityZone).getDayOfWeek().getValue();
            List<Integer> configuredBuffers = jdbc.query("""
                SELECT buffer_minutes FROM tenant_business_hours WHERE tenant_id = ? AND weekday = ?
                """, (rs, row) -> rs.getInt("buffer_minutes"), tenant.tenantId(), capacityWeekday);
            int bufferMinutes = configuredBuffers.isEmpty() ? 0 : Math.max(0, configuredBuffers.get(0));
            Integer capacityConflicts = jdbc.queryForObject("""
                SELECT (SELECT COUNT(*) FROM bookings
                         WHERE tenant_id = ? AND status IN ('PENDING','CONFIRMED')
                           AND starts_at < ? AND ends_at > ?)
                     + (SELECT COUNT(*) FROM public_booking_holds
                         WHERE tenant_id = ? AND resource_id IS NULL AND status = 'HELD'
                           AND expires_at > now() AND starts_at < ? AND ends_at > ?)
                """, Integer.class, tenant.tenantId(), request.endsAt().plusMinutes(bufferMinutes),
                request.startsAt().minusMinutes(bufferMinutes), tenant.tenantId(),
                request.endsAt().plusMinutes(bufferMinutes), request.startsAt().minusMinutes(bufferMinutes));
            if (capacityConflicts != null && capacityConflicts > 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The selected time is no longer available");
            }
        }
        if (!resourceIds.isEmpty()) {
            ZoneId tenantZone = jdbc.query("""
                SELECT timezone_id FROM tenant_timezone_settings WHERE tenant_id = ?
                """, (rs, row) -> ZoneId.of(rs.getString("timezone_id")), tenant.tenantId())
                .stream().findFirst().orElse(request.startsAt().getOffset());
            int weekday = request.startsAt().atZoneSameInstant(tenantZone).getDayOfWeek().getValue();
            List<Integer> buffers = jdbc.query("""
                SELECT buffer_minutes FROM tenant_business_hours WHERE tenant_id = ? AND weekday = ?
                """, (rs, row) -> rs.getInt("buffer_minutes"), tenant.tenantId(), weekday);
            int bufferMinutes = buffers.isEmpty() ? 0 : Math.max(0, buffers.get(0));
            int professionalsInRequest = 0;
            for (UUID resourceId : resourceIds) {
                List<String> resourceTypes = jdbc.query("""
                    SELECT resource_type FROM schedulable_resources
                     WHERE tenant_id = ? AND id = ? AND active = TRUE FOR UPDATE
                    """, (rs, row) -> rs.getString("resource_type"), tenant.tenantId(), resourceId);
                if (resourceTypes.isEmpty()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Every requested resource must be active and belong to this tenant");
                }
                if ("PROFESSIONAL".equals(resourceTypes.get(0))) professionalsInRequest++;
                Integer conflicts = jdbc.queryForObject("""
                    SELECT (SELECT COUNT(*) FROM booking_resource_assignments a JOIN bookings b
                      ON b.tenant_id = a.tenant_id AND b.id = a.booking_id
                     WHERE a.tenant_id = ? AND a.resource_id = ?
                       AND b.status IN ('PENDING','CONFIRMED')
                       AND b.starts_at < ? AND b.ends_at > ?)
                     + (SELECT COUNT(*) FROM public_booking_holds h
                         WHERE h.tenant_id = ? AND h.resource_id = ? AND h.status = 'HELD'
                           AND h.expires_at > now() AND h.starts_at < ? AND h.ends_at > ?)
                    """, Integer.class, tenant.tenantId(), resourceId,
                    request.endsAt().plusMinutes(bufferMinutes), request.startsAt().minusMinutes(bufferMinutes),
                    tenant.tenantId(), resourceId, request.endsAt().plusMinutes(bufferMinutes),
                    request.startsAt().minusMinutes(bufferMinutes));
                if (conflicts != null && conflicts > 0) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "The selected resource is already booked during this interval");
                }
            }
            if (activeProfessionals != null && activeProfessionals > 0 && professionalsInRequest == 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "At least one active professional resource is required");
            }
        }

        List<String> customerStatuses = jdbc.query("""
            SELECT status FROM customers
             WHERE tenant_id = ? AND id = ? FOR UPDATE
            """, (rs, row) -> rs.getString("status"), tenant.tenantId(), request.customerId());
        if (customerStatuses.isEmpty() || "ARCHIVED".equals(customerStatuses.get(0))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found in this tenant");
        }
        if ("INACTIVE".equals(customerStatuses.get(0))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Inactive customers cannot be booked");
        }

        Integer overlapCount = jdbc.queryForObject("""
            SELECT COUNT(*) FROM bookings
             WHERE tenant_id = ? AND customer_id = ?
               AND status IN ('PENDING', 'CONFIRMED')
               AND starts_at < ? AND ends_at > ?
            """, Integer.class, tenant.tenantId(), request.customerId(),
            request.endsAt(), request.startsAt());
        if (overlapCount != null && overlapCount > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Customer already has an overlapping active booking");
        }

        UUID id = UUID.randomUUID();
        String key = normalizeOptional(request.idempotencyKey());
        int inserted = jdbc.update("""
            INSERT INTO bookings
                (id, tenant_id, customer_id, service_id, starts_at, ends_at, status, notes, idempotency_key)
            VALUES (?, ?, ?, ?, ?, ?, 'CONFIRMED', ?, ?)
            ON CONFLICT (tenant_id, idempotency_key) DO NOTHING
            """, id, tenant.tenantId(), request.customerId(), request.serviceId(),
            request.startsAt(), request.endsAt(), normalizeOptional(request.notes()), key);
        if (inserted == 0 && key != null) {
            List<BookingView> prior = findByIdempotencyKey(tenant.tenantId(), key);
            if (!prior.isEmpty()) return returnIfSameRequest(prior.get(0), request);
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Booking could not be created because the idempotency key was already used");
        }
        for (UUID resourceId : resourceIds) {
            jdbc.update("""
                INSERT INTO booking_resource_assignments (tenant_id, booking_id, resource_id)
                VALUES (?, ?, ?)
                """, tenant.tenantId(), id, resourceId);
        }
        jdbc.update("""
            INSERT INTO tenant_audit_events
                (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, 'BOOKING_CREATED', 'BOOKING', ?, CAST(? AS jsonb))
            """, tenant.tenantId(), tenant.membershipId(), id,
            "{\"serviceId\":\"" + request.serviceId() + "\",\"status\":\"CONFIRMED\"}");
        return findById(tenant.tenantId(), id);
    }

    @PatchMapping("/{bookingId}/status")

    @ResponseStatus(HttpStatus.OK)

    @Transactional

    public BookingView updateStatus(

            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,

            @PathVariable String tenantSlug,

            @PathVariable UUID bookingId,

            @Valid @RequestBody UpdateBookingStatusRequest request) {

        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);

        requireWriteRole(tenant);

        String nextStatus = request.status().name();

        if ("CANCELLED".equals(nextStatus) || "PENDING".equals(nextStatus)) {

            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,

                "Use the cancellation endpoint for CANCELLED; PENDING cannot be restored");

        }



        List<String> currentStatuses = jdbc.query("""

            SELECT status FROM bookings WHERE tenant_id = ? AND id = ? FOR UPDATE

            """, (rs, row) -> rs.getString("status"), tenant.tenantId(), bookingId);

        if (currentStatuses.isEmpty()) {

            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found in this tenant");

        }

        String currentStatus = currentStatuses.get(0);

        if (currentStatus.equals(nextStatus)) return findById(tenant.tenantId(), bookingId);

        boolean allowed = ("PENDING".equals(currentStatus) && "CONFIRMED".equals(nextStatus))

            || ("CONFIRMED".equals(currentStatus)

                && ("COMPLETED".equals(nextStatus) || "NO_SHOW".equals(nextStatus)));

        if (!allowed) {

            throw new ResponseStatusException(HttpStatus.CONFLICT,

                "Invalid booking status transition from " + currentStatus + " to " + nextStatus);

        }



        int changed = jdbc.update("""

            UPDATE bookings SET status = ?, updated_at = now()

             WHERE tenant_id = ? AND id = ? AND status = ?

            """, nextStatus, tenant.tenantId(), bookingId, currentStatus);

        if (changed != 1) {

            throw new ResponseStatusException(HttpStatus.CONFLICT,

                "Booking status changed concurrently; reload before retrying");

        }

        jdbc.update("""

            INSERT INTO tenant_audit_events

                (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)

            VALUES (?, ?, 'BOOKING_STATUS_CHANGED', 'BOOKING', ?, CAST(? AS jsonb))

            """, tenant.tenantId(), tenant.membershipId(), bookingId,

            "{\"from\":\"" + currentStatus + "\",\"to\":\"" + nextStatus + "\"}");

        return findById(tenant.tenantId(), bookingId);

    }



    @PostMapping("/{bookingId}/cancel")
    @ResponseStatus(HttpStatus.OK)
    @Transactional
    public BookingView cancel(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @PathVariable UUID bookingId) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireWriteRole(tenant);
        int changed = jdbc.update("""
            UPDATE bookings
               SET status = 'CANCELLED', updated_at = now()
             WHERE tenant_id = ? AND id = ? AND status IN ('PENDING', 'CONFIRMED')
            """, tenant.tenantId(), bookingId);
        if (changed == 1) {
            jdbc.update("""
                INSERT INTO tenant_audit_events
                    (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
                VALUES (?, ?, 'BOOKING_CANCELLED', 'BOOKING', ?, CAST(? AS jsonb))
                """, tenant.tenantId(), tenant.membershipId(), bookingId, "{\"status\":\"CANCELLED\"}");
            return findById(tenant.tenantId(), bookingId);
        }
        List<String> statuses = jdbc.query("""
            SELECT status FROM bookings WHERE tenant_id = ? AND id = ?
            """, (rs, row) -> rs.getString("status"), tenant.tenantId(), bookingId);
        if (statuses.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found in this tenant");
        }
        throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending or confirmed bookings can be cancelled");
    }

    private List<BookingView> findByIdempotencyKey(UUID tenantId, String key) {
        return jdbc.query("""
            SELECT b.id, b.customer_id, c.full_name AS customer_name, b.service_id,
                   s.name AS service_name, b.starts_at, b.ends_at, b.status, b.notes,
                   b.idempotency_key, b.created_at
              FROM bookings b
              JOIN customers c ON c.tenant_id = b.tenant_id AND c.id = b.customer_id
              JOIN services s ON s.tenant_id = b.tenant_id AND s.id = b.service_id
             WHERE b.tenant_id = ? AND b.idempotency_key = ?
            """, this::mapBooking, tenantId, key);
    }

    private BookingView findById(UUID tenantId, UUID bookingId) {
        return jdbc.query("""
            SELECT b.id, b.customer_id, c.full_name AS customer_name, b.service_id,
                   s.name AS service_name, b.starts_at, b.ends_at, b.status, b.notes,
                   b.idempotency_key, b.created_at
              FROM bookings b
              JOIN customers c ON c.tenant_id = b.tenant_id AND c.id = b.customer_id
              JOIN services s ON s.tenant_id = b.tenant_id AND s.id = b.service_id
             WHERE b.tenant_id = ? AND b.id = ?
            """, this::mapBooking, tenantId, bookingId).stream().findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
    }

    private BookingView returnIfSameRequest(BookingView prior, CreateBookingRequest request) {
        boolean same = prior.customerId().equals(request.customerId())
            && prior.serviceId().equals(request.serviceId())
            && prior.startsAt().toInstant().equals(request.startsAt().toInstant())
            && prior.endsAt().toInstant().equals(request.endsAt().toInstant())
            && java.util.Objects.equals(prior.notes(), normalizeOptional(request.notes()));
        if (same) {
            List<String> expected = (request.resourceIds() == null ? List.<UUID>of() : request.resourceIds()).stream()
                .map(UUID::toString).distinct().sorted().toList();
            List<String> actual = jdbc.query("""
                SELECT resource_id::text FROM booking_resource_assignments
                 WHERE tenant_id = (SELECT tenant_id FROM bookings WHERE id = ?)
                   AND booking_id = ? ORDER BY resource_id::text
                """, (rs, row) -> rs.getString(1), prior.id(), prior.id());
            same = expected.equals(actual);
        }
        if (!same) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Idempotency key was already used for a different booking request");
        }
        return prior;
    }

    private BookingView mapBooking(java.sql.ResultSet rs, int row) throws java.sql.SQLException {
        return new BookingView(
            rs.getObject("id", UUID.class),
            rs.getObject("customer_id", UUID.class),
            rs.getString("customer_name"),
            rs.getObject("service_id", UUID.class),
            rs.getString("service_name"),
            rs.getObject("starts_at", OffsetDateTime.class),
            rs.getObject("ends_at", OffsetDateTime.class),
            rs.getString("status"),
            rs.getString("notes"),
            rs.getString("idempotency_key"),
            rs.getObject("created_at", OffsetDateTime.class)
        );
    }

    private static void requireWriteRole(TenantMembership tenant) {
        if (!WRITE_ROLES.contains(tenant.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Staff role is required for booking operations");
        }
    }


    private void validateTenantBusinessHours(UUID tenantId, OffsetDateTime startsAt, OffsetDateTime endsAt) {
        ZoneId tenantZone = jdbc.query("""
            SELECT timezone_id FROM tenant_timezone_settings WHERE tenant_id = ?
            """, (rs, row) -> ZoneId.of(rs.getString("timezone_id")), tenantId)
            .stream().findFirst().orElse(startsAt.getOffset());
        OffsetDateTime localStart = startsAt.atZoneSameInstant(tenantZone).toOffsetDateTime();
        OffsetDateTime localEnd = endsAt.atZoneSameInstant(tenantZone).toOffsetDateTime();
        if (!localStart.toLocalDate().equals(localEnd.minusNanos(1).toLocalDate())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Booking must fit within one tenant-local calendar day");
        }
        LocalDate date = localStart.toLocalDate();
        int weekday = date.getDayOfWeek().getValue();
        List<BusinessHours> hours = jdbc.query("""
            SELECT is_open, opens_at, closes_at
              FROM tenant_business_hours WHERE tenant_id = ? AND weekday = ?
            """, (rs, row) -> new BusinessHours(rs.getBoolean("is_open"),
                rs.getObject("opens_at", LocalTime.class), rs.getObject("closes_at", LocalTime.class)), tenantId, weekday);
        List<CalendarHoursException> exceptions = jdbc.query("""
            SELECT is_closed, opens_at, closes_at FROM tenant_calendar_exceptions
             WHERE tenant_id = ? AND exception_date = ?
            """, (rs, row) -> new CalendarHoursException(rs.getBoolean("is_closed"),
                rs.getObject("opens_at", LocalTime.class), rs.getObject("closes_at", LocalTime.class)), tenantId, date);
        boolean closed;
        LocalTime opensAt;
        LocalTime closesAt;
        if (!exceptions.isEmpty()) {
            CalendarHoursException exception = exceptions.get(0);
            closed = exception.isClosed();
            opensAt = exception.opensAt();
            closesAt = exception.closesAt();
        } else if (!hours.isEmpty()) {
            BusinessHours regular = hours.get(0);
            closed = !regular.isOpen();
            opensAt = regular.opensAt();
            closesAt = regular.closesAt();
        } else {
            return; // Backward compatibility for tenants that have not configured opening hours.
        }
        if (closed || opensAt == null || closesAt == null
                || localStart.toLocalTime().isBefore(opensAt)
                || localEnd.toLocalTime().isAfter(closesAt)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Booking is outside the tenant's configured opening hours");
        }
        // Resource-specific buffer enforcement belongs to resource assignment, not tenant-wide booking creation;
        // applying a global buffer here would incorrectly serialize appointments across independent professionals.
    }

    private record BusinessHours(boolean isOpen, LocalTime opensAt, LocalTime closesAt) {}
    private record CalendarHoursException(boolean isClosed, LocalTime opensAt, LocalTime closesAt) {}

    private static String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public enum BookingStatus { PENDING, CONFIRMED, COMPLETED, CANCELLED, NO_SHOW }



    public record UpdateBookingStatusRequest(@NotNull BookingStatus status) {}



    public record CreateBookingRequest(
        @NotNull UUID customerId,
        @NotNull UUID serviceId,
        @NotNull OffsetDateTime startsAt,
        @NotNull OffsetDateTime endsAt,
        @Size(max = 2000) String notes,
        @Size(max = 160) String idempotencyKey,
        @Size(max = 20) List<UUID> resourceIds
    ) {
        public CreateBookingRequest(UUID customerId, UUID serviceId, OffsetDateTime startsAt,
                OffsetDateTime endsAt, String notes, String idempotencyKey) {
            this(customerId, serviceId, startsAt, endsAt, notes, idempotencyKey, List.of());
        }
    }

    public record BookingView(
        UUID id, UUID customerId, String customerName, UUID serviceId, String serviceName,
        OffsetDateTime startsAt, OffsetDateTime endsAt, String status, String notes,
        String idempotencyKey, OffsetDateTime createdAt
    ) {}
}

