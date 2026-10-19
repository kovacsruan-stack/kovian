package com.kovian.api.admin;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

/**
 * Dedicated authentication, bootstrap, session lifecycle and audit service for global
 * KOVIAN platform administrators (PLATFORM_ADMIN). Completely isolated from tenant memberships.
 */
@Service
public class PlatformAdminAuthService {
    public static final String ROLE_PLATFORM_ADMIN = "PLATFORM_ADMIN";
    public static final String ADMIN_TOKEN_HEADER = "X-Kovian-Admin-Token";
    public static final String PRIMARY_PLATFORM_ADMIN_EMAIL = "kovacsruan@gmail.com";
    private static final long BOOTSTRAP_ADVISORY_LOCK_KEY = 719283745102938471L;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final JdbcTemplate jdbc;
    private final PlatformAdminRateLimiter rateLimiter;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;
    private final String bootstrapToken;
    private final int sessionTtlHours;
    private final Set<String> allowedEmails;
    private final String dummyPasswordHash;

    @Autowired
    public PlatformAdminAuthService(
            JdbcTemplate jdbc,
            PlatformAdminRateLimiter rateLimiter,
            ObjectMapper objectMapper,
            @Value("${kovian.platform-admin.bootstrap-token:}") String bootstrapToken,
            @Value("${kovian.platform-admin.session-ttl-hours:8}") int sessionTtlHours,
            @Value("${kovian.platform-admin.allowed-emails:kovacsruan@gmail.com}") String allowedEmailsConfig
    ) {
        this(
            jdbc,
            rateLimiter,
            new BCryptPasswordEncoder(12),
            objectMapper,
            bootstrapToken,
            sessionTtlHours,
            parseAllowedEmails(allowedEmailsConfig)
        );
    }

    public PlatformAdminAuthService(
            JdbcTemplate jdbc,
            PlatformAdminRateLimiter rateLimiter,
            PasswordEncoder passwordEncoder,
            ObjectMapper objectMapper,
            String bootstrapToken,
            int sessionTtlHours
    ) {
        this(
            jdbc,
            rateLimiter,
            passwordEncoder,
            objectMapper,
            bootstrapToken,
            sessionTtlHours,
            Set.of(PRIMARY_PLATFORM_ADMIN_EMAIL)
        );
    }

    public PlatformAdminAuthService(
            JdbcTemplate jdbc,
            PlatformAdminRateLimiter rateLimiter,
            PasswordEncoder passwordEncoder,
            ObjectMapper objectMapper,
            String bootstrapToken,
            int sessionTtlHours,
            Set<String> allowedEmails
    ) {
        this.jdbc = jdbc;
        this.rateLimiter = rateLimiter;
        this.passwordEncoder = passwordEncoder;
        this.objectMapper = objectMapper;
        this.bootstrapToken = bootstrapToken == null ? "" : bootstrapToken.trim();
        this.sessionTtlHours = Math.max(1, Math.min(sessionTtlHours, 24));
        Set<String> normalizedSet = new LinkedHashSet<>();
        normalizedSet.add(PRIMARY_PLATFORM_ADMIN_EMAIL);
        if (allowedEmails != null) {
            for (String candidate : allowedEmails) {
                if (StringUtils.hasText(candidate)) {
                    normalizedSet.add(candidate.trim().toLowerCase(Locale.ROOT));
                }
            }
        }
        this.allowedEmails = Collections.unmodifiableSet(normalizedSet);
        byte[] randomDummy = new byte[24];
        RANDOM.nextBytes(randomDummy);
        this.dummyPasswordHash = this.passwordEncoder.encode(Base64.getEncoder().encodeToString(randomDummy));
    }

    private static Set<String> parseAllowedEmails(String raw) {
        if (!StringUtils.hasText(raw)) {
            return Set.of(PRIMARY_PLATFORM_ADMIN_EMAIL);
        }
        Set<String> parsed = Arrays.stream(raw.split(","))
            .map(String::trim)
            .filter(StringUtils::hasText)
            .map(item -> item.toLowerCase(Locale.ROOT))
            .collect(Collectors.toCollection(LinkedHashSet::new));
        parsed.add(PRIMARY_PLATFORM_ADMIN_EMAIL);
        return Collections.unmodifiableSet(parsed);
    }

    public Set<String> getAllowedEmails() {
        return allowedEmails;
    }

