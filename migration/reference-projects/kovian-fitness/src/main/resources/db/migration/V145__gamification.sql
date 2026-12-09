CREATE TABLE IF NOT EXISTS gamification_profiles (
 id VARCHAR(36) PRIMARY KEY, client_id VARCHAR(36) NOT NULL UNIQUE REFERENCES client_profiles(id),
 total_points BIGINT NOT NULL DEFAULT 0, current_streak INTEGER NOT NULL DEFAULT 0,
 longest_streak INTEGER NOT NULL DEFAULT 0, level INTEGER NOT NULL DEFAULT 1,
 opt_out BOOLEAN NOT NULL DEFAULT FALSE, last_activity_date DATE,
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, last_modified_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_gamification_points ON gamification_profiles(opt_out,total_points DESC);

CREATE TABLE IF NOT EXISTS gamification_events (
 id VARCHAR(36) PRIMARY KEY, client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id),
 event_type VARCHAR(60) NOT NULL, source VARCHAR(80) NOT NULL, reference_id VARCHAR(120),
 event_date DATE NOT NULL DEFAULT CURRENT_DATE, points INTEGER NOT NULL,
 event_hash VARCHAR(128) NOT NULL UNIQUE, metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
 created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
-- gamification_events already exists from V73 with account_id/created_date; preserve that contract.
CREATE INDEX IF NOT EXISTS idx_gamification_events_client_date ON gamification_events(account_id,created_date DESC);
CREATE INDEX IF NOT EXISTS idx_gamification_events_type ON gamification_events(event_type,created_date DESC);

CREATE TABLE IF NOT EXISTS gamification_badges (
 id VARCHAR(36) PRIMARY KEY, code VARCHAR(80) NOT NULL UNIQUE, name VARCHAR(120) NOT NULL,
 description TEXT NOT NULL, icon VARCHAR(80), threshold_points INTEGER,
 threshold_streak INTEGER, active BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE TABLE IF NOT EXISTS gamification_client_badges (
 id VARCHAR(36) PRIMARY KEY, client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id),
 badge_id VARCHAR(36) NOT NULL REFERENCES gamification_badges(id), awarded_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(client_id,badge_id)
);

CREATE TABLE IF NOT EXISTS gamification_challenges (
 id VARCHAR(36) PRIMARY KEY, trainer_id VARCHAR(36), name VARCHAR(160) NOT NULL, description TEXT,
 starts_on DATE NOT NULL, ends_on DATE NOT NULL, target_points INTEGER NOT NULL DEFAULT 100,
 active BOOLEAN NOT NULL DEFAULT TRUE, created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CHECK(ends_on>=starts_on AND target_points>0)
);
CREATE TABLE IF NOT EXISTS gamification_challenge_participants (
 id VARCHAR(36) PRIMARY KEY, challenge_id VARCHAR(36) NOT NULL REFERENCES gamification_challenges(id) ON DELETE CASCADE,
 client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id), joined_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(challenge_id,client_id)
);

CREATE TABLE IF NOT EXISTS gamification_rewards (
 id VARCHAR(36) PRIMARY KEY, trainer_id VARCHAR(36), name VARCHAR(160) NOT NULL, description TEXT,
 reward_type VARCHAR(40) NOT NULL, threshold_points INTEGER, threshold_level INTEGER,
 active BOOLEAN NOT NULL DEFAULT TRUE, created_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_gamification_rewards_active ON gamification_rewards(active,threshold_points,threshold_level);
INSERT INTO gamification_badges(id,code,name,description,icon,threshold_points,threshold_streak)
VALUES
('b0000000-0000-0000-0000-000000000001','FIRST_STEP','Primeiro passo','Conclua sua primeira atividade.','footprints',1,NULL),
('b0000000-0000-0000-0000-000000000002','POINTS_500','500 pontos','Alcance 500 pontos.','star',500,NULL),
('b0000000-0000-0000-0000-000000000003','STREAK_7','Constância 7','Mantenha atividade por 7 dias seguidos.','flame',NULL,7),
('b0000000-0000-0000-0000-000000000004','POINTS_1000','1000 pontos','Alcance 1000 pontos.','trophy',1000,NULL)
ON CONFLICT(code) DO NOTHING;
