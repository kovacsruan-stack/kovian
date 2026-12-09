package com.kovian.api.desktop;

import jakarta.servlet.http.HttpServletRequest;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Local desktop authentication and request verification service.
 *
 * <p>When KOVIAN runs as a private Windows desktop application under Tauri 2,
 * the native Rust shell spawns the Spring Boot backend on loopback (127.0.0.1)
 * and injects a high-entropy ephemeral session token. Every request from the
 * desktop WebView must:
 * <ul>
 *   <li>Arrive from a loopback socket address (127.0.0.1 or ::1);</li>
 *   <li>Present a valid {@code X-Kovian-Desktop-Token} matching the ephemeral session secret in constant time;</li>
 *   <li>Pass client context validation ({@code X-Kovian-Desktop-Client: tauri-v2});</li>
 *   <li>Present a mandatory trusted Origin header (loopback or Tauri origin);</li>
 *   <li>Pass mandatory timestamp and nonce replay validation.</li>
 * </ul>
 */
@Service
public class DesktopLocalAuthService {
    public static final String HEADER_DESKTOP_TOKEN = "X-Kovian-Desktop-Token";
    public static final String HEADER_DESKTOP_CLIENT = "X-Kovian-Desktop-Client";
    public static final String HEADER_DESKTOP_TIMESTAMP = "X-Kovian-Desktop-Timestamp";
    public static final String HEADER_DESKTOP_NONCE = "X-Kovian-Desktop-Nonce";
    public static final String EXPECTED_CLIENT_ID = "tauri-v2";
    public static final String DESKTOP_ISSUER = "https://desktop.local.kovian";
    public static final int MIN_SESSION_TOKEN_LENGTH = 32;
    public static final Duration MAX_PAST_SKEW = Duration.ofSeconds(60);
    public static final Duration MAX_FUTURE_SKEW = Duration.ofSeconds(5);
    public static final int MAX_NONCE_CACHE_SIZE = 4096;

    private static final Set<String> ALLOWED_DESKTOP_ORIGINS = Set.of(
        "http://127.0.0.1:3000",
        "http://127.0.0.1:18741",
        "tauri://localhost",
        "http://tauri.localhost",
        "https://tauri.localhost"
    );

    private final boolean enabled;
    private final byte[] expectedTokenDigest;
    private final String ownerSubject;
    private final String ownerEmail;
    private final String ownerName;
    private final Clock clock;
    private final int maxNonceCacheSize;
    private final Map<String, Instant> seenNonces = new ConcurrentHashMap<>();

    @Autowired
    public DesktopLocalAuthService(
        @Value("${kovian.desktop.auth.enabled:false}") boolean enabled,
        @Value("${kovian.desktop.auth.session-token:}") String sessionToken,
        @Value("${kovian.desktop.auth.owner-subject:desktop-owner-ruan}") String ownerSubject,
        @Value("${kovian.desktop.auth.owner-email:kovacsruan@gmail.com}") String ownerEmail,
        @Value("${kovian.desktop.auth.owner-name:Ruan Kovacs}") String ownerName
    ) {
        this(enabled, sessionToken, ownerSubject, ownerEmail, ownerName, Clock.systemUTC(), MAX_NONCE_CACHE_SIZE);
    }

    public DesktopLocalAuthService(boolean enabled, String sessionToken, String ownerSubject, String ownerEmail) {
        this(enabled, sessionToken, ownerSubject, ownerEmail, defaultDisplayName(ownerEmail), Clock.systemUTC(), MAX_NONCE_CACHE_SIZE);
    }

    public DesktopLocalAuthService(
        boolean enabled,
        String sessionToken,
        String ownerSubject,
        String ownerEmail,
        Clock clock
    ) {
        this(enabled, sessionToken, ownerSubject, ownerEmail, clock, MAX_NONCE_CACHE_SIZE);
    }

    public DesktopLocalAuthService(
        boolean enabled,
        String sessionToken,
        String ownerSubject,
        String ownerEmail,
        Clock clock,
        int maxNonceCacheSize
    ) {
        this(enabled, sessionToken, ownerSubject, ownerEmail, defaultDisplayName(ownerEmail), clock, maxNonceCacheSize);
    }

