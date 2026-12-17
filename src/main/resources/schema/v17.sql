ALTER TABLE benchmark_runs ADD COLUMN intermediate_fragments INTEGER NOT NULL DEFAULT 0;
ALTER TABLE benchmark_runs ADD COLUMN reused_intermediates INTEGER NOT NULL DEFAULT 0;
