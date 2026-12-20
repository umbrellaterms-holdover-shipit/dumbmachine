-- Real-corpus operational acceptance (2026-12-20): bounded incremental corpus materialization.
-- The bootstrap checkpoint records how far one (context, criterion, oracle) materialization pass
-- has progressed through the TRAIN sentence keyset, so learning starts from an initial window and
-- extends coverage incrementally per cycle — never a repeated full-corpus traversal. Scoped by
-- context so invalidated contexts never resume a stale pass; keyed by criterion/oracle identity so
-- distinct evaluation identities materialize their own queries. Checkpoint updates commit in the
-- same transaction as the window's rows (durable settlement before the checkpoint advances).
CREATE TABLE IF NOT EXISTS dm_v2_bootstrap (
  context_key        TEXT NOT NULL,
  criterion          TEXT NOT NULL,
  oracle_version     TEXT NOT NULL,
  last_sentence_id   INTEGER NOT NULL DEFAULT 0,
  sentences_scanned  INTEGER NOT NULL DEFAULT 0,
  queries_created    INTEGER NOT NULL DEFAULT 0,
  queries_existing   INTEGER NOT NULL DEFAULT 0,
  provenance_seeded  INTEGER NOT NULL DEFAULT 0,
  skipped_sentences  INTEGER NOT NULL DEFAULT 0,
  complete           INTEGER NOT NULL DEFAULT 0 CHECK(complete IN (0,1)),
  updated_at         TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY(context_key, criterion, oracle_version)
);

-- Explicit session-budget renewal history: a renewal is a deliberate operator action with a
-- durable record (never a silent refill on resume/restart). The previous consumed/limit figures
-- are preserved so the ledger stays reconstructable.
CREATE TABLE IF NOT EXISTS budget_renewals (
  id               INTEGER PRIMARY KEY,
  renewed_at       TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
  previous_consumed INTEGER NOT NULL,
  previous_limit   INTEGER NOT NULL,
  new_limit        INTEGER NOT NULL,
  reason           TEXT NOT NULL
);

-- Scale indexes for owner-sized corpora (~613k sentences / ~6M token positions / ~74k vocabulary):
-- keyset windows over token positions and context-scoped queries must be index-backed, never a
-- full table scan per sweep batch.
CREATE INDEX IF NOT EXISTS sentence_tokens_token ON sentence_tokens(token_id);
CREATE INDEX IF NOT EXISTS fragments_token ON fragments(token_id);
CREATE INDEX IF NOT EXISTS dm_v2_queries_context ON dm_v2_queries(context_key, id);
