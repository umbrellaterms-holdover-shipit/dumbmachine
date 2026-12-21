<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning::ActiveScoring

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/learning/ActiveScoring.java](../../../../src/main/java/dumbmachine/learning/ActiveScoring.java) (snapshot line 9)

Refit between batches; select diverse probes without requiring more oracle calls.

Doxygen XML: [classdumbmachine\_1\_1learning\_1\_1\_active\_scoring.xml](../../doxygen/xml/classdumbmachine_1_1learning_1_1_active_scoring.xml)

## Related documentation

- [DumbMachine — restore bidirectional learning with executable colors](../../../BIDIRECTIONAL_RULE_LEARNING.md)
- [DumbMachine domain generalization — architecture plan](../../../DOMAIN_GENERALIZATION_PLAN.md)

## SQL object mentions in current source

- [oracle\_configs](../database/oracle-configs-20a24b747f.md) — source line 25
- [queries](../database/queries-07193df400.md) — source line 32
- [observations](../database/observations-bfc5a6b45b.md) — source line 32
- [experiment\_candidates](../database/experiment-candidates-26af1d5b59.md) — source line 48

## Tests mentioning this source symbol

(none found)

## Members

- final Connection dumbmachine.learning.ActiveScoring.c — snapshot line 12
  - Referenced by: [dumbmachine.learning.ActiveScoring.ActiveScoring](dumbmachine-learning-ActiveScoring-classdumbmachine-1-1learning-1-1-ac-7587f37147.md), [dumbmachine.learning.ActiveScoring.refresh](dumbmachine-learning-ActiveScoring-classdumbmachine-1-1learning-1-1-ac-7587f37147.md)
- record dumbmachine.learning.ActiveScoring.Item(long candidate, long query, String surface, double oldReach, double cost) — snapshot line 10
  - Referenced by: [dumbmachine.learning.ActiveScoring.refresh](dumbmachine-learning-ActiveScoring-classdumbmachine-1-1learning-1-1-ac-7587f37147.md)
- record dumbmachine.learning.ActiveScoring.Slot(String word, String context) — snapshot line 11
  - Referenced by: [dumbmachine.learning.ActiveScoring.refresh](dumbmachine-learning-ActiveScoring-classdumbmachine-1-1learning-1-1-ac-7587f37147.md), [dumbmachine.learning.ActiveScoring.slots](dumbmachine-learning-ActiveScoring-classdumbmachine-1-1learning-1-1-ac-7587f37147.md)
- dumbmachine.learning.ActiveScoring.ActiveScoring(Connection c) — snapshot line 13
  - References: [dumbmachine.learning.ActiveScoring.c](dumbmachine-learning-ActiveScoring-classdumbmachine-1-1learning-1-1-ac-7587f37147.md)
  - Referenced by: [dumbmachine.oracle.OracleQueue.reserve](dumbmachine-oracle-OracleQueue-classdumbmachine-1-1oracle-1-1-oracle-q-f5f3217897.md)
- void dumbmachine.learning.ActiveScoring.refresh(long experiment) — snapshot line 23
  - References: [dumbmachine.learning.ActiveScoring.c](dumbmachine-learning-ActiveScoring-classdumbmachine-1-1learning-1-1-ac-7587f37147.md), [dumbmachine.learning.SparseMembership.Cell](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.CommitteeStore.CommitteeStore](dumbmachine-learning-CommitteeStore-classdumbmachine-1-1learning-1-1-c-642dbfdab1.md), [dumbmachine.oracle.OpenRouterOracle.criterionFor](dumbmachine-oracle-OpenRouterOracle-classdumbmachine-1-1oracle-1-1-ope-b7f3c8e77d.md), [dumbmachine.learning.ActiveScoring.Item](dumbmachine-learning-ActiveScoring-classdumbmachine-1-1learning-1-1-ac-7587f37147.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.learning.ActiveScoring.Slot](dumbmachine-learning-ActiveScoring-classdumbmachine-1-1learning-1-1-ac-7587f37147.md), [dumbmachine.learning.ActiveScoring.slots](dumbmachine-learning-ActiveScoring-classdumbmachine-1-1learning-1-1-ac-7587f37147.md), [dumbmachine.learning.SparseMembership.SparseMembership](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.persistence.Sql.string](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- static List\< Slot \> dumbmachine.learning.ActiveScoring.slots(String surface) — snapshot line 14
  - References: [dumbmachine.learning.ActiveScoring.Slot](dumbmachine-learning-ActiveScoring-classdumbmachine-1-1learning-1-1-ac-7587f37147.md), [dumbmachine.corpus.Tokenizer.tokenize](dumbmachine-corpus-Tokenizer-classdumbmachine-1-1corpus-1-1-tokenizer-84f32f9365.md)
  - Referenced by: [dumbmachine.learning.ActiveScoring.refresh](dumbmachine-learning-ActiveScoring-classdumbmachine-1-1learning-1-1-ac-7587f37147.md)