    public boolean isAuthorizedAdminEmail(String email) {
        if (!StringUtils.hasText(email)) {
            return false;
        }
        return allowedEmails.contains(email.trim().toLowerCase(Locale.ROOT));
    }

    public BootstrapStatusView getBootstrapStatus() {
        Integer count = jdbc.queryForObject("SELECT count(*) FROM platform_admins", Integer.class);
        boolean initialized = count != null && count > 0;
        boolean bootstrapTokenConfigured = this.bootstrapToken.length() >= 16;
        boolean bootstrapAvailable = !initialized && bootstrapTokenConfigured;
        return new BootstrapStatusView(
            initialized,
            bootstrapAvailable,
            bootstrapTokenConfigured,
            PRIMARY_PLATFORM_ADMIN_EMAIL,
            "Ruan Kovacs"
        );
    }

    @Transactional
    public AdminSessionResponse bootstrapFirstAdmin(
            String suppliedBootstrapToken,
            String email,
            String displayName,
            String rawPassword,
            String clientAddress,
            String userAgent
    ) {
        rateLimiter.enforce("platform-admin-bootstrap", normalizeClientAddress(clientAddress), 5, Duration.ofMinutes(15));
        String normalizedEmail = normalizeEmail(email);
        String normalizedName = normalizeDisplayName(displayName);

        boolean bootstrapTokenConfigured = this.bootstrapToken.length() >= 16;
        if (!bootstrapTokenConfigured) {
            recordAudit(null, normalizedEmail, "PLATFORM_ADMIN_BOOTSTRAP_REJECTED", "PLATFORM_ADMIN", null,
                Map.of("reason", "bootstrap_token_not_configured"));
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "Platform admin bootstrap is disabled because KOVIAN_PLATFORM_ADMIN_BOOTSTRAP_TOKEN is not configured on the server.");
        }

