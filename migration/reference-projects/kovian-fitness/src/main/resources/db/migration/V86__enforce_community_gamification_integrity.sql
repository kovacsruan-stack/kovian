-- Community, challenges and gamification workflow integrity.
DO $$
BEGIN
 IF EXISTS(SELECT 1 FROM community_posts WHERE btrim(content)='') THEN RAISE EXCEPTION 'Invalid community post'; END IF;
 IF EXISTS(SELECT 1 FROM community_comments WHERE btrim(content)='') THEN RAISE EXCEPTION 'Invalid community comment'; END IF;
 IF EXISTS(SELECT 1 FROM challenges WHERE ends_at<=starts_at OR points<0) THEN RAISE EXCEPTION 'Invalid challenge'; END IF;
 IF EXISTS(SELECT 1 FROM challenge_participants WHERE progress<0) THEN RAISE EXCEPTION 'Invalid challenge progress'; END IF;
 IF EXISTS(SELECT 1 FROM gamification_accounts WHERE points<0 OR level<1 OR current_streak_days<0 OR best_streak_days<0) THEN RAISE EXCEPTION 'Invalid gamification account'; END IF;
 IF EXISTS(SELECT 1 FROM gamification_events WHERE points<0) THEN RAISE EXCEPTION 'Invalid gamification event'; END IF;
END $$;

ALTER TABLE community_posts ADD CONSTRAINT ck_community_post_content_not_blank_v86 CHECK (btrim(content)<>'') NOT VALID;
ALTER TABLE community_posts VALIDATE CONSTRAINT ck_community_post_content_not_blank_v86;
ALTER TABLE community_comments ADD CONSTRAINT ck_community_comment_content_not_blank_v86 CHECK (btrim(content)<>'') NOT VALID;
ALTER TABLE community_comments VALIDATE CONSTRAINT ck_community_comment_content_not_blank_v86;

CREATE INDEX IF NOT EXISTS idx_challenges_active_window ON challenges(active,starts_at,ends_at);
CREATE INDEX IF NOT EXISTS idx_gamification_events_source_lookup ON gamification_events(account_id,event_type,source_key);
CREATE INDEX IF NOT EXISTS idx_benefit_redemptions_client ON benefit_redemptions(client_id,redeemed_at DESC);
