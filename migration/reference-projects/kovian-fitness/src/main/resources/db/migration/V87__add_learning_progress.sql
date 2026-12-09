-- Learning journey progress and course access.
CREATE TABLE IF NOT EXISTS course_lesson_progress (
 id VARCHAR(36) PRIMARY KEY,
 user_id VARCHAR(36) NOT NULL REFERENCES users(id) ON DELETE CASCADE,
 lesson_id VARCHAR(36) NOT NULL REFERENCES course_lessons(id) ON DELETE CASCADE,
 completed BOOLEAN NOT NULL DEFAULT FALSE,
 completed_at TIMESTAMP,
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CONSTRAINT uq_course_lesson_progress_user_lesson UNIQUE(user_id,lesson_id),
 CONSTRAINT ck_course_lesson_progress_consistency CHECK (
   (completed=true AND completed_at IS NOT NULL) OR (completed=false AND completed_at IS NULL)
 )
);

DO $$
BEGIN
 IF EXISTS(SELECT 1 FROM course_lesson_progress WHERE completed=true AND completed_at IS NULL) THEN
  RAISE EXCEPTION 'Invalid course lesson progress';
 END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_course_lesson_progress_user ON course_lesson_progress(user_id,completed,completed_at DESC);
CREATE INDEX IF NOT EXISTS idx_course_lesson_progress_lesson ON course_lesson_progress(lesson_id,completed);
