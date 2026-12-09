ALTER TABLE verification_tokens
    DROP CONSTRAINT IF EXISTS uq_vt_user_type_used;

CREATE UNIQUE INDEX IF NOT EXISTS uq_vt_active_user_type
    ON verification_tokens (user_id, token_type)
    WHERE used = false;
