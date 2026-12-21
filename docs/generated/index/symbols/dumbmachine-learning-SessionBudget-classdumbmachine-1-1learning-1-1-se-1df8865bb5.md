<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning::SessionBudget

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/learning/SessionBudget.java](../../../../src/main/java/dumbmachine/learning/SessionBudget.java) (snapshot line 30)

Cumulative session request budget covering ALL external inference (oracle judgments, theory-authoring, and provider-bound retries), enforced centrally and durably
...\[excerpt omitted\]...
 active at a time (coordinator lock), so the static in-flight counter is unambiguous; it is reset when a fresh continuous run begins.

Doxygen XML: [classdumbmachine\_1\_1learning\_1\_1\_session\_budget.xml](../../doxygen/xml/classdumbmachine_1_1learning_1_1_session_budget.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)
- [REAL\_CORPUS\_ACCEPTANCE P2: Safe Controls Lifecycle Verification](../../../ratchet/gaps/02-safe-controls-lifecycle.md)

## SQL object mentions in current source

- [session\_budget](../database/session-budget-a4b7c4ea61.md) — source line 17
- [budget\_renewals](../database/budget-renewals-8db69cc85a.md) — source line 62

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/AttemptGateTest.java](../../../../src/test/java/dumbmachine/AttemptGateTest.java) — line 3
- [src/test/java/dumbmachine/CoordinatorContinuousTest.java](../../../../src/test/java/dumbmachine/CoordinatorContinuousTest.java) — line 34
- [src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java) — line 152

## Members

- final int dumbmachine.learning.SessionBudget.DEFAULT\_LIMIT — snapshot line 31
  - Referenced by: [dumbmachine.ui.LearnView.open](dumbmachine-ui-LearnView-classdumbmachine-1-1ui-1-1-learn-view-eab5b755fe.md), [dumbmachine.learning.SessionBudget.renew](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md)
- final AtomicInteger dumbmachine.learning.SessionBudget.IN\_FLIGHT — snapshot line 32
  - Referenced by: [dumbmachine.learning.SessionBudget.release](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md), [dumbmachine.learning.SessionBudget.resetInflight](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md), [dumbmachine.learning.SessionBudget.snapshot](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md), [dumbmachine.learning.SessionBudget.tryAcquire](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md)
- final Connection dumbmachine.learning.SessionBudget.c — snapshot line 33
  - Referenced by: [dumbmachine.learning.SessionBudget.limit](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md), [dumbmachine.learning.SessionBudget.renew](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md), [dumbmachine.learning.SessionBudget.SessionBudget](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md), [dumbmachine.learning.SessionBudget.setLimit](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md), [dumbmachine.learning.SessionBudget.snapshot](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md), [dumbmachine.learning.SessionBudget.tryAcquire](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md), [dumbmachine.learning.SessionBudget.tryAcquireAttempt](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md)
- dumbmachine.learning.SessionBudget.SessionBudget(Connection c) — snapshot line 46
  - References: [dumbmachine.learning.SessionBudget.c](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md)
  - Referenced by: [dumbmachine.AttemptGateTest.main](dumbmachine-AttemptGateTest-classdumbmachine-1-1-attempt-gate-test-91e0abc86d.md), [dumbmachine.ui.SweepView.refreshSessionBudgetLabel](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md), [dumbmachine.learning.LearningCoordinator.runCycle](dumbmachine-learning-LearningCoordinator-classdumbmachine-1-1learning--5ad9534eb1.md), [dumbmachine.learning.CoordinatorRuntime.spec](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md)
- record dumbmachine.learning.SessionBudget.Snapshot(int consumed, int limit, int remaining, int inFlight) — snapshot line 49
  - Snapshot of the durable budget plus the process-local in-flight request count.
  - References: [dumbmachine.learning.SessionBudget.limit](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md)
  - Referenced by: [dumbmachine.learning.SessionBudget.snapshot](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md)
- void dumbmachine.learning.SessionBudget.setLimit(int limit) — snapshot line 54
  - Configure the operator-set session limit (\>=1). Durable; applies immediately.
  - References: [dumbmachine.learning.SessionBudget.c](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md), [dumbmachine.learning.SessionBudget.limit](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.CoordinatorContinuousTest.main](dumbmachine-CoordinatorContinuousTest-classdumbmachine-1-1-coordinator-3ea15dd5b7.md), [dumbmachine.learning.SessionBudget.renew](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md)
