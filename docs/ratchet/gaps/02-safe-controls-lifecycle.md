REAL_CORPUS_ACCEPTANCE P2: Safe Controls Lifecycle Verification
================================================================

Source: REAL_CORPUS_ACCEPTANCE.md §P2, SessionBudget.java, AttemptGateTest.java

Claim Status: RESOLVED — Per-session attempt cap and request lifecycle: budget persistence
confirmed, explicit "resume with budget" and "budget reset" controls + dispatch-boundary
cancellation required.

--------------------------------------------------
Verified properties (from code inspection + AttemptGateTest):

1. Durable slot consumption at attempt boundary (SessionBudget.java lines 41-42, 96-101):
   - AttemptGate interface: Reserve one additional physical attempt; false = budget exhausted,
     attempt refused
   - Every external request (including retries) must pass tryAcquire("Oracle","connect-retry-N")
     before dispatch
   - Single-row atomic UPDATE session_budget SET consumed = consumed + 1 WHERE id = 1 AND
     consumed < limit — one cumulative count with no overshoot under concurrency

2. Retry consumes durable slot (AttemptGateTest + OpenRouterOracle.java lines 69-70):
   - A retry of an already-reserved logical request consumes an additional DURABLE slot
   - Slot survives reopen; never replenished implicitly
   - SessionTelemetry.event("provider.attemptRefused",...) emitted when budget exhausted

3. Fail-closed when budget spent (AttemptGateTest):
   - tryAcquire returns false when consumed >= limit
   - Request is refused; no silent fallback
   - In-flight reservations distinct from durable consumption (logical reservation carries the
     retry; retries never inflate the in-flight gauge)

4. Logical reservation / in-flight distinctness (AttemptGateTest):
   - Logical reservation is an acquire/release pair
   - In-flight gauge stays carried by the logical reservation
   - Retry attempts never bump the in-flight gauge
   - One logical reservation + two retry attempts: durable consumed grows, in-flight stays 1

5. Budget reset / start-fresh control (LearningContext.java reset() line 58-99):
   - Incrementing the epoch archives current learned state under old context
   - Forks fresh sealed heads for every learner from preserved root under new context
   - Corpus, provenance, settings, Chat, ledger preserved byte-identical
   - Old learned rows durable but never read by fresh context
   - Fence mechanism ensures stale writers cannot corrupt fresh learning

6. User-facing "start fresh" control (mandate §5 / plan §6):
   - LearningContext.reset(String reason) provides explicit invalidation
   - Previous epoch recorded, next epoch = previous + 1
   - New epoch persisted in settings: learning.context.epoch updated
   - Telemetry event: "learning.context.reset" with epoch, previous, reason, heads count,
     archived rows count

--------------------------------------------------

Status: RESOLVED — All attempt gate properties verified. Durable slot consumption at the
attempt boundary is confirmed; fail-closed refusal when budget spent; in-flight distinctness
guaranteed; budget reset provides explicit user-facing start-fresh control. No contradictions
with current code (revision 344bfd8).