package com.kovian.api.health;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

class HealthEndpointsTest {

    @Test
    void apiHealthLivenessReturnsOk() {
        HealthController controller = new HealthController();
        Map<String, String> response = controller.health();
        assertEquals("ok", response.get("status"));
        assertEquals("kovian-api", response.get("service"));
        assertNotNull(response.get("timestamp"));
    }

    @Test
    void apiHealthReadinessReturnsReadyWhenDatabaseAvailable() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForObject(eq("SELECT 1"), eq(Integer.class))).thenReturn(1);

        ReadinessController controller = new ReadinessController(jdbc);
        Map<String, String> response = controller.ready();
        assertEquals("ready", response.get("status"));
        assertEquals("available", response.get("database"));
    }

    @Test
    void apiHealthReadinessFailsWithServiceUnavailableWhenDatabaseFails() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForObject(eq("SELECT 1"), eq(Integer.class)))
            .thenThrow(new DataAccessResourceFailureException("PostgreSQL connection failure"));

        ReadinessController controller = new ReadinessController(jdbc);
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, controller::ready);
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatusCode());
        assertEquals("Service is not ready.", ex.getReason());
    }

    @Test
    void actuatorHealthReturnsUpWhenDatabaseAvailable() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForObject(eq("SELECT 1"), eq(Integer.class))).thenReturn(1);

        ActuatorHealthController controller = new ActuatorHealthController(jdbc);
        ResponseEntity<Map<String, Object>> response = controller.health();
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("UP", response.getBody().get("status"));

        @SuppressWarnings("unchecked")
        Map<String, Object> components = (Map<String, Object>) response.getBody().get("components");
        assertNotNull(components);

        @SuppressWarnings("unchecked")
        Map<String, Object> db = (Map<String, Object>) components.get("db");
        assertEquals("UP", db.get("status"));
    }

    @Test
    void actuatorHealthReturnsDownWhenDatabaseFailsNeverFakeUp() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForObject(eq("SELECT 1"), eq(Integer.class)))
            .thenThrow(new DataAccessResourceFailureException("Connection refused"));

        ActuatorHealthController controller = new ActuatorHealthController(jdbc);
        ResponseEntity<Map<String, Object>> response = controller.health();
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertEquals("DOWN", response.getBody().get("status"));

        @SuppressWarnings("unchecked")
        Map<String, Object> components = (Map<String, Object>) response.getBody().get("components");
        assertNotNull(components);

        @SuppressWarnings("unchecked")
        Map<String, Object> db = (Map<String, Object>) components.get("db");
        assertEquals("DOWN", db.get("status"));
    }

    @Test
    void actuatorLivenessAndReadinessReflectActualState() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForObject(eq("SELECT 1"), eq(Integer.class))).thenReturn(1);

        ActuatorHealthController controller = new ActuatorHealthController(jdbc);
        assertEquals("UP", controller.liveness().getBody().get("status"));
        assertEquals("UP", controller.readiness().getBody().get("status"));

        when(jdbc.queryForObject(eq("SELECT 1"), eq(Integer.class)))
            .thenThrow(new DataAccessResourceFailureException("Network down"));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, controller.readiness().getStatusCode());
        assertEquals("OUT_OF_SERVICE", controller.readiness().getBody().get("status"));
    }
}
