-- Phase 3: prediction cache for executable classification (plan Section 2.4).
-- Lazy cache of derived color facts produced by CLASSIFY rules in the CLIPS worker.
-- Inferred only - these rows are never evidence, never expected labels. Absent row = UNKNOWN.
-- Invalidated on (a) rules_hash change (new accepted/competing rule), (b) context change,
-- (c) version change; PredictionCache keys every read by context+version+rules_hash and
-- purges stale-hash rows on explicit invalidation. No eager classification.
CREATE TABLE dm_v2_predictions (
 context_key TEXT NOT NULL,
 version_id INTEGER NOT NULL REFERENCES grammar_versions(id),
 rules_hash TEXT NOT NULL,            -- exact immutable rule-set identity the facts were derived under
 fragment_id INTEGER NOT NULL REFERENCES fragments(id),
 color_id INTEGER NOT NULL REFERENCES colors(id),
 basis TEXT NOT NULL CHECK(basis IN ('RULE','RULE_ALTERNATIVE','RULE_CONFLICT','EVIDENCE_CONFLICT')),
 confidence REAL NOT NULL CHECK(confidence BETWEEN 0 AND 1),
 created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY(context_key, version_id, rules_hash, fragment_id, color_id)
);
-- Lazy evaluation index: per-fragment, per-rule-set, per-version lookup for encountered
-- candidates (never bulk corpus classification).
CREATE INDEX dm_v2_pred_fragment ON dm_v2_predictions(context_key, version_id, rules_hash, fragment_id);