        if (!isAuthorizedAdminEmail(normalizedEmail)) {
            recordAudit(null, normalizedEmail, "PLATFORM_ADMIN_BOOTSTRAP_REJECTED", "PLATFORM_ADMIN", null,
                Map.of("reason", "unauthorized_bootstrap_email"));
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "Only pre-authorized platform administrator accounts are allowed to complete initial setup.");
        }

        if (suppliedBootstrapToken == null || suppliedBootstrapToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "A valid bootstrap token is required.");
        }
        boolean tokenMatches = MessageDigest.isEqual(
            sha256Bytes(this.bootstrapToken),
            sha256Bytes(suppliedBootstrapToken.trim())
        );
        if (!tokenMatches) {
            recordAudit(null, normalizedEmail, "PLATFORM_ADMIN_BOOTSTRAP_REJECTED", "PLATFORM_ADMIN", null,
                Map.of("reason", "invalid_bootstrap_token"));
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid platform bootstrap token.");
        }

        jdbc.queryForObject("SELECT pg_advisory_xact_lock(?)", Object.class, BOOTSTRAP_ADVISORY_LOCK_KEY);
        Integer existingCount = jdbc.queryForObject("SELECT count(*) FROM platform_admins", Integer.class);
        if (existingCount != null && existingCount > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Platform administrator has already been provisioned. Sign in with an existing account.");
        }

        validateStrongPassword(rawPassword);

        UUID adminId = UUID.randomUUID();
        String passwordHash = passwordEncoder.encode(rawPassword);
        jdbc.update("""
            INSERT INTO platform_admins (id, email, display_name, password_hash, role, status, last_login_at)
            VALUES (?, ?, ?, ?, 'PLATFORM_ADMIN', 'ACTIVE', now())
            """, adminId, normalizedEmail, normalizedName, passwordHash);

        recordAudit(adminId, normalizedEmail, "PLATFORM_ADMIN_BOOTSTRAPPED", "PLATFORM_ADMIN", adminId.toString(),
            Map.of("email", normalizedEmail));

        return issueSession(adminId, normalizedEmail, normalizedName, ROLE_PLATFORM_ADMIN, clientAddress, userAgent);
    }

    @Transactional
    public AdminSessionResponse login(
            String email,
            String rawPassword,
            String clientAddress,
            String userAgent
    ) {
        String normalizedEmail = normalizeEmail(email);
        String clientKey = normalizeClientAddress(clientAddress);
        rateLimiter.enforce("platform-admin-login-ip", clientKey, 10, Duration.ofMinutes(15));
        rateLimiter.enforce("platform-admin-login-email", normalizedEmail, 5, Duration.ofMinutes(15));

        if (rawPassword == null || rawPassword.isBlank() || rawPassword.length() > 200) {
            passwordEncoder.matches("invalid", dummyPasswordHash);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid administrator email or password.");
        }

        List<AdminCredentialRow> rows = jdbc.query("""
            SELECT id, email, display_name, password_hash, role, status
              FROM platform_admins
             WHERE lower(email) = ?
             LIMIT 1
            """, (rs, row) -> new AdminCredentialRow(
                rs.getObject("id", UUID.class),
                rs.getString("email"),
                rs.getString("display_name"),
                rs.getString("password_hash"),
                rs.getString("role"),
                rs.getString("status")
            ), normalizedEmail);

        if (rows.isEmpty()) {
            passwordEncoder.matches(rawPassword, dummyPasswordHash);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid administrator email or password.");
        }

        AdminCredentialRow admin = rows.get(0);
        boolean passwordValid = passwordEncoder.matches(rawPassword, admin.passwordHash());
        if (!passwordValid || !"ACTIVE".equals(admin.status()) || !ROLE_PLATFORM_ADMIN.equals(admin.role())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid administrator email or password.");
        }

        jdbc.update("UPDATE platform_admins SET last_login_at = now(), updated_at = now() WHERE id = ?", admin.id());
        recordAudit(admin.id(), admin.email(), "PLATFORM_ADMIN_LOGIN_SUCCEEDED", "PLATFORM_ADMIN", admin.id().toString(),
            Map.of("role", admin.role()));

        return issueSession(admin.id(), admin.email(), admin.displayName(), admin.role(), clientAddress, userAgent);
    }

    public Optional<AuthenticatedPlatformAdmin> authenticateSessionToken(String rawToken) {
        if (!StringUtils.hasText(rawToken)) {
            return Optional.empty();
        }
        String trimmed = rawToken.trim();
        if (trimmed.length() < 32 || trimmed.length() > 128) {
            return Optional.empty();
        }
        byte[] digest = sha256Bytes(trimmed);
        List<AuthenticatedPlatformAdmin> matches = jdbc.query("""
            SELECT s.id AS session_id, s.expires_at,
                   a.id AS admin_id, a.email, a.display_name, a.role, a.status, a.last_login_at
              FROM platform_admin_sessions s
              JOIN platform_admins a ON a.id = s.admin_id
             WHERE s.token_digest = ?
               AND s.revoked_at IS NULL
               AND s.expires_at > now()
               AND a.status = 'ACTIVE'
               AND a.role = 'PLATFORM_ADMIN'
             LIMIT 1
            """, (rs, row) -> new AuthenticatedPlatformAdmin(
                rs.getObject("admin_id", UUID.class),
                rs.getString("email"),
                rs.getString("display_name"),
                rs.getString("role"),
                rs.getObject("session_id", UUID.class),
                rs.getObject("expires_at", OffsetDateTime.class),
                rs.getObject("last_login_at", OffsetDateTime.class)
            ), digest);

        if (matches.isEmpty()) {
            return Optional.empty();
        }
        AuthenticatedPlatformAdmin principal = matches.get(0);
        jdbc.update("UPDATE platform_admin_sessions SET last_seen_at = now() WHERE id = ?", principal.sessionId());
        return Optional.of(principal);
    }

    public AuthenticatedPlatformAdmin requireActiveAdmin(Authentication authentication) {
        if (authentication instanceof PlatformAdminAuthenticationToken adminAuth
                && adminAuth.isAuthenticated()
                && adminAuth.getPrincipal() instanceof AuthenticatedPlatformAdmin principal
                && ROLE_PLATFORM_ADMIN.equals(principal.role())) {
            return principal;
        }
        if (authentication instanceof JwtAuthenticationToken jwtAuth && jwtAuth.isAuthenticated()) {
            Jwt token = jwtAuth.getToken();
            Boolean emailVerified = token.getClaimAsBoolean("email_verified");
            String claimEmail = token.getClaimAsString("email");
            if (Boolean.TRUE.equals(emailVerified) && isAuthorizedAdminEmail(claimEmail)) {
                String normalized = claimEmail.trim().toLowerCase(Locale.ROOT);
                String nameClaim = token.getClaimAsString("name");
                String displayName = StringUtils.hasText(nameClaim)
                    ? nameClaim.trim()
                    : (PRIMARY_PLATFORM_ADMIN_EMAIL.equals(normalized) ? "Ruan Kovacs" : normalized);
                UUID deterministicId = UUID.nameUUIDFromBytes(("platform-admin:" + normalized).getBytes(StandardCharsets.UTF_8));
                return new AuthenticatedPlatformAdmin(
                    deterministicId,
                    normalized,
                    displayName,
                    ROLE_PLATFORM_ADMIN,
                    null,
                    token.getExpiresAt() == null ? null : OffsetDateTime.ofInstant(token.getExpiresAt(), java.time.ZoneOffset.UTC),
                    OffsetDateTime.now()
                );
            }
        }
        throw new AccessDeniedException("Global platform administrator (PLATFORM_ADMIN) authorization is required.");
    }

    @Transactional
    public void logout(String rawToken, AuthenticatedPlatformAdmin actor) {
        if (StringUtils.hasText(rawToken)) {
            byte[] digest = sha256Bytes(rawToken.trim());
            jdbc.update("""
                UPDATE platform_admin_sessions
                   SET revoked_at = now()
                 WHERE token_digest = ? AND revoked_at IS NULL
                """, digest);
        } else if (actor != null && actor.sessionId() != null) {
            jdbc.update("""
                UPDATE platform_admin_sessions
                   SET revoked_at = now()
                 WHERE id = ? AND revoked_at IS NULL
                """, actor.sessionId());
        }
        if (actor != null) {
            recordAudit(actor.adminId(), actor.email(), "PLATFORM_ADMIN_LOGOUT", "PLATFORM_ADMIN_SESSION",
                actor.sessionId() == null ? null : actor.sessionId().toString(), Map.of());
        }
    }

    @Transactional
    public void changePassword(AuthenticatedPlatformAdmin actor, String currentPassword, String newPassword) {
        if (currentPassword == null || currentPassword.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is required.");
        }
        validateStrongPassword(newPassword);
        List<String> hashes = jdbc.query("""
            SELECT password_hash FROM platform_admins
             WHERE id = ? AND status = 'ACTIVE' AND role = 'PLATFORM_ADMIN'
             FOR UPDATE
            """, (rs, row) -> rs.getString("password_hash"), actor.adminId());
        if (hashes.isEmpty() || !passwordEncoder.matches(currentPassword, hashes.get(0))) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Current password is incorrect.");
        }
        if (passwordEncoder.matches(newPassword, hashes.get(0))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "New password must differ from the current password.");
        }
        String newHash = passwordEncoder.encode(newPassword);
        jdbc.update("UPDATE platform_admins SET password_hash = ?, updated_at = now() WHERE id = ?", newHash, actor.adminId());
        jdbc.update("""
            UPDATE platform_admin_sessions
               SET revoked_at = now()
             WHERE admin_id = ? AND id <> ? AND revoked_at IS NULL
            """, actor.adminId(), actor.sessionId());
        recordAudit(actor.adminId(), actor.email(), "PLATFORM_ADMIN_PASSWORD_CHANGED", "PLATFORM_ADMIN",
            actor.adminId().toString(), Map.of("revokedOtherSessions", true));
    }

    public String encodeValidatedPassword(String rawPassword) {
        validateStrongPassword(rawPassword);
        return passwordEncoder.encode(rawPassword);
    }

    public void recordAudit(
            UUID actorAdminId,
            String actorEmail,
            String action,
            String resourceType,
            String resourceId,
            Map<String, Object> metadata
    ) {
        String json = "{}";
        if (metadata != null && !metadata.isEmpty()) {
            try {
                json = objectMapper.writeValueAsString(new LinkedHashMap<>(metadata));
            } catch (JsonProcessingException ignored) {
                json = "{}";
            }
        }
        jdbc.update("""
            INSERT INTO platform_audit_events
                (id, actor_admin_id, actor_email, action, resource_type, resource_id, metadata)
            VALUES (?, ?, ?, ?, ?, ?, CAST(? AS jsonb))
            """, UUID.randomUUID(), actorAdminId, actorEmail, action, resourceType, resourceId, json);
    }

    private AdminSessionResponse issueSession(
            UUID adminId,
            String email,
            String displayName,
            String role,
            String clientAddress,
            String userAgent
    ) {
        byte[] tokenBytes = new byte[32];
        RANDOM.nextBytes(tokenBytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
        byte[] digest = sha256Bytes(rawToken);
        Instant expiresAt = Instant.now().plus(Duration.ofHours(sessionTtlHours));
        String ipHash = sha256Hex(normalizeClientAddress(clientAddress));
        String safeUserAgent = userAgent == null ? null : userAgent.trim().substring(0, Math.min(userAgent.trim().length(), 255));

        UUID sessionId = UUID.randomUUID();
        jdbc.update("""
            INSERT INTO platform_admin_sessions
                (id, admin_id, token_digest, expires_at, client_ip_hash, user_agent)
            VALUES (?, ?, ?, ?, ?, ?)
            """, sessionId, adminId, digest, Timestamp.from(expiresAt), ipHash, safeUserAgent);

        return new AdminSessionResponse(
            rawToken,
            expiresAt.toString(),
            new AdminProfileView(adminId, email, displayName, role, "ACTIVE", Instant.now().toString())
        );
    }

    public static void validateStrongPassword(String password) {
        if (password == null || password.length() < 12 || password.length() > 128) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Platform administrator password must be between 12 and 128 characters.");
        }
        boolean hasUpper = false;
        boolean hasLower = false;
        boolean hasDigit = false;
        boolean hasSymbol = false;
        for (int i = 0; i < password.length(); i++) {
            char ch = password.charAt(i);
            if (Character.isUpperCase(ch)) hasUpper = true;
            else if (Character.isLowerCase(ch)) hasLower = true;
            else if (Character.isDigit(ch)) hasDigit = true;
            else if (!Character.isWhitespace(ch)) hasSymbol = true;
        }
        if (!hasUpper || !hasLower || !hasDigit || !hasSymbol) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Platform administrator password must include uppercase, lowercase, digit, and special characters.");
        }
    }

    public static String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Administrator email is required.");
        }
        String trimmed = email.trim().toLowerCase(Locale.ROOT);
        if (trimmed.length() > 320 || !trimmed.contains("@") || trimmed.startsWith("@") || trimmed.endsWith("@")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A valid administrator email is required.");
        }
        return trimmed;
    }

    public static String normalizeDisplayName(String displayName) {
        if (displayName == null || displayName.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Administrator display name is required.");
        }
        String trimmed = displayName.trim();
        if (trimmed.length() < 2 || trimmed.length() > 180) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Display name must be between 2 and 180 characters.");
        }
        return trimmed;
    }

    private static String normalizeClientAddress(String clientAddress) {
        return clientAddress == null || clientAddress.isBlank() ? "unknown" : clientAddress.trim();
    }

    private static byte[] sha256Bytes(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 unavailable", impossible);
        }
    }

    private static String sha256Hex(String value) {
        return HexFormat.of().formatHex(sha256Bytes(value));
    }

    private record AdminCredentialRow(
        UUID id, String email, String displayName, String passwordHash, String role, String status
    ) {}

    public record BootstrapStatusView(
        boolean initialized,
        boolean bootstrapAvailable,
        boolean bootstrapTokenRequired,
        String authorizedBootstrapEmail,
        String authorizedBootstrapDisplayName
    ) {
        public BootstrapStatusView(boolean initialized, boolean bootstrapAvailable) {
            this(initialized, bootstrapAvailable, true, PRIMARY_PLATFORM_ADMIN_EMAIL, "Ruan Kovacs");
        }
    }

    public record AdminProfileView(
        UUID id, String email, String displayName, String role, String status, String lastLoginAt
    ) {}

    public record AdminSessionResponse(
        String token, String expiresAt, AdminProfileView admin
    ) {}

    public record AuthenticatedPlatformAdmin(
        UUID adminId,
        String email,
        String displayName,
        String role,
        UUID sessionId,
        OffsetDateTime expiresAt,
        OffsetDateTime lastLoginAt
    ) {}

    public static final class PlatformAdminAuthenticationToken extends AbstractAuthenticationToken {
        private final AuthenticatedPlatformAdmin principal;
        private final String rawToken;

        public PlatformAdminAuthenticationToken(AuthenticatedPlatformAdmin principal, String rawToken) {
            super(List.of(new SimpleGrantedAuthority("ROLE_" + ROLE_PLATFORM_ADMIN)));
            this.principal = principal;
            this.rawToken = rawToken;
            setAuthenticated(true);
        }

        @Override
        public Object getCredentials() {
            return rawToken;
        }

        @Override
        public AuthenticatedPlatformAdmin getPrincipal() {
            return principal;
        }
    }
}
