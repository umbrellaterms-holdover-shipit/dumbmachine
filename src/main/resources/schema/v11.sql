CREATE TABLE populations (
 id INTEGER PRIMARY KEY, name TEXT NOT NULL,
 state TEXT NOT NULL CHECK(state IN ('READY','RUNNING','PAUSED','COMPLETE','BLOCKED')),
 total_cap_micros INTEGER NOT NULL CHECK(total_cap_micros>=-1),
 seed INTEGER NOT NULL,
 created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE learners (
 id INTEGER PRIMARY KEY, population_id INTEGER NOT NULL REFERENCES populations(id),
 name TEXT NOT NULL, current_version INTEGER NOT NULL REFERENCES grammar_versions(id),
 seed INTEGER NOT NULL, corpus_offset INTEGER NOT NULL CHECK(corpus_offset>=0),
 cycle_limit INTEGER NOT NULL CHECK(cycle_limit BETWEEN 0 AND 100),
 enabled INTEGER NOT NULL CHECK(enabled IN (0,1)),
 state TEXT NOT NULL CHECK(state IN ('READY','RUNNING','PAUSED','COMPLETE','BLOCKED')),
 detail TEXT NOT NULL DEFAULT '',
 created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
 updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX learners_population ON learners(population_id);
ALTER TABLE improvement_sessions ADD COLUMN learner_id INTEGER REFERENCES learners(id);
CREATE UNIQUE INDEX learner_active_session ON improvement_sessions(learner_id)
 WHERE learner_id IS NOT NULL AND state IN ('READY','RUNNING','PAUSED','BLOCKED');
CREATE UNIQUE INDEX session_active_cycle ON improvement_cycles(session_id) WHERE outcome IS NULL;
CREATE INDEX learner_sessions ON improvement_sessions(learner_id,state);
INSERT INTO populations(name,state,total_cap_micros,seed) VALUES ('Default','READY',-1,42);
INSERT INTO learners(population_id,name,current_version,seed,corpus_offset,cycle_limit,enabled,state,detail)
 VALUES (1,'Learner 1',(SELECT MIN(id) FROM grammar_versions),42,0,0,1,'READY',
  'Default learner, the legacy quick-learning lineage head is adopted on first use');
