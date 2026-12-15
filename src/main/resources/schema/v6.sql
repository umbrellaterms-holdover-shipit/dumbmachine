CREATE TABLE author_runs (
 id INTEGER PRIMARY KEY, parent_version INTEGER NOT NULL REFERENCES grammar_versions(id),
 model TEXT NOT NULL, state TEXT NOT NULL CHECK(state IN ('IN_FLIGHT','READY','FAILED','STAGED','REJECTED')),
 prompt TEXT NOT NULL, response TEXT, error TEXT, trial_version INTEGER REFERENCES grammar_versions(id),
 input_tokens INTEGER, output_tokens INTEGER, cost_micros INTEGER, request_id TEXT,
 created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE author_trials (
 id INTEGER PRIMARY KEY, author_run INTEGER NOT NULL REFERENCES author_runs(id),
 experiment_id INTEGER NOT NULL UNIQUE REFERENCES experiments(id),
 parent_version INTEGER NOT NULL REFERENCES grammar_versions(id),
 trial_version INTEGER NOT NULL REFERENCES grammar_versions(id),
 seed INTEGER NOT NULL, parent_count INTEGER NOT NULL, trial_count INTEGER NOT NULL,
 parent_truncated INTEGER NOT NULL, trial_truncated INTEGER NOT NULL
);
CREATE TABLE author_trial_surfaces (
 trial_id INTEGER NOT NULL REFERENCES author_trials(id),
 surface TEXT NOT NULL, parent_generated INTEGER NOT NULL CHECK(parent_generated IN (0,1)),
 trial_generated INTEGER NOT NULL CHECK(trial_generated IN (0,1)),
 PRIMARY KEY(trial_id,surface)
);
