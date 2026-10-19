package com.kovian.api.health;

import java.time.Instant;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Actuator-compatible health endpoint for container orchestrators,
 * load balancers, and external APM tooling.
 *
 * Verifies real PostgreSQL database connectivity before declaring UP.
 * Returns HTTP 200 with {"status":"UP"} when healthy, or
 * HTTP 503 with {"status":"DOWN"} when the database is unreachable.
 * Never leaks database credentials, queries, or connection strings.
 */
@RestController
@RequestMapping("/actuator/health")
public class ActuatorHealthController {
    private final JdbcTemplate jdbc;

    public ActuatorHealthController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> health() {
        boolean dbOk = false;
        try {
            Integer result = jdbc.queryForObject("SELECT 1", Integer.class);
            dbOk = (result != null && result == 1);
        } catch (Exception ignored) {
            dbOk = false;
        }

        if (dbOk) {
            return ResponseEntity.ok(Map.of(
                "status", "UP",
                "components", Map.of(
                    "db", Map.of("status", "UP", "database", "PostgreSQL"),
                    "livenessState", Map.of("status", "UP"),
                    "readinessState", Map.of("status", "UP")
                ),
                "timestamp", Instant.now().toString()
            ));
        } else {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "status", "DOWN",
                "components", Map.of(
                    "db", Map.of("status", "DOWN", "error", "Database connection failed"),
                    "livenessState", Map.of("status", "UP"),
                    "readinessState", Map.of("status", "OUT_OF_SERVICE")
                ),
                "timestamp", Instant.now().toString()
            ));
        }
    }

    @GetMapping("/liveness")
    public ResponseEntity<Map<String, String>> liveness() {
        return ResponseEntity.ok(Map.of("status", "UP"));
    }

    @GetMapping("/readiness")
    public ResponseEntity<Map<String, String>> readiness() {
        try {
            jdbc.queryForObject("SELECT 1", Integer.class);
            return ResponseEntity.ok(Map.of("status", "UP"));
        } catch (Exception ignored) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("status", "OUT_OF_SERVICE"));
        }
    }
}
