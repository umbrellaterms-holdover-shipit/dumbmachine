CREATE TABLE population_comparisons (
 id INTEGER PRIMARY KEY, population_id INTEGER NOT NULL REFERENCES populations(id),
 oracle_version TEXT NOT NULL, seed INTEGER NOT NULL, pool INTEGER NOT NULL, depth INTEGER NOT NULL,
 min_tokens INTEGER NOT NULL, max_tokens INTEGER NOT NULL, firing_cap INTEGER NOT NULL, result_cap INTEGER NOT NULL,
 sample_cap INTEGER NOT NULL, timeout_ms INTEGER NOT NULL, profile TEXT NOT NULL DEFAULT '',
 created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE population_comparison_heads (
 comparison_id INTEGER NOT NULL REFERENCES population_comparisons(id),
 learner_id INTEGER NOT NULL REFERENCES learners(id),
 version_id INTEGER NOT NULL REFERENCES grammar_versions(id),
 benchmark_id INTEGER NOT NULL UNIQUE REFERENCES benchmark_runs(id),
 PRIMARY KEY(comparison_id, learner_id)
);
CREATE INDEX comparison_heads_learner ON population_comparison_heads(learner_id);
