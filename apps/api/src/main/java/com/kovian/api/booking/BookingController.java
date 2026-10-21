package com.kovian.api.booking;

import com.kovian.api.tenant.TenantScoped;
import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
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
@TenantScoped
public class BookingController {
    private static final RowMapper<BookingView> BOOKING_ROW = (rs, row) -> new BookingView(
        rs.getObject("id", UUID.class),
        rs.getObject("customer_id", UUID.class),
        rs.getString("customer_name"),
        rs.getObject("service_id", UUID.class),
        rs.getString("service_name"),
        OffsetDateTime.ofInstant(rs.getTimestamp("starts_at").toInstant(), ZoneOffset.UTC),
        OffsetDateTime.ofInstant(rs.getTimestamp("ends_at").toInstant(), ZoneOffset.UTC),
        rs.getString("status"),
        rs.getString("notes"),
        rs.getString("idempotency_key"),
        OffsetDateTime.ofInstant(rs.getTimestamp("created_at").toInstant(), ZoneOffset.UTC),
        OffsetDateTime.ofInstant(rs.getTimestamp("updated_at").toInstant(), ZoneOffset.UTC)
    );

    private final JdbcTemplate jdbc;
    private final TenantAccessService tenantAccess;

    public BookingController(JdbcTemplate jdbc, TenantAccessService tenantAccess) {
        this.jdbc = jdbc;
        this.tenantAccess = tenantAccess;
    }

    public List<BookingView> list(JwtAuthenticationToken authentication, String tenantSlug) {
        return listFiltered(authentication, tenantSlug, null, null, null, null, 100, 0);
    }

    public List<BookingView> listFiltered(
        JwtAuthenticationToken authentication,
        String tenantSlug,
        String q,
        String status,
        OffsetDateTime from,
        OffsetDateTime to,
        int limit,
        int offset
    ) {
        TenantMembership membership = resolveMembership(authentication, tenantSlug);
        return queryBookings(
            membership,
            q,
            from == null ? null : from.toInstant().toString(),
            to == null ? null : to.toInstant().toString(),
            status,
            null,
            limit,
            offset,
            200
        );
    }

