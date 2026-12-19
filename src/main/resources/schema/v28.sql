-- Invalidation context (mandate §5 / plan §6): durable epoch, quarantine archive and
-- learner-head context scoping. Additive and idempotent; nothing historical is deleted.
INSERT OR IGNORE INTO settings(key,value) VALUES('learning.context.epoch','0');

-- Each learner head belongs to the learning context that forked it. Reset (Invalidate
-- learning / Start fresh) forks fresh heads under a new context; old heads stay durable
-- as historical rows and are never readable from the fresh context.
ALTER TABLE learners ADD COLUMN context_key TEXT NOT NULL DEFAULT 'ctx-0';

-- Frozen archive of learned state archived by a context reset: learner heads, in-flight
-- learner states and unsealed authored work under the invalidated context. Append-only
-- history; the fresh learning context never reads these rows.
CREATE TABLE quarantine_history (
 id INTEGER PRIMARY KEY,
 context_key TEXT NOT NULL,
 archived_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
 kind TEXT NOT NULL CHECK(kind IN ('LEARNER_HEAD','VERSION','LEARNER_STATE')),
 ref_id INTEGER NOT NULL,
 detail TEXT
);
CREATE INDEX quarantine_history_context ON quarantine_history(context_key);
CREATE INDEX quarantine_history_kind ON quarantine_history(kind);
