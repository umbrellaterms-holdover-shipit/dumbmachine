<!-- Ratchet generated index; do not edit. -->
# fragments

Static declarations in repository migrations; not the live schema.

- alter-table fragments — [src/main/resources/schema/v18.sql](../../../../src/main/resources/schema/v18.sql):1
- create-table fragments — [src/main/resources/schema/v2.sql](../../../../src/main/resources/schema/v2.sql):19 — columns: id, structural\_key, surface, token\_id, token\_count, depth
- create-index fragment\_surface — [src/main/resources/schema/v2.sql](../../../../src/main/resources/schema/v2.sql):25
- alter-table fragments — [src/main/resources/schema/v20.sql](../../../../src/main/resources/schema/v20.sql):1
- create-index fragments\_token — [src/main/resources/schema/v35.sql](../../../../src/main/resources/schema/v35.sql):39

## Static identifier mentions (not verified query usage)

- [src/main/java/dumbmachine/app/DumbmachineApp.java](../../../../src/main/java/dumbmachine/app/DumbmachineApp.java):44
- [src/main/java/dumbmachine/clips/SmokeWorker.java](../../../../src/main/java/dumbmachine/clips/SmokeWorker.java):40
- [src/main/java/dumbmachine/constraints/RuleTaskService.java](../../../../src/main/java/dumbmachine/constraints/RuleTaskService.java):173
- [src/main/java/dumbmachine/constraints/RuleTestFactory.java](../../../../src/main/java/dumbmachine/constraints/RuleTestFactory.java):70
- [src/main/java/dumbmachine/corpus/ArchiveImporter.java](../../../../src/main/java/dumbmachine/corpus/ArchiveImporter.java):101
- [src/main/java/dumbmachine/corpus/CorpusImporter.java](../../../../src/main/java/dumbmachine/corpus/CorpusImporter.java):3
- [src/main/java/dumbmachine/discovery/Discovery.java](../../../../src/main/java/dumbmachine/discovery/Discovery.java):5
- [src/main/java/dumbmachine/discovery/DiscoveryMain.java](../../../../src/main/java/dumbmachine/discovery/DiscoveryMain.java):25
- [src/main/java/dumbmachine/evaluation/Benchmark.java](../../../../src/main/java/dumbmachine/evaluation/Benchmark.java):97
- [src/main/java/dumbmachine/fragments/Fragments.java](../../../../src/main/java/dumbmachine/fragments/Fragments.java):1
- [src/main/java/dumbmachine/generation/ChatFixture.java](../../../../src/main/java/dumbmachine/generation/ChatFixture.java):4
- [src/main/java/dumbmachine/generation/DemoGrammar.java](../../../../src/main/java/dumbmachine/generation/DemoGrammar.java):5
- [src/main/java/dumbmachine/generation/Generator.java](../../../../src/main/java/dumbmachine/generation/Generator.java):5
- [src/main/java/dumbmachine/generation/Mechanics.java](../../../../src/main/java/dumbmachine/generation/Mechanics.java):16
- [src/main/java/dumbmachine/generation/SentenceGenerator.java](../../../../src/main/java/dumbmachine/generation/SentenceGenerator.java):11
- [src/main/java/dumbmachine/generation/SourceExport.java](../../../../src/main/java/dumbmachine/generation/SourceExport.java):24
- [src/main/java/dumbmachine/learning/ActiveSweep.java](../../../../src/main/java/dumbmachine/learning/ActiveSweep.java):177
- [src/main/java/dumbmachine/learning/CandidatePopulation.java](../../../../src/main/java/dumbmachine/learning/CandidatePopulation.java):36
- [src/main/java/dumbmachine/learning/CoordinatorRuntime.java](../../../../src/main/java/dumbmachine/learning/CoordinatorRuntime.java):98
- [src/main/java/dumbmachine/learning/CorpusBootstrap.java](../../../../src/main/java/dumbmachine/learning/CorpusBootstrap.java):19
- [src/main/java/dumbmachine/learning/LearningCoordinator.java](../../../../src/main/java/dumbmachine/learning/LearningCoordinator.java):123
- [src/main/java/dumbmachine/learning/OnlineMaterializer.java](../../../../src/main/java/dumbmachine/learning/OnlineMaterializer.java):18
- [src/main/java/dumbmachine/learning/QueryStore.java](../../../../src/main/java/dumbmachine/learning/QueryStore.java):41
- [src/main/java/dumbmachine/learning/RuleInformedSweepModel.java](../../../../src/main/java/dumbmachine/learning/RuleInformedSweepModel.java):31
- [src/main/java/dumbmachine/oracle/Criteria.java](../../../../src/main/java/dumbmachine/oracle/Criteria.java):52
- [src/main/java/dumbmachine/ui/LibraryViews.java](../../../../src/main/java/dumbmachine/ui/LibraryViews.java):32
- [src/main/java/dumbmachine/ui/PerformanceView.java](../../../../src/main/java/dumbmachine/ui/PerformanceView.java):50
- [src/main/java/dumbmachine/ui/SweepView.java](../../../../src/main/java/dumbmachine/ui/SweepView.java):100
- [src/main/resources/schema/v16.sql](../../../../src/main/resources/schema/v16.sql):6
- [src/main/resources/schema/v18.sql](../../../../src/main/resources/schema/v18.sql):1
- [src/main/resources/schema/v2.sql](../../../../src/main/resources/schema/v2.sql):19
- [src/main/resources/schema/v20.sql](../../../../src/main/resources/schema/v20.sql):1
- [src/main/resources/schema/v29.sql](../../../../src/main/resources/schema/v29.sql):10
- [src/main/resources/schema/v30.sql](../../../../src/main/resources/schema/v30.sql):11
- [src/main/resources/schema/v31.sql](../../../../src/main/resources/schema/v31.sql):23
- [src/main/resources/schema/v32.sql](../../../../src/main/resources/schema/v32.sql):10
- [src/main/resources/schema/v35.sql](../../../../src/main/resources/schema/v35.sql):39
- [src/test/java/dumbmachine/ActiveSweepScaleTest.java](../../../../src/test/java/dumbmachine/ActiveSweepScaleTest.java):49
- [src/test/java/dumbmachine/ActiveSweepTest.java](../../../../src/test/java/dumbmachine/ActiveSweepTest.java):4
- [src/test/java/dumbmachine/BenchmarkTest.java](../../../../src/test/java/dumbmachine/BenchmarkTest.java):62
- [src/test/java/dumbmachine/ClassificationTest.java](../../../../src/test/java/dumbmachine/ClassificationTest.java):5
- [src/test/java/dumbmachine/ColdStartAcceptanceTest.java](../../../../src/test/java/dumbmachine/ColdStartAcceptanceTest.java):20
- [src/test/java/dumbmachine/CoordinatorTest.java](../../../../src/test/java/dumbmachine/CoordinatorTest.java):6
- [src/test/java/dumbmachine/CoordinatorWalk.java](../../../../src/test/java/dumbmachine/CoordinatorWalk.java):148
- [src/test/java/dumbmachine/CorpusBootstrapTest.java](../../../../src/test/java/dumbmachine/CorpusBootstrapTest.java):29
- [src/test/java/dumbmachine/DiscoveryTest.java](../../../../src/test/java/dumbmachine/DiscoveryTest.java):148
- [src/test/java/dumbmachine/GateCMechanicsTest.java](../../../../src/test/java/dumbmachine/GateCMechanicsTest.java):5
- [src/test/java/dumbmachine/GateF2ChatTest.java](../../../../src/test/java/dumbmachine/GateF2ChatTest.java):18
- [src/test/java/dumbmachine/GateFChatTest.java](../../../../src/test/java/dumbmachine/GateFChatTest.java):40
- [src/test/java/dumbmachine/GenerationTest.java](../../../../src/test/java/dumbmachine/GenerationTest.java):21
- [src/test/java/dumbmachine/LearningContextTest.java](../../../../src/test/java/dumbmachine/LearningContextTest.java):34
- [src/test/java/dumbmachine/OnlineLearningTest.java](../../../../src/test/java/dumbmachine/OnlineLearningTest.java):55
- [src/test/java/dumbmachine/PersistenceTest.java](../../../../src/test/java/dumbmachine/PersistenceTest.java):5
- [src/test/java/dumbmachine/PopulationCompareTest.java](../../../../src/test/java/dumbmachine/PopulationCompareTest.java):5
- [src/test/java/dumbmachine/QuerySubstrateTest.java](../../../../src/test/java/dumbmachine/QuerySubstrateTest.java):4
- [src/test/java/dumbmachine/RealCorpusScaleAcceptanceTest.java](../../../../src/test/java/dumbmachine/RealCorpusScaleAcceptanceTest.java):82
- [src/test/java/dumbmachine/RecombinationTest.java](../../../../src/test/java/dumbmachine/RecombinationTest.java):5
- [src/test/java/dumbmachine/RuleTaskCorrectnessTest.java](../../../../src/test/java/dumbmachine/RuleTaskCorrectnessTest.java):6
- [src/test/java/dumbmachine/RuleTaskTest.java](../../../../src/test/java/dumbmachine/RuleTaskTest.java):6
- [src/test/java/dumbmachine/SentenceGenerationTest.java](../../../../src/test/java/dumbmachine/SentenceGenerationTest.java):5
- [src/test/java/dumbmachine/UnifiedEngineTest.java](../../../../src/test/java/dumbmachine/UnifiedEngineTest.java):6
- [src/test-retired/java/dumbmachine/AuthorTest.java](../../../../src/test-retired/java/dumbmachine/AuthorTest.java):36
- [src/test-retired/java/dumbmachine/GateDLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateDLearningTest.java):23
- [src/testfx/java/dumbmachine/GateEUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateEUiSmoke.java):4
