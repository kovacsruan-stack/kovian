package com.kovian.api.health;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;

import org.springframework.jdbc.core.JdbcTemplate;

class ReadinessControllerTest {
    @Test
    void reportsReadyWhenDatabaseResponds() {
        JdbcTemplate jdbc = org.mockito.Mockito.mock(JdbcTemplate.class);
        when(jdbc.queryForObject("SELECT 1", Integer.class)).thenReturn(1);
        var response = new ReadinessController(jdbc).readiness();
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("ready", response.getBody().get("status"));
    }

    @Test
    void returnsServiceUnavailableWithoutLeakingDatabaseErrors() {
        JdbcTemplate jdbc = org.mockito.Mockito.mock(JdbcTemplate.class);
        when(jdbc.queryForObject("SELECT 1", Integer.class))
            .thenThrow(new DataAccessResourceFailureException("private host and password details"));
        var response = new ReadinessController(jdbc).readiness();
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertEquals("not_ready", response.getBody().get("status"));
        assertEquals(false, response.getBody().containsKey("error"));
        assertEquals(false, response.getBody().toString().contains("private host"));
    }
}
