<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning::EvidenceStore

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/learning/EvidenceStore.java](../../../../src/main/java/dumbmachine/learning/EvidenceStore.java) (snapshot line 8)

Observation cache: UNKNOWN is absent, UNCERTAIN is an actual acquired answer.

Doxygen XML: [classdumbmachine\_1\_1learning\_1\_1\_evidence\_store.xml](../../doxygen/xml/classdumbmachine_1_1learning_1_1_evidence_store.xml)

## Related documentation

- [DumbMachine domain generalization — architecture plan](../../../DOMAIN_GENERALIZATION_PLAN.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [queries](../database/queries-07193df400.md) — source line 16
- [observations](../database/observations-bfc5a6b45b.md) — source line 22

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/ActiveLearningTest.java](../../../../src/test/java/dumbmachine/ActiveLearningTest.java) — line 15
- [src/test/java/dumbmachine/BenchmarkTest.java](../../../../src/test/java/dumbmachine/BenchmarkTest.java) — line 57
- [src/test/java/dumbmachine/OracleTest.java](../../../../src/test/java/dumbmachine/OracleTest.java) — line 26
- [src/test/java/dumbmachine/PersistenceTest.java](../../../../src/test/java/dumbmachine/PersistenceTest.java) — line 46
- [src/test-retired/java/dumbmachine/GateD2ScopeTest.java](../../../../src/test-retired/java/dumbmachine/GateD2ScopeTest.java) — line 7
- [src/test-retired/java/dumbmachine/GateDLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateDLearningTest.java) — line 11
- [src/test-retired/java/dumbmachine/GateESourceTest.java](../../../../src/test-retired/java/dumbmachine/GateESourceTest.java) — line 8
- [src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java) — line 9
- [src/test-retired/java/dumbmachine/PopulationLedgerTest.java](../../../../src/test-retired/java/dumbmachine/PopulationLedgerTest.java) — line 4

## Members

- final Connection dumbmachine.learning.EvidenceStore.c — snapshot line 12
  - Referenced by: [dumbmachine.learning.EvidenceStore.EvidenceStore](dumbmachine-learning-EvidenceStore-classdumbmachine-1-1learning-1-1-ev-6776d4aa76.md), [dumbmachine.learning.EvidenceStore.judgment](dumbmachine-learning-EvidenceStore-classdumbmachine-1-1learning-1-1-ev-6776d4aa76.md), [dumbmachine.learning.EvidenceStore.query](dumbmachine-learning-EvidenceStore-classdumbmachine-1-1learning-1-1-ev-6776d4aa76.md), [dumbmachine.learning.EvidenceStore.record](dumbmachine-learning-EvidenceStore-classdumbmachine-1-1learning-1-1-ev-6776d4aa76.md)
- record dumbmachine.learning.EvidenceStore.Query(String kind, String candidate, String context, String criterion, String oracleVersion) — snapshot line 10
  - References: [dumbmachine.learning.EvidenceStore.record](dumbmachine-learning-EvidenceStore-classdumbmachine-1-1learning-1-1-ev-6776d4aa76.md)
  - Referenced by: [dumbmachine.PopulationLedgerTest.ambiguousOwnerDoesNotDuplicate](dumbmachine-PopulationLedgerTest-classdumbmachine-1-1-population-ledge-5b698687b6.md), [dumbmachine.BenchmarkTest.main](dumbmachine-BenchmarkTest-classdumbmachine-1-1-benchmark-test-f3b724e2af.md), [dumbmachine.GateD2ScopeTest.main](dumbmachine-GateD2ScopeTest-classdumbmachine-1-1-gate-d2-scope-test-c07a3280a0.md), [dumbmachine.PersistenceTest.main](dumbmachine-PersistenceTest-classdumbmachine-1-1-persistence-test-f5efdca6b2.md), [dumbmachine.learning.EvidenceStore.query](dumbmachine-learning-EvidenceStore-classdumbmachine-1-1learning-1-1-ev-6776d4aa76.md), [dumbmachine.oracle.OracleQueue.reserve](dumbmachine-oracle-OracleQueue-classdumbmachine-1-1oracle-1-1-oracle-q-f5f3217897.md), [dumbmachine.learning.CoordinatorRuntime.spec](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md)
