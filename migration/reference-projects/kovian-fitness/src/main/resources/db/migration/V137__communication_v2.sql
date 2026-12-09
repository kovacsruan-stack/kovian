ALTER TABLE conversations ADD COLUMN IF NOT EXISTS title VARCHAR(180);
ALTER TABLE conversations ADD COLUMN IF NOT EXISTS conversation_type VARCHAR(40) NOT NULL DEFAULT 'DIRECT';
ALTER TABLE conversations ADD COLUMN IF NOT EXISTS assigned_user_id VARCHAR(36);
ALTER TABLE conversations ADD COLUMN IF NOT EXISTS last_message_at TIMESTAMP;
ALTER TABLE conversations ADD COLUMN IF NOT EXISTS closed_at TIMESTAMP;
ALTER TABLE conversations ADD COLUMN IF NOT EXISTS metadata JSONB;
ALTER TABLE chat_messages ADD COLUMN IF NOT EXISTS message_type VARCHAR(30) NOT NULL DEFAULT 'TEXT';
ALTER TABLE chat_messages ADD COLUMN IF NOT EXISTS reply_to_message_id VARCHAR(36);
ALTER TABLE chat_messages ADD COLUMN IF NOT EXISTS edited_at TIMESTAMP;
ALTER TABLE chat_messages ADD COLUMN IF NOT EXISTS attachment_url TEXT;
ALTER TABLE chat_messages ADD COLUMN IF NOT EXISTS attachment_name VARCHAR(255);
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname='ck_conversation_type') THEN
        ALTER TABLE conversations ADD CONSTRAINT ck_conversation_type
            CHECK (conversation_type IN ('DIRECT','SUPPORT','TEAM'));
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname='ck_message_type') THEN
        ALTER TABLE chat_messages ADD CONSTRAINT ck_message_type
            CHECK (message_type IN ('TEXT','IMAGE','FILE','SYSTEM'));
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname='fk_chat_reply') THEN
        ALTER TABLE chat_messages ADD CONSTRAINT fk_chat_reply
            FOREIGN KEY (reply_to_message_id) REFERENCES chat_messages(id);
    END IF;
END $$;
CREATE INDEX IF NOT EXISTS idx_conversation_type_active ON conversations(conversation_type,active,last_message_at DESC);
CREATE INDEX IF NOT EXISTS idx_conversation_assigned ON conversations(assigned_user_id,active,last_message_at DESC);
CREATE INDEX IF NOT EXISTS idx_chat_unread ON chat_messages(conversation_id,sender_id,read_at);
CREATE INDEX IF NOT EXISTS idx_chat_reply ON chat_messages(reply_to_message_id);
