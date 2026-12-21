<!-- Ratchet generated index; do not edit. -->
# dumbmachine::production::GrammarStore::State

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/production/GrammarStore.java](../../../../src/main/java/dumbmachine/production/GrammarStore.java) (snapshot line 9)

Doxygen XML: [enumdumbmachine\_1\_1production\_1\_1\_grammar\_store\_1\_1\_state.xml](../../doxygen/xml/enumdumbmachine_1_1production_1_1_grammar_store_1_1_state.xml)

## Related documentation

- [Audit and removal plan — unified fragment/color/production machine](../../../AUDIT_REMOVAL_PLAN.md)
- [Gate G2 — corrected owner handoff (§7)](../../../GATE_G2_OWNER_HANDOFF.md)
- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)

## SQL object mentions in current source

- [grammar\_versions](../database/grammar-versions-d209d25486.md) — source line 16
- [colors](../database/colors-5f40adcebb.md) — source line 22
- [version\_parents](../database/version-parents-b750bece9f.md) — source line 46
- [version\_productions](../database/version-productions-dc40c785fe.md) — source line 47
- [version\_memberships](../database/version-memberships-50583d2c85.md) — source line 48
- [productions](../database/productions-1754e706ee.md) — source line 52
- [recombinations](../database/recombinations-39d6248262.md) — source line 115

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/ClassificationTest.java](../../../../src/test/java/dumbmachine/ClassificationTest.java) — line 9
- [src/test/java/dumbmachine/ColdStartAcceptanceTest.java](../../../../src/test/java/dumbmachine/ColdStartAcceptanceTest.java) — line 9
- [src/test/java/dumbmachine/GateCMechanicsTest.java](../../../../src/test/java/dumbmachine/GateCMechanicsTest.java) — line 10
- [src/test/java/dumbmachine/LearningContextTest.java](../../../../src/test/java/dumbmachine/LearningContextTest.java) — line 7
- [src/test/java/dumbmachine/OnlineLearningTest.java](../../../../src/test/java/dumbmachine/OnlineLearningTest.java) — line 10
- [src/test/java/dumbmachine/PersistenceTest.java](../../../../src/test/java/dumbmachine/PersistenceTest.java) — line 38
- [src/test/java/dumbmachine/PopulationCompareTest.java](../../../../src/test/java/dumbmachine/PopulationCompareTest.java) — line 9
- [src/test/java/dumbmachine/RecombinationTest.java](../../../../src/test/java/dumbmachine/RecombinationTest.java) — line 8
- [src/test/java/dumbmachine/SentenceGenerationTest.java](../../../../src/test/java/dumbmachine/SentenceGenerationTest.java) — line 29
- [src/test/java/dumbmachine/UnifiedEngineTest.java](../../../../src/test/java/dumbmachine/UnifiedEngineTest.java) — line 12
- [src/test-retired/java/dumbmachine/AuthorTest.java](../../../../src/test-retired/java/dumbmachine/AuthorTest.java) — line 19
- [src/test-retired/java/dumbmachine/PopulationTest.java](../../../../src/test-retired/java/dumbmachine/PopulationTest.java) — line 96
- [src/testfx/java/dumbmachine/GateEUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateEUiSmoke.java) — line 9
- [src/testfx/java/dumbmachine/GateGenerateUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateGenerateUiSmoke.java) — line 112

## Members

- dumbmachine.production.GrammarStore.State.VALID — snapshot line 9
  - Referenced by: [dumbmachine.GateEUiSmoke.buildFixture](dumbmachine-GateEUiSmoke-classdumbmachine-1-1-gate-e-ui-smoke-0dd5bc5558.md), [dumbmachine.generation.ChatFixture.install](dumbmachine-generation-ChatFixture-classdumbmachine-1-1generation-1-1--64e73ec0d0.md), [dumbmachine.generation.DemoGrammar.install](dumbmachine-generation-DemoGrammar-classdumbmachine-1-1generation-1-1--4e36fb3685.md), [dumbmachine.discovery.Discovery.installCorpus](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.PersistenceTest.main](dumbmachine-PersistenceTest-classdumbmachine-1-1-persistence-test-f5efdca6b2.md), [dumbmachine.PopulationCompareTest.main](dumbmachine-PopulationCompareTest-classdumbmachine-1-1-population-comp-61eb06bde7.md), [dumbmachine.RecombinationTest.main](dumbmachine-RecombinationTest-classdumbmachine-1-1-recombination-test-8c2a7f305f.md), [dumbmachine.SentenceGenerationTest.main](dumbmachine-SentenceGenerationTest-classdumbmachine-1-1-sentence-gener-d0e034f5a2.md), [dumbmachine.GateCMechanicsTest.member](dumbmachine-GateCMechanicsTest-classdumbmachine-1-1-gate-c-mechanics-t-58cf04003e.md), [dumbmachine.UnifiedEngineTest.member](dumbmachine-UnifiedEngineTest-classdumbmachine-1-1-unified-engine-test-acba482989.md), [dumbmachine.discovery.Discovery.promoteMembership](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md)
- dumbmachine.production.GrammarStore.State.INVALID — snapshot line 9
  - Referenced by: [dumbmachine.ClassificationTest.main](dumbmachine-ClassificationTest-classdumbmachine-1-1-classification-tes-ad50751929.md), [dumbmachine.RecombinationTest.main](dumbmachine-RecombinationTest-classdumbmachine-1-1-recombination-test-8c2a7f305f.md)
- dumbmachine.production.GrammarStore.State.UNCERTAIN — snapshot line 9
  - Referenced by: [dumbmachine.PersistenceTest.main](dumbmachine-PersistenceTest-classdumbmachine-1-1-persistence-test-f5efdca6b2.md)
