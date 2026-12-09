CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE TABLE IF NOT EXISTS conversation_participants (
 id VARCHAR(36) PRIMARY KEY,
 conversation_id VARCHAR(36) NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
 user_id VARCHAR(36) NOT NULL REFERENCES users(id),
 participant_role VARCHAR(30) NOT NULL DEFAULT 'MEMBER',
 joined_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 left_at TIMESTAMP NULL,
 UNIQUE(conversation_id,user_id),
 CONSTRAINT ck_conversation_participant_role CHECK (participant_role IN ('MEMBER','OWNER','ASSIGNEE'))
);
INSERT INTO conversation_participants(id,conversation_id,user_id,participant_role)
SELECT gen_random_uuid()::text,c.id,c.user_a_id,'OWNER' FROM conversations c
WHERE NOT EXISTS (SELECT 1 FROM conversation_participants p WHERE p.conversation_id=c.id AND p.user_id=c.user_a_id);
INSERT INTO conversation_participants(id,conversation_id,user_id,participant_role)
SELECT gen_random_uuid()::text,c.id,c.user_b_id,'MEMBER' FROM conversations c
WHERE NOT EXISTS (SELECT 1 FROM conversation_participants p WHERE p.conversation_id=c.id AND p.user_id=c.user_b_id);
CREATE INDEX IF NOT EXISTS idx_conversation_participant_user ON conversation_participants(user_id,left_at,conversation_id);
CREATE INDEX IF NOT EXISTS idx_conversation_participant_conversation ON conversation_participants(conversation_id,left_at,user_id);
CREATE INDEX IF NOT EXISTS idx_conversation_search ON conversations(conversation_type,active,last_message_at DESC);