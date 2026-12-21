<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning::SessionBudget::AttemptGate

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/learning/SessionBudget.java](../../../../src/main/java/dumbmachine/learning/SessionBudget.java) (snapshot line 41)

Per-HTTP-attempt gate (REAL\_CORPUS\_ACCEPTANCE P0): learning-paid provider paths enforce the durable attempt cap AT THE ACTUAL ATTEMPT BOUNDARY. The first attempt 
...\[excerpt omitted\]...
nd is refused fail-closed when the budget is spent. Non-learning callers leave the gate unset and keep the legacy allow-all behavior.

Doxygen XML: [interfacedumbmachine\_1\_1learning\_1\_1\_session\_budget\_1\_1\_attempt\_gate.xml](../../doxygen/xml/interfacedumbmachine_1_1learning_1_1_session_budget_1_1_attempt_gate.xml)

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

- boolean dumbmachine.learning.SessionBudget.AttemptGate.tryAcquire(String actor, String reason) — snapshot line 43
  - Reserve one additional physical attempt; false = budget exhausted, attempt refused.
  - Referenced by: [dumbmachine.oracle.OpenRouterOracle.judge](dumbmachine-oracle-OpenRouterOracle-classdumbmachine-1-1oracle-1-1-ope-b7f3c8e77d.md), [dumbmachine.author.OpenRouterAuthor.propose](dumbmachine-author-OpenRouterAuthor-classdumbmachine-1-1author-1-1-ope-03d33e26d9.md)
