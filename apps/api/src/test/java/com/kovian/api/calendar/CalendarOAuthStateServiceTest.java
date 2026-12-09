package com.kovian.api.calendar;

import static org.assertj.core.api.Assertions.*;
import com.kovian.api.calendar.security.CalendarOAuthStateService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class CalendarOAuthStateServiceTest {
    @Test void bindsStateToTenantProviderAndSubjectAndConsumesItOnce() {
        var service = new CalendarOAuthStateService(Clock.fixed(Instant.parse("2026-11-10T12:00:00Z"), ZoneOffset.UTC));
        var challenge = service.create("GOOGLE", "tenant-1", "user-1");
        assertThat(challenge.codeChallengeMethod()).isEqualTo("S256");
        assertThat(challenge.codeChallenge()).isNotBlank();
        assertThat(service.consume(challenge.state(), "GOOGLE", "tenant-1", "user-1")).hasSize(64);
        assertThatThrownBy(() -> service.consume(challenge.state(), "GOOGLE", "tenant-1", "user-1"))
            .isInstanceOf(SecurityException.class);
    }

    @Test void rejectsCrossTenantAndCrossProviderState() {
        var service = new CalendarOAuthStateService();
        var challenge = service.create("OUTLOOK", "tenant-1", "user-1");
        assertThatThrownBy(() -> service.consume(challenge.state(), "OUTLOOK", "tenant-2", "user-1"))
            .isInstanceOf(SecurityException.class);
        assertThatThrownBy(() -> service.consume(challenge.state(), "GOOGLE", "tenant-1", "user-1"))
            .isInstanceOf(SecurityException.class);
    }

    @Test void rejectsExpiredState() {
        var clock = Clock.fixed(Instant.parse("2026-11-10T12:00:00Z"), ZoneOffset.UTC);
        var service = new CalendarOAuthStateService(clock);
        var challenge = service.create("GOOGLE", "tenant-1", "user-1");
        var expiredService = new CalendarOAuthStateService(Clock.fixed(Instant.parse("2026-11-10T12:11:00Z"), ZoneOffset.UTC));
        assertThatThrownBy(() -> expiredService.consume(challenge.state(), "GOOGLE", "tenant-1", "user-1"))
            .isInstanceOf(SecurityException.class);
    }
}
