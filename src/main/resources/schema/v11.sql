ALTER TABLE improvement_cycles ADD COLUMN game_points INTEGER;
ALTER TABLE improvement_sessions ADD COLUMN previous_session_id INTEGER REFERENCES improvement_sessions(id);
UPDATE improvement_cycles SET game_points=-25 WHERE outcome IS NOT NULL AND author_run IN (SELECT id FROM author_runs WHERE state='FAILED' AND error='Author reply finish=length');
