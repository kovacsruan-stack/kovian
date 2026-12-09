CREATE TABLE IF NOT EXISTS rk_content_posts (
 id VARCHAR(36) PRIMARY KEY, author_trainer_id VARCHAR(36) NOT NULL, content_type VARCHAR(30) NOT NULL,
 title VARCHAR(220) NOT NULL, body TEXT, media_url TEXT, cover_url TEXT, audience VARCHAR(30) NOT NULL DEFAULT 'CLIENTS',
 status VARCHAR(30) NOT NULL DEFAULT 'DRAFT', published_at TIMESTAMP, created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, last_modified_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_rk_content_posts_feed ON rk_content_posts(status,audience,published_at DESC);

CREATE TABLE IF NOT EXISTS rk_learning_courses (
 id VARCHAR(36) PRIMARY KEY, author_trainer_id VARCHAR(36) NOT NULL, title VARCHAR(220) NOT NULL, description TEXT,
 cover_url TEXT, audience VARCHAR(30) NOT NULL DEFAULT 'CLIENTS', status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, last_modified_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS rk_learning_tracks (
 id VARCHAR(36) PRIMARY KEY, author_trainer_id VARCHAR(36) NOT NULL, title VARCHAR(220) NOT NULL, description TEXT,
 status VARCHAR(30) NOT NULL DEFAULT 'DRAFT', created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS rk_learning_track_courses (
 id VARCHAR(36) PRIMARY KEY, track_id VARCHAR(36) NOT NULL REFERENCES rk_learning_tracks(id) ON DELETE CASCADE,
 course_id VARCHAR(36) NOT NULL REFERENCES rk_learning_courses(id) ON DELETE CASCADE, position INTEGER NOT NULL DEFAULT 1, UNIQUE(track_id,course_id)
);
CREATE TABLE IF NOT EXISTS rk_learning_modules (
 id VARCHAR(36) PRIMARY KEY, course_id VARCHAR(36) NOT NULL REFERENCES rk_learning_courses(id) ON DELETE CASCADE,
 title VARCHAR(220) NOT NULL, description TEXT, position INTEGER NOT NULL DEFAULT 1
);
CREATE TABLE IF NOT EXISTS rk_learning_lessons (
 id VARCHAR(36) PRIMARY KEY, module_id VARCHAR(36) NOT NULL REFERENCES rk_learning_modules(id) ON DELETE CASCADE,
 title VARCHAR(220) NOT NULL, lesson_type VARCHAR(30) NOT NULL DEFAULT 'ARTICLE', body TEXT, media_url TEXT,
 duration_seconds INTEGER, position INTEGER NOT NULL DEFAULT 1, published BOOLEAN NOT NULL DEFAULT FALSE
);
CREATE INDEX IF NOT EXISTS idx_rk_learning_lessons_module ON rk_learning_lessons(module_id,position);

CREATE TABLE IF NOT EXISTS rk_learning_progress (
 id VARCHAR(36) PRIMARY KEY, client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id),
 course_id VARCHAR(36) NOT NULL REFERENCES rk_learning_courses(id) ON DELETE CASCADE,
 lesson_id VARCHAR(36) REFERENCES rk_learning_lessons(id) ON DELETE CASCADE, completed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(client_id,lesson_id)
);
CREATE INDEX IF NOT EXISTS idx_rk_learning_progress_client ON rk_learning_progress(client_id,course_id);

CREATE TABLE IF NOT EXISTS rk_content_comments (
 id VARCHAR(36) PRIMARY KEY, post_id VARCHAR(36) NOT NULL REFERENCES rk_content_posts(id) ON DELETE CASCADE,
 client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id), body TEXT NOT NULL, status VARCHAR(30) NOT NULL DEFAULT 'VISIBLE',
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_rk_content_comments_post ON rk_content_comments(post_id,created_date);

CREATE TABLE IF NOT EXISTS rk_content_moderation (
 id VARCHAR(36) PRIMARY KEY, comment_id VARCHAR(36) NOT NULL REFERENCES rk_content_comments(id) ON DELETE CASCADE,
 moderator_trainer_id VARCHAR(36) NOT NULL, action VARCHAR(30) NOT NULL, reason TEXT, created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS rk_content_notifications (
 id VARCHAR(36) PRIMARY KEY, client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id),
 type VARCHAR(50) NOT NULL, reference_id VARCHAR(36), title VARCHAR(220) NOT NULL, body TEXT,
 read_at TIMESTAMP, created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_rk_content_notifications_client ON rk_content_notifications(client_id,read_at,created_date DESC);

CREATE TABLE IF NOT EXISTS rk_content_consumption (
 id VARCHAR(36) PRIMARY KEY, client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id),
 content_type VARCHAR(30) NOT NULL, content_id VARCHAR(36) NOT NULL, seconds INTEGER NOT NULL DEFAULT 0,
 completed BOOLEAN NOT NULL DEFAULT FALSE, last_seen_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(client_id,content_type,content_id)
);