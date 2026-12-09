package com.dev.quikkkk.modules.workout.health;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Component("workoutExecutionFlow")
public class WorkoutExecutionFlowHealthIndicator implements HealthIndicator {
    private final JdbcTemplate jdbc;
    private final long activeStaleMinutes;
    private final long pausedStaleMinutes;

    public WorkoutExecutionFlowHealthIndicator(
            JdbcTemplate jdbc,
            @Value("${app.workout.execution-active-stale-minutes:180}") long activeStaleMinutes,
            @Value("${app.workout.execution-paused-stale-minutes:1440}") long pausedStaleMinutes) {
        this.jdbc = jdbc;
        this.activeStaleMinutes = activeStaleMinutes;
        this.pausedStaleMinutes = pausedStaleMinutes;
    }

    @Override
    public Health health() {
        try {
            Integer active = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM workout_execution_sessions WHERE status = 'ACTIVE'",
                    Integer.class);
            Integer paused = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM workout_execution_sessions WHERE status = 'PAUSED'",
                    Integer.class);
            Integer completed24h = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM workout_execution_sessions WHERE status = 'COMPLETED' AND completed_at >= CURRENT_TIMESTAMP - INTERVAL '24 hours'",
                    Integer.class);
            Integer feedback24h = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM workout_feedbacks WHERE execution_session_id IS NOT NULL AND created_date >= CURRENT_TIMESTAMP - INTERVAL '24 hours'",
                    Integer.class);

            LocalDateTime activeCutoff = LocalDateTime.now().minusMinutes(activeStaleMinutes);
            LocalDateTime pausedCutoff = LocalDateTime.now().minusMinutes(pausedStaleMinutes);
            Integer staleActive = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM workout_execution_sessions " +
                            "WHERE status = 'ACTIVE' AND COALESCE(last_heartbeat_at, started_at) < ?",
                    Integer.class, Timestamp.valueOf(activeCutoff));
            Integer stalePaused = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM workout_execution_sessions " +
                            "WHERE status = 'PAUSED' AND COALESCE(last_heartbeat_at, started_at) < ?",
                    Integer.class, Timestamp.valueOf(pausedCutoff));

            Map<String, Object> details = new LinkedHashMap<>();
            details.put("active", value(active));
            details.put("paused", value(paused));
            details.put("completedLast24h", value(completed24h));
            details.put("feedbackLast24h", value(feedback24h));
            details.put("staleActive", value(staleActive));
            details.put("stalePaused", value(stalePaused));

            if (value(staleActive) > 0 || value(stalePaused) > 0) {
                return Health.status("DEGRADED").withDetails(details).build();
            }
            return Health.up().withDetails(details).build();
        } catch (Exception e) {
            return Health.down()
                    .withDetail("error", "workout execution flow health check failed")
                    .build();
        }
    }

    private int value(Integer value) {
        return value == null ? 0 : value;
    }
}
