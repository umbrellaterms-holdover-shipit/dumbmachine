<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning::EvidenceStoreV2

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/learning/EvidenceStoreV2.java](../../../../src/main/java/dumbmachine/learning/EvidenceStoreV2.java) (snapshot line 13)

Sparse empirical observation store for the V2 learner (plan Section 2.3). UNKNOWN = absent row (lazily, never materialized as a label). Every observation is conte
...\[excerpt omitted\]...
 here. This writer records evidence only; budget reservations happen at dispatch time (P4) and a cache hit here costs no reservation.

Doxygen XML: [classdumbmachine\_1\_1learning\_1\_1\_evidence\_store\_v2.xml](../../doxygen/xml/classdumbmachine_1_1learning_1_1_evidence_store_v2.xml)

## Related documentation

- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [queries](../database/queries-07193df400.md) — source line 10
- [observations](../database/observations-bfc5a6b45b.md) — source line 10
- [dm\_v2\_observations](../database/dm-v2-observations-73ed7ba95f.md) — source line 35

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/ActiveSweepScaleTest.java](../../../../src/test/java/dumbmachine/ActiveSweepScaleTest.java) — line 42
- [src/test/java/dumbmachine/ActiveSweepTest.java](../../../../src/test/java/dumbmachine/ActiveSweepTest.java) — line 45
- [src/test/java/dumbmachine/ColdStartAcceptanceTest.java](../../../../src/test/java/dumbmachine/ColdStartAcceptanceTest.java) — line 54
- [src/test/java/dumbmachine/CoordinatorContinuousTest.java](../../../../src/test/java/dumbmachine/CoordinatorContinuousTest.java) — line 44
- [src/test/java/dumbmachine/CoordinatorTest.java](../../../../src/test/java/dumbmachine/CoordinatorTest.java) — line 44
- [src/test/java/dumbmachine/CoordinatorWalk.java](../../../../src/test/java/dumbmachine/CoordinatorWalk.java) — line 44
- [src/test/java/dumbmachine/CorpusBootstrapTest.java](../../../../src/test/java/dumbmachine/CorpusBootstrapTest.java) — line 62
- [src/test/java/dumbmachine/QuerySubstrateTest.java](../../../../src/test/java/dumbmachine/QuerySubstrateTest.java) — line 69
- [src/test/java/dumbmachine/RealCorpusScaleAcceptanceTest.java](../../../../src/test/java/dumbmachine/RealCorpusScaleAcceptanceTest.java) — line 169
- [src/test/java/dumbmachine/RuleTaskCorrectnessTest.java](../../../../src/test/java/dumbmachine/RuleTaskCorrectnessTest.java) — line 41
- [src/test/java/dumbmachine/RuleTaskTest.java](../../../../src/test/java/dumbmachine/RuleTaskTest.java) — line 38
- [src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java) — line 54
- [src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java) — line 68
- [src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java) — line 8
- [src/testfx/java/dumbmachine/GateSweepUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateSweepUiSmoke.java) — line 50

## Members

- final Connection dumbmachine.learning.EvidenceStoreV2.c — snapshot line 25
  - Referenced by: [dumbmachine.learning.EvidenceStoreV2.binaryCounts](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md), [dumbmachine.learning.EvidenceStoreV2.EvidenceStoreV2](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md), [dumbmachine.learning.EvidenceStoreV2.fragmentBinaryCounts](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md), [dumbmachine.learning.EvidenceStoreV2.judgment](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md), [dumbmachine.learning.EvidenceStoreV2.observed](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md), [dumbmachine.learning.EvidenceStoreV2.record](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md)
- record dumbmachine.learning.EvidenceStoreV2.Observation(Judgment judgment, Source source, String oracle, String oracleVersion, String rendered, boolean cached) — snapshot line 16
  - References: [dumbmachine.learning.EvidenceStoreV2.judgment](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md), [dumbmachine.learning.EvidenceStoreV2.Observation](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md), [dumbmachine.learning.EvidenceStoreV2.record](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md)
  - Referenced by: [dumbmachine.ActiveSweepScaleTest.main](dumbmachine-ActiveSweepScaleTest-classdumbmachine-1-1-active-sweep-sca-0433cd6afc.md), [dumbmachine.QuerySubstrateTest.main](dumbmachine-QuerySubstrateTest-classdumbmachine-1-1-query-substrate-te-03d31ca9f4.md), [dumbmachine.RuleTaskCorrectnessTest.main](dumbmachine-RuleTaskCorrectnessTest-classdumbmachine-1-1-rule-task-cor-ad0a259c13.md), [dumbmachine.RuleTaskTest.main](dumbmachine-RuleTaskTest-classdumbmachine-1-1-rule-task-test-ed02d23983.md), [dumbmachine.ActiveSweepTest.obs](dumbmachine-ActiveSweepTest-classdumbmachine-1-1-active-sweep-test-ded3bb6a3c.md), [dumbmachine.learning.EvidenceStoreV2.Observation](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md), [dumbmachine.learning.EvidenceStoreV2.record](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md), [dumbmachine.learning.ActiveSweep.settleNext](dumbmachine-learning-ActiveSweep-classdumbmachine-1-1learning-1-1-acti-8b4395de16.md)
