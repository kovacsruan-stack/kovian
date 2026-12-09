package com.kovian.api.customer;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.DateTimeException;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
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
public class CustomerPortalController {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final JdbcTemplate jdbc;
    private final TenantAccessService tenantAccess;
    private final CustomerPortalRateLimiter rateLimiter;
    private final CustomerAuthService customerAuth;

    public CustomerPortalController(JdbcTemplate jdbc, TenantAccessService tenantAccess, CustomerPortalRateLimiter rateLimiter) {
        this(jdbc, tenantAccess, rateLimiter, new CustomerAuthService(jdbc, "", ""));
    }

    @org.springframework.beans.factory.annotation.Autowired
    public CustomerPortalController(JdbcTemplate jdbc, TenantAccessService tenantAccess, CustomerPortalRateLimiter rateLimiter, CustomerAuthService customerAuth) {
        this.jdbc = jdbc;
        this.tenantAccess = tenantAccess;
        this.rateLimiter = rateLimiter;
        this.customerAuth = customerAuth;
    }

    @PostMapping("/api/tenants/{tenantSlug}/customers/{customerId}/portal-invitations")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public InvitationView invite(@PathVariable String tenantSlug, @PathVariable UUID customerId) {
        TenantMembership membership = staffMembership(tenantSlug);
        JwtAuthenticationToken actor = jwtAuthentication();
        rateLimiter.enforce("portal-invite-actor", membership.tenantId() + ":" + issuer(actor) + ":" + actor.getToken().getSubject(), 20, java.time.Duration.ofHours(1));
        List<CustomerContact> customers = jdbc.query("""
            SELECT email FROM customers
             WHERE tenant_id = ? AND id = ? AND status = 'ACTIVE'
             FOR UPDATE
            """, (rs, row) -> new CustomerContact(rs.getString("email")), membership.tenantId(), customerId);
        if (customers.isEmpty() || customers.get(0).email() == null || customers.get(0).email().isBlank()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An active customer with an email address is required.");
        }
        rateLimiter.enforce("portal-invite-customer", membership.tenantId() + ":" + customerId, 3, java.time.Duration.ofHours(1));
        String email = customers.get(0).email().trim().toLowerCase(java.util.Locale.ROOT);
        Boolean alreadyLinked = jdbc.queryForObject("""
            SELECT EXISTS (SELECT 1 FROM customer_portal_identities
             WHERE tenant_id = ? AND customer_id = ? AND revoked_at IS NULL)
            """, Boolean.class, membership.tenantId(), customerId);
        if (Boolean.TRUE.equals(alreadyLinked)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This customer already has an active portal identity.");
        }

        byte[] tokenBytes = new byte[32];
        RANDOM.nextBytes(tokenBytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
        byte[] digest = sha256(token);
        Instant expiresAt = Instant.now().plusSeconds(72 * 60 * 60L);
        jdbc.update("""
            UPDATE customer_portal_invitations SET revoked_at = now()
             WHERE tenant_id = ? AND customer_id = ? AND consumed_at IS NULL AND revoked_at IS NULL
            """, membership.tenantId(), customerId);
        jdbc.update("""
            INSERT INTO customer_portal_invitations
                (tenant_id, customer_id, token_digest, email_snapshot, expires_at)
            VALUES (?, ?, ?, ?, ?)
            """, membership.tenantId(), customerId, digest, email, Timestamp.from(expiresAt));

        // Evaluate real email delivery without fabricating sent confirmations
        CustomerAuthService.DeliveryResult delivery = customerAuth.evaluateEmailDelivery(
            email,
            "Convite de Acesso ao Portal do Cliente KOVIAN",
            token
        );
        jdbc.update("""
            UPDATE customer_portal_invitations
               SET delivery_status = ?,
                   delivery_error = ?,
                   delivery_attempted_at = ?
             WHERE tenant_id = ? AND customer_id = ? AND token_digest = ?
            """, delivery.status(), delivery.error(),
            delivery.attemptedAt() != null ? Timestamp.from(delivery.attemptedAt()) : null,
            membership.tenantId(), customerId, digest);

        recordEvent(membership.tenantId(), customerId, "INVITED", jwtAuthentication());
        return new InvitationView(token, email, expiresAt.toString(), delivery.status(), delivery.error());
    }

    @GetMapping("/api/tenants/{tenantSlug}/customers/{customerId}/portal-invitation-status")
    public CustomerAuthService.CustomerInvitationStatusView invitationStatus(@PathVariable String tenantSlug, @PathVariable UUID customerId) {
        TenantMembership membership = staffMembership(tenantSlug);
        return customerAuth.getInvitationStatus(membership.tenantId(), customerId);
    }

    @PostMapping("/api/portal/link")
    @Transactional
    public LinkedCustomerView redeem(@Valid @RequestBody RedeemInvitationRequest input) {
        JwtAuthenticationToken authentication = jwtAuthentication();
        String issuer = issuer(authentication);
        String subject = authentication.getToken().getSubject();
        rateLimiter.enforce("portal-link-attempt", issuer + ":" + subject, 10, java.time.Duration.ofMinutes(15));
        String email = verifiedEmail(authentication);
        byte[] digest = sha256(input.invitationToken());
        List<InvitationRecord> invitations = jdbc.query("""
            SELECT i.tenant_id, i.customer_id, i.email_snapshot
              FROM customer_portal_invitations i
              JOIN customers c ON c.tenant_id = i.tenant_id AND c.id = i.customer_id
              JOIN tenants t ON t.id = i.tenant_id
             WHERE i.token_digest = ? AND i.consumed_at IS NULL AND i.revoked_at IS NULL
               AND i.expires_at > now() AND t.status = 'ACTIVE' AND c.status = 'ACTIVE'
               AND lower(i.email_snapshot) = ? AND lower(c.email) = ?
             FOR UPDATE OF i, c
            """, (rs, row) -> new InvitationRecord(
                rs.getObject("tenant_id", UUID.class), rs.getObject("customer_id", UUID.class),
                rs.getString("email_snapshot")), digest, email, email);
        if (invitations.size() != 1) {
            throw new ResponseStatusException(HttpStatus.GONE, "The invitation is invalid, expired, revoked, or belongs to another verified email.");
        }
        InvitationRecord invitation = invitations.get(0);
        try {
            jdbc.update("""
                INSERT INTO customer_portal_identities
                    (tenant_id, customer_id, identity_issuer, external_subject)
                VALUES (?, ?, ?, ?)
                """, invitation.tenantId(), invitation.customerId(), issuer, subject);
        } catch (DataIntegrityViolationException conflict) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A customer portal identity is already linked.");
        }
        int consumed = jdbc.update("""
            UPDATE customer_portal_invitations SET consumed_at = now()
             WHERE token_digest = ? AND consumed_at IS NULL AND revoked_at IS NULL AND expires_at > now()
            """, digest);
        if (consumed != 1) throw new ResponseStatusException(HttpStatus.GONE, "The invitation has already been used.");
        recordEvent(invitation.tenantId(), invitation.customerId(), "LINKED", authentication);
        return new LinkedCustomerView(invitation.tenantId().toString(), invitation.customerId().toString(),
            invitation.emailSnapshot());
    }

