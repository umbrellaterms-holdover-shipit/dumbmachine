<!-- Ratchet generated index; do not edit. -->
# dumbmachine::AttemptGateTest

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/test/java/dumbmachine/AttemptGateTest.java](../../../../src/test/java/dumbmachine/AttemptGateTest.java) (snapshot line 12)

REAL\_CORPUS\_ACCEPTANCE P0 — per-HTTP-attempt budget accounting at the attempt boundary: a RETRY of an already-reserved logical request consumes an additional DURA
...\[excerpt omitted\]...
ever inflates the in-flight gauge (that stays carried by the logical reservation). Logical reservations remain acquire/release pairs.

Doxygen XML: [classdumbmachine\_1\_1\_attempt\_gate\_test.xml](../../doxygen/xml/classdumbmachine_1_1_attempt_gate_test.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)
- [REAL\_CORPUS\_ACCEPTANCE P2: Safe Controls Lifecycle Verification](../../../ratchet/gaps/02-safe-controls-lifecycle.md)

## SQL object mentions in current source

- [session\_budget](../database/session-budget-a4b7c4ea61.md) — source line 37

## Tests mentioning this source symbol

(none found)

## Members

- static void dumbmachine.AttemptGateTest.check(boolean ok, String message) — snapshot line 13
  - Referenced by: [dumbmachine.AttemptGateTest.main](dumbmachine-AttemptGateTest-classdumbmachine-1-1-attempt-gate-test-91e0abc86d.md)
- static void dumbmachine.AttemptGateTest.main(String\[\] args) — snapshot line 15
  - References: [dumbmachine.AttemptGateTest.check](dumbmachine-AttemptGateTest-classdumbmachine-1-1-attempt-gate-test-91e0abc86d.md), [dumbmachine.persistence.Database.memory](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.learning.SessionBudget.SessionBudget](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md)
