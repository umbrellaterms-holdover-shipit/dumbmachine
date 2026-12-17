CREATE TABLE domains (
 id INTEGER PRIMARY KEY, identity TEXT NOT NULL UNIQUE, name TEXT NOT NULL,
 descriptor TEXT NOT NULL DEFAULT '', created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
INSERT INTO domains(identity,name,descriptor) VALUES
 ('dumbmachine/grammar-english','English grammar','Linear token-surface production over fragments and colors, the legacy domain bundle');

CREATE TABLE evaluation_criteria (
 id INTEGER PRIMARY KEY, identity TEXT NOT NULL UNIQUE, version INTEGER NOT NULL DEFAULT 1,
 name TEXT NOT NULL, kind TEXT NOT NULL CHECK(kind IN ('BINARY','NUMERIC','ORDINAL','STRUCTURED','QUALITATIVE')),
 descriptor TEXT NOT NULL DEFAULT '', created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
INSERT INTO evaluation_criteria(identity,version,name,kind) VALUES
 ('dumbmachine/natural-english-v1',1,'Natural English v1 (legacy)','BINARY'),
 ('dumbmachine/natural-fragment-v2',1,'Natural fragment v2','BINARY');

CREATE TABLE evaluators (
 id INTEGER PRIMARY KEY, identity TEXT NOT NULL UNIQUE, version INTEGER NOT NULL DEFAULT 1,
 name TEXT NOT NULL, kind TEXT NOT NULL CHECK(kind IN ('HOST','OPENROUTER','FAKE','PRODUCTION_SYSTEM','EXTERNAL')),
 config_json TEXT NOT NULL DEFAULT '', created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
INSERT INTO evaluators(identity,version,name,kind) VALUES
 ('dumbmachine/fake-demo-v1',1,'Synthetic demonstration','FAKE'),
 ('dumbmachine/openrouter',1,'OpenRouter oracle family','OPENROUTER');

CREATE TABLE contract_operations (
 id INTEGER PRIMARY KEY, operation_id TEXT NOT NULL UNIQUE,
 contract_version TEXT NOT NULL, request_hash TEXT NOT NULL,
 request_json TEXT NOT NULL, state TEXT NOT NULL
   CHECK(state IN ('QUEUED','RUNNING','PAUSED','COMPLETED','REJECTED','BLOCKED','CANCELLED')),
 result_json TEXT, detail TEXT,
 created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE evidence_events (
 event_source TEXT NOT NULL, event_id TEXT NOT NULL,
 subject_refs TEXT NOT NULL, event_kind TEXT NOT NULL,
 payload_schema_ref TEXT NOT NULL, payload TEXT NOT NULL,
 observed_at TEXT, recorded_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
 provenance_refs TEXT NOT NULL DEFAULT '', context_ref TEXT,
 supersedes_source TEXT, supersedes_event TEXT,
 content_hash TEXT NOT NULL,
 PRIMARY KEY(event_source,event_id)
);
CREATE INDEX evidence_events_subject ON evidence_events(subject_refs);

CREATE TABLE evidence_judgments (
 id INTEGER PRIMARY KEY, judgment_ref TEXT NOT NULL UNIQUE,
 subject_refs TEXT NOT NULL, criterion_ref TEXT NOT NULL, evaluator_ref TEXT NOT NULL,
 observation_refs TEXT NOT NULL, outcome TEXT NOT NULL, status TEXT NOT NULL DEFAULT 'REPORTED',
 context_ref TEXT, evaluated_at TEXT, supersedes_ref TEXT,
 created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE evidence_conclusions (
 id INTEGER PRIMARY KEY, conclusion_ref TEXT NOT NULL UNIQUE,
 subject_refs TEXT NOT NULL, policy_ref TEXT NOT NULL,
 judgment_refs TEXT NOT NULL DEFAULT '', observation_refs TEXT NOT NULL DEFAULT '',
 evidence_as_of TEXT, result TEXT NOT NULL, limitations TEXT NOT NULL DEFAULT '',
 created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE artifacts (
 id INTEGER PRIMARY KEY, ref_namespace TEXT NOT NULL, ref_id TEXT NOT NULL,
 version TEXT NOT NULL, content_hash TEXT NOT NULL, schema_ref TEXT NOT NULL,
 media_type TEXT NOT NULL, content TEXT NOT NULL,
 derivation_id INTEGER REFERENCES derivations(id), created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(ref_namespace,ref_id,version)
);
CREATE INDEX artifacts_derivation ON artifacts(derivation_id);

