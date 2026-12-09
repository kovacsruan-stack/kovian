-- Community and gamification workflow invariants.
DO $$
BEGIN
 IF EXISTS (
   SELECT 1 FROM gamification_events
   WHERE source_key IS NOT NULL
   GROUP BY account_id,event_type,source_key
   HAVING COUNT(*)>1
 ) THEN RAISE EXCEPTION 'Duplicate gamification event source keys'; END IF;
 IF EXISTS (SELECT 1 FROM community_posts WHERE content IS NULL OR btrim(content)='') THEN RAISE EXCEPTION 'Invalid community post'; END IF;
 IF EXISTS (SELECT 1 FROM community_comments WHERE content IS NULL OR btrim(content)='') THEN RAISE EXCEPTION 'Invalid community comment'; END IF;
 IF EXISTS (SELECT 1 FROM challenges WHERE ends_at<=starts_at OR points<0) THEN RAISE EXCEPTION 'Invalid challenge'; END IF;
 IF EXISTS (SELECT 1 FROM challenge_participants WHERE progress<0) THEN RAISE EXCEPTION 'Invalid challenge participant'; END IF;
END $$;

ALTER TABLE community_posts ADD CONSTRAINT ck_community_post_content_not_blank CHECK (btrim(content)<>'') NOT VALID;
ALTER TABLE community_posts VALIDATE CONSTRAINT ck_community_post_content_not_blank;
ALTER TABLE community_comments ADD CONSTRAINT ck_community_comment_content_not_blank CHECK (btrim(content)<>'') NOT VALID;
ALTER TABLE community_comments VALIDATE CONSTRAINT ck_community_comment_content_not_blank;

CREATE UNIQUE INDEX IF NOT EXISTS uq_gamification_event_source
 ON gamification_events(account_id,event_type,source_key)
 WHERE source_key IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_community_posts_visibility_date
 ON community_posts(visibility,created_date DESC,id DESC);

CREATE INDEX IF NOT EXISTS idx_community_reactions_post
 ON community_reactions(post_id,created_date DESC);

CREATE INDEX IF NOT EXISTS idx_challenge_participants_challenge_client
 ON challenge_participants(challenge_id,client_id);

CREATE INDEX IF NOT EXISTS idx_gamification_accounts_points
 ON gamification_accounts(points DESC);
