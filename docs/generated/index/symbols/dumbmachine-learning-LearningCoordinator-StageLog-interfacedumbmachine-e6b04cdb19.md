<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning::LearningCoordinator::StageLog

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/learning/LearningCoordinator.java](../../../../src/main/java/dumbmachine/learning/LearningCoordinator.java) (snapshot line 44)

Optional stage progress sink for the coordinated cycle (wall-clock diagnostics). The coordinator logs each stage as it executes so drivers ( CoordinatorWalk , UI smoke) can show exactly where time goes — and so a stalling stage is named instead of swallowed for minutes.

Doxygen XML: [interfacedumbmachine\_1\_1learning\_1\_1\_learning\_coordinator\_1\_1\_stage\_log.xml](../../doxygen/xml/interfacedumbmachine_1_1learning_1_1_learning_coordinator_1_1_stage_log.xml)

## Related documentation

- [REAL\_CORPUS\_ACCEPTANCE P3: Structured Telemetry Stream Verification](../../../ratchet/gaps/03-telemetry-structured-stream.md)
- [Stale / Contradictory Claims from Historical Notes vs Current Code](../../../ratchet/gaps/05-historical-claims-vs-code.md)

## SQL object mentions in current source

- [settings](../database/settings-cde0fb0dec.md) — source line 10
- [queries](../database/queries-07193df400.md) — source line 22
- [experiments](../database/experiments-8b2df81cc3.md) — source line 109
- [fragments](../database/fragments-d1525eb2d2.md) — source line 123
- [dm\_v2\_rule\_tests](../database/dm-v2-rule-tests-ac799442c6.md) — source line 145
- [dm\_v2\_rule\_task\_authors](../database/dm-v2-rule-task-authors-991886fb38.md) — source line 145
- [learners](../database/learners-dc2ae85746.md) — source line 181
- [colors](../database/colors-5f40adcebb.md) — source line 321
- [sentence\_tokens](../database/sentence-tokens-8b7076447d.md) — source line 327
- [sentences](../database/sentences-523411ab0c.md) — source line 329
- [dm\_v2\_observations](../database/dm-v2-observations-73ed7ba95f.md) — source line 331

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/ColdStartAcceptanceTest.java](../../../../src/test/java/dumbmachine/ColdStartAcceptanceTest.java) — line 62
- [src/test/java/dumbmachine/CoordinatorContinuousTest.java](../../../../src/test/java/dumbmachine/CoordinatorContinuousTest.java) — line 47
- [src/test/java/dumbmachine/CoordinatorTest.java](../../../../src/test/java/dumbmachine/CoordinatorTest.java) — line 49
- [src/test/java/dumbmachine/CoordinatorWalk.java](../../../../src/test/java/dumbmachine/CoordinatorWalk.java) — line 47
- [src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java) — line 57
- [src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java) — line 71
- [src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java) — line 9
- [src/testfx/java/dumbmachine/GateSweepUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateSweepUiSmoke.java) — line 53

## Members

- void dumbmachine.learning.LearningCoordinator.StageLog.log(String stage, String detail) — snapshot line 45
