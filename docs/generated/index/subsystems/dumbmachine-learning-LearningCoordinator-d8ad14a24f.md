<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning::LearningCoordinator

## Symbols

- [dumbmachine::learning::LearningCoordinator::Author](../symbols/dumbmachine-learning-LearningCoordinator-Author-interfacedumbmachine-1-2b2c69448e.md) (interface, 1 members) — [src/main/java/dumbmachine/learning/LearningCoordinator.java](../../../../src/main/java/dumbmachine/learning/LearningCoordinator.java)
  - Code-only author hook: turn a machine-built brief into a production CLASSIFY rule, or throw / return null to have the task rejected. The theory author writes rule code only.
  - Members: call
- [dumbmachine::learning::LearningCoordinator::StageLog](../symbols/dumbmachine-learning-LearningCoordinator-StageLog-interfacedumbmachine-e6b04cdb19.md) (interface, 1 members) — [src/main/java/dumbmachine/learning/LearningCoordinator.java](../../../../src/main/java/dumbmachine/learning/LearningCoordinator.java)
  - Optional stage progress sink for the coordinated cycle (wall-clock diagnostics). The coordinator logs each stage as it executes so drivers ( CoordinatorWalk , UI smoke) can show exactly where time goes — and so a stalling stage is named instead of swallowed for minutes.
  - Members: log

## Related documentation

- [Dumbmachine V3 — implementation roadmap](../../../../BUILD_PLAN.md)
- [Dumbmachine V3](../../../../README.md)
- [Audit and removal plan — unified fragment/color/production machine](../../../AUDIT_REMOVAL_PLAN.md)
- [DumbMachine — restore bidirectional learning with executable colors](../../../BIDIRECTIONAL_RULE_LEARNING.md)
- [OpenCode work order — Crimson Panda multi-learner repair](../../../CRIMSON_PANDA_REPAIR_PLAN.md)
- [Gate G2 — corrected owner handoff (§7)](../../../GATE_G2_OWNER_HANDOFF.md)
- [Gate G — owner independent testing (historical handoff)](../../../GATE_G_OWNER_TESTING.md)
- [Integration completion correction — 2026-12-19](../../../INTEGRATION_COMPLETION.md)
- [Asynchronous learner population — implementation specification](../../../MULTI_LEARNER_SPEC.md)
- [Standalone completion: playable online learning and outstanding defects](../../../STANDALONE_ONLINE_LEARNING_COMPLETION.md)
- [Implementation status](../../../STATUS.md)
- [REAL\_CORPUS\_ACCEPTANCE P3: Structured Telemetry Stream Verification](../../../ratchet/gaps/03-telemetry-structured-stream.md)
- [Stale / Contradictory Claims from Historical Notes vs Current Code](../../../ratchet/gaps/05-historical-claims-vs-code.md)

## SQL object mentions

- [colors](../database/colors-5f40adcebb.md)
- [dm\_v2\_observations](../database/dm-v2-observations-73ed7ba95f.md)
- [dm\_v2\_rule\_task\_authors](../database/dm-v2-rule-task-authors-991886fb38.md)
- [dm\_v2\_rule\_tests](../database/dm-v2-rule-tests-ac799442c6.md)
- [experiments](../database/experiments-8b2df81cc3.md)
- [fragments](../database/fragments-d1525eb2d2.md)
- [learners](../database/learners-dc2ae85746.md)
- [queries](../database/queries-07193df400.md)
- [sentence\_tokens](../database/sentence-tokens-8b7076447d.md)
- [sentences](../database/sentences-523411ab0c.md)
- [settings](../database/settings-cde0fb0dec.md)

## Tests mentioning source symbols

- [src/test/java/dumbmachine/ColdStartAcceptanceTest.java](../../../../src/test/java/dumbmachine/ColdStartAcceptanceTest.java)
- [src/test/java/dumbmachine/CoordinatorContinuousTest.java](../../../../src/test/java/dumbmachine/CoordinatorContinuousTest.java)
- [src/test/java/dumbmachine/CoordinatorTest.java](../../../../src/test/java/dumbmachine/CoordinatorTest.java)
- [src/test/java/dumbmachine/CoordinatorWalk.java](../../../../src/test/java/dumbmachine/CoordinatorWalk.java)
- [src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java)
- [src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java)
- [src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java)
- [src/testfx/java/dumbmachine/GateSweepUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateSweepUiSmoke.java)
