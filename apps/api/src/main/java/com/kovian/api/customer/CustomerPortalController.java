package com.kovian.api.customer;

import com.kovian.api.tenant.TenantAccessService;
import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.sql.Timestamp;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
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

    public CustomerPortalController(JdbcTemplate jdbc, TenantAccessService tenantAccess) {
        this.jdbc = jdbc;
        this.tenantAccess = tenantAccess;
    }

    @PostMapping("/api/tenants/{tenantSlug}/customers/{customerId}/portal-invitations")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public InvitationView invite(@PathVariable String tenantSlug, @PathVariable UUID customerId) {
        TenantMembership membership = staffMembership(tenantSlug);
        JwtAuthenticationToken actor = jwtAuthentication();
        enforceRateLimit("portal-invite-actor", membership.tenantId() + ":" + issuer(actor) + ":" + actor.getToken().getSubject(), 20, Duration.ofHours(1));
        List<CustomerContact> customers = jdbc.query("""
            SELECT email FROM customers
             WHERE tenant_id = ? AND id = ? AND status = 'ACTIVE'
             FOR UPDATE
            """, (rs, row) -> new CustomerContact(rs.getString("email")), membership.tenantId(), customerId);
        if (customers.isEmpty() || customers.get(0).email() == null || customers.get(0).email().isBlank()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An active customer with an email address is required.");
        }
        enforceRateLimit("portal-invite-customer", membership.tenantId() + ":" + customerId, 3, Duration.ofHours(1));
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
        recordEvent(membership.tenantId(), customerId, "INVITED", jwtAuthentication());
        return new InvitationView(token, email, expiresAt.toString());
    }

    @PostMapping("/api/portal/link")
    @Transactional
    public LinkedCustomerView redeem(@Valid @RequestBody RedeemInvitationRequest input) {
        JwtAuthenticationToken authentication = jwtAuthentication();
        String issuer = issuer(authentication);
        String subject = authentication.getToken().getSubject();
        enforceRateLimit("portal-link-attempt", issuer + ":" + subject, 10, Duration.ofMinutes(15));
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
        // Revoke any outstanding links in the same transaction as identity access removal.
        // This is defensive against legacy or inconsistent invitation state.
        jdbc.update("""
            UPDATE customer_portal_invitations SET revoked_at = now()
             WHERE tenant_id = ? AND customer_id = ? AND consumed_at IS NULL AND revoked_at IS NULL
            """, membership.tenantId(), customerId);
        recordEvent(membership.tenantId(), customerId, "REVOKED", jwtAuthentication());
    }

    @GetMapping("/api/portal/{tenantSlug}/me")
    public PortalProfile me(@PathVariable String tenantSlug) {
        JwtAuthenticationToken authentication = jwtAuthentication();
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
                rs.getString("email")), tenantSlug, issuer(authentication), authentication.getToken().getSubject());
        if (profiles.size() != 1) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer portal profile not found.");
        return profiles.get(0);
    }

    @GetMapping("/api/portal/{tenantSlug}/bookings")
    public List<PortalBooking> bookings(@PathVariable String tenantSlug) {
        PortalProfile profile = me(tenantSlug);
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

    @GetMapping("/api/portal/{tenantSlug}/makeup-credits")
    public PortalCreditLedger makeupCredits(@PathVariable String tenantSlug) {
        PortalProfile profile = me(tenantSlug);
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

    private void enforceRateLimit(String action, String identity, int maximum, Duration window) {
        Instant now = Instant.now();
        long windowSeconds = window.getSeconds();
        Instant windowStart = Instant.ofEpochSecond((now.getEpochSecond() / windowSeconds) * windowSeconds);
        byte[] bucketKey = sha256(action + "\n" + identity);
        List<Integer> accepted = jdbc.query("""
            INSERT INTO customer_portal_rate_limits
                (action, bucket_key, window_started_at, request_count)
            VALUES (?, ?, ?, 1)
            ON CONFLICT (action, bucket_key) DO UPDATE SET
                window_started_at = CASE
                    WHEN customer_portal_rate_limits.window_started_at < EXCLUDED.window_started_at
                    THEN EXCLUDED.window_started_at
                    ELSE customer_portal_rate_limits.window_started_at
                END,
                request_count = CASE
                    WHEN customer_portal_rate_limits.window_started_at < EXCLUDED.window_started_at
                    THEN 1
                    ELSE customer_portal_rate_limits.request_count + 1
                END
            WHERE customer_portal_rate_limits.window_started_at < EXCLUDED.window_started_at
               OR customer_portal_rate_limits.request_count < ?
            RETURNING request_count
            """, (rs, row) -> rs.getInt("request_count"), action, bucketKey, Timestamp.from(windowStart), maximum);
        if (accepted.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                "Too many customer portal attempts. Please wait before trying again.");
        }
    }

    private static byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (java.security.NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable.", impossible);
        }
    }

    public record InvitationView(String invitationToken, String email, String expiresAt) {}
    public record RedeemInvitationRequest(
        @NotBlank @Size(min = 32, max = 128)
        @Pattern(regexp = "^[A-Za-z0-9_-]+$") String invitationToken) {}
    public record LinkedCustomerView(String tenantId, String customerId, String email) {}
    public record PortalProfile(String tenantId, String tenantSlug, String customerId, String fullName, String email) {}
    public record PortalBooking(String id, String serviceName, String startsAt, String endsAt, String status) {}
    public record PortalCreditEntry(String id, String type, int direction, int quantity, String reason, String createdAt) {}
    public record PortalCreditLedger(long balance, List<PortalCreditEntry> entries) {}
    private record CustomerContact(String email) {}
    private record InvitationRecord(UUID tenantId, UUID customerId, String emailSnapshot) {}
}
