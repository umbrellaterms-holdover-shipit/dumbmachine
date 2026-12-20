-- Operational safety (2026-12-20): cumulative SESSION request budget covering ALL external
-- inference (oracle judgments, authoring, provider-bound retries), enforced centrally and durably
-- so it is never silently replenished by a resume or an application restart. The consumed count
-- and the operator-configurable limit live in a single-row table; a request acquires a slot with
-- an atomic UPDATE (consumed = consumed + 1 WHERE consumed < limit), safe across the concurrent
-- workers and across the Learn/Sweep views. Separate from the per-cycle ActiveSweep budget.
CREATE TABLE IF NOT EXISTS session_budget (
  id           INTEGER PRIMARY KEY CHECK(id = 1),
  consumed     INTEGER NOT NULL DEFAULT 0,
  budget_limit INTEGER NOT NULL DEFAULT 100
);
INSERT OR IGNORE INTO session_budget(id, consumed, budget_limit) VALUES (1, 0, 100);