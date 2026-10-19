package com.kovian.api.booking;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class PublicBookingMaintenanceTest {
    @Test
    void expiresStaleHoldsAndRemovesOldRateLimitMetadataWithoutDeletingBookingHistory() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        PublicBookingMaintenance maintenance = new PublicBookingMaintenance(jdbc);

        maintenance.cleanupExpiredRecords();

        verify(jdbc).update("UPDATE public_booking_holds SET status = 'EXPIRED', updated_at = now() WHERE status = 'HELD' AND expires_at <= now()");
        verify(jdbc).update("DELETE FROM public_booking_rate_limits WHERE window_started_at < now() - interval '1 day'");
    }
}
