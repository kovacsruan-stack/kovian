package com.dev.quikkkk.modules.workout.health;

import org.junit.jupiter.api.Test;
import org.springframework.boot.health.contributor.Status;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Timestamp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class WorkoutExecutionFlowHealthIndicatorTest {

    @Test
    void reportsUpWhenExecutionFlowHasNoStaleSessions() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForObject(contains("status = 'ACTIVE'"), eq(Integer.class))).thenReturn(1);
        when(jdbc.queryForObject(contains("status = 'PAUSED'"), eq(Integer.class))).thenReturn(0);
        when(jdbc.queryForObject(contains("status = 'COMPLETED'"), eq(Integer.class))).thenReturn(3);
        when(jdbc.queryForObject(contains("execution_session_id IS NOT NULL"), eq(Integer.class))).thenReturn(2);
        when(jdbc.queryForObject(contains("status = 'ACTIVE' AND COALESCE"), eq(Integer.class), any(Timestamp.class))).thenReturn(0);
        when(jdbc.queryForObject(contains("status = 'PAUSED' AND COALESCE"), eq(Integer.class), any(Timestamp.class))).thenReturn(0);

        var indicator = new WorkoutExecutionFlowHealthIndicator(jdbc, 180, 1440);
        var health = indicator.health();

        assertThat(health.getStatus()).isEqualTo(Status.UP);
        assertThat(health.getDetails()).containsEntry("active", 1).containsEntry("completedLast24h", 3);
    }

    @Test
    void reportsDegradedWhenAnExecutionIsStale() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForObject(contains("status = 'ACTIVE'"), eq(Integer.class))).thenReturn(1);
        when(jdbc.queryForObject(contains("status = 'PAUSED'"), eq(Integer.class))).thenReturn(0);
        when(jdbc.queryForObject(contains("status = 'COMPLETED'"), eq(Integer.class))).thenReturn(0);
        when(jdbc.queryForObject(contains("execution_session_id IS NOT NULL"), eq(Integer.class))).thenReturn(0);
        when(jdbc.queryForObject(contains("status = 'ACTIVE' AND COALESCE"), eq(Integer.class), any(Timestamp.class))).thenReturn(1);
        when(jdbc.queryForObject(contains("status = 'PAUSED' AND COALESCE"), eq(Integer.class), any(Timestamp.class))).thenReturn(0);

        var indicator = new WorkoutExecutionFlowHealthIndicator(jdbc, 180, 1440);
        var health = indicator.health();

        assertThat(health.getStatus().getCode()).isEqualTo("DEGRADED");
        assertThat(health.getDetails()).containsEntry("staleActive", 1);
    }

    @Test
    void reportsDownWhenTheDatabaseCheckFails() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForObject(anyString(), eq(Integer.class))).thenThrow(new RuntimeException("db unavailable"));

        var indicator = new WorkoutExecutionFlowHealthIndicator(jdbc, 180, 1440);
        var health = indicator.health();

        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        assertThat(health.getDetails()).containsEntry("error", "workout execution flow health check failed");
    }
}
