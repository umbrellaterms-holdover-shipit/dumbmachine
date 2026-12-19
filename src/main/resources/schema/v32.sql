-- Phase 5: constraints, rule tests and rule-task ledger (plan Section 2.6).
-- Machine-verified empirical constraints, evidence-derived labeled rule tests, and the
-- per-task author ledger with machine-computed scores. All labels come from real evidence
-- (ORACLE/PROVENANCE/HOLDOUT); UNKNOWN/INFERRED are never expected labels in a test.
-- Additive and idempotent.
CREATE TABLE dm_v2_constraints (
  id INTEGER PRIMARY KEY,
  context_key TEXT NOT NULL,
  query_id INTEGER NOT NULL REFERENCES dm_v2_queries(id),
  fragment_id INTEGER NOT NULL REFERENCES fragments(id),
  judgment TEXT NOT NULL,
  basis TEXT NOT NULL,
  created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE(context_key, query_id, fragment_id)
);
CREATE TABLE dm_v2_rule_tests (
  id INTEGER PRIMARY KEY,
  context_key TEXT NOT NULL,
  version_id INTEGER NOT NULL REFERENCES grammar_versions(id),
  color INTEGER NOT NULL REFERENCES colors(id),
  samples TEXT NOT NULL,
  rubric TEXT NOT NULL,
  created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE dm_v2_rule_task_authors (
  id INTEGER PRIMARY KEY,
  test_id INTEGER NOT NULL REFERENCES dm_v2_rule_tests(id),
  author_run INTEGER REFERENCES author_runs(id),
  trial_version INTEGER REFERENCES grammar_versions(id),
  state TEXT NOT NULL DEFAULT 'open' CHECK(state IN ('open','authoring','scored','promoted','rejected','skipped')),
  result TEXT,
  score TEXT,
  score_components TEXT,
  created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE(test_id, author_run)
);
CREATE INDEX dm_v2_rule_tests_context ON dm_v2_rule_tests(context_key, version_id);