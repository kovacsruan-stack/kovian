package com.kovian.api.customer;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class CustomerPortalRateLimiterTest {
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final CustomerPortalRateLimiter limiter = new CustomerPortalRateLimiter(jdbc);

    @Test
    void rejectsBlankActionWithoutDatabaseAccess() {
        assertThrows(IllegalArgumentException.class,
            () -> limiter.enforce(" ", "203.0.113.10", 5, Duration.ofMinutes(1)));
        verifyNoInteractions(jdbc);
    }

    @Test
    void rejectsBlankIdentityWithoutDatabaseAccess() {
        assertThrows(IllegalArgumentException.class,
            () -> limiter.enforce("portal-login", " ", 5, Duration.ofMinutes(1)));
        verifyNoInteractions(jdbc);
    }

    @Test
    void rejectsInvalidThresholdAndWindowWithoutDatabaseAccess() {
        assertThrows(IllegalArgumentException.class,
            () -> limiter.enforce("portal-login", "203.0.113.10", 0, Duration.ofMinutes(1)));
        assertThrows(IllegalArgumentException.class,
            () -> limiter.enforce("portal-login", "203.0.113.10", 5, Duration.ZERO));
        assertThrows(IllegalArgumentException.class,
            () -> limiter.enforce("portal-login", "203.0.113.10", 5, Duration.ofMillis(500)));
        verifyNoInteractions(jdbc);
    }

    @Test
    void rejectsActionLongerThanDatabaseContractWithoutDatabaseAccess() {
        assertThrows(IllegalArgumentException.class,
            () -> limiter.enforce("a".repeat(49), "203.0.113.10", 5, Duration.ofMinutes(1)));
        verifyNoInteractions(jdbc);
    }
}