    @DeleteMapping("/api/tenants/{tenantSlug}/customers/{customerId}/portal-identity")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void revoke(@PathVariable String tenantSlug, @PathVariable UUID customerId) {
        TenantMembership membership = staffMembership(tenantSlug);
        int changed = jdbc.update("""
            UPDATE customer_portal_identities SET revoked_at = now()
             WHERE tenant_id = ? AND customer_id = ? AND revoked_at IS NULL
            """, membership.tenantId(), customerId);
        if (changed == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Active customer portal identity not found.");
        jdbc.update("""
            UPDATE customer_portal_invitations SET revoked_at = now()
             WHERE tenant_id = ? AND customer_id = ? AND consumed_at IS NULL AND revoked_at IS NULL
            """, membership.tenantId(), customerId);
        recordEvent(membership.tenantId(), customerId, "REVOKED", jwtAuthentication());
    }

    // Public Customer Portal Flow (Direct Email/Password Authentication & Activation)
    @GetMapping("/api/portal/invitations/validate")
    public CustomerAuthService.ValidatedInvitation validateInvitation(@RequestParam String token) {
        return customerAuth.validateInvitation(token);
    }

    @PostMapping("/api/portal/invitations/activate")
    public CustomerAuthService.CustomerSessionResponse activateInvitation(@Valid @RequestBody ActivateInvitationRequest req) {
        return customerAuth.activateInvitation(req.token(), req.password(), req.displayName());
    }

    @PostMapping("/api/portal/auth/login")
    public CustomerAuthService.CustomerSessionResponse login(
            @Valid @RequestBody CustomerLoginRequest req,
            HttpServletRequest request
    ) {
        String clientIp = request.getRemoteAddr();
        String userAgent = request.getHeader("User-Agent");
        return customerAuth.login(req.email(), req.password(), clientIp, userAgent);
    }

    @PostMapping("/api/portal/auth/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@RequestHeader(value = "X-Kovian-Customer-Token", required = false) String token) {
        customerAuth.logout(token);
    }

    @GetMapping("/api/portal/auth/me")
    public CustomerAuthService.CustomerSessionResponse meCustomer(@RequestHeader("X-Kovian-Customer-Token") String token) {
        CustomerAuthService.CustomerAccountView account = customerAuth.authenticateSessionToken(token);
        List<CustomerAuthService.LinkedTenantView> linked = customerAuth.listLinkedTenants(account.id());
        return new CustomerAuthService.CustomerSessionResponse(
            token,
            "",
            new CustomerAuthService.CustomerView(account.id().toString(), account.email(), account.fullName()),
            linked
        );
    }

    @PostMapping("/api/portal/auth/change-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(
            @RequestHeader("X-Kovian-Customer-Token") String token,
            @Valid @RequestBody ChangePasswordRequest req
    ) {
        CustomerAuthService.CustomerAccountView account = customerAuth.authenticateSessionToken(token);
        customerAuth.changePassword(account.id(), req.currentPassword(), req.newPassword());
    }

    @PostMapping("/api/portal/auth/forgot-password")
    public CustomerAuthService.ForgotPasswordResponse forgotPassword(@Valid @RequestBody ForgotPasswordRequest req) {
        return customerAuth.forgotPassword(req.email());
    }

    @PostMapping("/api/portal/auth/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@Valid @RequestBody ResetPasswordRequest req) {
        customerAuth.resetPassword(req.token(), req.newPassword());
    }

    public PortalProfile me(String tenantSlug) {
        return me(tenantSlug, (String) null);
    }

    // Portal data endpoints (support both X-Kovian-Customer-Token and validated OIDC JWT)
    @GetMapping("/api/portal/{tenantSlug}/me")
    public PortalProfile me(
            @PathVariable String tenantSlug,
            @RequestHeader(value = "X-Kovian-Customer-Token", required = false) String customerToken
    ) {
        String issuer;
        String subject;
        if (customerToken != null && !customerToken.isBlank()) {
            CustomerAuthService.CustomerAccountView account = customerAuth.authenticateSessionToken(customerToken);
            issuer = CustomerAuthService.ISSUER_KOVIAN_CUSTOMER;
            subject = account.id().toString();
        } else {
            JwtAuthenticationToken authentication = jwtAuthentication();
            issuer = issuer(authentication);
            subject = authentication.getToken().getSubject();
        }

        List<PortalProfile> profiles = jdbc.query("""
            SELECT t.id AS tenant_id, t.slug AS tenant_slug, c.id AS customer_id,
                   c.full_name, c.email
              FROM customer_portal_identities p
              JOIN tenants t ON t.id = p.tenant_id
              JOIN customers c ON c.tenant_id = p.tenant_id AND c.id = p.customer_id
             WHERE t.slug = ? AND t.status = 'ACTIVE' AND c.status = 'ACTIVE'
               AND p.revoked_at IS NULL AND p.identity_issuer = ? AND p.external_subject = ?
             LIMIT 2
            """, (rs, row) -> new PortalProfile(
                rs.getObject("tenant_id", UUID.class).toString(), rs.getString("tenant_slug"),
                rs.getObject("customer_id", UUID.class).toString(), rs.getString("full_name"),
                rs.getString("email")), tenantSlug, issuer, subject);
        if (profiles.size() != 1) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer portal profile not found.");
        return profiles.get(0);
    }

    @GetMapping("/api/portal/{tenantSlug}/bookings")
    public List<PortalBooking> bookings(
            @PathVariable String tenantSlug,
            @RequestHeader(value = "X-Kovian-Customer-Token", required = false) String customerToken
    ) {
        PortalProfile profile = (customerToken != null && !customerToken.isBlank())
                ? me(tenantSlug, customerToken)
                : me(tenantSlug);
        return jdbc.query("""
            SELECT b.id, s.name AS service_name, b.starts_at, b.ends_at, b.status
              FROM bookings b JOIN services s ON s.tenant_id = b.tenant_id AND s.id = b.service_id
             WHERE b.tenant_id = ? AND b.customer_id = ?
             ORDER BY b.starts_at DESC, b.id DESC LIMIT 100
            """, (rs, row) -> new PortalBooking(rs.getObject("id", UUID.class).toString(),
                rs.getString("service_name"), rs.getTimestamp("starts_at").toInstant().toString(),
                rs.getTimestamp("ends_at").toInstant().toString(), rs.getString("status")),
            UUID.fromString(profile.tenantId()), UUID.fromString(profile.customerId()));
    }

    @GetMapping("/api/portal/{tenantSlug}/attendance")
    public PortalMonthlyAttendance monthlyAttendance(
            @PathVariable String tenantSlug,
            @RequestParam(value = "month", required = false) String requestedMonth,
            @RequestHeader(value = "X-Kovian-Customer-Token", required = false) String customerToken
    ) {
        PortalProfile profile = (customerToken != null && !customerToken.isBlank())
                ? me(tenantSlug, customerToken)
                : me(tenantSlug);
        UUID tenantId = UUID.fromString(profile.tenantId());
        UUID customerId = UUID.fromString(profile.customerId());
        rateLimiter.enforce("portal-attendance", tenantId + ":" + customerId, 120, java.time.Duration.ofHours(1));

        String timezoneId = jdbc.queryForObject(
            "SELECT COALESCE((SELECT timezone FROM tenant_business_profiles WHERE tenant_id = ?), 'America/Sao_Paulo')",
            String.class, tenantId);
        ZoneId timezone;
        try {
            timezone = ZoneId.of(timezoneId == null || timezoneId.isBlank() ? "America/Sao_Paulo" : timezoneId);
        } catch (DateTimeException invalidTimezone) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Workspace timezone configuration is invalid.");
        }

        YearMonth month;
        try {
            if (requestedMonth != null && !requestedMonth.matches("^\\d{4}-(0[1-9]|1[0-2])$")) {
                throw new DateTimeException("Invalid month format");
            }
            month = requestedMonth == null ? YearMonth.now(timezone) : YearMonth.parse(requestedMonth);
        } catch (DateTimeException invalidMonth) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Month must use the YYYY-MM format.");
        }
        Instant from = month.atDay(1).atStartOfDay(timezone).toInstant();
        Instant until = month.plusMonths(1).atDay(1).atStartOfDay(timezone).toInstant();
        Timestamp fromTimestamp = Timestamp.from(from);
        Timestamp untilTimestamp = Timestamp.from(until);

