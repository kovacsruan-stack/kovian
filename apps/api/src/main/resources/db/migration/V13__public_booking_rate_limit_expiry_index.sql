-- Supports bounded cleanup of old hashed-client throttling rows without scanning the full table.
CREATE INDEX idx_public_booking_rate_limits_window_started
    ON public_booking_rate_limits(window_started_at);