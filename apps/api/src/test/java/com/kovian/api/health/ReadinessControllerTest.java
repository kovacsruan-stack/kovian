package com.kovian.api.health;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.CannotGetJdbcConnectionException;
import org.springframework.web.server.ResponseStatusException;

class ReadinessControllerTest {
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final ReadinessController controller = new ReadinessController(jdbc);

    @Test
    void reportsReadyOnlyWhenDatabaseQuerySucceeds() {
        when(jdbc.queryForObject("SELECT 1", Integer.class)).thenReturn(1);

        var response = controller.ready();

        assertEquals("ready", response.get("status"));
        assertEquals("available", response.get("database"));
    }

    @Test
    void hidesDatabaseFailureDetailsAndReturnsServiceUnavailable() {
        when(jdbc.queryForObject("SELECT 1", Integer.class))
            .thenThrow(new CannotGetJdbcConnectionException("private connection details"));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, controller::ready);

        assertEquals(503, exception.getStatusCode().value());
        assertEquals("Service is not ready.", exception.getReason());
        org.junit.jupiter.api.Assertions.assertFalse(
            exception.getMessage().contains("private connection details"),
            "readiness errors must not expose database connection details"
        );
    }
}
