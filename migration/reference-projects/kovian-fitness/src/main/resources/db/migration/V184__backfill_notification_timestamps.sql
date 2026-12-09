-- Normalize legacy notification state for databases that already passed V68.
UPDATE notifications
SET read_at = COALESCE(read_at, created_date)
WHERE is_read = TRUE
  AND read_at IS NULL;

UPDATE notifications
SET sent_at = COALESCE(sent_at, created_date)
WHERE sent = TRUE
  AND sent_at IS NULL;
