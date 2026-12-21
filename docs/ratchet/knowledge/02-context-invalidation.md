Context Invalidation / Reset (LearningContext)
=============================================

Source: src/main/java/dumbmachine/learning/LearningContext.java

Claim: Incrementing the epoch (invalidating learning) archives current learned state under the
old context and forks fresh sealed heads for every learner from the preserved root under the new
context. Corpus, provenance, settings, Chat and ledger rows are preserved byte-identical; old
learned rows stay durable but are never read by the fresh context.

Key properties (verified from code):

1. **Epoch structure** (line 21-22, 26-35):
   - `EPOCH_KEY = "learning.context.epoch"` stored in settings table
   - Context key format: `"ctx-" + epoch` (via `context(long epoch)`)
   - Current epoch is 0 when settings row is absent; `epoch()` returns 0 or parsed value
   - `current()` returns the current context key

2. **Capture for fence** (line 38, 44-50):
   - `capture()` returns current context key for later fence detection
   - `fence(String captured)` throws IllegalStateException when writer's captured context is not
     the context now current (invalidation occurred after capture)
   - A stale writer therefore records results as history only and can never write into fresh learning
   - Call before every durable write in a worker session

3. **Reset operation** (line 58-99, resetInTransaction line 61-98):
   - `reset(String reason)` delegates to `Sql.transaction(c, resetInTransaction(reason))`
   - Previous epoch recorded, next epoch = previous + 1 (Math.addExact, line 64)
   - Old context key = `context(previous)`, new context key = `context(next)`
   - GrammarStore root preserved; PopulationStore learners iterated under old context
   - Each learner's head archived to `quarantine_history` (context_key, kind, ref_id, detail):
     * LEARNER_HEAD: "head version <version>"
     * LEARNER_STATE: "state <state>" (if not "READY")
     * VERSION: unsealed authored work entries
   - Fresh sealed head forked for each learner from preserved root:
     `store.forkInTransaction(root, "Fresh head after invalidation to <newKey>", ...)`
     Update learners table: current_version=newHead, context_key=newKey, state='READY'
   - Fresh head list collected in `Reset.freshHeads`
   - New epoch persisted in settings: `INSERT INTO settings(key,value) VALUES(?,?) ON CONFLICT(key) DO UPDATE SET value=excluded.value` (line 95)
   - Telemetry event: "learning.context.reset" with epoch, previous, reason, heads count, archived rows count (line 96-97)

4. **What is preserved** (lines 10-19, 70-94):
   - Corpus rows: untouched, not deleted
   - Provenance rows: untouched
   - Settings rows: old epoch overwritten by new; `learning.context.epoch` updated
   - Chat rows: preserved byte-identical
   - Ledger rows: preserved
   - Old learned rows in dm_v2 tables under old context_key: durable but never read by fresh context
   - Because writer's captured context fails region check, old-context writes go to history only

5. **What is NOT deleted** (mandate constraint):
   - Owner database: no deletion, no reimport
   - Corpus/provenance: preserved byte-identical
   - Historical versions/artifacts: preserved
   - Actual costs: preserved (session archive events, etc.)

6. **Writer safety** (lines 40-50):
   - Any writer that captured an older context will have its fence check fail on the new context
   - Such writers can only record results as history (quarantine_history), never fresh learning
   - This is a region-check enforcement, not a deletion or lockout mechanism

Summary: The epoch/invalidation mechanism provides a safe user-facing "start fresh" control that
archives all learned state and forks fresh heads, while preserving all raw corpus/provenance and
historical artifacts. The fence mechanism ensures no stale writer can corrupt fresh learning state.
