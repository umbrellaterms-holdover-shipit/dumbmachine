-- Gate D2: durable, owner-selected evaluation criterion identity/version/provenance so source-only
-- and conversation-only learning are never silently judged with the natural-English prompt, while
-- the legacy English criterion stays the unchanged default. The criterion lives at the evaluation
-- boundary (it is recorded on every query and drives the oracle rubric); the production engine is
-- criterion-agnostic. Additive only, no existing column or row is rewritten, historical sessions
-- keep the default English criterion.
CREATE TABLE criteria (
 id INTEGER PRIMARY KEY,
 identity TEXT NOT NULL UNIQUE,
 version INTEGER NOT NULL,
 name TEXT NOT NULL,
 kind TEXT NOT NULL CHECK(kind IN ('ENGLISH','SOURCE','CONVERSATION','SYNTHETIC')),
 descriptor TEXT NOT NULL DEFAULT '',
 prompt TEXT NOT NULL DEFAULT ''
);
INSERT INTO criteria(identity,version,name,kind,descriptor) VALUES
 ('natural-english-v1',1,'Legacy natural English utterance','ENGLISH','Legacy whole-utterance grammatical naturalness'),
 ('natural-fragment-v2',2,'Natural English fragment','ENGLISH','Reusable English fragment/clause/utterance naturalness'),
 ('synthetic-demo-v1',1,'Synthetic demo rubric','SYNTHETIC','Deterministic offline demonstration rubric'),
 ('source-fragment-v1',1,'Reusable source fragment','SOURCE','Validity of a reusable source fragment in context under the configured code rubric'),
 ('conversation-v1',1,'Conversational English','CONVERSATION','Naturalness of a conversational English contribution in its role context');
ALTER TABLE oracle_configs ADD COLUMN criterion TEXT NOT NULL DEFAULT '';
ALTER TABLE improvement_sessions ADD COLUMN criterion TEXT NOT NULL DEFAULT 'natural-fragment-v2';