<!-- Ratchet generated index; do not edit. -->
# dm\_v2\_observations

Static declarations in repository migrations; not the live schema.

- create-table dm\_v2\_observations — [src/main/resources/schema/v29.sql](../../../../src/main/resources/schema/v29.sql):19 — columns: query\_id, fragment\_id, context\_key, judgment, source, oracle, oracle\_version, rendered, cached, acquired\_at
- create-index dm\_v2\_obs\_query — [src/main/resources/schema/v29.sql](../../../../src/main/resources/schema/v29.sql):31
- create-index dm\_v2\_obs\_fragment — [src/main/resources/schema/v29.sql](../../../../src/main/resources/schema/v29.sql):32

## Static identifier mentions (not verified query usage)

- [src/main/java/dumbmachine/constraints/GrammarMiner.java](../../../../src/main/java/dumbmachine/constraints/GrammarMiner.java):33
- [src/main/java/dumbmachine/constraints/RuleTestFactory.java](../../../../src/main/java/dumbmachine/constraints/RuleTestFactory.java):35
- [src/main/java/dumbmachine/learning/ActiveSweep.java](../../../../src/main/java/dumbmachine/learning/ActiveSweep.java):40
- [src/main/java/dumbmachine/learning/CandidatePopulation.java](../../../../src/main/java/dumbmachine/learning/CandidatePopulation.java):43
- [src/main/java/dumbmachine/learning/CoordinatorRuntime.java](../../../../src/main/java/dumbmachine/learning/CoordinatorRuntime.java):117
- [src/main/java/dumbmachine/learning/CorpusBootstrap.java](../../../../src/main/java/dumbmachine/learning/CorpusBootstrap.java):164
- [src/main/java/dumbmachine/learning/EvidenceStoreV2.java](../../../../src/main/java/dumbmachine/learning/EvidenceStoreV2.java):35
- [src/main/java/dumbmachine/learning/LearningCoordinator.java](../../../../src/main/java/dumbmachine/learning/LearningCoordinator.java):331
- [src/main/java/dumbmachine/learning/RuleInformedSweepModel.java](../../../../src/main/java/dumbmachine/learning/RuleInformedSweepModel.java):53
- [src/main/java/dumbmachine/ui/SweepView.java](../../../../src/main/java/dumbmachine/ui/SweepView.java):311
- [src/main/resources/schema/v29.sql](../../../../src/main/resources/schema/v29.sql):19
- [src/test/java/dumbmachine/ActiveSweepTest.java](../../../../src/test/java/dumbmachine/ActiveSweepTest.java):87
- [src/test/java/dumbmachine/CoordinatorWalk.java](../../../../src/test/java/dumbmachine/CoordinatorWalk.java):138
- [src/test/java/dumbmachine/CorpusBootstrapTest.java](../../../../src/test/java/dumbmachine/CorpusBootstrapTest.java):36
- [src/test/java/dumbmachine/OnlineLearningTest.java](../../../../src/test/java/dumbmachine/OnlineLearningTest.java):97
- [src/test/java/dumbmachine/QuerySubstrateTest.java](../../../../src/test/java/dumbmachine/QuerySubstrateTest.java):73
