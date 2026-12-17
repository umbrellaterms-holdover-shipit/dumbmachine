CREATE TABLE execution_runs (
 id INTEGER PRIMARY KEY, ref_namespace TEXT NOT NULL, ref_id TEXT NOT NULL, version TEXT NOT NULL,
 operation_id TEXT NOT NULL, system_ref TEXT NOT NULL, seed INTEGER NOT NULL,
 limits TEXT NOT NULL DEFAULT '{}', status TEXT NOT NULL,
 created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(ref_namespace,ref_id,version)
);
CREATE TABLE execution_inputs (
 run_id INTEGER NOT NULL REFERENCES execution_runs(id), port TEXT NOT NULL,
 artifact_ref TEXT NOT NULL, fragment_id INTEGER NOT NULL, kind TEXT NOT NULL,
 PRIMARY KEY(run_id,port)
);
CREATE TABLE execution_ports (
 run_id INTEGER NOT NULL REFERENCES execution_runs(id), port TEXT NOT NULL, schema_ref TEXT NOT NULL,
 min_cardinality INTEGER NOT NULL DEFAULT 0, max_cardinality INTEGER NOT NULL DEFAULT 0,
 PRIMARY KEY(run_id,port)
);
CREATE TABLE execution_outputs (
 run_id INTEGER NOT NULL REFERENCES execution_runs(id), port TEXT NOT NULL,
 artifact_ref TEXT NOT NULL, schema_ref TEXT NOT NULL, kind TEXT NOT NULL, derivation_id INTEGER,
 PRIMARY KEY(run_id,port,artifact_ref)
);
