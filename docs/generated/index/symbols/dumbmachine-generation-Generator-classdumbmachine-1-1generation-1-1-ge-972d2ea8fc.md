<!-- Ratchet generated index; do not edit. -->
# dumbmachine::generation::Generator

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/generation/Generator.java](../../../../src/main/java/dumbmachine/generation/Generator.java) (snapshot line 12)

Doxygen XML: [classdumbmachine\_1\_1generation\_1\_1\_generator.xml](../../doxygen/xml/classdumbmachine_1_1generation_1_1_generator.xml)

## Related documentation

- [Dumbmachine V3 — implementation roadmap](../../../../BUILD_PLAN.md)
- [Dumbmachine V3](../../../../README.md)
- [Audit and removal plan — unified fragment/color/production machine](../../../AUDIT_REMOVAL_PLAN.md)
- [DumbMachine — restore bidirectional learning with executable colors](../../../BIDIRECTIONAL_RULE_LEARNING.md)
- [DumbMachine domain generalization — architecture plan](../../../DOMAIN_GENERALIZATION_PLAN.md)
- [Gate G2 — corrected owner handoff (§7)](../../../GATE_G2_OWNER_HANDOFF.md)
- [Gate G — owner independent testing (historical handoff)](../../../GATE_G_OWNER_TESTING.md)
- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)
- [Integration completion correction — 2026-12-19](../../../INTEGRATION_COMPLETION.md)
- [Real-corpus operational acceptance: scale, observability, responsive UI](../../../REAL_CORPUS_ACCEPTANCE.md)
- [Standalone learning: operational and correctness repair — 2026-12-19](../../../STANDALONE_COMPLETION.md)
- [Standalone completion: playable online learning and outstanding defects](../../../STANDALONE_ONLINE_LEARNING_COMPLETION.md)
- [Standalone production architecture — corrective implementation mandate](../../../STANDALONE_PRODUCTION_CORRECTION.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [fragments](../database/fragments-d1525eb2d2.md) — source line 5
- [tokens](../database/tokens-c51e455b41.md) — source line 28
- [colors](../database/colors-5f40adcebb.md) — source line 34
- [grammar\_versions](../database/grammar-versions-d209d25486.md) — source line 44
- [version\_memberships](../database/version-memberships-50583d2c85.md) — source line 50
- [derivations](../database/derivations-4008117351.md) — source line 195
- [derivation\_children](../database/derivation-children-955f43fdd8.md) — source line 217

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/ColdStartAcceptanceTest.java](../../../../src/test/java/dumbmachine/ColdStartAcceptanceTest.java) — line 5
- [src/test/java/dumbmachine/DiscoveryTest.java](../../../../src/test/java/dumbmachine/DiscoveryTest.java) — line 5
- [src/test/java/dumbmachine/GateCMechanicsTest.java](../../../../src/test/java/dumbmachine/GateCMechanicsTest.java) — line 6
- [src/test/java/dumbmachine/GenerationTest.java](../../../../src/test/java/dumbmachine/GenerationTest.java) — line 14
- [src/test/java/dumbmachine/UnifiedEngineTest.java](../../../../src/test/java/dumbmachine/UnifiedEngineTest.java) — line 8
- [src/test-retired/java/dumbmachine/GateDLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateDLearningTest.java) — line 9
- [src/test-retired/java/dumbmachine/GateESourceTest.java](../../../../src/test-retired/java/dumbmachine/GateESourceTest.java) — line 5
- [src/testfx/java/dumbmachine/GateEUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateEUiSmoke.java) — line 25

## Members

- final Connection dumbmachine.generation.Generator.c — snapshot line 35
  - Referenced by: [dumbmachine.generation.Generator.generate](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.generation.Generator.Generator](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.generation.Generator.recordRaw](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md)
