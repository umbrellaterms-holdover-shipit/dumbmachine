-- Phase 2: fragment/query substrate + sparse observation store (plan Section 2.2-2.3).
-- Durable one-hole substitution queries rooted in exact source structures with byte-offset
-- holes and exact fixed material, plus context-scoped sparse empirical observations.
-- Additive and idempotent; UNKNOWN = absent observation row (lazily, never materialized).
CREATE TABLE dm_v2_queries (
 id INTEGER PRIMARY KEY,
 context_key TEXT NOT NULL,                    -- invalidation epoch (mandate Section 5)
 kind TEXT NOT NULL CHECK(kind IN ('candidate','anchor','exploratory','rule-target')),
 origin_type TEXT NOT NULL CHECK(origin_type IN ('SENTENCE','SOURCE_SPAN','CONVERSATION','COMPOSITION')),
 origin_id INTEGER NOT NULL,                   -- sentences.id | source_spans.id | chat_messages.id | fragments.id
 hole_start INTEGER, hole_end INTEGER,         -- exact UTF-8 byte offsets of the hole in the origin material
 slot_min INTEGER NOT NULL DEFAULT 1, slot_max INTEGER NOT NULL DEFAULT 8, -- applicable span size window
 latitude TEXT,                                -- reserved: precise alignment hints (unused in core)
 criterion TEXT NOT NULL, oracle_version TEXT NOT NULL,
 created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(context_key, origin_type, origin_id, hole_start, hole_end, criterion, oracle_version),
 CHECK(hole_start IS NULL OR (hole_start>=0 AND hole_end IS NOT NULL AND hole_end>hole_start))
);
CREATE TABLE dm_v2_observations (
 query_id INTEGER NOT NULL REFERENCES dm_v2_queries(id),
 fragment_id INTEGER NOT NULL REFERENCES fragments(id),
 context_key TEXT NOT NULL,
 judgment TEXT NOT NULL CHECK(judgment IN ('VALID','INVALID','UNCERTAIN')),
 source TEXT NOT NULL CHECK(source IN ('ORACLE','PROVENANCE','HOLDOUT')),
 oracle TEXT NOT NULL, oracle_version TEXT NOT NULL,
 rendered TEXT NOT NULL,               -- the actually judged exact surface (byte-exact)
 cached INTEGER NOT NULL DEFAULT 0 CHECK(cached IN (0,1)), -- cache hit, not newly acquired
 acquired_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY(context_key, query_id, fragment_id)   -- same pair reacquirable in a fresh context
);
CREATE INDEX dm_v2_obs_query ON dm_v2_observations(context_key, query_id);
CREATE INDEX dm_v2_obs_fragment ON dm_v2_observations(context_key, fragment_id);
