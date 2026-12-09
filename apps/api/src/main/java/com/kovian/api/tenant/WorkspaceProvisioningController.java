package com.kovian.api.tenant;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.Normalizer;
import java.time.ZoneId;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Provisions a workspace only for a validated OIDC identity with a verified email.
 * The request is idempotent and creates tenant, owner membership, branding, profile,
 * and audit record in one database transaction. It does not create OIDC accounts.
 */
@RestController
@RequestMapping("/api/onboarding")
@Validated
public class WorkspaceProvisioningController {
    private static final Set<String> BUSINESS_TYPES =
        Set.of("GENERAL", "FITNESS", "BEAUTY", "HEALTH", "EDUCATION", "CONSULTING", "OTHER");
    private final JdbcTemplate jdbc;

    public WorkspaceProvisioningController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @PostMapping("/workspaces")
    @Transactional
    public ProvisionedWorkspace createWorkspace(
            @CurrentSecurityContext(expression = "authentication") JwtAuthenticationToken authentication,
            @Valid @RequestBody CreateWorkspaceRequest request) {
        if (authentication == null || authentication.getToken() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign-in is required");
        }
        var jwt = authentication.getToken();
        String issuer = jwt.getIssuer() == null ? null : jwt.getIssuer().toString();
        String subject = jwt.getSubject();
        String email = normalizeEmail(jwt.getClaimAsString("email"));
        Object verifiedClaim = jwt.getClaims().get("email_verified");
        String displayName = safeDisplayName(jwt.getClaimAsString("name"), email);
        if (issuer == null || issuer.isBlank() || issuer.length() > 500
                || subject == null || subject.isBlank() || subject.length() > 255
                || email == null || !(verifiedClaim instanceof Boolean verified && verified)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "The identity provider must supply issuer, subject and a verified email address");
        }

        String businessName = request.businessName().trim();
        String businessType = request.businessType().trim().toUpperCase(Locale.ROOT);
        String timezone = request.timezone().trim();
        if (!BUSINESS_TYPES.contains(businessType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported business type");
        }
        try {
            ZoneId.of(timezone);
        } catch (RuntimeException invalidZone) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid IANA timezone");
        }
        String phone = blankToNull(request.phone());
        String website = normalizeWebsite(request.website());
        String idempotencyKey = request.idempotencyKey().trim();
        String requestHash = sha256(lengthEncoded(businessName, businessType, phone, website, timezone));

        // Establish transaction-local identity context before touching users.
        // FORCE RLS on public.users requires this verified OIDC identity for bootstrap.
        String configuredIssuer = jdbc.queryForObject(
            "SELECT set_config('kovian.auth_issuer', ?, true)", String.class, issuer);
        String configuredSubject = jdbc.queryForObject(
            "SELECT set_config('kovian.auth_subject', ?, true)", String.class, subject);
        if (!issuer.equals(configuredIssuer) || !subject.equals(configuredSubject)) {
            throw new IllegalStateException("Failed to establish transaction-local identity context.");
        }

        // Serialize concurrent provisioning attempts for the same validated identity.
        jdbc.queryForObject("""
            SELECT 1 FROM (SELECT pg_advisory_xact_lock(hashtextextended(? || ':' || ?, 0))) AS identity_lock
            """, Integer.class, issuer, subject);

