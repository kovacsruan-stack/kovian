package com.kovian.api.booking;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Keeps short-lived public booking reservations and rate-limit metadata bounded over time. */
@Component
public class PublicBookingMaintenance {
    private final JdbcTemplate jdbc;

    public PublicBookingMaintenance(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Scheduled(fixedDelayString = "${kovian.public-booking.cleanup-interval-ms:60000}", initialDelayString = "${kovian.public-booking.cleanup-initial-delay-ms:30000}")
    @Transactional
    public void cleanupExpiredRecords() {
        jdbc.update("UPDATE public_booking_holds SET status = 'EXPIRED', updated_at = now() WHERE status = 'HELD' AND expires_at <= now()");
        jdbc.update("DELETE FROM public_booking_rate_limits WHERE window_started_at < now() - interval '1 day'");
    }
}
