package com.kovian.api.health;

import java.time.Instant;
import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Dependency readiness probe. It intentionally exposes no database exception details. */
@RestController
@RequestMapping("/api/health")
public class ReadinessController {
    private final JdbcTemplate jdbc;

    public ReadinessController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/ready")
    public ResponseEntity<Map<String, String>> readiness() {
        try {
            Integer result = jdbc.queryForObject("SELECT 1", Integer.class);
            if (result == null || result != 1) {
                return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("status", "not_ready", "service", "kovian-api", "timestamp", Instant.now().toString()));
            }
            return ResponseEntity.ok(Map.of("status", "ready", "service", "kovian-api", "dependency", "database",
                "timestamp", Instant.now().toString()));
        } catch (DataAccessException exception) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("status", "not_ready", "service", "kovian-api", "timestamp", Instant.now().toString()));
        }
    }
}
