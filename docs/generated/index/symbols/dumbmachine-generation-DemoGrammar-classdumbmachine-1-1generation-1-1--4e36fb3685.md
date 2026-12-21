<!-- Ratchet generated index; do not edit. -->
# dumbmachine::generation::DemoGrammar

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/generation/DemoGrammar.java](../../../../src/main/java/dumbmachine/generation/DemoGrammar.java) (snapshot line 11)

Doxygen XML: [classdumbmachine\_1\_1generation\_1\_1\_demo\_grammar.xml](../../doxygen/xml/classdumbmachine_1_1generation_1_1_demo_grammar.xml)

## Related documentation

- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)
- [Integration completion correction — 2026-12-19](../../../INTEGRATION_COMPLETION.md)
- [Standalone learning: operational and correctness repair — 2026-12-19](../../../STANDALONE_COMPLETION.md)
- [Implementation status](../../../STATUS.md)
- [Responsive UI Smoke Test Documentation](../../../ratchet/RESPONSIVE_UI_SMOKE.md)

## SQL object mentions in current source

- [fragments](../database/fragments-d1525eb2d2.md) — source line 5
- [grammar\_versions](../database/grammar-versions-d209d25486.md) — source line 19

## Tests mentioning this source symbol

- [src/main/java/dumbmachine/HeadlessSmoke.java](../../../../src/main/java/dumbmachine/HeadlessSmoke.java) — line 17
- [src/test/java/dumbmachine/BenchmarkTest.java](../../../../src/test/java/dumbmachine/BenchmarkTest.java) — line 5
- [src/test/java/dumbmachine/ColdStartAcceptanceTest.java](../../../../src/test/java/dumbmachine/ColdStartAcceptanceTest.java) — line 34
- [src/test/java/dumbmachine/ContractTest.java](../../../../src/test/java/dumbmachine/ContractTest.java) — line 5
- [src/test/java/dumbmachine/CoordinatorContinuousTest.java](../../../../src/test/java/dumbmachine/CoordinatorContinuousTest.java) — line 5
- [src/test/java/dumbmachine/CoordinatorTest.java](../../../../src/test/java/dumbmachine/CoordinatorTest.java) — line 7
- [src/test/java/dumbmachine/CoordinatorWalk.java](../../../../src/test/java/dumbmachine/CoordinatorWalk.java) — line 5
- [src/test/java/dumbmachine/GateCMechanicsTest.java](../../../../src/test/java/dumbmachine/GateCMechanicsTest.java) — line 19
- [src/test/java/dumbmachine/GenerationTest.java](../../../../src/test/java/dumbmachine/GenerationTest.java) — line 13
- [src/test/java/dumbmachine/RuleTaskCorrectnessTest.java](../../../../src/test/java/dumbmachine/RuleTaskCorrectnessTest.java) — line 7
- [src/test/java/dumbmachine/RuleTaskTest.java](../../../../src/test/java/dumbmachine/RuleTaskTest.java) — line 7
- [src/test/java/dumbmachine/UnifiedEngineTest.java](../../../../src/test/java/dumbmachine/UnifiedEngineTest.java) — line 7
- [src/testfx/java/dumbmachine/GateGenerateUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateGenerateUiSmoke.java) — line 3
- [src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java) — line 5
- [src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java) — line 5
- [src/testfx/java/dumbmachine/GateLearnUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnUiSmoke.java) — line 4
- [src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java) — line 5
- [src/testfx/java/dumbmachine/GateSweepUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateSweepUiSmoke.java) — line 5

## Members

- dumbmachine.generation.DemoGrammar.DemoGrammar() — snapshot line 12
- record dumbmachine.generation.DemoGrammar.Demo(long version, long sentenceColor) — snapshot line 13
  - Referenced by: [dumbmachine.generation.DemoGrammar.install](dumbmachine-generation-DemoGrammar-classdumbmachine-1-1generation-1-1--4e36fb3685.md)
- static Demo dumbmachine.generation.DemoGrammar.install(Connection c) — snapshot line 14
  - References: [dumbmachine.generation.DemoGrammar.Demo](dumbmachine-generation-DemoGrammar-classdumbmachine-1-1generation-1-1--4e36fb3685.md), [dumbmachine.fragments.Fragments.Fragments](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.production.GrammarStore.GrammarStore](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md), [dumbmachine.production.GrammarStore.Membership](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md), [dumbmachine.production.GrammarStore.Basis.OBSERVED](dumbmachine-production-GrammarStore-Basis-enumdumbmachine-1-1productio-7144711882.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.production.GrammarStore.Rule](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md), [dumbmachine.corpus.Tokenizer.Token](dumbmachine-corpus-Tokenizer-classdumbmachine-1-1corpus-1-1-tokenizer-84f32f9365.md), [dumbmachine.production.GrammarStore.State.VALID](dumbmachine-production-GrammarStore-State-enumdumbmachine-1-1productio-cbdfd76ca6.md)
  - Referenced by: [dumbmachine.GateGenerateUiSmoke.buildFixture](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md), [dumbmachine.GateLearnContinuousUiSmoke.buildFixture](dumbmachine-GateLearnContinuousUiSmoke-classdumbmachine-1-1-gate-learn-d0f8db73b8.md), [dumbmachine.GateLearnLifecycleUiSmoke.buildFixture](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md), [dumbmachine.GateLearnUiSmoke.buildFixture](dumbmachine-GateLearnUiSmoke-classdumbmachine-1-1-gate-learn-ui-smoke-e53c1e6b29.md), [dumbmachine.GateResponsiveUiSmoke.buildFixture](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md), [dumbmachine.GateSweepUiSmoke.buildFixture](dumbmachine-GateSweepUiSmoke-classdumbmachine-1-1-gate-sweep-ui-smoke-48613c2f8d.md), [dumbmachine.CoordinatorWalk.coldStart](dumbmachine-CoordinatorWalk-classdumbmachine-1-1-coordinator-walk-c9181282e4.md), [dumbmachine.UnifiedEngineTest.legacyIdentityAndReplay](dumbmachine-UnifiedEngineTest-classdumbmachine-1-1-unified-engine-test-acba482989.md), [dumbmachine.BenchmarkTest.main](dumbmachine-BenchmarkTest-classdumbmachine-1-1-benchmark-test-f3b724e2af.md), [dumbmachine.ContractTest.main](dumbmachine-ContractTest-classdumbmachine-1-1-contract-test-f16be62b46.md), [dumbmachine.CoordinatorContinuousTest.main](dumbmachine-CoordinatorContinuousTest-classdumbmachine-1-1-coordinator-3ea15dd5b7.md), [dumbmachine.CoordinatorTest.main](dumbmachine-CoordinatorTest-classdumbmachine-1-1-coordinator-test-7204f2ac25.md), [dumbmachine.GenerationTest.main](dumbmachine-GenerationTest-classdumbmachine-1-1-generation-test-aadc9a5282.md), [dumbmachine.HeadlessSmoke.main](dumbmachine-HeadlessSmoke-classdumbmachine-1-1-headless-smoke-a2042173bf.md), [dumbmachine.RuleTaskCorrectnessTest.main](dumbmachine-RuleTaskCorrectnessTest-classdumbmachine-1-1-rule-task-cor-ad0a259c13.md), [dumbmachine.RuleTaskTest.main](dumbmachine-RuleTaskTest-classdumbmachine-1-1-rule-task-test-ed02d23983.md)
