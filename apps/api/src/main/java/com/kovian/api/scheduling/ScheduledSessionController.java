package com.kovian.api.scheduling;

import com.kovian.api.tenant.TenantScoped;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.List;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/tenants/{tenantSlug}/sessions")
@TenantScoped
public class ScheduledSessionController {
    private final JdbcTemplate jdbc;
    private final TenantAccessService tenantAccess;

    public ScheduledSessionController(JdbcTemplate jdbc, TenantAccessService tenantAccess) {
        this.jdbc = jdbc;
        this.tenantAccess = tenantAccess;
    }

    public List<SessionView> list(JwtAuthenticationToken authentication, String tenantSlug) {
        return listFiltered(authentication, tenantSlug, null, null, null, null, 100, 0);
    }

    @GetMapping
    public List<SessionView> listFiltered(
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
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "limit must be 1..200 and offset must be non-negative");
        }
        if (from != null && to != null && !to.isAfter(from)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "to must be after from");
        }
        String normalizedStatus = status == null || status.isBlank()
            ? null : status.trim().toUpperCase(java.util.Locale.ROOT);
        if (normalizedStatus != null
                && !Set.of("SCHEDULED", "CANCELLED", "COMPLETED").contains(normalizedStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported session status filter");
        }
        String query = q == null || q.isBlank() ? null : q.trim().toLowerCase(java.util.Locale.ROOT);
        String pattern = query == null ? null : "%" + query + "%";
        return jdbc.query("""
            SELECT s.id, s.service_id, s.title, s.starts_at, s.ends_at, s.capacity, s.status,
                   COUNT(e.id) FILTER (WHERE e.status IN ('BOOKED', 'ATTENDED')) AS enrolled_count,
                   COUNT(e.id) FILTER (WHERE e.status = 'WAITLISTED') AS waitlist_count
              FROM scheduled_sessions s
              JOIN services svc ON svc.tenant_id = s.tenant_id AND svc.id = s.service_id
              LEFT JOIN session_enrollments e
                ON e.tenant_id = s.tenant_id AND e.session_id = s.id
             WHERE s.tenant_id = ?
               AND (CAST(? AS varchar) IS NULL OR s.status = CAST(? AS varchar))
               AND (CAST(? AS timestamptz) IS NULL OR s.starts_at >= CAST(? AS timestamptz))
               AND (CAST(? AS timestamptz) IS NULL OR s.starts_at < CAST(? AS timestamptz))
               AND (CAST(? AS varchar) IS NULL OR lower(s.title) LIKE CAST(? AS varchar)
                    OR lower(svc.name) LIKE CAST(? AS varchar))
             GROUP BY s.id, svc.name
             ORDER BY s.starts_at, s.id
             LIMIT ? OFFSET ?
            """, (rs, row) -> new SessionView(
                rs.getObject("id", UUID.class),
                rs.getObject("service_id", UUID.class),
                rs.getString("title"),
                rs.getObject("starts_at", OffsetDateTime.class),
                rs.getObject("ends_at", OffsetDateTime.class),
                rs.getInt("capacity"),
                rs.getString("status"),
                rs.getInt("enrolled_count"),
                rs.getInt("waitlist_count")
            ), tenant.tenantId(), normalizedStatus, normalizedStatus, from, from, to, to,
            query, pattern, pattern, limit, offset);
    }

    @GetMapping("/{sessionId}/enrollments")
    public List<EnrollmentRosterView> listEnrollments(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @PathVariable UUID sessionId) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        List<UUID> sessionExists = jdbc.query(
            "SELECT id FROM scheduled_sessions WHERE tenant_id = ? AND id = ?",
            (rs, row) -> rs.getObject("id", UUID.class), tenant.tenantId(), sessionId);
        if (sessionExists.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Session not found");
        }
        return jdbc.query("""
            SELECT e.id, e.session_id, e.customer_id, c.full_name AS customer_name,
                   e.status, e.checked_in_at, e.created_at
              FROM session_enrollments e
              JOIN customers c ON c.tenant_id = e.tenant_id AND c.id = e.customer_id
             WHERE e.tenant_id = ? AND e.session_id = ? AND e.status <> 'CANCELLED'
             ORDER BY CASE e.status WHEN 'BOOKED' THEN 0 WHEN 'ATTENDED' THEN 1
                                    WHEN 'WAITLISTED' THEN 2 ELSE 3 END,
                      e.created_at, e.id
            """, (rs, row) -> new EnrollmentRosterView(
                rs.getObject("id", UUID.class),
                rs.getObject("session_id", UUID.class),
                rs.getObject("customer_id", UUID.class),
                rs.getString("customer_name"),
                rs.getString("status"),
                rs.getObject("checked_in_at", OffsetDateTime.class),
                rs.getObject("created_at", OffsetDateTime.class)
            ), tenant.tenantId(), sessionId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public SessionView create(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @Valid @RequestBody CreateSessionRequest request) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireSchedulingRole(tenant);
        if (!request.endsAt().isAfter(request.startsAt())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "endsAt must be after startsAt");
        }
        Integer activeServiceCount = jdbc.queryForObject("""
            SELECT COUNT(*) FROM services WHERE tenant_id = ? AND id = ? AND active = TRUE
            """, Integer.class, tenant.tenantId(), request.serviceId());
        if (activeServiceCount == null || activeServiceCount != 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "An active service from this tenant is required");
        }
        if (request.staffMembershipId() != null) {
            Integer activeStaffCount = jdbc.queryForObject("""
                SELECT COUNT(*) FROM tenant_memberships
                 WHERE tenant_id = ? AND id = ? AND status = 'ACTIVE'
                   AND role IN ('OWNER', 'ADMIN', 'MANAGER', 'STAFF')
                """, Integer.class, tenant.tenantId(), request.staffMembershipId());
            if (activeStaffCount == null || activeStaffCount != 1) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Assigned staff member must be active in this tenant");
            }
        }
        UUID id = UUID.randomUUID();
        try {
            jdbc.update("""
                INSERT INTO scheduled_sessions
                    (id, tenant_id, service_id, staff_membership_id, title, starts_at, ends_at, capacity, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'SCHEDULED')
                """, id, tenant.tenantId(), request.serviceId(), request.staffMembershipId(),
                request.title().trim(), request.startsAt(), request.endsAt(), request.capacity());
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Service or staff member must belong to the selected tenant", ex);
        }
        jdbc.update("""
            INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, 'SESSION_CREATED', 'SCHEDULED_SESSION', ?, '{}'::jsonb)
            """, tenant.tenantId(), tenant.membershipId(), id);
        return new SessionView(id, request.serviceId(), request.title().trim(), request.startsAt(),
            request.endsAt(), request.capacity(), "SCHEDULED", 0, 0);
    }

    @PostMapping("/{sessionId}/enrollments")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public EnrollmentView enroll(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @PathVariable UUID sessionId,
            @Valid @RequestBody EnrollmentRequest request) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireSchedulingRole(tenant);
        List<SessionCapacity> sessions = jdbc.query("""
            SELECT capacity, status FROM scheduled_sessions
             WHERE tenant_id = ? AND id = ? FOR UPDATE
            """, (rs, row) -> new SessionCapacity(rs.getInt("capacity"), rs.getString("status")),
            tenant.tenantId(), sessionId);
        if (sessions.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Session not found");
        SessionCapacity session = sessions.get(0);
        if (!"SCHEDULED".equals(session.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Session is not open for enrollment");
        }

        List<String> customerStatuses = jdbc.query("""
            SELECT status FROM customers WHERE tenant_id = ? AND id = ?
            """, (rs, row) -> rs.getString("status"), tenant.tenantId(), request.customerId());
        if (customerStatuses.isEmpty() || "ARCHIVED".equals(customerStatuses.get(0))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found in this tenant");
        }
        if ("INACTIVE".equals(customerStatuses.get(0))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Inactive customers cannot enroll in a session");
        }
        Integer existing = jdbc.queryForObject("""
            SELECT COUNT(*) FROM session_enrollments
             WHERE tenant_id = ? AND session_id = ? AND customer_id = ? AND status <> 'CANCELLED'
            """, Integer.class, tenant.tenantId(), sessionId, request.customerId());
        if (existing != null && existing > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Customer already enrolled or waitlisted");
        }
        Integer enrolled = jdbc.queryForObject("""
            SELECT COUNT(*) FROM session_enrollments
             WHERE tenant_id = ? AND session_id = ? AND status IN ('BOOKED', 'ATTENDED')
            """, Integer.class, tenant.tenantId(), sessionId);
        String status = enrolled != null && enrolled >= session.capacity() ? "WAITLISTED" : "BOOKED";
        UUID id = UUID.randomUUID();
        jdbc.update("""
            INSERT INTO session_enrollments (id, tenant_id, session_id, customer_id, status)
            VALUES (?, ?, ?, ?, ?)
            """, id, tenant.tenantId(), sessionId, request.customerId(), status);
        jdbc.update("""
            INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, 'SESSION_ENROLLMENT_CREATED', 'SESSION_ENROLLMENT', ?, CAST(? AS jsonb))
            """, tenant.tenantId(), tenant.membershipId(), id, "{\"status\":\"" + status + "\"}");
        return new EnrollmentView(id, sessionId, request.customerId(), status, null);
    }

    @DeleteMapping("/{sessionId}/enrollments/{enrollmentId}")
    @Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelEnrollment(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @PathVariable UUID sessionId,
            @PathVariable UUID enrollmentId) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireSchedulingRole(tenant);
        List<SessionCapacity> sessions = jdbc.query(
            "SELECT capacity, status FROM scheduled_sessions WHERE tenant_id = ? AND id = ? FOR UPDATE",
            (rs, row) -> new SessionCapacity(rs.getInt("capacity"), rs.getString("status")),
            tenant.tenantId(), sessionId);
        if (sessions.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Session not found");
        List<String> previousStatuses = jdbc.query(
            "SELECT status FROM session_enrollments WHERE tenant_id = ? AND session_id = ? AND id = ? FOR UPDATE",
            (rs, row) -> rs.getString("status"), tenant.tenantId(), sessionId, enrollmentId);
        if (previousStatuses.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Enrollment not found");
        String previous = previousStatuses.get(0);
        if (!"BOOKED".equals(previous) && !"WAITLISTED".equals(previous)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only booked or waitlisted enrollments can be cancelled");
        }
        jdbc.update("UPDATE session_enrollments SET status = 'CANCELLED', updated_at = now() WHERE tenant_id = ? AND session_id = ? AND id = ?",
            tenant.tenantId(), sessionId, enrollmentId);
        jdbc.update("""
            INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, 'SESSION_ENROLLMENT_CANCELLED', 'SESSION_ENROLLMENT', ?, '{}'::jsonb)
            """, tenant.tenantId(), tenant.membershipId(), enrollmentId);
        if ("BOOKED".equals(previous)) {
            List<UUID> waiting = jdbc.query(
                """
                SELECT id FROM session_enrollments
                 WHERE tenant_id = ? AND session_id = ? AND status = 'WAITLISTED'
                 ORDER BY created_at, id LIMIT 1 FOR UPDATE
                """,
                (rs, row) -> rs.getObject("id", UUID.class), tenant.tenantId(), sessionId);
            if (!waiting.isEmpty()) {
                int promoted = jdbc.update("UPDATE session_enrollments SET status = 'BOOKED', updated_at = now() WHERE tenant_id = ? AND id = ? AND status = 'WAITLISTED'",
                    tenant.tenantId(), waiting.get(0));
                if (promoted == 1) {
                    jdbc.update("""
                        INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
                        VALUES (?, ?, 'SESSION_WAITLIST_PROMOTED', 'SESSION_ENROLLMENT', ?, '{}'::jsonb)
                        """, tenant.tenantId(), tenant.membershipId(), waiting.get(0));
                }
            }
        }
    }

    @PostMapping("/{sessionId}/enrollments/{enrollmentId}/check-in")
    @Transactional
    public EnrollmentView checkIn(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @PathVariable UUID sessionId,
            @PathVariable UUID enrollmentId) {
        TenantMembership tenant = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireSchedulingRole(tenant);
        int changed = jdbc.update("""
            UPDATE session_enrollments
               SET status = 'ATTENDED', checked_in_at = now(), updated_at = now()
             WHERE tenant_id = ? AND session_id = ? AND id = ? AND status = 'BOOKED'
            """, tenant.tenantId(), sessionId, enrollmentId);
        if (changed != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Enrollment must be booked and belong to this tenant/session before check-in");
        }
        jdbc.update("""
            INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, 'SESSION_CHECK_IN', 'SESSION_ENROLLMENT', ?, '{}'::jsonb)
            """, tenant.tenantId(), tenant.membershipId(), enrollmentId);
        return jdbc.queryForObject("""
            SELECT id, session_id, customer_id, status, checked_in_at
              FROM session_enrollments
             WHERE tenant_id = ? AND session_id = ? AND id = ?
            """, (rs, row) -> new EnrollmentView(
                rs.getObject("id", UUID.class),
                rs.getObject("session_id", UUID.class),
                rs.getObject("customer_id", UUID.class),
                rs.getString("status"),
                rs.getObject("checked_in_at", OffsetDateTime.class)
            ), tenant.tenantId(), sessionId, enrollmentId);
    }

    private static void requireSchedulingRole(TenantMembership tenant) {
        if (!Set.of("OWNER", "ADMIN", "MANAGER", "STAFF").contains(tenant.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Staff role is required for scheduling operations");
        }
    }

    private record SessionCapacity(int capacity, String status) {}

    public record CreateSessionRequest(
        @NotNull UUID serviceId,
        UUID staffMembershipId,
        @NotBlank @Size(max = 180) String title,
        @NotNull OffsetDateTime startsAt,
        @NotNull OffsetDateTime endsAt,
        @Min(1) @Max(10000) int capacity
    ) {}

    public record EnrollmentRequest(@NotNull UUID customerId) {}

    public record SessionView(
        UUID id, UUID serviceId, String title, OffsetDateTime startsAt, OffsetDateTime endsAt,
        int capacity, String status, int enrolledCount, int waitlistCount
    ) {}

    public record EnrollmentView(
        UUID id, UUID sessionId, UUID customerId, String status, OffsetDateTime checkedInAt
    ) {}

    public record EnrollmentRosterView(
        UUID id, UUID sessionId, UUID customerId, String customerName, String status,
        OffsetDateTime checkedInAt, OffsetDateTime createdAt
    ) {}
}