- record dumbmachine.generation.Generator.Request(long version, long seed, int pool, int depth, int minTokens, int maxTokens, int firingCap, int resultCap, long color, List\< String \> required, Map\< Integer, String \> positions, Duration timeout) — snapshot line 13
  - References: [dumbmachine.generation.Generator.Request](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md)
  - Referenced by: [dumbmachine.GateEUiSmoke.buildFixture](dumbmachine-GateEUiSmoke-classdumbmachine-1-1-gate-e-ui-smoke-0dd5bc5558.md), [dumbmachine.generation.Generator.collect](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.evaluation.Benchmark.Config](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.api.ContractService.executeLegacy](dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md), [dumbmachine.generation.Generator.generate](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.generation.Generator.generate](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.generation.SentenceGenerator.generate](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md), [dumbmachine.DiscoveryTest.generationAndRecursion](dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md), [dumbmachine.discovery.DiscoveryMain.handleLine](dumbmachine-discovery-DiscoveryMain-classdumbmachine-1-1discovery-1-1--7ed07c556c.md), [dumbmachine.UnifiedEngineTest.legacyIdentityAndReplay](dumbmachine-UnifiedEngineTest-classdumbmachine-1-1-unified-engine-test-acba482989.md), [dumbmachine.ColdStartAcceptanceTest.main](dumbmachine-ColdStartAcceptanceTest-classdumbmachine-1-1-cold-start-ac-ab800fcb9e.md), [dumbmachine.GenerationTest.main](dumbmachine-GenerationTest-classdumbmachine-1-1-generation-test-aadc9a5282.md), [dumbmachine.UnifiedEngineTest.overlappingAndLearnedColor](dumbmachine-UnifiedEngineTest-classdumbmachine-1-1-unified-engine-test-acba482989.md), [dumbmachine.GateCMechanicsTest.produce](dumbmachine-GateCMechanicsTest-classdumbmachine-1-1-gate-c-mechanics-t-58cf04003e.md), [dumbmachine.UnifiedEngineTest.recursionAndReuse](dumbmachine-UnifiedEngineTest-classdumbmachine-1-1-unified-engine-test-acba482989.md), [dumbmachine.UnifiedEngineTest.repetitionInDistinctPositions](dumbmachine-UnifiedEngineTest-classdumbmachine-1-1-unified-engine-test-acba482989.md), [dumbmachine.generation.Generator.Request](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md)
- record dumbmachine.generation.Generator.Output(long fragment, Long derivation, String surface, List\< String \> tokens, long color, String trace, int observedSlots, int predictedSlots) — snapshot line 28
  - observedSlots / predictedSlots count the immediate slot bindings of the output's top composition that are filled by a seed (verified/provenance membership, basis 
...\[excerpt omitted\]...
n executable color). A sentence output is admitted even when every slot is predicted; the basis is carried honestly (plan Section 7).
  - Referenced by: [dumbmachine.generation.Generator.collect](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.ui.GeneratorView.open](dumbmachine-ui-GeneratorView-classdumbmachine-1-1ui-1-1-generator-view-b04a320e5e.md), [dumbmachine.GateEUiSmoke.outputs](dumbmachine-GateEUiSmoke-classdumbmachine-1-1-gate-e-ui-smoke-0dd5bc5558.md)
- record dumbmachine.generation.Generator.Result(List\< Output \> outputs, long firings, int candidates, int uniqueSurfaces, long intermediateFragments, long reusedIntermediates, boolean truncated, String status) — snapshot line 30
  - Referenced by: [dumbmachine.generation.Generator.generate](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.generation.Generator.generate](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md)