- dumbmachine.learning.EvidenceStoreV2.EvidenceStoreV2(Connection c) — snapshot line 26
  - References: [dumbmachine.learning.EvidenceStoreV2.c](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md)
  - Referenced by: [dumbmachine.learning.ActiveSweep.alreadyObserved](dumbmachine-learning-ActiveSweep-classdumbmachine-1-1learning-1-1-acti-8b4395de16.md), [dumbmachine.learning.BayesianMembershipEstimator.BayesianMembershipEstimator](dumbmachine-learning-BayesianMembershipEstimator-classdumbmachine-1-1l-7f1c2562a0.md), [dumbmachine.learning.CandidatePopulation.CandidatePopulation](dumbmachine-learning-CandidatePopulation-classdumbmachine-1-1learning--aa488c5a9e.md), [dumbmachine.ActiveSweepScaleTest.main](dumbmachine-ActiveSweepScaleTest-classdumbmachine-1-1-active-sweep-sca-0433cd6afc.md), [dumbmachine.ActiveSweepTest.main](dumbmachine-ActiveSweepTest-classdumbmachine-1-1-active-sweep-test-ded3bb6a3c.md), [dumbmachine.QuerySubstrateTest.main](dumbmachine-QuerySubstrateTest-classdumbmachine-1-1-query-substrate-te-03d31ca9f4.md), [dumbmachine.RuleTaskCorrectnessTest.main](dumbmachine-RuleTaskCorrectnessTest-classdumbmachine-1-1-rule-task-cor-ad0a259c13.md), [dumbmachine.RuleTaskTest.main](dumbmachine-RuleTaskTest-classdumbmachine-1-1-rule-task-test-ed02d23983.md), [dumbmachine.learning.RuleInformedSweepModel.queryCounts](dumbmachine-learning-RuleInformedSweepModel-classdumbmachine-1-1learni-fba4aecc7b.md), [dumbmachine.learning.ActiveSweep.settleNext](dumbmachine-learning-ActiveSweep-classdumbmachine-1-1learning-1-1-acti-8b4395de16.md)
- boolean dumbmachine.learning.EvidenceStoreV2.record(String contextKey, long queryId, long fragmentId, Observation o) — snapshot line 32
  - Record an observation. Returns true when a NEW row was inserted, false when the pair was already observed in this context (cache hit — the second write is idempotent and costs no reservation). A conflicting cached judgment under the same context is refused, mirroring the legacy cache discipline.
  - References: [dumbmachine.learning.EvidenceStoreV2.c](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md), [dumbmachine.learning.EvidenceStoreV2.Observation](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md), [dumbmachine.persistence.Sql.string](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.transaction](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.learning.EvidenceStoreV2.Observation](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md)
- Optional\< Judgment \> dumbmachine.learning.EvidenceStoreV2.judgment(String contextKey, long queryId, long fragmentId) — snapshot line 48
  - The empirical judgment of a pair in this context; empty = UNKNOWN (unobserved).
  - References: [dumbmachine.learning.EvidenceStoreV2.c](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.learning.EvidenceStoreV2.Observation](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md)
- boolean dumbmachine.learning.EvidenceStoreV2.observed(String contextKey, long queryId, long fragmentId) — snapshot line 56
  - True when the pair is already observed in this context (a cache hit; costs no reservation).
  - References: [dumbmachine.learning.EvidenceStoreV2.c](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- long\[\] dumbmachine.learning.EvidenceStoreV2.binaryCounts(String contextKey, long queryId) — snapshot line 62
  - Binary evidence counts for a query over a given fragment population (context-scoped).
  - References: [dumbmachine.learning.EvidenceStoreV2.c](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.learning.BayesianMembershipEstimator.probabilityValid](dumbmachine-learning-BayesianMembershipEstimator-classdumbmachine-1-1l-7f1c2562a0.md)
- long\[\] dumbmachine.learning.EvidenceStoreV2.fragmentBinaryCounts(String contextKey, long fragmentId) — snapshot line 69
  - Binary evidence counts for a fragment across all queries (context-scoped; mandate §5 isolation).
  - References: [dumbmachine.learning.EvidenceStoreV2.c](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.learning.BayesianMembershipEstimator.probabilityValid](dumbmachine-learning-BayesianMembershipEstimator-classdumbmachine-1-1l-7f1c2562a0.md)
