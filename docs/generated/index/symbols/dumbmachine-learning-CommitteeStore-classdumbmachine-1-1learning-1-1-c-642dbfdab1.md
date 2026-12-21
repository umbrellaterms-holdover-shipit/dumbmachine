<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning::CommitteeStore

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/learning/CommitteeStore.java](../../../../src/main/java/dumbmachine/learning/CommitteeStore.java) (snapshot line 8)

Committee priors and predictions are persistent; posterior is derived from the observation cache.

Doxygen XML: [classdumbmachine\_1\_1learning\_1\_1\_committee\_store.xml](../../doxygen/xml/classdumbmachine_1_1learning_1_1_committee_store.xml)

## Related documentation

(none found)

## SQL object mentions in current source

- [candidate\_predictions](../database/candidate-predictions-3c53351222.md) — source line 14
- [hypotheses](../database/hypotheses-3eb74861c9.md) — source line 14
- [experiment\_candidates](../database/experiment-candidates-26af1d5b59.md) — source line 14
- [observations](../database/observations-bfc5a6b45b.md) — source line 23
- [experiments](../database/experiments-8b2df81cc3.md) — source line 31

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/ActiveLearningTest.java](../../../../src/test/java/dumbmachine/ActiveLearningTest.java) — line 38

## Members

- final Connection dumbmachine.learning.CommitteeStore.c — snapshot line 9
  - Referenced by: [dumbmachine.learning.CommitteeStore.add](dumbmachine-learning-CommitteeStore-classdumbmachine-1-1learning-1-1-c-642dbfdab1.md), [dumbmachine.learning.CommitteeStore.CommitteeStore](dumbmachine-learning-CommitteeStore-classdumbmachine-1-1learning-1-1-c-642dbfdab1.md), [dumbmachine.learning.CommitteeStore.load](dumbmachine-learning-CommitteeStore-classdumbmachine-1-1learning-1-1-c-642dbfdab1.md)
- dumbmachine.learning.CommitteeStore.CommitteeStore(Connection c) — snapshot line 10
  - References: [dumbmachine.learning.CommitteeStore.c](dumbmachine-learning-CommitteeStore-classdumbmachine-1-1learning-1-1-c-642dbfdab1.md)
  - Referenced by: [dumbmachine.ActiveLearningTest.main](dumbmachine-ActiveLearningTest-classdumbmachine-1-1-active-learning-te-882ac9fb4c.md), [dumbmachine.learning.ActiveScoring.refresh](dumbmachine-learning-ActiveScoring-classdumbmachine-1-1learning-1-1-ac-7587f37147.md)
- Committee dumbmachine.learning.CommitteeStore.load(long experiment) — snapshot line 11
  - References: [dumbmachine.learning.CommitteeStore.c](dumbmachine-learning-CommitteeStore-classdumbmachine-1-1learning-1-1-c-642dbfdab1.md), [dumbmachine.learning.Committee.Committee](dumbmachine-learning-Committee-classdumbmachine-1-1learning-1-1-commit-5a3bb0587b.md), [dumbmachine.learning.Committee.Hypothesis](dumbmachine-learning-Committee-classdumbmachine-1-1learning-1-1-commit-5a3bb0587b.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- void dumbmachine.learning.CommitteeStore.add(long experiment, String label, double prior, Map\< Long, Committee.Prediction \> predictions) — snapshot line 28
  - References: [dumbmachine.learning.CommitteeStore.c](dumbmachine-learning-CommitteeStore-classdumbmachine-1-1learning-1-1-c-642dbfdab1.md), [dumbmachine.persistence.Sql.insert](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.transaction](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