- dumbmachine.generation.Generator.Generator(Connection c) — snapshot line 36
  - References: [dumbmachine.generation.Generator.c](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md)
  - Referenced by: [dumbmachine.GateEUiSmoke.buildFixture](dumbmachine-GateEUiSmoke-classdumbmachine-1-1-gate-e-ui-smoke-0dd5bc5558.md), [dumbmachine.api.ContractService.executeLegacy](dumbmachine-api-ContractService-classdumbmachine-1-1api-1-1-contract-s-f67aec6963.md), [dumbmachine.generation.SentenceGenerator.generate](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md), [dumbmachine.discovery.Discovery.generationBranches](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.UnifiedEngineTest.legacyIdentityAndReplay](dumbmachine-UnifiedEngineTest-classdumbmachine-1-1-unified-engine-test-acba482989.md), [dumbmachine.ColdStartAcceptanceTest.main](dumbmachine-ColdStartAcceptanceTest-classdumbmachine-1-1-cold-start-ac-ab800fcb9e.md), [dumbmachine.GenerationTest.main](dumbmachine-GenerationTest-classdumbmachine-1-1-generation-test-aadc9a5282.md), [dumbmachine.UnifiedEngineTest.overlappingAndLearnedColor](dumbmachine-UnifiedEngineTest-classdumbmachine-1-1-unified-engine-test-acba482989.md), [dumbmachine.evaluation.Benchmark.prepare](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.GateCMechanicsTest.produce](dumbmachine-GateCMechanicsTest-classdumbmachine-1-1-gate-c-mechanics-t-58cf04003e.md), [dumbmachine.UnifiedEngineTest.recursionAndReuse](dumbmachine-UnifiedEngineTest-classdumbmachine-1-1-unified-engine-test-acba482989.md), [dumbmachine.UnifiedEngineTest.repetitionInDistinctPositions](dumbmachine-UnifiedEngineTest-classdumbmachine-1-1-unified-engine-test-acba482989.md)
- Result dumbmachine.generation.Generator.generate(Request r) — snapshot line 37
  - References: [dumbmachine.generation.Generator.generate](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.generation.Generator.Request](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.generation.Generator.Result](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md)
  - Referenced by: [dumbmachine.generation.Generator.generate](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md)
- Result dumbmachine.generation.Generator.generate(Request r, Set\< Long \> excludedRules, boolean composedOnly) — snapshot line 41
  - Ablation excludes rules without changing the sealed source version.
  - References: [dumbmachine.generation.Generator.c](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.clips.CompositionRunner.classify](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md), [dumbmachine.generation.Generator.collect](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.clips.CompositionRule](dumbmachine-clips-namespacedumbmachine-1-1clips-7dd31c5ca9.md), [dumbmachine.telemetry.SessionTelemetry.event](dumbmachine-telemetry-SessionTelemetry-classdumbmachine-1-1telemetry-1-8e5ca0db38.md), [dumbmachine.clips.CompositionRunner.Fact](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md), [dumbmachine.fragments.Fragments.Fragments](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.generation.RuleBank.load](dumbmachine-generation-RuleBank-classdumbmachine-1-1generation-1-1-rul-143ee604ee.md), [dumbmachine.generation.Generator.Node](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.generation.Generator.recordRaw](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.corpus.Tokenizer.render](dumbmachine-corpus-Tokenizer-classdumbmachine-1-1corpus-1-1-tokenizer-84f32f9365.md), [dumbmachine.generation.Generator.Request](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.generation.Generator.Result](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.clips.CompositionRunner.run](dumbmachine-clips-CompositionRunner-classdumbmachine-1-1clips-1-1-comp-d83ccdc122.md)
- record dumbmachine.generation.Generator.Node(long handle, long fragment, Long derivation, List\< String \> tokens, int depth, Set\< Long \> colors, String trace, String material, int observedSlots, int predictedSlots, boolean inferredColor) — snapshot line 34
  - material: exact output material for canonical sequence rules (literals concatenated byte-for-byte); null on legacy token-surface fragments whose surface renders from tokens.
  - Referenced by: [dumbmachine.generation.Generator.collect](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.generation.Generator.generate](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md)
- long dumbmachine.generation.Generator.recordRaw(long version, long rule, long fragment, String signature, java.util.List\< Long \> childFragments, java.util.List\< Long \> childDerivations) — snapshot line 211
  - Persist one derivation with position-keyed element children (literal fragments as leaves).
  - References: [dumbmachine.generation.Generator.c](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.transaction](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.generation.Generator.generate](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md)
- static void dumbmachine.generation.Generator.collect(Node n, Request r, Map\< String, Output \> results, Set\< String \> surfaces) — snapshot line 201
  - References: [dumbmachine.generation.Generator.Node](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.generation.Generator.Output](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.corpus.Tokenizer.render](dumbmachine-corpus-Tokenizer-classdumbmachine-1-1corpus-1-1-tokenizer-84f32f9365.md), [dumbmachine.generation.Generator.Request](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md)
  - Referenced by: [dumbmachine.generation.Generator.generate](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md)
