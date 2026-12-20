-- INTEGRATION_COMPLETION §2.B defect 4: persist the machine-drawn train/holdout split on the
-- rule test BEFORE the author request. The holdout fragment set is decided once at task creation
-- (deterministic by fragment + split seed), kept out of the author brief/feedback, and reused at
-- scoring — never re-split. Additive and idempotent.
ALTER TABLE dm_v2_rule_tests ADD COLUMN split_seed INTEGER;
ALTER TABLE dm_v2_rule_tests ADD COLUMN holdout_fragments TEXT;
ALTER TABLE dm_v2_rule_tests ADD COLUMN query_id INTEGER REFERENCES dm_v2_queries(id);