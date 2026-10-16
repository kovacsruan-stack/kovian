package com.kovian.api.customer;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Durable fixed-window throttling for customer portal actions.
 * A separate REQUIRES_NEW transaction ensures failed invitation/link requests
 * cannot roll back their own rate-limit counters.
 */
@Service
public class CustomerPortalRateLimiter {
    private final JdbcTemplate jdbc;

    public CustomerPortalRateLimiter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void enforce(String action, String identity, int maximum, Duration window) {
        if (action == null || action.isBlank() || action.length() > 48
                || identity == null || identity.isBlank() || maximum < 1
                || window == null || window.isZero() || window.isNegative() || window.getSeconds() < 1) {
            throw new IllegalArgumentException("A valid rate-limit policy is required.");
        }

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

        // Keep the durable bucket table bounded without a separate scheduler. Each
        // accepted request removes at most 100 buckets older than the retention window.
        jdbc.update("""
            DELETE FROM customer_portal_rate_limits
             WHERE ctid IN (
                 SELECT ctid FROM customer_portal_rate_limits
                  WHERE window_started_at < ?
                  ORDER BY window_started_at
                  LIMIT 100
             )
            """, Timestamp.from(now.minus(Duration.ofDays(2))));
    }

    private static byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable.", impossible);
        }
    }
}