- int dumbmachine.learning.SessionBudget.renew(int newLimit, String reason) — snapshot line 65
  - Explicit, deliberate budget RENEWAL (REAL\_CORPUS\_ACCEPTANCE P0): the only supported way to change a budget that already has consumed requests. Records the previou
...\[excerpt omitted\]...
uctable, and emits a telemetry event. Never called implicitly by resume/restart — a resume keeps the durable limit exactly as it was.
  - References: [dumbmachine.learning.SessionBudget.c](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md), [dumbmachine.learning.SessionBudget.DEFAULT\_LIMIT](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md), [dumbmachine.telemetry.SessionTelemetry.event](dumbmachine-telemetry-SessionTelemetry-classdumbmachine-1-1telemetry-1-8e5ca0db38.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.learning.SessionBudget.setLimit](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md), [dumbmachine.persistence.Sql.transaction](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- int dumbmachine.learning.SessionBudget.limit() — snapshot line 85
  - Read the configured session limit.
  - References: [dumbmachine.learning.SessionBudget.c](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.learning.SessionBudget.setLimit](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md), [dumbmachine.learning.SessionBudget.Snapshot](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md), [dumbmachine.learning.SessionBudget.snapshot](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md)
- boolean dumbmachine.learning.SessionBudget.tryAcquire() — snapshot line 92
  - Atomically reserve one external-request slot. Returns true if a slot was granted (the caller MUST release() once the request settles, even on failure), false when the session budget is exhausted. Never throws on exhaustion.
  - References: [dumbmachine.learning.SessionBudget.c](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md), [dumbmachine.learning.SessionBudget.IN\_FLIGHT](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.learning.ActiveSweep.dispatchBatch](dumbmachine-learning-ActiveSweep-classdumbmachine-1-1learning-1-1-acti-8b4395de16.md)
- boolean dumbmachine.learning.SessionBudget.tryAcquireAttempt(String actor, String reason) — snapshot line 103
  - Reserve one additional PHYSICAL HTTP attempt slot (a connect RETRY of an already-reserved logical request): durable consumption only. The in-flight gauge stays ca
...\[excerpt omitted\]...
 never inflates it. This is the AttemptGate the provider adapters consult at the actual attempt boundary (REAL\_CORPUS\_ACCEPTANCE P0).
  - References: [dumbmachine.learning.SessionBudget.c](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md), [dumbmachine.telemetry.SessionTelemetry.event](dumbmachine-telemetry-SessionTelemetry-classdumbmachine-1-1telemetry-1-8e5ca0db38.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- void dumbmachine.learning.SessionBudget.release() — snapshot line 113
  - Release the in-flight slot for a request that was previously acquired.
  - References: [dumbmachine.learning.SessionBudget.IN\_FLIGHT](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md)
  - Referenced by: [dumbmachine.learning.ActiveSweep.settleNext](dumbmachine-learning-ActiveSweep-classdumbmachine-1-1learning-1-1-acti-8b4395de16.md)
- Snapshot dumbmachine.learning.SessionBudget.snapshot() — snapshot line 116
  - Durable + in-flight figures for the live UI.
  - References: [dumbmachine.learning.SessionBudget.c](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md), [dumbmachine.learning.SessionBudget.IN\_FLIGHT](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md), [dumbmachine.learning.SessionBudget.limit](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.learning.SessionBudget.Snapshot](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md)
  - Referenced by: [dumbmachine.learning.ActiveSweep.run](dumbmachine-learning-ActiveSweep-classdumbmachine-1-1learning-1-1-acti-8b4395de16.md)
- static void dumbmachine.learning.SessionBudget.resetInflight() — snapshot line 124
  - Reset the process-local in-flight counter (a fresh continuous run starts with no outstanding requests; any prior run's releases have already completed). Never touches the durable count.
  - References: [dumbmachine.learning.SessionBudget.IN\_FLIGHT](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md)
  - Referenced by: [dumbmachine.learning.LearningCoordinator.runContinuous](dumbmachine-learning-LearningCoordinator-classdumbmachine-1-1learning--5ad9534eb1.md)
