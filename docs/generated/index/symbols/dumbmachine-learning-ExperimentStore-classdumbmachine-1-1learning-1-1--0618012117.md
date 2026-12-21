<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning::ExperimentStore

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/learning/ExperimentStore.java](../../../../src/main/java/dumbmachine/learning/ExperimentStore.java) (snapshot line 8)

Durable candidate pool; dispatch and reservation lifecycle belong to Wave 3.

Doxygen XML: [classdumbmachine\_1\_1learning\_1\_1\_experiment\_store.xml](../../doxygen/xml/classdumbmachine_1_1learning_1_1_experiment_store.xml)

## Related documentation

(none found)

## SQL object mentions in current source

- [experiments](../database/experiments-8b2df81cc3.md) — source line 15
- [experiment\_candidates](../database/experiment-candidates-26af1d5b59.md) — source line 20
- [hypotheses](../database/hypotheses-3eb74861c9.md) — source line 25
- [candidate\_predictions](../database/candidate-predictions-3c53351222.md) — source line 28
- [observations](../database/observations-bfc5a6b45b.md) — source line 33

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/ActiveLearningTest.java](../../../../src/test/java/dumbmachine/ActiveLearningTest.java) — line 28
- [src/test/java/dumbmachine/PersistenceTest.java](../../../../src/test/java/dumbmachine/PersistenceTest.java) — line 49

## Members

- final Connection dumbmachine.learning.ExperimentStore.c — snapshot line 12
  - Referenced by: [dumbmachine.learning.ExperimentStore.create](dumbmachine-learning-ExperimentStore-classdumbmachine-1-1learning-1-1--0618012117.md), [dumbmachine.learning.ExperimentStore.ExperimentStore](dumbmachine-learning-ExperimentStore-classdumbmachine-1-1learning-1-1--0618012117.md), [dumbmachine.learning.ExperimentStore.hypothesis](dumbmachine-learning-ExperimentStore-classdumbmachine-1-1learning-1-1--0618012117.md), [dumbmachine.learning.ExperimentStore.pending](dumbmachine-learning-ExperimentStore-classdumbmachine-1-1learning-1-1--0618012117.md), [dumbmachine.learning.ExperimentStore.predict](dumbmachine-learning-ExperimentStore-classdumbmachine-1-1learning-1-1--0618012117.md), [dumbmachine.learning.ExperimentStore.propose](dumbmachine-learning-ExperimentStore-classdumbmachine-1-1learning-1-1--0618012117.md)
- record dumbmachine.learning.ExperimentStore.Candidate(long id, long query, double information, double reach, double cost, String reason) — snapshot line 11
  - Referenced by: [dumbmachine.learning.AcquisitionSelector.diverseImpact](dumbmachine-learning-AcquisitionSelector-interfacedumbmachine-1-1learn-9e8c4f618f.md), [dumbmachine.learning.AcquisitionSelector.impact](dumbmachine-learning-AcquisitionSelector-interfacedumbmachine-1-1learn-9e8c4f618f.md), [dumbmachine.ActiveLearningTest.main](dumbmachine-ActiveLearningTest-classdumbmachine-1-1-active-learning-te-882ac9fb4c.md), [dumbmachine.learning.ExperimentStore.pending](dumbmachine-learning-ExperimentStore-classdumbmachine-1-1learning-1-1--0618012117.md), [dumbmachine.oracle.OracleQueue.reserve](dumbmachine-oracle-OracleQueue-classdumbmachine-1-1oracle-1-1-oracle-q-f5f3217897.md)
- dumbmachine.learning.ExperimentStore.ExperimentStore(Connection c) — snapshot line 13
  - References: [dumbmachine.learning.ExperimentStore.c](dumbmachine-learning-ExperimentStore-classdumbmachine-1-1learning-1-1--0618012117.md)
  - Referenced by: [dumbmachine.PersistenceTest.main](dumbmachine-PersistenceTest-classdumbmachine-1-1-persistence-test-f5efdca6b2.md)
- long dumbmachine.learning.ExperimentStore.create(long version, Game game, long seed, int budget) — snapshot line 14
  - References: [dumbmachine.learning.ExperimentStore.c](dumbmachine-learning-ExperimentStore-classdumbmachine-1-1learning-1-1--0618012117.md), [dumbmachine.persistence.Sql.insert](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- long dumbmachine.learning.ExperimentStore.propose(long experiment, long query, double information, double reach, double cost, String reason) — snapshot line 17
  - References: [dumbmachine.learning.ExperimentStore.c](dumbmachine-learning-ExperimentStore-classdumbmachine-1-1learning-1-1--0618012117.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.transaction](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- long dumbmachine.learning.ExperimentStore.hypothesis(long version, String label, String description) — snapshot line 24
  - References: [dumbmachine.learning.ExperimentStore.c](dumbmachine-learning-ExperimentStore-classdumbmachine-1-1learning-1-1--0618012117.md), [dumbmachine.persistence.Sql.insert](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.learning.ExperimentStore.predict](dumbmachine-learning-ExperimentStore-classdumbmachine-1-1learning-1-1--0618012117.md)
- void dumbmachine.learning.ExperimentStore.predict(long candidate, long hypothesis, Prediction prediction) — snapshot line 27
  - References: [dumbmachine.learning.ExperimentStore.c](dumbmachine-learning-ExperimentStore-classdumbmachine-1-1learning-1-1--0618012117.md), [dumbmachine.learning.ExperimentStore.hypothesis](dumbmachine-learning-ExperimentStore-classdumbmachine-1-1learning-1-1--0618012117.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- List\< Candidate \> dumbmachine.learning.ExperimentStore.pending(long experiment, int limit) — snapshot line 30
  - References: [dumbmachine.learning.ExperimentStore.c](dumbmachine-learning-ExperimentStore-classdumbmachine-1-1learning-1-1--0618012117.md), [dumbmachine.learning.ExperimentStore.Candidate](dumbmachine-learning-ExperimentStore-classdumbmachine-1-1learning-1-1--0618012117.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
