<!-- Ratchet generated index; do not edit. -->
# learners

Static declarations in repository migrations; not the live schema.

- create-table learners — [src/main/resources/schema/v12.sql](../../../../src/main/resources/schema/v12.sql):9 — columns: id, population\_id, name, current\_version, seed, corpus\_offset, cycle\_limit, enabled, state, detail, created\_at, updated\_at
- create-index learners\_population — [src/main/resources/schema/v12.sql](../../../../src/main/resources/schema/v12.sql):20
- alter-table learners — [src/main/resources/schema/v28.sql](../../../../src/main/resources/schema/v28.sql):8

## Static identifier mentions (not verified query usage)

- [src/main/java/dumbmachine/api/ContractService.java](../../../../src/main/java/dumbmachine/api/ContractService.java):400
- [src/main/java/dumbmachine/constraints/RuleTaskService.java](../../../../src/main/java/dumbmachine/constraints/RuleTaskService.java):110
- [src/main/java/dumbmachine/fragments/Fragments.java](../../../../src/main/java/dumbmachine/fragments/Fragments.java):68
- [src/main/java/dumbmachine/learning/CoordinatorRuntime.java](../../../../src/main/java/dumbmachine/learning/CoordinatorRuntime.java):43
- [src/main/java/dumbmachine/learning/LearningContext.java](../../../../src/main/java/dumbmachine/learning/LearningContext.java):72
- [src/main/java/dumbmachine/learning/LearningCoordinator.java](../../../../src/main/java/dumbmachine/learning/LearningCoordinator.java):181
- [src/main/java/dumbmachine/population/PopulationCompare.java](../../../../src/main/java/dumbmachine/population/PopulationCompare.java):46
- [src/main/java/dumbmachine/population/PopulationStore.java](../../../../src/main/java/dumbmachine/population/PopulationStore.java):41
- [src/main/java/dumbmachine/population/ResourceLedger.java](../../../../src/main/java/dumbmachine/population/ResourceLedger.java):80
- [src/main/java/dumbmachine/ui/ChatView.java](../../../../src/main/java/dumbmachine/ui/ChatView.java):146
- [src/main/java/dumbmachine/ui/GenerateView.java](../../../../src/main/java/dumbmachine/ui/GenerateView.java):60
- [src/main/java/dumbmachine/ui/LearnView.java](../../../../src/main/java/dumbmachine/ui/LearnView.java):127
- [src/main/java/dumbmachine/ui/SweepView.java](../../../../src/main/java/dumbmachine/ui/SweepView.java):232
- [src/main/resources/schema/v12.sql](../../../../src/main/resources/schema/v12.sql):9
- [src/main/resources/schema/v14.sql](../../../../src/main/resources/schema/v14.sql):10
- [src/main/resources/schema/v22.sql](../../../../src/main/resources/schema/v22.sql):8
- [src/main/resources/schema/v26.sql](../../../../src/main/resources/schema/v26.sql):8
- [src/main/resources/schema/v28.sql](../../../../src/main/resources/schema/v28.sql):8
- [src/test/java/dumbmachine/GateF2ChatTest.java](../../../../src/test/java/dumbmachine/GateF2ChatTest.java):46
- [src/test/java/dumbmachine/LearningContextTest.java](../../../../src/test/java/dumbmachine/LearningContextTest.java):42
- [src/test/java/dumbmachine/OnlineLearningTest.java](../../../../src/test/java/dumbmachine/OnlineLearningTest.java):44
- [src/test/java/dumbmachine/PopulationCompareTest.java](../../../../src/test/java/dumbmachine/PopulationCompareTest.java):47
- [src/test/java/dumbmachine/RecombinationTest.java](../../../../src/test/java/dumbmachine/RecombinationTest.java):112
- [src/test/java/dumbmachine/RuleTaskTest.java](../../../../src/test/java/dumbmachine/RuleTaskTest.java):93
- [src/test/java/dumbmachine/UnifiedEngineTest.java](../../../../src/test/java/dumbmachine/UnifiedEngineTest.java):113
- [src/test-retired/java/dumbmachine/MultiLearnerTest.java](../../../../src/test-retired/java/dumbmachine/MultiLearnerTest.java):31
- [src/test-retired/java/dumbmachine/PopulationLedgerTest.java](../../../../src/test-retired/java/dumbmachine/PopulationLedgerTest.java):198
- [src/test-retired/java/dumbmachine/PopulationTest.java](../../../../src/test-retired/java/dumbmachine/PopulationTest.java):29
- [src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java):107
- [src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java):117
- [src/testfx/java/dumbmachine/GateLearnUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnUiSmoke.java):60
- [src/testfx/java/dumbmachine/GateSweepUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateSweepUiSmoke.java):89
