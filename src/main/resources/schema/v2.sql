CREATE TABLE corpus_sources (
 id INTEGER PRIMARY KEY, name TEXT NOT NULL, digest TEXT NOT NULL UNIQUE,
 split TEXT NOT NULL CHECK(split IN ('TRAIN','DEV','TEST')), imported_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE sentences (
 id INTEGER PRIMARY KEY, surface TEXT NOT NULL UNIQUE, split TEXT NOT NULL CHECK(split IN ('TRAIN','DEV','TEST'))
);
CREATE TABLE source_sentences (
 source_id INTEGER NOT NULL REFERENCES corpus_sources(id), line_number INTEGER NOT NULL,
 sentence_id INTEGER NOT NULL REFERENCES sentences(id), PRIMARY KEY(source_id,line_number)
);
CREATE TABLE tokens (
 id INTEGER PRIMARY KEY, surface TEXT NOT NULL UNIQUE, kind TEXT NOT NULL CHECK(kind IN ('WORD','PUNCT'))
);
CREATE TABLE sentence_tokens (
 sentence_id INTEGER NOT NULL REFERENCES sentences(id), position INTEGER NOT NULL,
 token_id INTEGER NOT NULL REFERENCES tokens(id), PRIMARY KEY(sentence_id,position)
);
CREATE TABLE fragments (
 id INTEGER PRIMARY KEY, structural_key TEXT NOT NULL UNIQUE, surface TEXT NOT NULL,
 token_id INTEGER REFERENCES tokens(id), token_count INTEGER NOT NULL CHECK(token_count>0),
 depth INTEGER NOT NULL CHECK(depth>=0),
 CHECK((token_id IS NOT NULL AND depth=0 AND token_count=1) OR (token_id IS NULL AND depth>0))
);
CREATE INDEX fragment_surface ON fragments(surface);
CREATE TABLE fragment_children (
 fragment_id INTEGER NOT NULL REFERENCES fragments(id), position INTEGER NOT NULL,
 child_id INTEGER NOT NULL REFERENCES fragments(id), PRIMARY KEY(fragment_id,position),
 CHECK(child_id<fragment_id)
);
CREATE TABLE colors (
 id INTEGER PRIMARY KEY, name TEXT NOT NULL UNIQUE, description TEXT NOT NULL
);
CREATE TABLE grammar_versions (
 id INTEGER PRIMARY KEY, label TEXT NOT NULL, sealed INTEGER NOT NULL DEFAULT 0 CHECK(sealed IN (0,1)),
 created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE version_parents (
 version_id INTEGER NOT NULL REFERENCES grammar_versions(id), parent_id INTEGER NOT NULL REFERENCES grammar_versions(id),
 PRIMARY KEY(version_id,parent_id), CHECK(parent_id<version_id)
);
CREATE TABLE productions (
 id INTEGER PRIMARY KEY, name TEXT NOT NULL, clips_text TEXT NOT NULL,
 provenance TEXT NOT NULL, UNIQUE(name,clips_text,provenance)
);
CREATE TABLE version_productions (
 version_id INTEGER NOT NULL REFERENCES grammar_versions(id), production_id INTEGER NOT NULL REFERENCES productions(id),
 PRIMARY KEY(version_id,production_id)
);
CREATE TABLE version_memberships (
 version_id INTEGER NOT NULL REFERENCES grammar_versions(id), fragment_id INTEGER NOT NULL REFERENCES fragments(id),
 color_id INTEGER NOT NULL REFERENCES colors(id), state TEXT NOT NULL CHECK(state IN ('VALID','INVALID','UNCERTAIN')),
 basis TEXT NOT NULL CHECK(basis IN ('OBSERVED','INFERRED')), confidence REAL NOT NULL CHECK(confidence BETWEEN 0 AND 1),
 evidence TEXT NOT NULL, PRIMARY KEY(version_id,fragment_id,color_id)
);
CREATE TABLE derivations (
 id INTEGER PRIMARY KEY, version_id INTEGER NOT NULL REFERENCES grammar_versions(id),
 production_id INTEGER NOT NULL REFERENCES productions(id), fragment_id INTEGER NOT NULL REFERENCES fragments(id),
 signature TEXT NOT NULL, UNIQUE(version_id,signature)
);
CREATE TABLE derivation_children (
 derivation_id INTEGER NOT NULL REFERENCES derivations(id), position INTEGER NOT NULL,
 child_fragment_id INTEGER NOT NULL REFERENCES fragments(id), child_derivation_id INTEGER REFERENCES derivations(id),
 PRIMARY KEY(derivation_id,position)
);
CREATE TABLE queries (
 id INTEGER PRIMARY KEY, kind TEXT NOT NULL, candidate TEXT NOT NULL, context TEXT NOT NULL,
 criterion TEXT NOT NULL, oracle_version TEXT NOT NULL,
 UNIQUE(kind,candidate,context,criterion,oracle_version)
);
CREATE TABLE observations (
 id INTEGER PRIMARY KEY, query_id INTEGER NOT NULL UNIQUE REFERENCES queries(id),
 judgment TEXT NOT NULL CHECK(judgment IN ('VALID','INVALID','UNCERTAIN')),
 raw_answer TEXT NOT NULL, provenance TEXT NOT NULL, request_id TEXT,
 input_tokens INTEGER NOT NULL CHECK(input_tokens>=0), output_tokens INTEGER NOT NULL CHECK(output_tokens>=0),
 cost_micros INTEGER CHECK(cost_micros>=0), elapsed_ms INTEGER NOT NULL CHECK(elapsed_ms>=0),
 created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE hypotheses (
 id INTEGER PRIMARY KEY, version_id INTEGER NOT NULL REFERENCES grammar_versions(id),
 label TEXT NOT NULL, state TEXT NOT NULL CHECK(state IN ('PROPOSED','RETAINED','REJECTED')),
 weight REAL NOT NULL CHECK(weight>=0), description TEXT NOT NULL
);
CREATE TABLE experiments (
 id INTEGER PRIMARY KEY, version_id INTEGER NOT NULL REFERENCES grammar_versions(id),
 game TEXT NOT NULL, seed INTEGER NOT NULL, budget INTEGER NOT NULL CHECK(budget>=0),
 state TEXT NOT NULL DEFAULT 'OPEN' CHECK(state IN ('OPEN','PAUSED','COMPLETE','CANCELLED')),
 created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE experiment_candidates (
 id INTEGER PRIMARY KEY, experiment_id INTEGER NOT NULL REFERENCES experiments(id),
 query_id INTEGER NOT NULL REFERENCES queries(id), information REAL NOT NULL CHECK(information>=0),
 reach REAL NOT NULL CHECK(reach>=0), estimated_cost REAL NOT NULL CHECK(estimated_cost>0),
 reason TEXT NOT NULL, state TEXT NOT NULL DEFAULT 'PENDING' CHECK(state IN ('PENDING','RESERVED','COMPLETE','FAILED')),
 UNIQUE(experiment_id,query_id)
);
CREATE TABLE candidate_predictions (
 candidate_id INTEGER NOT NULL REFERENCES experiment_candidates(id), hypothesis_id INTEGER NOT NULL REFERENCES hypotheses(id),
 prediction TEXT NOT NULL CHECK(prediction IN ('ALLOW','FORBID','UNKNOWN')),
 PRIMARY KEY(candidate_id,hypothesis_id)
);
CREATE TABLE settings (key TEXT PRIMARY KEY, value TEXT NOT NULL);
INSERT INTO grammar_versions(label,sealed) VALUES ('Root',1);