        List<PortalPlanTarget> plans = jdbc.query("""
            SELECT plan_name, monthly_class_target
              FROM membership_contracts
             WHERE tenant_id = ? AND customer_id = ? AND status = 'ACTIVE'
               AND starts_on <= ? AND (ends_on IS NULL OR ends_on >= ?)
             ORDER BY starts_on DESC, created_at DESC
             LIMIT 1
            """, (rs, row) -> new PortalPlanTarget(
                rs.getString("plan_name"), rs.getObject("monthly_class_target", Integer.class)),
            tenantId, customerId, month.atEndOfMonth(), month.atDay(1));
        PortalPlanTarget plan = plans.isEmpty() ? null : plans.get(0);

        AttendanceCounts counts = jdbc.queryForObject("""
            SELECT COUNT(*) FILTER (WHERE attendance_status = 'ATTENDED')::int AS attended_count,
                   COUNT(*) FILTER (WHERE attendance_status = 'NO_SHOW')::int AS missed_count
              FROM (
                    SELECT CASE WHEN b.status = 'COMPLETED' THEN 'ATTENDED' ELSE 'NO_SHOW' END AS attendance_status
                      FROM bookings b
                     WHERE b.tenant_id = ? AND b.customer_id = ?
                       AND b.starts_at >= ? AND b.starts_at < ?
                       AND b.status IN ('COMPLETED', 'NO_SHOW')
                    UNION ALL
                    SELECT e.status AS attendance_status
                      FROM session_enrollments e
                      JOIN scheduled_sessions ss ON ss.tenant_id = e.tenant_id AND ss.id = e.session_id
                     WHERE e.tenant_id = ? AND e.customer_id = ?
                       AND ss.starts_at >= ? AND ss.starts_at < ?
                       AND e.status IN ('ATTENDED', 'NO_SHOW')
                   ) attendance
            """, (rs, row) -> new AttendanceCounts(rs.getInt("attended_count"), rs.getInt("missed_count")),
            tenantId, customerId, fromTimestamp, untilTimestamp,
            tenantId, customerId, fromTimestamp, untilTimestamp);