    @GetMapping
    public List<BookingView> list(
        @PathVariable String tenantSlug,
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String from,
        @RequestParam(required = false) String to,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) UUID customerId,
        @RequestParam(defaultValue = "100") int limit,
        @RequestParam(defaultValue = "0") int offset
    ) {
        TenantMembership membership = membership(tenantSlug);
        return queryBookings(membership, q, from, to, status, customerId, limit, offset, 200);
    }

    private List<BookingView> queryBookings(
        TenantMembership membership,
        String q,
        String from,
        String to,
        String status,
        UUID customerId,
        int limit,
        int offset,
        int maxLimit
    ) {
        validateQuery(from, to, status, limit, offset, maxLimit);
        OffsetDateTime fromInstant = from == null ? null : OffsetDateTime.ofInstant(Instant.parse(from), ZoneOffset.UTC);
        OffsetDateTime toInstant = to == null ? null : OffsetDateTime.ofInstant(Instant.parse(to), ZoneOffset.UTC);
        String normalizedStatus = status == null || status.isBlank() ? null : status.trim().toUpperCase(Locale.ROOT);
        String query = q == null || q.isBlank() ? null : "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
        return jdbc.query("""
            SELECT b.id, b.customer_id, c.full_name AS customer_name,
                   b.service_id, s.name AS service_name, b.starts_at, b.ends_at,
                   b.status, b.notes, b.idempotency_key, b.created_at, b.updated_at
              FROM bookings b
              JOIN customers c ON c.tenant_id = b.tenant_id AND c.id = b.customer_id
              JOIN services s ON s.tenant_id = b.tenant_id AND s.id = b.service_id
             WHERE b.tenant_id = ?
               AND (?::timestamptz IS NULL OR b.starts_at >= ?)
               AND (?::timestamptz IS NULL OR b.starts_at < ?)
               AND (?::varchar IS NULL OR b.status = ?)
               AND (?::uuid IS NULL OR b.customer_id = ?)
               AND (?::varchar IS NULL OR lower(c.full_name) LIKE ? OR lower(s.name) LIKE ?)
             ORDER BY b.starts_at, b.id
             LIMIT ? OFFSET ?
            """, BOOKING_ROW, membership.tenantId(),
            fromInstant, fromInstant, toInstant, toInstant,
            normalizedStatus, normalizedStatus, customerId, customerId,
            query, query, query, limit, offset);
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
            ), membership.tenantId(), OffsetDateTime.ofInstant(start, ZoneOffset.UTC), OffsetDateTime.ofInstant(end, ZoneOffset.UTC));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public BookingView create(@PathVariable String tenantSlug, @Valid @RequestBody CreateBookingRequest input) {
        return createInternal(membership(tenantSlug), input);
    }

    @Transactional
    public BookingView create(
        JwtAuthenticationToken authentication,
        String tenantSlug,
        CreateBookingRequest input
    ) {
        return createInternal(resolveMembership(authentication, tenantSlug), input);
    }

    private BookingView createInternal(TenantMembership membership, CreateBookingRequest input) {
        requireStaff(membership);
        TenantMembership tenant = membership;
        // PostgreSQL timestamptz stores microsecond precision. Normalize before
        // comparing idempotent retries so nanoseconds cannot turn a safe retry into 409.
        Instant startsAt = input.startsAt() == null ? null : input.startsAt().truncatedTo(ChronoUnit.MICROS);
        if (startsAt == null || !startsAt.isAfter(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Booking start must be in the future.");
        }
        if (input.idempotencyKey() == null || input.idempotencyKey().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "An idempotency key is required.");
        }
        List<UUID> resourceIds = input.resourceIds() == null ? List.of() : input.resourceIds().stream()
            .filter(Objects::nonNull).distinct()
            .sorted(Comparator.comparing(UUID::toString)).toList();
        if (input.resourceIds() != null && resourceIds.size() != input.resourceIds().size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Resource IDs must be present and unique.");
        }

        List<BookingView> replay = jdbc.query("""
            SELECT b.id, b.customer_id, c.full_name AS customer_name,
                   b.service_id, s.name AS service_name, b.starts_at, b.ends_at,
                   b.status, b.notes, b.idempotency_key, b.created_at, b.updated_at
              FROM bookings b
              JOIN customers c ON c.tenant_id = b.tenant_id AND c.id = b.customer_id
              JOIN services s ON s.tenant_id = b.tenant_id AND s.id = b.service_id
             WHERE b.tenant_id = ? AND b.idempotency_key = ?
            """, BOOKING_ROW, membership.tenantId(), input.idempotencyKey().trim());
        if (!replay.isEmpty()) {
            return returnIfSameRequest(replay.get(0), input, startsAt);
        }

        List<Integer> serviceDurations = jdbc.query("""
            SELECT duration_minutes FROM services
             WHERE tenant_id = ? AND id = ? AND active = TRUE
            """, (rs, row) -> rs.getInt(1), membership.tenantId(), input.serviceId());
        if (serviceDurations.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Active service not found in this workspace.");
        }
        Integer duration = serviceDurations.get(0);
        Instant endsAt = startsAt.plusSeconds(duration.longValue() * 60L);

        WindowRequest request = new WindowRequest(
            OffsetDateTime.ofInstant(startsAt, ZoneOffset.UTC),
            input.endsAt() == null
                ? OffsetDateTime.ofInstant(endsAt, ZoneOffset.UTC)
                : OffsetDateTime.ofInstant(input.endsAt().truncatedTo(ChronoUnit.MICROS), ZoneOffset.UTC),
            input.resourceIds()
        );
        if (!request.endsAt().isAfter(request.startsAt())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "endsAt must be after startsAt");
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
            // Serialize booking writes per tenant so concurrent requests cannot both pass
            // the overlap check when no schedulable resource row is locked.
            Boolean locked = jdbc.query(
                "SELECT 1 FROM tenants WHERE id = ? AND status = 'ACTIVE' FOR UPDATE",
                resultSet -> resultSet.next() ? Boolean.TRUE : Boolean.FALSE, membership.tenantId());
            if (!Boolean.TRUE.equals(locked)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Workspace not found.");
            }
            ZoneId capacityZone = jdbc.query("SELECT timezone_id FROM tenant_timezone_settings WHERE tenant_id = ?",
                (rs, row) -> ZoneId.of(rs.getString("timezone_id")), tenant.tenantId())
                .stream().findFirst().orElse(request.startsAt().getOffset());
            int capacityWeekday = request.startsAt().atZoneSameInstant(capacityZone).getDayOfWeek().getValue();
            List<Integer> configuredBuffers = jdbc.query("""
                SELECT buffer_minutes FROM tenant_business_hours WHERE tenant_id = ? AND weekday = ?
                """, (rs, row) -> rs.getInt("buffer_minutes"), tenant.tenantId(), capacityWeekday);
            int bufferMinutes = configuredBuffers.isEmpty() ? 0 : Math.max(0, configuredBuffers.get(0));
            Integer overlaps = jdbc.queryForObject("""
                SELECT (SELECT COUNT(*) FROM bookings
                         WHERE tenant_id = ?
                           AND status IN ('PENDING', 'CONFIRMED')
                           AND starts_at < ? AND ends_at > ?)
                     + (SELECT COUNT(*) FROM public_booking_holds
                         WHERE tenant_id = ? AND resource_id IS NULL AND status = 'HELD'
                           AND expires_at > now() AND starts_at < ? AND ends_at > ?)
                """, Integer.class,
                membership.tenantId(),
                request.endsAt().plusMinutes(bufferMinutes),
                request.startsAt().minusMinutes(bufferMinutes),
                membership.tenantId(),
                request.endsAt().plusMinutes(bufferMinutes),
                request.startsAt().minusMinutes(bufferMinutes));
            if (overlaps != null && overlaps > 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "This time overlaps another active booking in the workspace.");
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

        Boolean activeCustomer = jdbc.query("""
            SELECT status = 'ACTIVE' FROM customers
             WHERE tenant_id = ? AND id = ? FOR UPDATE
            """, rs -> rs.next() ? rs.getBoolean(1) : null, membership.tenantId(), input.customerId());
        if (!Boolean.TRUE.equals(activeCustomer)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Active customer not found in this workspace.");
        }

        Integer customerOverlaps = jdbc.queryForObject("""
            SELECT COUNT(*) FROM bookings
             WHERE tenant_id = ? AND customer_id = ?
               AND status IN ('PENDING', 'CONFIRMED')
               AND starts_at < ? AND ends_at > ?
            """, Integer.class, membership.tenantId(), input.customerId(),
            request.endsAt(), request.startsAt());
        if (customerOverlaps != null && customerOverlaps > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Customer already has an overlapping active booking");
        }

        UUID id = UUID.randomUUID();
        try {
            int inserted = jdbc.update("""
                INSERT INTO bookings (id, tenant_id, customer_id, service_id, starts_at, ends_at,
                                      status, notes, idempotency_key)
                VALUES (?, ?, ?, ?, ?, ?, 'CONFIRMED', ?, ?)
                ON CONFLICT (tenant_id, idempotency_key) DO NOTHING
                """, id, membership.tenantId(), input.customerId(), input.serviceId(),
                request.startsAt(), request.endsAt(), clean(input.notes()), input.idempotencyKey().trim());
            if (inserted == 0) {
                List<BookingView> prior = jdbc.query("""
                    SELECT b.id, b.customer_id, c.full_name AS customer_name,
                           b.service_id, s.name AS service_name, b.starts_at, b.ends_at,
                           b.status, b.notes, b.idempotency_key, b.created_at, b.updated_at
                      FROM bookings b
                      JOIN customers c ON c.tenant_id = b.tenant_id AND c.id = b.customer_id
                      JOIN services s ON s.tenant_id = b.tenant_id AND s.id = b.service_id
                     WHERE b.tenant_id = ? AND b.idempotency_key = ?
                    """, BOOKING_ROW, membership.tenantId(), input.idempotencyKey().trim());
                if (!prior.isEmpty()) return returnIfSameRequest(prior.get(0), input, startsAt);
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Booking conflicts with an existing record.");
            }
            for (UUID resourceId : resourceIds) {
                jdbc.update("""
                    INSERT INTO booking_resource_assignments (tenant_id, booking_id, resource_id)
                    VALUES (?, ?, ?)
                    """, tenant.tenantId(), id, resourceId);
            }
            if (tenant.membershipId() != null) {
                jdbc.update("""
                    INSERT INTO tenant_audit_events
                        (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
                    VALUES (?, ?, 'BOOKING_CREATED', 'BOOKING', ?, CAST(? AS jsonb))
                    """, tenant.tenantId(), tenant.membershipId(), id,
                    "{\"serviceId\":\"" + input.serviceId() + "\",\"status\":\"CONFIRMED\"}");
            }
        } catch (DataIntegrityViolationException conflict) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Booking conflicts with an existing record.");
        }
        return getOne(membership.tenantId(), id);
    }

    private BookingView returnIfSameRequest(BookingView existing, CreateBookingRequest request, Instant startsAt) {
        boolean same = existing.customerId().equals(request.customerId())
            && existing.serviceId().equals(request.serviceId())
            && existing.startsAt().toInstant().equals(startsAt)
            && (request.endsAt() == null || existing.endsAt().toInstant().equals(request.endsAt().truncatedTo(ChronoUnit.MICROS)))
            && Objects.equals(existing.notes(), clean(request.notes()));
        if (same) {
            List<String> expected = (request.resourceIds() == null ? List.<UUID>of() : request.resourceIds()).stream()
                .map(UUID::toString).distinct().sorted().toList();
            List<String> actual = jdbc.query("""
                SELECT resource_id::text FROM booking_resource_assignments
                 WHERE tenant_id = (SELECT tenant_id FROM bookings WHERE id = ?)
                   AND booking_id = ? ORDER BY resource_id::text
                """, (rs, row) -> rs.getString(1), existing.id(), existing.id());
            same = expected.equals(actual);
        }
        if (!same) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Idempotency key was already used for a different booking.");
        }
        return existing;
    }

    @PatchMapping("/{bookingId}/status")
    @Transactional
    public BookingView changeStatus(
        @PathVariable String tenantSlug,
        @PathVariable UUID bookingId,
        @Valid @RequestBody BookingStatusRequest input
    ) {
        return updateStatusInternal(membership(tenantSlug), bookingId, input.status());
    }

    @Transactional
    public BookingView updateStatus(
        JwtAuthenticationToken authentication,
        String tenantSlug,
        UUID bookingId,
        UpdateBookingStatusRequest request
    ) {
        return updateStatusInternal(resolveMembership(authentication, tenantSlug), bookingId, request.status().name());
    }

    private BookingView updateStatusInternal(TenantMembership membership, UUID bookingId, String next) {
        requireStaff(membership);
        if (!List.of("CONFIRMED", "COMPLETED", "CANCELLED", "NO_SHOW").contains(next)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported booking status.");
        }
        List<String> currentStatuses = jdbc.query("""
            SELECT status FROM bookings WHERE tenant_id = ? AND id = ? FOR UPDATE
            """, (rs, row) -> rs.getString("status"), membership.tenantId(), bookingId);
        if (currentStatuses.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found.");
        }
        String currentStatus = currentStatuses.get(0);
        if (currentStatus.equals(next)) {
            return getOne(membership.tenantId(), bookingId);
        }
        if ("CANCELLED".equals(next) && "COMPLETED".equals(currentStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Completed bookings cannot be cancelled via status update.");
        }
        int changed = jdbc.update("""
            UPDATE bookings
               SET status = ?, updated_at = now()
             WHERE tenant_id = ? AND id = ?
               AND ((status = 'PENDING' AND ? IN ('CONFIRMED', 'CANCELLED'))
                 OR (status = 'CONFIRMED' AND ? IN ('COMPLETED', 'CANCELLED', 'NO_SHOW')))
            """, next, membership.tenantId(), bookingId, next, next);
        if (changed == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This booking status transition is not allowed.");
        }
        if (membership.membershipId() != null) {
            String action = "CANCELLED".equals(next) ? "BOOKING_CANCELLED" : "BOOKING_STATUS_CHANGED";
            String metadata = "CANCELLED".equals(next)
                ? "{\"status\":\"CANCELLED\"}"
                : "{\"from\":\"" + currentStatus + "\",\"to\":\"" + next + "\"}";
            jdbc.update("""
                INSERT INTO tenant_audit_events
                    (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
                VALUES (?, ?, ?, 'BOOKING', ?, CAST(? AS jsonb))
                """, membership.tenantId(), membership.membershipId(), action, bookingId, metadata);
        }
        return getOne(membership.tenantId(), bookingId);
    }

    @PostMapping("/{bookingId}/cancel")
    @Transactional
    public BookingView cancel(@PathVariable String tenantSlug, @PathVariable UUID bookingId) {
        return cancelInternal(membership(tenantSlug), bookingId);
    }

    @Transactional
    public BookingView cancel(JwtAuthenticationToken authentication, String tenantSlug, UUID bookingId) {
        return cancelInternal(resolveMembership(authentication, tenantSlug), bookingId);
    }

    private BookingView cancelInternal(TenantMembership membership, UUID bookingId) {
        requireStaff(membership);
        int changed = jdbc.update("""
            UPDATE bookings
               SET status = 'CANCELLED', updated_at = now()
             WHERE tenant_id = ? AND id = ? AND status IN ('PENDING', 'CONFIRMED')
            """, membership.tenantId(), bookingId);
        if (changed == 1) {
            if (membership.membershipId() != null) {
                jdbc.update("""
                    INSERT INTO tenant_audit_events
                        (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
                    VALUES (?, ?, 'BOOKING_CANCELLED', 'BOOKING', ?, CAST(? AS jsonb))
                    """, membership.tenantId(), membership.membershipId(), bookingId, "{\"status\":\"CANCELLED\"}");
            }
            return getOne(membership.tenantId(), bookingId);
        }
        List<String> statuses = jdbc.query("""
            SELECT status FROM bookings WHERE tenant_id = ? AND id = ?
            """, (rs, row) -> rs.getString("status"), membership.tenantId(), bookingId);
        if (statuses.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found in this tenant");
        }
        throw new ResponseStatusException(HttpStatus.CONFLICT, "Only pending or confirmed bookings can be cancelled");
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
            return;
        }
        if (closed || opensAt == null || closesAt == null
                || localStart.toLocalTime().isBefore(opensAt)
                || localEnd.toLocalTime().isAfter(closesAt)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Booking is outside the tenant's configured opening hours");
        }
    }

    private record BusinessHours(boolean isOpen, LocalTime opensAt, LocalTime closesAt) {}
    private record CalendarHoursException(boolean isClosed, LocalTime opensAt, LocalTime closesAt) {}
    private record WindowRequest(OffsetDateTime startsAt, OffsetDateTime endsAt, List<UUID> resourceIds) {}

    private BookingView getOne(UUID tenantId, UUID id) {
        return jdbc.query("""
            SELECT b.id, b.customer_id, c.full_name AS customer_name,
                   b.service_id, s.name AS service_name, b.starts_at, b.ends_at,
                   b.status, b.notes, b.idempotency_key, b.created_at, b.updated_at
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

    private TenantMembership resolveMembership(JwtAuthenticationToken jwt, String tenantSlug) {
        if (jwt == null) {
            throw new AccessDeniedException("Validated bearer identity is required.");
        }
        return tenantAccess.resolveActiveMembership(jwt, tenantSlug);
    }

    private static void requireStaff(TenantMembership membership) {
        if (!Set.of("OWNER", "ADMIN", "MANAGER", "STAFF").contains(membership.role())) {
            throw new AccessDeniedException("This workspace role cannot modify bookings.");
        }
    }

    private static void validateQuery(String from, String to, String status, int limit, int offset, int maxLimit) {
        if (limit < 1 || limit > maxLimit || offset < 0 || offset > 10_000) {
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
        if (status != null && !List.of("PENDING", "CONFIRMED", "COMPLETED", "CANCELLED", "NO_SHOW").contains(status.trim().toUpperCase(Locale.ROOT))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid booking status.");
        }
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public enum BookingStatus { PENDING, CONFIRMED, COMPLETED, CANCELLED, NO_SHOW }

    public record UpdateBookingStatusRequest(@NotNull BookingStatus status) {}

    public record BookingView(
        UUID id, UUID customerId, String customerName, UUID serviceId,
        String serviceName, OffsetDateTime startsAt, OffsetDateTime endsAt, String status, String notes,
        String idempotencyKey, OffsetDateTime createdAt, OffsetDateTime updatedAt
    ) {}

    public record MonthlyBookingSummary(String customerId, String customerName, long scheduledCount,
        long completedCount, long absentCount, long cancelledCount, long upcomingCount) {}

    public record CreateBookingRequest(
        @NotNull UUID customerId, @NotNull UUID serviceId, @NotNull Instant startsAt,
        @NotBlank @Size(min = 16, max = 160) @jakarta.validation.constraints.Pattern(regexp = "[A-Za-z0-9_-]+") String idempotencyKey, @Size(max = 10_000) String notes,
        Instant endsAt,
        @Size(max = 20) List<UUID> resourceIds
    ) {
        public CreateBookingRequest(UUID customerId, UUID serviceId, Instant startsAt, String idempotencyKey, String notes) {
            this(customerId, serviceId, startsAt, idempotencyKey, notes, null, List.of());
        }
        public CreateBookingRequest(UUID customerId, UUID serviceId, Instant startsAt, String idempotencyKey, String notes, List<UUID> resourceIds) {
            this(customerId, serviceId, startsAt, idempotencyKey, notes, null, resourceIds);
        }
        public CreateBookingRequest(UUID customerId, UUID serviceId, OffsetDateTime startsAt, OffsetDateTime endsAt, String notes, String idempotencyKey, List<UUID> resourceIds) {
            this(customerId, serviceId, startsAt == null ? null : startsAt.toInstant(), idempotencyKey, notes, endsAt == null ? null : endsAt.toInstant(), resourceIds);
        }
        public CreateBookingRequest(UUID customerId, UUID serviceId, OffsetDateTime startsAt, OffsetDateTime endsAt, String notes, String idempotencyKey) {
            this(customerId, serviceId, startsAt, endsAt, notes, idempotencyKey, List.of());
        }
    }

    public record BookingStatusRequest(
        @NotBlank @jakarta.validation.constraints.Pattern(regexp = "CONFIRMED|COMPLETED|CANCELLED|NO_SHOW") String status
    ) {}
}
