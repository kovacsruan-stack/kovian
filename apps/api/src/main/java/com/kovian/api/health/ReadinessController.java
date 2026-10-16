package com.kovian.api.health;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/**
 * Readiness probe. Unlike liveness, readiness verifies the database is reachable.
 * Error responses intentionally do not expose connection strings or driver details.
 */
@RestController
@RequestMapping("/api/health")
public class ReadinessController {
    private final JdbcTemplate jdbc;

    public ReadinessController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/ready")
    public Map<String, String> ready() {
        try {
            jdbc.queryForObject("SELECT 1", Integer.class);
            return Map.of("status", "ready", "service", "kovian-api", "database", "available");
        } catch (Exception ignored) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service is not ready.");
        }
    }
}