    public DesktopLocalAuthService(
        boolean enabled,
        String sessionToken,
        String ownerSubject,
        String ownerEmail,
        String ownerName
    ) {
        this(enabled, sessionToken, ownerSubject, ownerEmail, ownerName, Clock.systemUTC(), MAX_NONCE_CACHE_SIZE);
    }

    public DesktopLocalAuthService(
        boolean enabled,
        String sessionToken,
        String ownerSubject,
        String ownerEmail,
        String ownerName,
        Clock clock,
        int maxNonceCacheSize
    ) {
        String trimmedToken = sessionToken == null ? "" : sessionToken.trim();
        this.enabled = enabled && trimmedToken.length() >= MIN_SESSION_TOKEN_LENGTH;
        this.expectedTokenDigest = this.enabled ? sha256(trimmedToken) : new byte[0];
        this.ownerSubject = StringUtils.hasText(ownerSubject) ? ownerSubject.trim() : "desktop-owner-ruan";
        this.ownerEmail = StringUtils.hasText(ownerEmail) ? ownerEmail.trim() : "kovacsruan@gmail.com";
        this.ownerName = StringUtils.hasText(ownerName) ? ownerName.trim() : defaultDisplayName(this.ownerEmail);
        this.clock = clock != null ? clock : Clock.systemUTC();
        this.maxNonceCacheSize = maxNonceCacheSize > 0 ? maxNonceCacheSize : MAX_NONCE_CACHE_SIZE;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public String getOwnerSubject() {
        return ownerSubject;
    }

    public String getOwnerEmail() {
        return ownerEmail;
    }

    public String getOwnerName() {
        return ownerName;
    }

    /**
     * Authenticates an incoming HTTP request if it carries a valid desktop session token
     * from a loopback address and allowed desktop origin with required anti-replay headers.
     */
    public JwtAuthenticationToken authenticate(HttpServletRequest request) {
        if (!enabled || request == null) {
            return null;
        }

        String rawToken = request.getHeader(HEADER_DESKTOP_TOKEN);
        if (!StringUtils.hasText(rawToken)) {
            return null;
        }

        enforceLoopbackRemoteAddress(request.getRemoteAddr());
        enforceDesktopOriginAndClient(request);

        String trimmed = rawToken.trim();
        if (trimmed.length() < MIN_SESSION_TOKEN_LENGTH || trimmed.length() > 256) {
            throw new AccessDeniedException("Invalid desktop session token format.");
        }

        byte[] providedDigest = sha256(trimmed);
        if (!MessageDigest.isEqual(expectedTokenDigest, providedDigest)) {
            throw new AccessDeniedException("Invalid desktop session token.");
        }

        validateReplayProtection(
            request.getHeader(HEADER_DESKTOP_TIMESTAMP),
            request.getHeader(HEADER_DESKTOP_NONCE)
        );

        Instant now = clock.instant();
        Jwt syntheticJwt = Jwt.withTokenValue("desktop-ephemeral-session")
            .header("alg", "LOCAL-EPHEMERAL")
            .header("typ", "JWT")
            .claim("iss", DESKTOP_ISSUER)
            .subject(ownerSubject)
            .claim("email", ownerEmail)
            .claim("name", ownerName)
            .claim("email_verified", Boolean.TRUE)
            .claim("aud", List.of("kovian-api", "kovian-desktop"))
            .issuedAt(now)
            .expiresAt(now.plusSeconds(3600))
            .build();

        return new JwtAuthenticationToken(
            syntheticJwt,
            List.of(
                new SimpleGrantedAuthority("DESKTOP_LOCAL_OWNER"),
                new SimpleGrantedAuthority("ROLE_DESKTOP_OWNER")
            ),
            ownerSubject
        );
    }

    void enforceLoopbackRemoteAddress(String remoteAddr) {
        if (!StringUtils.hasText(remoteAddr)) {
            throw new AccessDeniedException("Desktop API requires a loopback socket address.");
        }
        String normalized = remoteAddr.trim();
        if ("127.0.0.1".equals(normalized) || "::1".equals(normalized) || "0:0:0:0:0:0:0:1".equals(normalized)) {
            return;
        }
        try {
            InetAddress addr = InetAddress.getByName(normalized);
            if (!addr.isLoopbackAddress()) {
                throw new AccessDeniedException("Desktop API rejects non-loopback address: " + normalized);
            }
        } catch (AccessDeniedException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new AccessDeniedException("Unable to verify loopback address for desktop API request.");
        }
    }

    private void enforceDesktopOriginAndClient(HttpServletRequest request) {
        String clientHeader = request.getHeader(HEADER_DESKTOP_CLIENT);
        if (!EXPECTED_CLIENT_ID.equals(clientHeader)) {
            throw new AccessDeniedException("Desktop API requires X-Kovian-Desktop-Client: tauri-v2.");
        }

        String origin = request.getHeader("Origin");
        if (!StringUtils.hasText(origin)) {
            throw new AccessDeniedException("Desktop API requires a trusted Origin header.");
        }
        String normalizedOrigin = origin.trim().toLowerCase(java.util.Locale.ROOT);
        if (!ALLOWED_DESKTOP_ORIGINS.contains(normalizedOrigin)) {
            throw new AccessDeniedException("Untrusted Origin for desktop API request: " + normalizedOrigin);
        }
    }

    private void validateReplayProtection(String timestampHeader, String nonceHeader) {
        if (!StringUtils.hasText(timestampHeader)) {
            throw new AccessDeniedException("Desktop API requires X-Kovian-Desktop-Timestamp header.");
        }
        if (!StringUtils.hasText(nonceHeader)) {
            throw new AccessDeniedException("Desktop API requires X-Kovian-Desktop-Nonce header.");
        }

        long epochSeconds;
        try {
            epochSeconds = Long.parseLong(timestampHeader.trim());
        } catch (NumberFormatException ex) {
            throw new AccessDeniedException("Invalid desktop request timestamp.");
        }

        Instant now = clock.instant();
        Instant requestTime = Instant.ofEpochSecond(epochSeconds);
        if (requestTime.isBefore(now.minus(MAX_PAST_SKEW))) {
            throw new AccessDeniedException("Desktop request timestamp is expired (older than 60 seconds).");
        }
        if (requestTime.isAfter(now.plus(MAX_FUTURE_SKEW))) {
            throw new AccessDeniedException("Desktop request timestamp is too far in the future (skew exceeds 5 seconds).");
        }

        String nonce = nonceHeader.trim();
        if (nonce.length() < 16 || nonce.length() > 128 || !nonce.matches("^[A-Za-z0-9_-]+$")) {
            throw new AccessDeniedException("Invalid desktop request nonce.");
        }

        evictExpiredNonces(now);

        // Fail-closed if cache is saturated to prevent memory exhaustion and replay window bypass
        if (seenNonces.size() >= maxNonceCacheSize) {
            throw new AccessDeniedException("Desktop anti-replay cache saturated. Rejecting request to prevent replay attacks.");
        }

        Instant expiresAt = now.plus(MAX_PAST_SKEW).plus(MAX_FUTURE_SKEW);
        Instant previous = seenNonces.putIfAbsent(nonce, expiresAt);
        if (previous != null && previous.isAfter(now)) {
            throw new AccessDeniedException("Replayed desktop request nonce rejected.");
        } else if (previous != null) {
            seenNonces.put(nonce, expiresAt);
        }
    }

    private void evictExpiredNonces(Instant now) {
        seenNonces.entrySet().removeIf(entry -> entry.getValue().isBefore(now));
    }

    private static String defaultDisplayName(String email) {
        if (!StringUtils.hasText(email)) {
            return "Proprietário KOVIAN";
        }
        String normalized = email.trim();
        int separator = normalized.indexOf('@');
        return separator > 0 ? normalized.substring(0, separator) : normalized;
    }
    private static byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm is required.", ex);
        }
    }
}
