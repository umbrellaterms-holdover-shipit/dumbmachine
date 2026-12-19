-- Gate F2 durable conversations and per-contribution provenance for the real Chat view
-- Additive only, no existing table is rewritten, every user contribution is persisted even when
-- a reply is unavailable fails or cancels, accepted generated contributions are persisted
-- separately with the exact context pinned version request id seed bounds status
-- production derivation and timing used at the time
CREATE TABLE conversations (
 id INTEGER PRIMARY KEY,
 learner_id INTEGER REFERENCES learners(id),
 label TEXT NOT NULL DEFAULT 'Conversation',
 follow_latest INTEGER NOT NULL DEFAULT 1 CHECK(follow_latest IN (0,1)),
 pinned_version INTEGER REFERENCES grammar_versions(id),
 created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE chat_messages (
 id INTEGER PRIMARY KEY,
 conversation_id INTEGER NOT NULL REFERENCES conversations(id),
 role TEXT NOT NULL CHECK(role IN ('USER','ASSISTANT')),
 ord INTEGER NOT NULL CHECK(ord>=0),
 text TEXT NOT NULL,
 context TEXT,
 status TEXT NOT NULL DEFAULT 'PENDING',
 version INTEGER,
 request_id TEXT,
 seed INTEGER,
 max_depth INTEGER,
 max_spans INTEGER,
 worker_cap INTEGER,
 result_cap INTEGER,
 production INTEGER,
 firings INTEGER,
 elapsed_ms INTEGER,
 truncated INTEGER NOT NULL DEFAULT 0 CHECK(truncated IN (0,1)),
 diagnostic TEXT,
 created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(conversation_id,ord)
);
CREATE INDEX chat_messages_conv ON chat_messages(conversation_id,ord);