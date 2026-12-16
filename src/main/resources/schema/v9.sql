CREATE TABLE improvement_sessions_v9 (
 id INTEGER PRIMARY KEY, current_version INTEGER NOT NULL REFERENCES grammar_versions(id),
 author_model TEXT NOT NULL, oracle_version TEXT NOT NULL,
 cycle_limit INTEGER NOT NULL CHECK(cycle_limit BETWEEN 0 AND 100),
 author_tokens INTEGER NOT NULL, author_reserve INTEGER NOT NULL,
 active_requests INTEGER NOT NULL, active_spend INTEGER NOT NULL,
 sample_cap INTEGER NOT NULL, benchmark_spend INTEGER NOT NULL, oracle_reserve INTEGER NOT NULL,
 total_cap INTEGER NOT NULL, seed INTEGER NOT NULL, corpus_offset INTEGER NOT NULL,
 state TEXT NOT NULL CHECK(state IN ('READY','RUNNING','PAUSED','COMPLETE','BLOCKED')),
 detail TEXT NOT NULL DEFAULT '', created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE improvement_cycles_v9 (
 id INTEGER PRIMARY KEY, session_id INTEGER NOT NULL REFERENCES improvement_sessions_v9(id),
 ordinal INTEGER NOT NULL, parent_version INTEGER NOT NULL REFERENCES grammar_versions(id),
 author_run INTEGER UNIQUE REFERENCES author_runs(id),
 active_experiment INTEGER UNIQUE REFERENCES experiments(id),
 parent_benchmark INTEGER UNIQUE REFERENCES benchmark_runs(id),
 trial_benchmark INTEGER UNIQUE REFERENCES benchmark_runs(id),
 outcome TEXT CHECK(outcome IN ('PROMOTED','RETAINED','INCONCLUSIVE')),
 detail TEXT, UNIQUE(session_id,ordinal)
);

INSERT INTO improvement_sessions_v9 SELECT * FROM improvement_sessions;
INSERT INTO improvement_cycles_v9 SELECT * FROM improvement_cycles;
DROP TABLE improvement_cycles;
DROP TABLE improvement_sessions;
ALTER TABLE improvement_sessions_v9 RENAME TO improvement_sessions;
ALTER TABLE improvement_cycles_v9 RENAME TO improvement_cycles;
