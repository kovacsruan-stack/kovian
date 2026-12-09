package com.kovian.api.tenant;

import com.kovian.api.tenant.TenantAccessService.TenantMembership;
import com.kovian.api.billing.SaasPlanEntitlements;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Tenant invitations bind a verified OIDC identity to a tenant membership.
 * Invitation tokens are returned once, stored only as SHA-256 hashes, and are
 * never treated as a substitute for a validated, email-verified access token.
 */
@RestController
@Validated
public class TenantTeamInvitationController {
    private static final Set<String> INVITERS = Set.of("OWNER", "ADMIN");
    private static final Set<String> INVITABLE_ROLES = Set.of("MANAGER", "STAFF", "VIEWER");
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int INVITATION_DAYS = 7;

    private final JdbcTemplate jdbc;
    private final TenantAccessService tenantAccess;
    private final SaasPlanEntitlements planEntitlements;

    public TenantTeamInvitationController(JdbcTemplate jdbc, TenantAccessService tenantAccess) {
        this.jdbc = jdbc;
        this.tenantAccess = tenantAccess;
        this.planEntitlements = new SaasPlanEntitlements(jdbc);
    }

    /** Backwards-compatible direct-call entry point used by controller unit tests. */
    public InvitationCreatedView create(JwtAuthenticationToken authentication, String tenantSlug,
            CreateInvitationRequest input) {
        return create(authentication, tenantSlug, input, null);
    }

