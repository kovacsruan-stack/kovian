CREATE TABLE IF NOT EXISTS gamification_client_rewards (
 id VARCHAR(36) PRIMARY KEY, client_id VARCHAR(36) NOT NULL REFERENCES client_profiles(id),
 reward_id VARCHAR(36) NOT NULL REFERENCES gamification_rewards(id), claimed_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(client_id,reward_id)
);
CREATE INDEX IF NOT EXISTS idx_gamification_client_rewards ON gamification_client_rewards(client_id,claimed_date DESC);

INSERT INTO gamification_rewards(id,name,description,reward_type,threshold_points,active)
VALUES
('r0000000-0000-0000-0000-000000000001','Marco 500','Conquista de 500 pontos.','DIGITAL',500,true),
('r0000000-0000-0000-0000-000000000002','Marco 1000','Conquista de 1000 pontos.','DIGITAL',1000,true),
('r0000000-0000-0000-0000-000000000003','Nível 5','Alcance o nível 5.','DIGITAL',NULL,true)
ON CONFLICT(id) DO NOTHING;
UPDATE gamification_rewards SET threshold_level=5 WHERE id='r0000000-0000-0000-0000-000000000003';
