package com.kovian.api.calendar.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

/** One-time OAuth state + PKCE verifier storage. State is bound to tenant, provider and user. */
@Service
public class CalendarOAuthStateService {
    private static final Duration LIFETIME = Duration.ofMinutes(10);
    private static final int MAX_PENDING_STATES = 10_000;
    private final SecureRandom random = new SecureRandom();
    private final Clock clock;
    private final Map<String, PendingAuthorization> pending = new ConcurrentHashMap<>();

    public CalendarOAuthStateService() { this(Clock.systemUTC()); }
    public CalendarOAuthStateService(Clock clock) { this.clock = clock; }

    public AuthorizationChallenge create(String provider, String tenantId, String subject) {
        require(provider, "provider"); require(tenantId, "tenantId"); require(subject, "subject");
        purgeExpired();
        if (pending.size() >= MAX_PENDING_STATES) throw new IllegalStateException("Too many pending calendar authorizations.");
        String state = randomUrlToken(32);
        String verifier = randomUrlToken(48);
        String challenge = Base64.getUrlEncoder().withoutPadding().encodeToString(sha256(verifier));
        Instant expiresAt = clock.instant().plus(LIFETIME);
        pending.put(state, new PendingAuthorization(provider, tenantId, subject, verifier, expiresAt));
        return new AuthorizationChallenge(state, challenge, "S256", expiresAt);
    }

    /** Consumes state exactly once; invalid, expired or mismatched attempts never return the verifier. */
    public String consume(String state, String provider, String tenantId, String subject) {
        if (state == null || state.length() > 128) throw new SecurityException("Invalid OAuth state.");
        PendingAuthorization auth = pending.remove(state);
        if (auth == null || !auth.expiresAt().isAfter(clock.instant())
                || !constantTimeEquals(auth.provider(), provider)
                || !constantTimeEquals(auth.tenantId(), tenantId)
                || !constantTimeEquals(auth.subject(), subject)) {
            throw new SecurityException("OAuth state is invalid, expired, or not bound to this identity.");
        }
        return auth.verifier();
    }

    private void purgeExpired() { Instant now = clock.instant(); pending.entrySet().removeIf(e -> !e.getValue().expiresAt().isAfter(now)); }
    private String randomUrlToken(int bytes) { byte[] value = new byte[bytes]; random.nextBytes(value); return Base64.getUrlEncoder().withoutPadding().encodeToString(value); }
    private static byte[] sha256(String value) { try { return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.US_ASCII)); } catch (Exception e) { throw new IllegalStateException("SHA-256 unavailable.", e); } }
    private static boolean constantTimeEquals(String a, String b) { return a != null && b != null && MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8)); }
    private static void require(String value, String name) { if (value == null || value.isBlank() || value.length() > 256) throw new IllegalArgumentException(name + " is required and must be <= 256 characters."); }

    private record PendingAuthorization(String provider, String tenantId, String subject, String verifier, Instant expiresAt) {}
    public record AuthorizationChallenge(String state, String codeChallenge, String codeChallengeMethod, Instant expiresAt) {}
}
