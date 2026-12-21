<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning::SessionBudget

## Symbols

- [dumbmachine::learning::SessionBudget::AttemptGate](../symbols/dumbmachine-learning-SessionBudget-AttemptGate-interfacedumbmachine-1--7a4803c087.md) (interface, 1 members) — [src/main/java/dumbmachine/learning/SessionBudget.java](../../../../src/main/java/dumbmachine/learning/SessionBudget.java)
  - Per-HTTP-attempt gate (REAL\_CORPUS\_ACCEPTANCE P0): learning-paid provider paths enforce the durable attempt cap AT THE ACTUAL ATTEMPT BOUNDARY. The first attempt 
...\[excerpt omitted\]...
nd is refused fail-closed when the budget is spent. Non-learning callers leave the gate unset and keep the legacy allow-all behavior.
  - Members: tryAcquire

## Related documentation

- [Implementation status](../../../STATUS.md)
- [REAL\_CORPUS\_ACCEPTANCE P2: Safe Controls Lifecycle Verification](../../../ratchet/gaps/02-safe-controls-lifecycle.md)

## SQL object mentions

- [budget\_renewals](../database/budget-renewals-8db69cc85a.md)
- [session\_budget](../database/session-budget-a4b7c4ea61.md)

## Tests mentioning source symbols

- [src/test/java/dumbmachine/AttemptGateTest.java](../../../../src/test/java/dumbmachine/AttemptGateTest.java)
- [src/test/java/dumbmachine/CoordinatorContinuousTest.java](../../../../src/test/java/dumbmachine/CoordinatorContinuousTest.java)
- [src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java)
