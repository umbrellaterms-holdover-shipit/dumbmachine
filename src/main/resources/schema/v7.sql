CREATE TABLE benchmark_runs (
 id INTEGER PRIMARY KEY, version_id INTEGER NOT NULL REFERENCES grammar_versions(id),
 excluded_rule INTEGER REFERENCES productions(id), oracle_version TEXT NOT NULL,
 experiment_id INTEGER UNIQUE REFERENCES experiments(id), seed INTEGER NOT NULL,
 pool INTEGER NOT NULL, depth INTEGER NOT NULL, min_tokens INTEGER NOT NULL, max_tokens INTEGER NOT NULL,
 firing_cap INTEGER NOT NULL, result_cap INTEGER NOT NULL, sample_cap INTEGER NOT NULL, timeout_ms INTEGER NOT NULL,
 firings INTEGER NOT NULL, derivations INTEGER NOT NULL, elapsed_ms INTEGER NOT NULL,
 bounded INTEGER NOT NULL CHECK(bounded IN (0,1)), payload_bytes INTEGER NOT NULL,
 seed_fragments INTEGER NOT NULL, mean_seed_tokens REAL NOT NULL,
 heldout_total INTEGER NOT NULL, heldout_hits INTEGER NOT NULL,
 created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE benchmark_surfaces (
 run_id INTEGER NOT NULL REFERENCES benchmark_runs(id), surface TEXT NOT NULL,
 novel INTEGER NOT NULL CHECK(novel IN (0,1)), heldout INTEGER NOT NULL CHECK(heldout IN (0,1)),
 sampled INTEGER NOT NULL CHECK(sampled IN (0,1)),
 PRIMARY KEY(run_id,surface), CHECK(heldout=0 OR sampled=0)
);
CREATE INDEX benchmark_surface_sample ON benchmark_surfaces(run_id,sampled);
