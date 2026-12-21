<!-- Ratchet generated index; do not edit. -->
# observations

Static declarations in repository migrations; not the live schema.

- create-table observations — [src/main/resources/schema/v2.sql](../../../../src/main/resources/schema/v2.sql):71 — columns: id, query\_id, judgment, raw\_answer, provenance, request\_id, input\_tokens, output\_tokens, cost\_micros, elapsed\_ms, created\_at

## Static identifier mentions (not verified query usage)

- [src/main/java/dumbmachine/api/EvidenceService.java](../../../../src/main/java/dumbmachine/api/EvidenceService.java):7
- [src/main/java/dumbmachine/constraints/GrammarMiner.java](../../../../src/main/java/dumbmachine/constraints/GrammarMiner.java):10
- [src/main/java/dumbmachine/discovery/Discovery.java](../../../../src/main/java/dumbmachine/discovery/Discovery.java):32
- [src/main/java/dumbmachine/evaluation/Benchmark.java](../../../../src/main/java/dumbmachine/evaluation/Benchmark.java):121
- [src/main/java/dumbmachine/learning/ActiveScoring.java](../../../../src/main/java/dumbmachine/learning/ActiveScoring.java):32
- [src/main/java/dumbmachine/learning/ActiveSweep.java](../../../../src/main/java/dumbmachine/learning/ActiveSweep.java):28
- [src/main/java/dumbmachine/learning/CandidatePopulation.java](../../../../src/main/java/dumbmachine/learning/CandidatePopulation.java):8
- [src/main/java/dumbmachine/learning/CommitteeStore.java](../../../../src/main/java/dumbmachine/learning/CommitteeStore.java):23
- [src/main/java/dumbmachine/learning/EvidenceStore.java](../../../../src/main/java/dumbmachine/learning/EvidenceStore.java):22
- [src/main/java/dumbmachine/learning/EvidenceStoreV2.java](../../../../src/main/java/dumbmachine/learning/EvidenceStoreV2.java):10
- [src/main/java/dumbmachine/learning/ExperimentStore.java](../../../../src/main/java/dumbmachine/learning/ExperimentStore.java):33
- [src/main/java/dumbmachine/learning/RuleInformedSweepModel.java](../../../../src/main/java/dumbmachine/learning/RuleInformedSweepModel.java):50
- [src/main/java/dumbmachine/learning/SparseMembership.java](../../../../src/main/java/dumbmachine/learning/SparseMembership.java):7
- [src/main/java/dumbmachine/oracle/Criteria.java](../../../../src/main/java/dumbmachine/oracle/Criteria.java):22
- [src/main/java/dumbmachine/oracle/OracleQueue.java](../../../../src/main/java/dumbmachine/oracle/OracleQueue.java):86
- [src/main/java/dumbmachine/ui/LearnView.java](../../../../src/main/java/dumbmachine/ui/LearnView.java):549
- [src/main/java/dumbmachine/ui/LibraryViews.java](../../../../src/main/java/dumbmachine/ui/LibraryViews.java):36
- [src/main/java/dumbmachine/ui/OracleView.java](../../../../src/main/java/dumbmachine/ui/OracleView.java):41
- [src/main/resources/schema/v2.sql](../../../../src/main/resources/schema/v2.sql):71
- [src/main/resources/schema/v29.sql](../../../../src/main/resources/schema/v29.sql):3
- [src/test/java/dumbmachine/ActiveSweepTest.java](../../../../src/test/java/dumbmachine/ActiveSweepTest.java):13
- [src/test/java/dumbmachine/BenchmarkTest.java](../../../../src/test/java/dumbmachine/BenchmarkTest.java):68
- [src/test/java/dumbmachine/CoordinatorWalk.java](../../../../src/test/java/dumbmachine/CoordinatorWalk.java):135
- [src/test/java/dumbmachine/CorpusBootstrapTest.java](../../../../src/test/java/dumbmachine/CorpusBootstrapTest.java):37
- [src/test/java/dumbmachine/OracleTest.java](../../../../src/test/java/dumbmachine/OracleTest.java):23
- [src/test/java/dumbmachine/QuerySubstrateTest.java](../../../../src/test/java/dumbmachine/QuerySubstrateTest.java):13