        List<PortalAttendanceRecord> records = jdbc.query("""
            SELECT event_id, class_name, starts_at, ends_at, event_type, attendance_status
              FROM (
                    SELECT b.id AS event_id, s.name AS class_name, b.starts_at, b.ends_at,
                           'INDIVIDUAL' AS event_type,
                           CASE WHEN b.status = 'COMPLETED' THEN 'ATTENDED' ELSE 'NO_SHOW' END AS attendance_status
                      FROM bookings b
                      JOIN services s ON s.tenant_id = b.tenant_id AND s.id = b.service_id
                     WHERE b.tenant_id = ? AND b.customer_id = ?
                       AND b.starts_at >= ? AND b.starts_at < ?
                       AND b.status IN ('COMPLETED', 'NO_SHOW')
                    UNION ALL
                    SELECT e.id AS event_id, ss.title AS class_name, ss.starts_at, ss.ends_at,
                           'GROUP' AS event_type, e.status AS attendance_status
                      FROM session_enrollments e
                      JOIN scheduled_sessions ss ON ss.tenant_id = e.tenant_id AND ss.id = e.session_id
                     WHERE e.tenant_id = ? AND e.customer_id = ?
                       AND ss.starts_at >= ? AND ss.starts_at < ?
                       AND e.status IN ('ATTENDED', 'NO_SHOW')
                   ) attendance
             ORDER BY starts_at DESC, event_id DESC
             LIMIT 500
            """, (rs, row) -> new PortalAttendanceRecord(
                rs.getObject("event_id", UUID.class).toString(),
                rs.getString("class_name"),
                rs.getTimestamp("starts_at").toInstant().toString(),
                rs.getTimestamp("ends_at").toInstant().toString(),
                rs.getString("event_type"),
                rs.getString("attendance_status")),
            tenantId, customerId, fromTimestamp, untilTimestamp,
            tenantId, customerId, fromTimestamp, untilTimestamp);

