<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning::AcquisitionSelector

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/learning/AcquisitionSelector.java](../../../../src/main/java/dumbmachine/learning/AcquisitionSelector.java) (snapshot line 6)

Pure, deterministic selection against a supplied candidate pool. No oracle calls.

Doxygen XML: [interfacedumbmachine\_1\_1learning\_1\_1\_acquisition\_selector.xml](../../doxygen/xml/interfacedumbmachine_1_1learning_1_1_acquisition_selector.xml)

## Related documentation

- [DumbMachine domain generalization — architecture plan](../../../DOMAIN_GENERALIZATION_PLAN.md)

## SQL object mentions in current source

(none found)

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/ActiveLearningTest.java](../../../../src/test/java/dumbmachine/ActiveLearningTest.java) — line 30
- [src/test/java/dumbmachine/PersistenceTest.java](../../../../src/test/java/dumbmachine/PersistenceTest.java) — line 55

## Members

- List\< ExperimentStore.Candidate \> dumbmachine.learning.AcquisitionSelector.select(List\< ExperimentStore.Candidate \> pool, int count, long seed) — snapshot line 7
  - Referenced by: [dumbmachine.ActiveLearningTest.main](dumbmachine-ActiveLearningTest-classdumbmachine-1-1-active-learning-te-882ac9fb4c.md), [dumbmachine.PersistenceTest.main](dumbmachine-PersistenceTest-classdumbmachine-1-1-persistence-test-f5efdca6b2.md)
- static AcquisitionSelector dumbmachine.learning.AcquisitionSelector.random() — snapshot line 8
  - Referenced by: [dumbmachine.learning.AcquisitionSelector.diverseImpact](dumbmachine-learning-AcquisitionSelector-interfacedumbmachine-1-1learn-9e8c4f618f.md), [dumbmachine.ActiveLearningTest.main](dumbmachine-ActiveLearningTest-classdumbmachine-1-1-active-learning-te-882ac9fb4c.md), [dumbmachine.PersistenceTest.main](dumbmachine-PersistenceTest-classdumbmachine-1-1-persistence-test-f5efdca6b2.md), [dumbmachine.oracle.OracleQueue.reserve](dumbmachine-oracle-OracleQueue-classdumbmachine-1-1oracle-1-1-oracle-q-f5f3217897.md)
- static AcquisitionSelector dumbmachine.learning.AcquisitionSelector.impact() — snapshot line 16
  - References: [dumbmachine.learning.ExperimentStore.Candidate](dumbmachine-learning-ExperimentStore-classdumbmachine-1-1learning-1-1--0618012117.md)
  - Referenced by: [dumbmachine.PersistenceTest.main](dumbmachine-PersistenceTest-classdumbmachine-1-1-persistence-test-f5efdca6b2.md)
- static AcquisitionSelector dumbmachine.learning.AcquisitionSelector.diverseImpact(long priorAttempts) — snapshot line 22
  - Deterministic one-in-five exploratory selection, including across single-item batches.
  - References: [dumbmachine.learning.ExperimentStore.Candidate](dumbmachine-learning-ExperimentStore-classdumbmachine-1-1learning-1-1--0618012117.md), [dumbmachine.learning.AcquisitionSelector.random](dumbmachine-learning-AcquisitionSelector-interfacedumbmachine-1-1learn-9e8c4f618f.md)
  - Referenced by: [dumbmachine.ActiveLearningTest.main](dumbmachine-ActiveLearningTest-classdumbmachine-1-1-active-learning-te-882ac9fb4c.md), [dumbmachine.oracle.OracleQueue.reserve](dumbmachine-oracle-OracleQueue-classdumbmachine-1-1oracle-1-1-oracle-q-f5f3217897.md)
