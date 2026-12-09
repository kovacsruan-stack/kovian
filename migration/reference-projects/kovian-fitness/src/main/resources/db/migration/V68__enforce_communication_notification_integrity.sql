-- Communication and notification integrity hardening.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM conversations WHERE user_a_id = user_b_id) THEN
        RAISE EXCEPTION 'conversations contains self-conversations';
    END IF;
    IF EXISTS (SELECT 1 FROM chat_messages WHERE content IS NULL OR btrim(content) = '') THEN
        RAISE EXCEPTION 'chat_messages contains blank content';
    END IF;
    IF EXISTS (SELECT 1 FROM notifications WHERE is_read = true AND read_at IS NULL) THEN
        RAISE EXCEPTION 'read notifications must have read_at';
    END IF;
    IF EXISTS (SELECT 1 FROM notifications WHERE is_read = false AND read_at IS NOT NULL) THEN
        RAISE EXCEPTION 'unread notifications cannot have read_at';
    END IF;
    IF EXISTS (SELECT 1 FROM notifications WHERE sent = true AND sent_at IS NULL) THEN
        RAISE EXCEPTION 'sent notifications must have sent_at';
    END IF;
    IF EXISTS (SELECT 1 FROM notifications WHERE sent = false AND sent_at IS NOT NULL) THEN
        RAISE EXCEPTION 'unsent notifications cannot have sent_at';
    END IF;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS uq_conversation_users
    ON conversations (LEAST(user_a_id, user_b_id), GREATEST(user_a_id, user_b_id));

CREATE INDEX IF NOT EXISTS idx_notification_scheduled_dispatch
    ON notifications (sent, scheduled_for)
    WHERE sent = false AND scheduled_for IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_notification_recipient_unread_created
    ON notifications (recipient_id, is_read, created_date DESC);

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_conversation_distinct_users') THEN
        ALTER TABLE conversations ADD CONSTRAINT ck_conversation_distinct_users CHECK (user_a_id <> user_b_id);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_chat_message_content_not_blank') THEN
        ALTER TABLE chat_messages ADD CONSTRAINT ck_chat_message_content_not_blank CHECK (btrim(content) <> '');
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_notification_read_consistency') THEN
        ALTER TABLE notifications ADD CONSTRAINT ck_notification_read_consistency CHECK ((is_read = true AND read_at IS NOT NULL) OR (is_read = false AND read_at IS NULL));
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_notification_sent_consistency') THEN
        ALTER TABLE notifications ADD CONSTRAINT ck_notification_sent_consistency CHECK ((sent = true AND sent_at IS NOT NULL) OR (sent = false AND sent_at IS NULL));
    END IF;
END $$;