        List<ProvisioningReplay> replays = jdbc.query("""
            SELECT r.request_hash, t.id AS tenant_id, t.slug, t.display_name,
                   m.role, m.id AS membership_id, t.status AS tenant_status,
                   m.status AS membership_status
              FROM workspace_provisioning_requests r
              JOIN tenants t ON t.id = r.tenant_id
              JOIN users u ON u.identity_issuer = r.identity_issuer
                          AND u.external_subject = r.external_subject
              JOIN tenant_memberships m ON m.tenant_id = t.id AND m.user_id = u.id
             WHERE r.identity_issuer = ? AND r.external_subject = ? AND r.idempotency_key = ?
            """, (rs, row) -> new ProvisioningReplay(rs.getString("request_hash"),
                rs.getObject("tenant_id", UUID.class), rs.getString("slug"),
                rs.getString("display_name"), rs.getString("role"),
                rs.getObject("membership_id", UUID.class), rs.getString("tenant_status"),
                rs.getString("membership_status")), issuer, subject, idempotencyKey);
        if (!replays.isEmpty()) {
            ProvisioningReplay replay = replays.get(0);
            if (!"ACTIVE".equals(replay.tenantStatus()) || !"ACTIVE".equals(replay.membershipStatus())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The workspace created by this idempotency key is no longer active");
            }
            if (!MessageDigest.isEqual(replay.requestHash().getBytes(StandardCharsets.US_ASCII),
                    requestHash.getBytes(StandardCharsets.US_ASCII))) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Idempotency key was already used with different workspace details");
            }
            return new ProvisionedWorkspace(replay.tenantId(), replay.slug(), replay.displayName(),
                replay.role(), replay.membershipId(), true);
        }

        List<ExistingUser> existingUsers = jdbc.query("""
            SELECT id, email, display_name, status
              FROM users WHERE identity_issuer = ? AND external_subject = ?
            """, (rs, row) -> new ExistingUser(rs.getObject("id", UUID.class),
                rs.getString("email"), rs.getString("display_name"), rs.getString("status")),
            issuer, subject);
        UUID userId;
        if (!existingUsers.isEmpty()) {
            ExistingUser existing = existingUsers.get(0);
            if (!"ACTIVE".equals(existing.status())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This identity is not active");
            }
            Integer emailOwnedByOther = jdbc.queryForObject(
                "SELECT COUNT(*) FROM users WHERE lower(email) = ? AND id <> ?",
                Integer.class, email, existing.id());
            if (emailOwnedByOther != null && emailOwnedByOther > 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The verified email is already linked to another account");
            }
            jdbc.update("UPDATE users SET email = ?, display_name = ?, updated_at = now() WHERE id = ?",
                email, displayName, existing.id());
            userId = existing.id();
        } else {
            Integer emailAlreadyBound = jdbc.queryForObject(
                "SELECT COUNT(*) FROM users WHERE lower(email) = ?", Integer.class, email);
            if (emailAlreadyBound != null && emailAlreadyBound > 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This email already belongs to an account. Sign in with that identity or accept its workspace invitation.");
            }
            userId = UUID.randomUUID();
            jdbc.update("""
                INSERT INTO users (id, email, display_name, status, identity_issuer, external_subject)
                VALUES (?, ?, ?, 'ACTIVE', ?, ?)
                """, userId, email, displayName, issuer, subject);
        }

        String slug = slugBase(businessName) + "-" + UUID.randomUUID().toString().substring(0, 8);
        UUID tenantId = UUID.randomUUID();

        // FORCE ROW LEVEL SECURITY also protects the initial tenant INSERT.
        // true scopes this context to the current transaction, preventing pool leakage.
        String configuredTenantId = jdbc.queryForObject(
            "SELECT set_config('kovian.tenant_id', ?, true)",
            String.class,
            tenantId.toString()
        );
        if (!tenantId.toString().equals(configuredTenantId)) {
            throw new IllegalStateException("Failed to establish transaction-local tenant context for workspace bootstrap.");
        }

        jdbc.update("INSERT INTO tenants (id, slug, display_name, status) VALUES (?, ?, ?, 'ACTIVE')",
            tenantId, slug, businessName);
        UUID membershipId = UUID.randomUUID();
        jdbc.update("""
            INSERT INTO tenant_memberships (id, tenant_id, user_id, role, status)
            VALUES (?, ?, ?, 'OWNER', 'ACTIVE')
            """, membershipId, tenantId, userId);
        String shortName = shortName(businessName);
        jdbc.update("""
            INSERT INTO tenant_branding (tenant_id, business_name, short_name, accent_color)
            VALUES (?, ?, ?, '#6558DF')
            """, tenantId, businessName, shortName);
        jdbc.update("""
            INSERT INTO tenant_business_profiles (tenant_id, business_type, phone, website, timezone)
            VALUES (?, ?, ?, ?, ?)
            """, tenantId, businessType, phone, website, timezone);
        jdbc.update("""
            INSERT INTO tenant_timezone_settings (tenant_id, timezone_id, updated_at)
            VALUES (?, ?, now())
            """, tenantId, timezone);
        UUID freePlanId = jdbc.query("""
            SELECT id FROM saas_plans WHERE code = 'FREE' AND active = TRUE
             ORDER BY version DESC LIMIT 1
            """, (rs, row) -> rs.getObject("id", UUID.class)).stream().findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "The free workspace plan is not configured"));
        String freeSubscriptionKey = "workspace-free-" + tenantId;
        jdbc.update("""
            INSERT INTO saas_subscriptions (tenant_id, plan_id, status, idempotency_key, request_hash)
            VALUES (?, ?, 'ACTIVE', ?, ?)
            """, tenantId, freePlanId, freeSubscriptionKey, sha256("FREE:" + tenantId));
        jdbc.update("""
            INSERT INTO workspace_provisioning_requests
                (identity_issuer, external_subject, idempotency_key, request_hash, tenant_id)
            VALUES (?, ?, ?, ?, ?)
            """, issuer, subject, idempotencyKey, requestHash, tenantId);
        jdbc.update("""
            INSERT INTO tenant_audit_events
                (tenant_id, actor_membership_id, action, resource_type, resource_id, metadata)
            VALUES (?, ?, 'WORKSPACE_SELF_SERVICE_CREATED', 'TENANT', ?, CAST(? AS jsonb))
            """, tenantId, membershipId, tenantId,
            "{\"businessType\":\"" + businessType + "\",\"source\":\"self-service\"}");

        return new ProvisionedWorkspace(tenantId, slug, businessName, "OWNER", membershipId, false);
    }

    private static String normalizeEmail(String value) {
        if (value == null || value.isBlank()) return null;
        String email = value.trim().toLowerCase(Locale.ROOT);
        return email.length() <= 320 && email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$") ? email : null;
    }

    private static String safeDisplayName(String value, String email) {
        String result = value == null ? "" : value.trim();
        if (result.isBlank()) result = email == null ? "KOVIAN User" : email.substring(0, email.indexOf('@'));
        return result.length() > 180 ? result.substring(0, 180) : result;
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }

    private static String normalizeWebsite(String value) {
        String website = blankToNull(value);
        if (website == null) return null;
        try {
            URI uri = URI.create(website);
            if (!("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
                    || uri.getHost() == null || uri.getUserInfo() != null
                    || uri.getRawQuery() != null || uri.getRawFragment() != null
                    || website.length() > 500) {
                throw new IllegalArgumentException();
            }
        } catch (RuntimeException invalidUri) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Website must be a valid HTTP or HTTPS URL without credentials, query or fragment");
        }
        return website;
    }

    private static String slugBase(String value) {
        String ascii = Normalizer.normalize(value, Normalizer.Form.NFD)
            .replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
        String slug = ascii.replaceAll("[^a-z0-9]+", "-").replaceAll("(^-+|-+$)", "");
        if (slug.isBlank()) slug = "negocio";
        return slug.substring(0, Math.min(60, slug.length()));
    }

    private static String shortName(String businessName) {
        String[] words = businessName.trim().split("\\s+");
        StringBuilder result = new StringBuilder();
        for (String word : words) {
            if (!word.isBlank()) result.append(word.charAt(0));
            if (result.length() == 3) break;
        }
        String normalized = Normalizer.normalize(result.toString(), Normalizer.Form.NFD)
            .replaceAll("\\p{M}+", "").toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
        if (normalized.isBlank()) normalized = "K";
        return normalized.substring(0, Math.min(3, normalized.length()));
    }

    private static String lengthEncoded(String... values) {
        StringBuilder canonical = new StringBuilder();
        for (String value : values) {
            if (value == null) canonical.append("-1:");
            else canonical.append(value.length()).append(':').append(value);
        }
        return canonical.toString();
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable", impossible);
        }
    }

    public record CreateWorkspaceRequest(
        @NotBlank @Size(max = 180) String businessName,
        @NotBlank @Pattern(regexp = "^[A-Za-z0-9_-]{1,120}$") String idempotencyKey,
        @NotBlank @Size(max = 32) String businessType,
        @NotBlank @Size(max = 80) String timezone,
        @Size(max = 40) String phone,
        @Size(max = 500) String website
    ) {}

    public record ProvisionedWorkspace(UUID tenantId, String tenantSlug, String displayName,
        String role, UUID membershipId, boolean replayed) {}
    private record ExistingUser(UUID id, String email, String displayName, String status) {}
    private record ProvisioningReplay(String requestHash, UUID tenantId, String slug,
        String displayName, String role, UUID membershipId, String tenantStatus, String membershipStatus) {}
}
