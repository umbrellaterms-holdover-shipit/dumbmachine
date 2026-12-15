CREATE TABLE oracle_configs (
 experiment_id INTEGER PRIMARY KEY REFERENCES experiments(id),
 oracle_version TEXT NOT NULL, spend_limit INTEGER NOT NULL CHECK(spend_limit>=-1),
 reserve_micros INTEGER NOT NULL CHECK(reserve_micros>=0),
 selector TEXT NOT NULL CHECK(selector IN ('RANDOM','IMPACT')),
 parallelism INTEGER NOT NULL CHECK(parallelism BETWEEN 1 AND 16)
);
CREATE TABLE oracle_attempts (
 id INTEGER PRIMARY KEY, candidate_id INTEGER NOT NULL REFERENCES experiment_candidates(id),
 query_id INTEGER NOT NULL REFERENCES queries(id), experiment_id INTEGER NOT NULL REFERENCES experiments(id),
 state TEXT NOT NULL CHECK(state IN ('IN_FLIGHT','COMPLETE','AMBIGUOUS')),
 reserved_micros INTEGER NOT NULL CHECK(reserved_micros>=0),
 actual_micros INTEGER CHECK(actual_micros>=0), error TEXT,
 created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, finished_at TEXT
);
CREATE UNIQUE INDEX oracle_unresolved_query ON oracle_attempts(query_id) WHERE state IN ('IN_FLIGHT','AMBIGUOUS');
CREATE INDEX oracle_attempt_experiment ON oracle_attempts(experiment_id,state);