    @PostMapping("/api/tenants/{tenantSlug}/team/invitations")
    @TenantScoped
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public InvitationCreatedView create(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @Valid @RequestBody CreateInvitationRequest input,
            HttpServletResponse response) {
        if (response != null) {
            response.setHeader("Cache-Control", "no-store");
            response.setHeader("Pragma", "no-cache");
        }
        TenantMembership actor = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireInviter(actor);
        String email = normalizeEmail(input.email());
        String role = input.role().trim().toUpperCase(Locale.ROOT);
        if (!INVITABLE_ROLES.contains(role)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Only MANAGER, STAFF and VIEWER can be assigned through an invitation");
        }

        jdbc.query("SELECT id FROM tenants WHERE id = ? FOR UPDATE",
            (rs, row) -> rs.getObject(1), actor.tenantId());
        jdbc.update("""
            UPDATE tenant_team_invitations SET status = 'EXPIRED', updated_at = now()
             WHERE tenant_id = ? AND status = 'PENDING' AND expires_at <= now()
            """, actor.tenantId());

        Integer existingMembership = jdbc.queryForObject("""
            SELECT COUNT(*) FROM tenant_memberships m
              JOIN users u ON u.id = m.user_id
             WHERE m.tenant_id = ? AND lower(u.email) = ?
               AND m.status IN ('ACTIVE', 'INVITED')
            """, Integer.class, actor.tenantId(), email);
        if (existingMembership != null && existingMembership > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "This email already has an active or invited membership in this tenant");
        }
        Integer pending = jdbc.queryForObject("""
            SELECT COUNT(*) FROM tenant_team_invitations
             WHERE tenant_id = ? AND lower(email) = ? AND status = 'PENDING'
            """, Integer.class, actor.tenantId(), email);
        if (pending != null && pending > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "A pending invitation already exists for this email");
        }

        planEntitlements.requireSeatAvailableForInvitation(actor.tenantId());
        String token = randomToken();
        UUID invitationId = UUID.randomUUID();
        OffsetDateTime expiresAt = OffsetDateTime.now(ZoneOffset.UTC).plusDays(INVITATION_DAYS);
        jdbc.update("""
            INSERT INTO tenant_team_invitations
                (id, tenant_id, email, role, token_hash, expires_at, created_by_membership_id)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """, invitationId, actor.tenantId(), email, role, sha256(token), expiresAt, actor.membershipId());
        jdbc.update("""
            INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, 'TEAM_INVITATION_CREATED', 'TEAM_INVITATION', ?, CAST(? AS jsonb))
            """, actor.tenantId(), actor.membershipId(), invitationId, "{\"role\":\"" + role + "\"}");
        // The caller must deliver this token through a trusted channel. It is never stored or returned again.
        return new InvitationCreatedView(invitationId, email, role, expiresAt, token);
    }

    @GetMapping("/api/tenants/{tenantSlug}/team/invitations")
    @TenantScoped
    @Transactional
    public List<InvitationView> list(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug) {
        TenantMembership actor = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireInviter(actor);
        jdbc.update("""
            UPDATE tenant_team_invitations SET status = 'EXPIRED', updated_at = now()
             WHERE tenant_id = ? AND status = 'PENDING' AND expires_at <= now()
            """, actor.tenantId());
        return jdbc.query("""
            SELECT id, email, role, status, expires_at, created_at
              FROM tenant_team_invitations
             WHERE tenant_id = ? AND status IN ('PENDING', 'EXPIRED')
             ORDER BY created_at DESC LIMIT 100
            """, (rs, row) -> new InvitationView(rs.getObject("id", UUID.class),
                rs.getString("email"), rs.getString("role"), rs.getString("status"),
                rs.getObject("expires_at", OffsetDateTime.class),
                rs.getObject("created_at", OffsetDateTime.class)), actor.tenantId());
    }

    @org.springframework.web.bind.annotation.DeleteMapping("/api/tenants/{tenantSlug}/team/invitations/{invitationId}")
    @TenantScoped
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void revoke(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @PathVariable String tenantSlug,
            @PathVariable UUID invitationId) {
        TenantMembership actor = tenantAccess.resolveActiveMembership(authentication, tenantSlug);
        requireInviter(actor);
        int changed = jdbc.update("""
            UPDATE tenant_team_invitations SET status = 'REVOKED', updated_at = now()
             WHERE tenant_id = ? AND id = ? AND status = 'PENDING' AND expires_at > now()
            """, actor.tenantId(), invitationId);
        if (changed != 1) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pending invitation not found");
        }
        jdbc.update("""
            INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, 'TEAM_INVITATION_REVOKED', 'TEAM_INVITATION', ?, '{}'::jsonb)
            """, actor.tenantId(), actor.membershipId(), invitationId);
    }

    @PostMapping("/api/team/invitations/redeem")
    @Transactional
    public InvitationRedeemedView redeem(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @Valid @RequestBody RedeemInvitationRequest input) {
        if (authentication == null || authentication.getToken() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "A verified sign-in is required");
        }
        var jwt = authentication.getToken();
        String issuer = jwt.getIssuer() == null ? null : jwt.getIssuer().toString();
        String subject = jwt.getSubject();
        String emailClaim = jwt.getClaimAsString("email");
        Object emailVerified = jwt.getClaims().get("email_verified");
        String displayName = jwt.getClaimAsString("name");
        if (issuer == null || issuer.isBlank() || subject == null || subject.isBlank()
                || emailClaim == null || !(emailVerified instanceof Boolean verified && verified)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "The identity provider must supply a verified email address");
        }
        String email = normalizeEmail(emailClaim);
        String tokenHash = sha256(input.invitationToken());

        List<InvitationRow> matches = jdbc.query("""
            SELECT id, tenant_id, email, role, status, expires_at
              FROM tenant_team_invitations WHERE token_hash = ?
            """, (rs, row) -> new InvitationRow(rs.getObject("id", UUID.class),
                rs.getObject("tenant_id", UUID.class), rs.getString("email"), rs.getString("role"),
                rs.getString("status"), rs.getObject("expires_at", OffsetDateTime.class)), tokenHash);
        if (matches.isEmpty()) throw notFoundInvitation();
        InvitationRow invitation = matches.get(0);
        if (!MessageDigest.isEqual(invitation.email().getBytes(StandardCharsets.UTF_8),
                email.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "The signed-in verified email does not match this invitation");
        }
        if (!"PENDING".equals(invitation.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This invitation is no longer active");
        }
        if (!invitation.expiresAt().isAfter(OffsetDateTime.now(ZoneOffset.UTC))) {
            throw new ResponseStatusException(HttpStatus.GONE, "This invitation has expired");
        }

        // Serialize invitation redemption with invitation creation and seat-limit checks.
        jdbc.queryForObject("SELECT id FROM tenants WHERE id = ? FOR UPDATE", UUID.class, invitation.tenantId());
        List<InvitationStatus> lockedInvitation = jdbc.query("SELECT status, expires_at FROM tenant_team_invitations WHERE id = ? FOR UPDATE",
            (rs, row) -> new InvitationStatus(rs.getString("status"), rs.getObject("expires_at", OffsetDateTime.class)), invitation.id());
        if (lockedInvitation.isEmpty() || !"PENDING".equals(lockedInvitation.get(0).status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This invitation is no longer active");
        }
        if (!lockedInvitation.get(0).expiresAt().isAfter(OffsetDateTime.now(ZoneOffset.UTC))) {
            throw new ResponseStatusException(HttpStatus.GONE, "This invitation has expired");
        }

        // A subject already bound to another email/user must never be rebound by an invite.
        List<UUID> subjectOwners = jdbc.query("""
            SELECT id FROM users WHERE identity_issuer = ? AND external_subject = ? FOR UPDATE
            """, (rs, row) -> rs.getObject(1, UUID.class), issuer, subject);
        List<UserIdentity> emailUsers = jdbc.query("""
            SELECT id, email, display_name, status, identity_issuer, external_subject
              FROM users WHERE lower(email) = ? FOR UPDATE
            """, (rs, row) -> new UserIdentity(rs.getObject("id", UUID.class),
                rs.getString("email"), rs.getString("display_name"), rs.getString("status"),
                rs.getString("identity_issuer"), rs.getString("external_subject")), email);

        if (subjectOwners.size() > 1 || emailUsers.size() > 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Identity binding is ambiguous");
        }
        if (!subjectOwners.isEmpty() && (emailUsers.isEmpty()
                || !subjectOwners.get(0).equals(emailUsers.get(0).id()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "This sign-in identity is already bound to another account");
        }

        UUID userId;
        if (emailUsers.isEmpty()) {
            if (!subjectOwners.isEmpty()) throw new ResponseStatusException(HttpStatus.CONFLICT,
                "This sign-in identity is already bound to another account");
            userId = UUID.randomUUID();
            String safeName = displayName == null || displayName.isBlank() ? email : displayName.trim();
            if (safeName.length() > 180) safeName = safeName.substring(0, 180);
            jdbc.update("""
                INSERT INTO users (id, email, display_name, status, identity_issuer, external_subject)
                VALUES (?, ?, ?, 'ACTIVE', ?, ?)
                """, userId, email, safeName, issuer, subject);
        } else {
            UserIdentity user = emailUsers.get(0);
            userId = user.id();
            if (!"ACTIVE".equals(user.status()) && !"INVITED".equals(user.status())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This account is not eligible for membership");
            }
            boolean unbound = user.issuer() == null && user.subject() == null;
            boolean sameIdentity = issuer.equals(user.issuer()) && subject.equals(user.subject());
            if (!unbound && !sameIdentity) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This email is already bound to a different sign-in identity");
            }
            if (unbound) {
                jdbc.update("""
                    UPDATE users SET identity_issuer = ?, external_subject = ?, status = 'ACTIVE', updated_at = now()
                     WHERE id = ? AND identity_issuer IS NULL AND external_subject IS NULL
                    """, issuer, subject, userId);
            } else if ("INVITED".equals(user.status())) {
                jdbc.update("UPDATE users SET status = 'ACTIVE', updated_at = now() WHERE id = ?", userId);
            }
        }

        planEntitlements.requireSeatAvailableForRedemption(invitation.tenantId(), invitation.id());
        List<ExistingMembership> memberships = jdbc.query("""
            SELECT id, status FROM tenant_memberships WHERE tenant_id = ? AND user_id = ? FOR UPDATE
            """, (rs, row) -> new ExistingMembership(rs.getObject("id", UUID.class), rs.getString("status")),
            invitation.tenantId(), userId);
        UUID membershipId;
        if (!memberships.isEmpty()) {
            ExistingMembership existing = memberships.get(0);
            if ("ACTIVE".equals(existing.status()) || "INVITED".equals(existing.status())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "This account already belongs to the tenant");
            }
            membershipId = existing.id();
            jdbc.update("""
                UPDATE tenant_memberships SET role = ?, status = 'ACTIVE'
                 WHERE tenant_id = ? AND id = ?
                """, invitation.role(), invitation.tenantId(), membershipId);
        } else {
            membershipId = UUID.randomUUID();
            jdbc.update("""
                INSERT INTO tenant_memberships (id, tenant_id, user_id, role, status)
                VALUES (?, ?, ?, ?, 'ACTIVE')
                """, membershipId, invitation.tenantId(), userId, invitation.role());
        }
        jdbc.update("""
            UPDATE tenant_team_invitations
               SET status = 'ACCEPTED', accepted_by_user_id = ?, updated_at = now()
             WHERE id = ? AND status = 'PENDING'
            """, userId, invitation.id());
        jdbc.update("""
            INSERT INTO tenant_audit_events (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, 'TEAM_INVITATION_ACCEPTED', 'TEAM_INVITATION', ?, CAST(? AS jsonb))
            """, invitation.tenantId(), membershipId, invitation.id(), "{\"role\":\"" + invitation.role() + "\"}");
        return new InvitationRedeemedView(invitation.tenantId(), membershipId, invitation.role(), "ACTIVE");
    }

    private static void requireInviter(TenantMembership actor) {
        if (!INVITERS.contains(actor.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "Only tenant owners and administrators can manage invitations");
        }
    }

    private static ResponseStatusException notFoundInvitation() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Invitation not found");
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static String randomToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }

    public record CreateInvitationRequest(@NotBlank @Email @Size(max = 320) String email,
            @NotBlank @Pattern(regexp = "MANAGER|STAFF|VIEWER") String role) {}
    public record RedeemInvitationRequest(@NotBlank @Size(min = 32, max = 128) String invitationToken) {}
    public record InvitationCreatedView(UUID id, String email, String role, OffsetDateTime expiresAt,
            String invitationToken) {}
    public record InvitationView(UUID id, String email, String role, String status,
            OffsetDateTime expiresAt, OffsetDateTime createdAt) {}
    public record InvitationRedeemedView(UUID tenantId, UUID membershipId, String role, String status) {}
    private record InvitationRow(UUID id, UUID tenantId, String email, String role, String status,
            OffsetDateTime expiresAt) {}
    private record InvitationStatus(String status, OffsetDateTime expiresAt) {}
    private record UserIdentity(UUID id, String email, String displayName, String status,
            String issuer, String subject) {}
    private record ExistingMembership(UUID id, String status) {}
}
