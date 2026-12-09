package com.dev.quikkkk.core.idempotency;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;

@Service
public class ApiIdempotencyService {
    public enum Claim { ACQUIRED, COMPLETED, CONFLICT }

    private final NamedParameterJdbcTemplate jdbc;

    public ApiIdempotencyService(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Atomically claims a key for an actor/operation.
     *
     * An expired record is replaced inside the same INSERT ... ON CONFLICT
     * statement, so callers do not have to wait for the daily cleanup job
     * before a key can be reused.
     */
    public Claim claim(String key, String actor, String method, String path, Duration ttl) {
        long ttlSeconds = Math.max(1, ttl.toSeconds());

        String sql = """
            INSERT INTO api_idempotency_keys(
                id,idempotency_key,actor_key,http_method,request_path,status,expires_at
            )
            VALUES(
                :id,:key,:actor,:method,:path,'IN_PROGRESS',
                CURRENT_TIMESTAMP + (:ttl * INTERVAL '1 second')
            )
            ON CONFLICT (idempotency_key,actor_key) DO UPDATE SET
                id=EXCLUDED.id,
                http_method=EXCLUDED.http_method,
                request_path=EXCLUDED.request_path,
                status='IN_PROGRESS',
                response_status=NULL,
                expires_at=EXCLUDED.expires_at
            WHERE api_idempotency_keys.expires_at < CURRENT_TIMESTAMP
            """;

        int changed = jdbc.update(sql,
            new MapSqlParameterSource()
                .addValue("id", UUID.randomUUID())
                .addValue("key", key)
                .addValue("actor", actor)
                .addValue("method", method)
                .addValue("path", path)
                .addValue("ttl", ttlSeconds));

        if (changed == 1) {
            return Claim.ACQUIRED;
        }

        var rows = jdbc.query(
            """
            SELECT http_method,request_path,status
            FROM api_idempotency_keys
            WHERE idempotency_key=:key AND actor_key=:actor
            """,
            new MapSqlParameterSource()
                .addValue("key", key)
                .addValue("actor", actor),
            (rs, n) -> new String[]{rs.getString(1), rs.getString(2), rs.getString(3)}
        );

        if (rows.isEmpty()) {
            return Claim.CONFLICT;
        }

        var row = rows.get(0);
        if (!method.equals(row[0]) || !path.equals(row[1])) {
            return Claim.CONFLICT;
        }
        if ("SUCCEEDED".equals(row[2])) {
            return Claim.COMPLETED;
        }
        return Claim.CONFLICT;
    }

    public void complete(String key, String actor, int status) {
        jdbc.update(
            """
            UPDATE api_idempotency_keys
            SET status='SUCCEEDED',response_status=:status
            WHERE idempotency_key=:key
              AND actor_key=:actor
              AND status='IN_PROGRESS'
            """,
            new MapSqlParameterSource()
                .addValue("key", key)
                .addValue("actor", actor)
                .addValue("status", status));
    }

    public void fail(String key, String actor) {
        jdbc.update(
            """
            UPDATE api_idempotency_keys
            SET status='FAILED'
            WHERE idempotency_key=:key
              AND actor_key=:actor
              AND status='IN_PROGRESS'
            """,
            new MapSqlParameterSource()
                .addValue("key", key)
                .addValue("actor", actor));
    }

    public int cleanupExpired() {
        return jdbc.update(
            "DELETE FROM api_idempotency_keys WHERE expires_at<CURRENT_TIMESTAMP",
            new MapSqlParameterSource());
    }
}
