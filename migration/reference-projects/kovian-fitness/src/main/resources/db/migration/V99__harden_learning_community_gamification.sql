-- Learning, community and gamification invariants.
DO $$
BEGIN
 IF EXISTS (
   SELECT 1 FROM challenge_participants
   WHERE completed=true AND progress<100
 ) THEN RAISE EXCEPTION 'Completed challenge participant below completion threshold'; END IF;
 IF EXISTS (
   SELECT 1 FROM challenge_participants cp
   JOIN challenges c ON c.id=cp.challenge_id
   WHERE cp.completed=true AND cp.progress<100
 ) THEN RAISE EXCEPTION 'Invalid challenge completion state'; END IF;
 IF EXISTS (
   SELECT 1 FROM course_lesson_progress
   WHERE completed=true AND completed_at IS NULL
 ) THEN RAISE EXCEPTION 'Invalid course lesson completion state'; END IF;
 IF EXISTS (
   SELECT 1 FROM gamification_accounts
   WHERE points<0 OR level<1 OR current_streak_days<0 OR best_streak_days<0
 ) THEN RAISE EXCEPTION 'Invalid gamification account state'; END IF;
END $$;

ALTER TABLE challenge_participants
 ADD CONSTRAINT ck_challenge_completed_threshold_v99
 CHECK (completed=false OR progress>=100) NOT VALID;
ALTER TABLE challenge_participants
 VALIDATE CONSTRAINT ck_challenge_completed_threshold_v99;

CREATE INDEX IF NOT EXISTS idx_course_progress_user_completed
 ON course_lesson_progress(user_id,completed,completed_at DESC,lesson_id);

CREATE INDEX IF NOT EXISTS idx_challenge_participants_client_progress
 ON challenge_participants(client_id,completed,joined_at DESC);

CREATE INDEX IF NOT EXISTS idx_gamification_events_account_date
 ON gamification_events(account_id,created_date DESC,id DESC);

CREATE INDEX IF NOT EXISTS idx_gamification_accounts_client_level
 ON gamification_accounts(client_id,level DESC,points DESC);


CREATE OR REPLACE FUNCTION update_gamification_streak()
RETURNS TRIGGER AS $$
DECLARE
 v_client_id VARCHAR(36);
 v_current INTEGER;
 v_best INTEGER;
BEGIN
 SELECT client_id INTO v_client_id FROM gamification_accounts WHERE id=NEW.account_id;
 IF v_client_id IS NULL THEN RETURN NEW; END IF;

 INSERT INTO client_streaks(id,client_id,current_streak,best_streak,last_activity_date)
 VALUES(md5(random()::text || clock_timestamp()::text),v_client_id,1,1,CURRENT_DATE)
 ON CONFLICT(client_id) DO UPDATE SET
   current_streak=CASE
     WHEN client_streaks.last_activity_date=CURRENT_DATE THEN client_streaks.current_streak
     WHEN client_streaks.last_activity_date=CURRENT_DATE-1 THEN client_streaks.current_streak+1
     ELSE 1
   END,
   best_streak=GREATEST(
     client_streaks.best_streak,
     CASE
       WHEN client_streaks.last_activity_date=CURRENT_DATE THEN client_streaks.current_streak
       WHEN client_streaks.last_activity_date=CURRENT_DATE-1 THEN client_streaks.current_streak+1
       ELSE 1
     END
   ),
   last_activity_date=CURRENT_DATE;

 SELECT current_streak,best_streak INTO v_current,v_best FROM client_streaks WHERE client_id=v_client_id;
 UPDATE gamification_accounts
 SET current_streak_days=v_current,best_streak_days=GREATEST(best_streak_days,v_current)
 WHERE id=NEW.account_id;
 RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_gamification_streak ON gamification_events;
CREATE TRIGGER trg_gamification_streak
AFTER INSERT ON gamification_events
FOR EACH ROW EXECUTE FUNCTION update_gamification_streak();
