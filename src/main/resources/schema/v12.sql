ALTER TABLE populations ADD COLUMN author_cap_micros INTEGER NOT NULL DEFAULT -1 CHECK(author_cap_micros>=-1);
ALTER TABLE populations ADD COLUMN oracle_cap_micros INTEGER NOT NULL DEFAULT -1 CHECK(oracle_cap_micros>=-1);
CREATE TABLE reservation_ledger (
 id INTEGER PRIMARY KEY,
 population_id INTEGER NOT NULL REFERENCES populations(id),
 kind TEXT NOT NULL CHECK(kind IN ('AUTHOR','ORACLE')),
 ref_kind TEXT NOT NULL CHECK(ref_kind IN ('AUTHOR_RUN','ORACLE_ATTEMPT')),
 ref_id INTEGER NOT NULL,
 amount_micros INTEGER NOT NULL CHECK(amount_micros>=0),
 state TEXT NOT NULL CHECK(state IN ('RESERVED','ACTUAL','RELEASED')),
 actual_micros INTEGER CHECK(actual_micros>=0),
 created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
 settled_at TEXT,
 UNIQUE(ref_kind,ref_id)
);
CREATE INDEX reservation_population ON reservation_ledger(population_id,state,kind);