        Integer target = plan == null ? null : plan.monthlyClassTarget();
        Integer remaining = target == null ? null : Math.max(0, target - counts.attendedCount());
        return new PortalMonthlyAttendance(
            month.toString(), timezone.getId(), plan == null ? null : plan.planName(), target,
            counts.attendedCount(), counts.missedCount(), remaining,
            target != null && counts.attendedCount() >= target, records);
    }

    @GetMapping("/api/portal/{tenantSlug}/services")
    public List<PortalServiceView> services(
            @PathVariable String tenantSlug,
            @RequestHeader(value = "X-Kovian-Customer-Token", required = false) String customerToken
    ) {
        PortalProfile profile = (customerToken != null && !customerToken.isBlank())
                ? me(tenantSlug, customerToken)
                : me(tenantSlug);
        UUID tenantId = UUID.fromString(profile.tenantId());
        return jdbc.query("""
            SELECT id, name, description, duration_minutes, price, currency
              FROM services WHERE tenant_id = ? AND active = TRUE ORDER BY name, id LIMIT 100
            """, (rs, row) -> new PortalServiceView(
                rs.getObject("id", UUID.class).toString(),
                rs.getString("name"),
                rs.getString("description"),
                rs.getInt("duration_minutes"),
                rs.getBigDecimal("price"),
                rs.getString("currency").trim()), tenantId);
    }

    @PostMapping("/api/portal/{tenantSlug}/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public PortalBooking requestBooking(
            @PathVariable String tenantSlug,
            @Valid @RequestBody CustomerBookingRequest req,
            @RequestHeader(value = "X-Kovian-Customer-Token", required = false) String customerToken
    ) {
        PortalProfile profile = (customerToken != null && !customerToken.isBlank())
                ? me(tenantSlug, customerToken)
                : me(tenantSlug);
        UUID tenantId = UUID.fromString(profile.tenantId());
        UUID customerId = UUID.fromString(profile.customerId());

        String idempotencyKey = req.idempotencyKey().trim();
        Instant startsAt = req.startsAt().truncatedTo(java.time.temporal.ChronoUnit.MICROS);
        List<PortalBooking> previous = jdbc.query("""
            SELECT b.id, s.name AS service_name, b.starts_at, b.ends_at, b.status,
                   b.service_id, b.notes
              FROM bookings b
              JOIN services s ON s.tenant_id = b.tenant_id AND s.id = b.service_id
             WHERE b.tenant_id = ? AND b.customer_id = ? AND b.idempotency_key = ?
            """, (rs, row) -> new PortalBooking(
                rs.getObject("id", UUID.class).toString(), rs.getString("service_name"),
                rs.getTimestamp("starts_at").toInstant().toString(),
                rs.getTimestamp("ends_at").toInstant().toString(), rs.getString("status"),
                rs.getObject("service_id", UUID.class).toString(), rs.getString("notes")),
            tenantId, customerId, idempotencyKey);
        if (!previous.isEmpty()) {
            PortalBooking replay = previous.get(0);
            if (!replay.serviceId().equals(req.serviceId().toString())
                    || !Instant.parse(replay.startsAt()).equals(startsAt)
                    || !java.util.Objects.equals(replay.notes(), req.notes())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A chave de idempotência já foi utilizada para outra solicitação.");
            }
            return replay.withoutInternalFields();
        }

        if (startsAt.isBefore(Instant.now().plusSeconds(60))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O início do atendimento deve ser no futuro.");
        }

        List<PortalServiceView> svcs = jdbc.query("""
            SELECT id, name, description, duration_minutes, price, currency
              FROM services WHERE tenant_id = ? AND id = ? AND active = TRUE
            """, (rs, row) -> new PortalServiceView(
                rs.getObject("id", UUID.class).toString(),
                rs.getString("name"),
                rs.getString("description"),
                rs.getInt("duration_minutes"),
                rs.getBigDecimal("price"),
                rs.getString("currency").trim()), tenantId, req.serviceId());
        if (svcs.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Serviço não encontrado ou inativo.");
        }
        PortalServiceView service = svcs.get(0);
        Instant endsAt = startsAt.plus(service.durationMinutes(), java.time.temporal.ChronoUnit.MINUTES);

        // Serialize requests for the same customer so two different idempotency
        // keys cannot concurrently pass the overlap check and double-book them.
        List<UUID> activeCustomer = jdbc.query("""
            SELECT id FROM customers
             WHERE tenant_id = ? AND id = ? AND status = 'ACTIVE'
             FOR UPDATE
            """, (rs, row) -> rs.getObject(1, UUID.class), tenantId, customerId);
        if (activeCustomer.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente não encontrado ou inativo.");
        }

        Integer customerConflict = jdbc.queryForObject("""
            SELECT COUNT(*) FROM bookings
             WHERE tenant_id = ? AND customer_id = ? AND status IN ('PENDING', 'CONFIRMED')
               AND starts_at < ? AND ends_at > ?
            """, Integer.class, tenantId, customerId, Timestamp.from(endsAt), Timestamp.from(startsAt));
        if (customerConflict != null && customerConflict > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Você já possui um agendamento nesse horário.");
        }

        UUID bookingId = UUID.randomUUID();
        int inserted = jdbc.update("""
            INSERT INTO bookings (id, tenant_id, customer_id, service_id, starts_at, ends_at, status, notes, idempotency_key)
            VALUES (?, ?, ?, ?, ?, ?, 'PENDING', ?, ?)
            ON CONFLICT (tenant_id, idempotency_key) DO NOTHING
            """, bookingId, tenantId, customerId, req.serviceId(), Timestamp.from(startsAt),
            Timestamp.from(endsAt), req.notes(), idempotencyKey);
        if (inserted == 0) {
            List<PortalBooking> raced = jdbc.query("""
                SELECT b.id, s.name AS service_name, b.starts_at, b.ends_at, b.status,
                       b.service_id, b.notes
                  FROM bookings b
                  JOIN services s ON s.tenant_id = b.tenant_id AND s.id = b.service_id
                 WHERE b.tenant_id = ? AND b.customer_id = ? AND b.idempotency_key = ?
                """, (rs, row) -> new PortalBooking(
                    rs.getObject("id", UUID.class).toString(), rs.getString("service_name"),
                    rs.getTimestamp("starts_at").toInstant().toString(),
                    rs.getTimestamp("ends_at").toInstant().toString(), rs.getString("status"),
                    rs.getObject("service_id", UUID.class).toString(), rs.getString("notes")),
                tenantId, customerId, idempotencyKey);
            if (raced.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Não foi possível confirmar a solicitação. Tente novamente.");
            }
            PortalBooking replay = raced.get(0);
            if (!replay.serviceId().equals(req.serviceId().toString())
                    || !Instant.parse(replay.startsAt()).equals(req.startsAt())
                    || !java.util.Objects.equals(replay.notes(), req.notes())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A chave de idempotência já foi utilizada para outra solicitação.");
            }
            return replay.withoutInternalFields();
        }

        return new PortalBooking(
            bookingId.toString(),
            service.name(),
            startsAt.toString(),
            endsAt.toString(),
            "PENDING"
        );
    }

    @GetMapping("/api/portal/{tenantSlug}/payments")
    public List<PortalPaymentCharge> payments(
            @PathVariable String tenantSlug,
            @RequestHeader(value = "X-Kovian-Customer-Token", required = false) String customerToken
    ) {
        PortalProfile profile = (customerToken != null && !customerToken.isBlank())
                ? me(tenantSlug, customerToken)
                : me(tenantSlug);
        UUID tenantId = UUID.fromString(profile.tenantId());
        UUID customerId = UUID.fromString(profile.customerId());
        rateLimiter.enforce("portal-payments", tenantId + ":" + customerId, 120, java.time.Duration.ofHours(1));
        return jdbc.query("""
            SELECT id, provider_code, amount_minor, currency, status, description,
                   due_at, paid_at, created_at
              FROM customer_payment_charges
             WHERE tenant_id = ? AND customer_id = ?
             ORDER BY created_at DESC, id DESC
             LIMIT 100
            """, (rs, row) -> new PortalPaymentCharge(
                rs.getObject("id", UUID.class).toString(),
                rs.getString("provider_code"),
                rs.getLong("amount_minor"),
                rs.getString("currency").trim(),
                rs.getString("status"),
                rs.getString("description"),
                rs.getTimestamp("due_at") == null ? null : rs.getTimestamp("due_at").toInstant().toString(),
                rs.getTimestamp("paid_at") == null ? null : rs.getTimestamp("paid_at").toInstant().toString(),
                rs.getTimestamp("created_at").toInstant().toString()),
            tenantId, customerId);
    }

    @GetMapping("/api/portal/{tenantSlug}/makeup-credits")
    public PortalCreditLedger makeupCredits(
            @PathVariable String tenantSlug,
            @RequestHeader(value = "X-Kovian-Customer-Token", required = false) String customerToken
    ) {
        PortalProfile profile = (customerToken != null && !customerToken.isBlank())
                ? me(tenantSlug, customerToken)
                : me(tenantSlug);
        UUID tenantId = UUID.fromString(profile.tenantId());
        UUID customerId = UUID.fromString(profile.customerId());
        Long balance = jdbc.queryForObject("""
            SELECT COALESCE(SUM(direction::bigint * quantity), 0)::bigint
              FROM customer_makeup_credit_entries WHERE tenant_id = ? AND customer_id = ?
            """, Long.class, tenantId, customerId);
        List<PortalCreditEntry> entries = jdbc.query("""
            SELECT id, entry_type, direction, quantity, reason, created_at
              FROM customer_makeup_credit_entries WHERE tenant_id = ? AND customer_id = ?
             ORDER BY created_at DESC, id DESC LIMIT 100
            """, (rs, row) -> new PortalCreditEntry(rs.getObject("id", UUID.class).toString(),
                rs.getString("entry_type"), rs.getInt("direction"), rs.getInt("quantity"),
                rs.getString("reason"), rs.getTimestamp("created_at").toInstant().toString()),
            tenantId, customerId);
        return new PortalCreditLedger(balance == null ? 0 : balance, entries);
    }

    private void recordEvent(UUID tenantId, UUID customerId, String eventType, JwtAuthenticationToken actor) {
        jdbc.update("""
            INSERT INTO customer_portal_identity_events
                (tenant_id, customer_id, event_type, actor_issuer, actor_subject)
            VALUES (?, ?, ?, ?, ?)
            """, tenantId, customerId, eventType, issuer(actor), actor.getToken().getSubject());
    }

    private TenantMembership staffMembership(String tenantSlug) {
        TenantMembership membership = tenantAccess.resolveActiveMembership(jwtAuthentication(), tenantSlug);
        if (!List.of("OWNER", "ADMIN", "MANAGER", "STAFF").contains(membership.role())) {
            throw new AccessDeniedException("This workspace role cannot invite a customer portal identity.");
        }
        return membership;
    }

    private static JwtAuthenticationToken jwtAuthentication() {
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken jwt) return jwt;
        throw new AccessDeniedException("Validated bearer identity is required.");
    }

    private static String issuer(JwtAuthenticationToken authentication) {
        if (authentication.getToken().getIssuer() == null || authentication.getToken().getSubject() == null
                || authentication.getToken().getSubject().isBlank()) {
            throw new AccessDeniedException("A validated OIDC issuer and subject are required.");
        }
        return authentication.getToken().getIssuer().toString();
    }

    private static String verifiedEmail(JwtAuthenticationToken authentication) {
        Object verified = authentication.getToken().getClaims().get("email_verified");
        String email = authentication.getToken().getClaimAsString("email");
        if (!Boolean.TRUE.equals(verified) || email == null || email.isBlank() || email.length() > 320) {
            throw new AccessDeniedException("A verified email claim from the configured OIDC issuer is required.");
        }
        return email.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private static byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable.", impossible);
        }
    }

    public record InvitationView(String invitationToken, String email, String expiresAt, String deliveryStatus, String deliveryError) {
        public InvitationView(String invitationToken, String email, String expiresAt) {
            this(invitationToken, email, expiresAt, "PENDING", null);
        }
    }
    public record RedeemInvitationRequest(
        @NotBlank @Size(min = 32, max = 128)
        @Pattern(regexp = "^[A-Za-z0-9_-]+$") String invitationToken) {}
    public record ActivateInvitationRequest(
        @NotBlank @Size(min = 32, max = 128) String token,
        @NotBlank @Size(min = 8, max = 128) String password,
        String displayName) {}
    public record CustomerLoginRequest(
        @NotBlank @Email String email,
        @NotBlank String password) {}
    public record ChangePasswordRequest(
        @NotBlank String currentPassword,
        @NotBlank @Size(min = 8, max = 128) String newPassword) {}
    public record ForgotPasswordRequest(
        @NotBlank @Email String email) {}
    public record ResetPasswordRequest(
        @NotBlank @Size(min = 32, max = 128) String token,
        @NotBlank @Size(min = 8, max = 128) String newPassword) {}
    public record LinkedCustomerView(String tenantId, String customerId, String email) {}
    public record PortalProfile(String tenantId, String tenantSlug, String customerId, String fullName, String email) {}
    public record PortalBooking(String id, String serviceName, String startsAt, String endsAt, String status,
        String serviceId, String notes) {
        public PortalBooking(String id, String serviceName, String startsAt, String endsAt, String status) {
            this(id, serviceName, startsAt, endsAt, status, null, null);
        }
        private PortalBooking withoutInternalFields() {
            return new PortalBooking(id, serviceName, startsAt, endsAt, status);
        }
    }
    public record PortalAttendanceRecord(String id, String className, String startsAt, String endsAt, String type, String status) {}
    public record PortalMonthlyAttendance(String month, String timezone, String planName, Integer monthlyClassTarget,
        int attendedCount, int missedCount, Integer remainingCount, boolean goalReached,
        List<PortalAttendanceRecord> records) {}
    private record PortalPlanTarget(String planName, Integer monthlyClassTarget) {}
    private record AttendanceCounts(int attendedCount, int missedCount) {}
    public record PortalCreditEntry(String id, String type, int direction, int quantity, String reason, String createdAt) {}
    public record CustomerBookingRequest(
        @NotNull UUID serviceId,
        @NotNull Instant startsAt,
        @Size(max = 1000) String notes,
        @NotBlank @Size(min = 16, max = 160)
        @Pattern(regexp = "[A-Za-z0-9._:-]{16,160}") String idempotencyKey) {}
    public record PortalServiceView(String id, String name, String description, int durationMinutes, java.math.BigDecimal price, String currency) {}
    public record PortalCreditLedger(long balance, List<PortalCreditEntry> entries) {}
    public record PortalPaymentCharge(String id, String providerCode, long amountMinor, String currency, String status, String description, String dueAt, String paidAt, String createdAt) {}
    private record CustomerContact(String email) {}
    private record InvitationRecord(UUID tenantId, UUID customerId, String emailSnapshot) {}
}
