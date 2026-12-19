-- Gate H: per-session opt-in to online learning (spec §4). When enabled, the learner's experimental
-- cycles may draw on live user contributions from the real Chat as scoped, deduplicated, ordered
-- evidence (newly encountered spans and unknown/partial recognition hypotheses), so a promotion can
-- offer an improved version that subsequent Chat turns follow. Additive only; defaults to 0 (off) for
-- every existing and historical session so no prior behavior changes.
ALTER TABLE improvement_sessions ADD COLUMN online_learning INTEGER NOT NULL DEFAULT 0 CHECK(online_learning IN (0,1));