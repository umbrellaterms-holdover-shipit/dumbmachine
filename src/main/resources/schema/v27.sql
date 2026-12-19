-- Gate H bridge (additive): durable ledger of externally-guided discovery decisions.
-- One row per real decision made by an external director over the ONE fragment/color/rule
-- machinery: the decision kind, the real candidate set offered (count + description), the
-- chosen branch identity, the external score that guided the choice (Ganglion) or null when
-- unguided, whether scores were used, the persisted derivation (when the choice produced one)
-- and the director's oracle evidence. Read-only queries never write here; only explicit
-- externally-guided choices do.
CREATE TABLE IF NOT EXISTS discovery_decisions (
 id INTEGER PRIMARY KEY,
 session_ref TEXT NOT NULL,
 version_id INTEGER NOT NULL,
 step INTEGER NOT NULL,
 kind TEXT NOT NULL CHECK(kind IN ('SLOT_CHOICE','COLOR_CHOICE','GENERATION_BRANCH')),
 description TEXT NOT NULL,
 candidate_count INTEGER NOT NULL,
 chosen_index INTEGER NOT NULL,
 chosen_identity TEXT NOT NULL,
 score REAL,
 guided INTEGER NOT NULL DEFAULT 0,
 derivation_id INTEGER REFERENCES derivations(id),
 evidence TEXT,
 created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(session_ref, step)
);
CREATE INDEX discovery_decisions_session ON discovery_decisions(session_ref);
CREATE INDEX discovery_decisions_version ON discovery_decisions(version_id);