- record dumbmachine.learning.EvidenceStore.Observation(Judgment judgment, String raw, String provenance, String requestId, int inputTokens, int outputTokens, Long costMicros, long elapsedMs) — snapshot line 11
  - References: [dumbmachine.learning.EvidenceStore.judgment](dumbmachine-learning-EvidenceStore-classdumbmachine-1-1learning-1-1-ev-6776d4aa76.md), [dumbmachine.learning.EvidenceStore.record](dumbmachine-learning-EvidenceStore-classdumbmachine-1-1learning-1-1-ev-6776d4aa76.md)
  - Referenced by: [dumbmachine.PopulationLedgerTest.ambiguousOwnerDoesNotDuplicate](dumbmachine-PopulationLedgerTest-classdumbmachine-1-1-population-ledge-5b698687b6.md), [dumbmachine.oracle.OpenRouterOracle.decode](dumbmachine-oracle-OpenRouterOracle-classdumbmachine-1-1oracle-1-1-ope-b7f3c8e77d.md), [dumbmachine.GateD2ScopeTest.PermissiveOracle.judge](dumbmachine-GateD2ScopeTest-PermissiveOracle-classdumbmachine-1-1-gate-df316b3876.md), [dumbmachine.GateDLearningTest.GateOracle.judge](dumbmachine-GateDLearningTest-GateOracle-classdumbmachine-1-1-gate-d-l-6ae2f6e77e.md), [dumbmachine.GateESourceTest.PermissiveOracle.judge](dumbmachine-GateESourceTest-PermissiveOracle-classdumbmachine-1-1-gate-b8582d58ec.md), [dumbmachine.GateHOnlineLearningTest.PermissiveOracle.judge](dumbmachine-GateHOnlineLearningTest-PermissiveOracle-classdumbmachine--8e6e849447.md), [dumbmachine.oracle.FakeOracle.judge](dumbmachine-oracle-FakeOracle-classdumbmachine-1-1oracle-1-1-fake-orac-6b90ab7bb0.md), [dumbmachine.oracle.OpenRouterOracle.judge](dumbmachine-oracle-OpenRouterOracle-classdumbmachine-1-1oracle-1-1-ope-b7f3c8e77d.md), [dumbmachine.oracle.Oracle.judge](dumbmachine-oracle-Oracle-interfacedumbmachine-1-1oracle-1-1-oracle-c41b086558.md), [dumbmachine.PopulationLedgerTest.CostedOracle.judge](dumbmachine-PopulationLedgerTest-CostedOracle-classdumbmachine-1-1-pop-202155d14f.md), [dumbmachine.PopulationLedgerTest.CountingOracle.judge](dumbmachine-PopulationLedgerTest-CountingOracle-classdumbmachine-1-1-p-e3bbd4f866.md), [dumbmachine.BenchmarkTest.main](dumbmachine-BenchmarkTest-classdumbmachine-1-1-benchmark-test-f3b724e2af.md), [dumbmachine.GateD2ScopeTest.main](dumbmachine-GateD2ScopeTest-classdumbmachine-1-1-gate-d2-scope-test-c07a3280a0.md), [dumbmachine.PersistenceTest.main](dumbmachine-PersistenceTest-classdumbmachine-1-1-persistence-test-f5efdca6b2.md), [dumbmachine.learning.EvidenceStore.record](dumbmachine-learning-EvidenceStore-classdumbmachine-1-1learning-1-1-ev-6776d4aa76.md)
- dumbmachine.learning.EvidenceStore.EvidenceStore(Connection c) — snapshot line 13
  - References: [dumbmachine.learning.EvidenceStore.c](dumbmachine-learning-EvidenceStore-classdumbmachine-1-1learning-1-1-ev-6776d4aa76.md)
  - Referenced by: [dumbmachine.GateD2ScopeTest.main](dumbmachine-GateD2ScopeTest-classdumbmachine-1-1-gate-d2-scope-test-c07a3280a0.md), [dumbmachine.PersistenceTest.main](dumbmachine-PersistenceTest-classdumbmachine-1-1-persistence-test-f5efdca6b2.md)
- long dumbmachine.learning.EvidenceStore.query(Query q) — snapshot line 14
  - References: [dumbmachine.learning.EvidenceStore.c](dumbmachine-learning-EvidenceStore-classdumbmachine-1-1learning-1-1-ev-6776d4aa76.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.learning.EvidenceStore.Query](dumbmachine-learning-EvidenceStore-classdumbmachine-1-1learning-1-1-ev-6776d4aa76.md), [dumbmachine.persistence.Sql.transaction](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.learning.EvidenceStore.judgment](dumbmachine-learning-EvidenceStore-classdumbmachine-1-1learning-1-1-ev-6776d4aa76.md), [dumbmachine.learning.EvidenceStore.record](dumbmachine-learning-EvidenceStore-classdumbmachine-1-1learning-1-1-ev-6776d4aa76.md)
- boolean dumbmachine.learning.EvidenceStore.record(long query, Observation o) — snapshot line 20
  - References: [dumbmachine.learning.EvidenceStore.c](dumbmachine-learning-EvidenceStore-classdumbmachine-1-1learning-1-1-ev-6776d4aa76.md), [dumbmachine.learning.EvidenceStore.Observation](dumbmachine-learning-EvidenceStore-classdumbmachine-1-1learning-1-1-ev-6776d4aa76.md), [dumbmachine.learning.EvidenceStore.query](dumbmachine-learning-EvidenceStore-classdumbmachine-1-1learning-1-1-ev-6776d4aa76.md), [dumbmachine.persistence.Sql.string](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.transaction](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.learning.EvidenceStore.Observation](dumbmachine-learning-EvidenceStore-classdumbmachine-1-1learning-1-1-ev-6776d4aa76.md), [dumbmachine.learning.EvidenceStore.Query](dumbmachine-learning-EvidenceStore-classdumbmachine-1-1learning-1-1-ev-6776d4aa76.md)
- Optional\< Judgment \> dumbmachine.learning.EvidenceStore.judgment(long query) — snapshot line 27
  - References: [dumbmachine.learning.EvidenceStore.c](dumbmachine-learning-EvidenceStore-classdumbmachine-1-1learning-1-1-ev-6776d4aa76.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.learning.EvidenceStore.query](dumbmachine-learning-EvidenceStore-classdumbmachine-1-1learning-1-1-ev-6776d4aa76.md)
  - Referenced by: [dumbmachine.learning.EvidenceStore.Observation](dumbmachine-learning-EvidenceStore-classdumbmachine-1-1learning-1-1-ev-6776d4aa76.md)
