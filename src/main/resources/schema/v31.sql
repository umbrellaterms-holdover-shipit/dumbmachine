-- Phase 4: restored bidirectional active-sweep runs and pairs (plan Section 2.5).
-- Resumable, budgeted acquisition over the sparse fragment/query graph, context-isolated.
-- Additive and idempotent; UNKNOWN = absent observation (lazily, never materialized).
CREATE TABLE dm_v2_runs (
  id INTEGER PRIMARY KEY,
  kind TEXT NOT NULL,
  context_key TEXT NOT NULL,
  budget INTEGER NOT NULL,
  workers INTEGER NOT NULL DEFAULT 8,
  exploration REAL NOT NULL DEFAULT .15,
  seed INTEGER NOT NULL,
  config_json TEXT NOT NULL DEFAULT '{}',
  state TEXT NOT NULL DEFAULT 'active' CHECK(state IN ('active','paused','complete','failed')),
  created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE dm_v2_pairs (
  run_id INTEGER NOT NULL REFERENCES dm_v2_runs(id),
  ordinal INTEGER NOT NULL,
  batch INTEGER NOT NULL,
  context_key TEXT NOT NULL,
  query_id INTEGER NOT NULL REFERENCES dm_v2_queries(id),
  fragment_id INTEGER NOT NULL REFERENCES fragments(id),
  mode TEXT NOT NULL CHECK(mode IN ('active','explore')),
  selection_origin TEXT NOT NULL,
  centered_axis TEXT NOT NULL,
  predicted_probability REAL,
  acquisition_score REAL,
  fragment_support_before INTEGER NOT NULL,
  query_support_before INTEGER NOT NULL,
  status TEXT NOT NULL DEFAULT 'planned' CHECK(status IN ('planned','complete','failed')),
  judgment TEXT,
  oracle TEXT,
  oracle_version TEXT,
  attempts INTEGER NOT NULL DEFAULT 0,
  retry_attempts INTEGER NOT NULL DEFAULT 0,
  oracle_seconds REAL NOT NULL DEFAULT 0,
  error TEXT,
  completed_at TEXT,
  PRIMARY KEY(run_id, ordinal),
  UNIQUE(run_id, query_id, fragment_id),
  UNIQUE(context_key, run_id, query_id, fragment_id)
);
CREATE INDEX dm_v2_pairs_pending ON dm_v2_pairs(run_id, status, ordinal);