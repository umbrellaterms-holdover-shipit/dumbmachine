<!-- Ratchet generated index; do not edit. -->
# dumbmachine::fragments::Fragments

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/fragments/Fragments.java](../../../../src/main/java/dumbmachine/fragments/Fragments.java) (snapshot line 14)

Stable structural identities. Identical surface forms may have distinct structures. Token-leaf fragments use the legacy English material representation; literal and composeMaterial carry exact literal material byte-for-byte for canonical sequence rules (spec §3.3), independent of the lossy tokenizer render.

Doxygen XML: [classdumbmachine\_1\_1fragments\_1\_1\_fragments.xml](../../doxygen/xml/classdumbmachine_1_1fragments_1_1_fragments.xml)

## Related documentation

- [Dumbmachine V3 — implementation roadmap](../../../../BUILD_PLAN.md)
- [Audit and removal plan — unified fragment/color/production machine](../../../AUDIT_REMOVAL_PLAN.md)
- [DumbMachine — restore bidirectional learning with executable colors](../../../BIDIRECTIONAL_RULE_LEARNING.md)
- [DumbMachine domain generalization — architecture plan](../../../DOMAIN_GENERALIZATION_PLAN.md)
- [Gate G — owner independent testing (historical handoff)](../../../GATE_G_OWNER_TESTING.md)
- [Operational limits — production/1.0 implementation](../../../OPERATIONAL_LIMITS.md)
- [Standalone production architecture — corrective implementation mandate](../../../STANDALONE_PRODUCTION_CORRECTION.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [fragments](../database/fragments-d1525eb2d2.md) — source line 1
- [tokens](../database/tokens-c51e455b41.md) — source line 21
- [learners](../database/learners-dc2ae85746.md) — source line 68
- [fragment\_children](../database/fragment-children-fa9fdd6875.md) — source line 72

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/ActiveSweepScaleTest.java](../../../../src/test/java/dumbmachine/ActiveSweepScaleTest.java) — line 49
- [src/test/java/dumbmachine/ActiveSweepTest.java](../../../../src/test/java/dumbmachine/ActiveSweepTest.java) — line 4
- [src/test/java/dumbmachine/ClassificationTest.java](../../../../src/test/java/dumbmachine/ClassificationTest.java) — line 5
- [src/test/java/dumbmachine/CoordinatorTest.java](../../../../src/test/java/dumbmachine/CoordinatorTest.java) — line 6
- [src/test/java/dumbmachine/GateCMechanicsTest.java](../../../../src/test/java/dumbmachine/GateCMechanicsTest.java) — line 5
- [src/test/java/dumbmachine/PersistenceTest.java](../../../../src/test/java/dumbmachine/PersistenceTest.java) — line 32
- [src/test/java/dumbmachine/PopulationCompareTest.java](../../../../src/test/java/dumbmachine/PopulationCompareTest.java) — line 5
- [src/test/java/dumbmachine/QuerySubstrateTest.java](../../../../src/test/java/dumbmachine/QuerySubstrateTest.java) — line 4
- [src/test/java/dumbmachine/RecombinationTest.java](../../../../src/test/java/dumbmachine/RecombinationTest.java) — line 5
- [src/test/java/dumbmachine/RuleTaskCorrectnessTest.java](../../../../src/test/java/dumbmachine/RuleTaskCorrectnessTest.java) — line 6
- [src/test/java/dumbmachine/RuleTaskTest.java](../../../../src/test/java/dumbmachine/RuleTaskTest.java) — line 6
- [src/test/java/dumbmachine/SentenceGenerationTest.java](../../../../src/test/java/dumbmachine/SentenceGenerationTest.java) — line 5
- [src/test/java/dumbmachine/UnifiedEngineTest.java](../../../../src/test/java/dumbmachine/UnifiedEngineTest.java) — line 6
- [src/testfx/java/dumbmachine/GateEUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateEUiSmoke.java) — line 4

## Members

- final Connection dumbmachine.fragments.Fragments.c — snapshot line 15
  - Referenced by: [dumbmachine.fragments.Fragments.appendTokens](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.fragments.Fragments.atom](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.fragments.Fragments.atomInTransaction](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.fragments.Fragments.compose](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.fragments.Fragments.composeInTransaction](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.fragments.Fragments.composeMaterial](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.fragments.Fragments.composeMaterialInTransaction](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.fragments.Fragments.Fragments](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.fragments.Fragments.literal](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.fragments.Fragments.literalInTransaction](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md)
- dumbmachine.fragments.Fragments.Fragments(Connection c) — snapshot line 16
  - References: [dumbmachine.fragments.Fragments.c](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md)
  - Referenced by: [dumbmachine.GateEUiSmoke.buildFixture](dumbmachine-GateEUiSmoke-classdumbmachine-1-1-gate-e-ui-smoke-0dd5bc5558.md), [dumbmachine.generation.Generator.generate](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.GateCMechanicsTest.install](dumbmachine-GateCMechanicsTest-classdumbmachine-1-1-gate-c-mechanics-t-58cf04003e.md), [dumbmachine.generation.ChatFixture.install](dumbmachine-generation-ChatFixture-classdumbmachine-1-1generation-1-1--64e73ec0d0.md), [dumbmachine.generation.DemoGrammar.install](dumbmachine-generation-DemoGrammar-classdumbmachine-1-1generation-1-1--4e36fb3685.md), [dumbmachine.discovery.Discovery.installCorpus](dumbmachine-discovery-Discovery-classdumbmachine-1-1discovery-1-1-disc-376b6ae4ad.md), [dumbmachine.ActiveSweepTest.main](dumbmachine-ActiveSweepTest-classdumbmachine-1-1-active-sweep-test-ded3bb6a3c.md), [dumbmachine.ClassificationTest.main](dumbmachine-ClassificationTest-classdumbmachine-1-1-classification-tes-ad50751929.md), [dumbmachine.PersistenceTest.main](dumbmachine-PersistenceTest-classdumbmachine-1-1-persistence-test-f5efdca6b2.md), [dumbmachine.PopulationCompareTest.main](dumbmachine-PopulationCompareTest-classdumbmachine-1-1-population-comp-61eb06bde7.md), [dumbmachine.QuerySubstrateTest.main](dumbmachine-QuerySubstrateTest-classdumbmachine-1-1-query-substrate-te-03d31ca9f4.md), [dumbmachine.RecombinationTest.main](dumbmachine-RecombinationTest-classdumbmachine-1-1-recombination-test-8c2a7f305f.md), [dumbmachine.RuleTaskCorrectnessTest.main](dumbmachine-RuleTaskCorrectnessTest-classdumbmachine-1-1-rule-task-cor-ad0a259c13.md), [dumbmachine.RuleTaskTest.main](dumbmachine-RuleTaskTest-classdumbmachine-1-1-rule-task-test-ed02d23983.md), [dumbmachine.SentenceGenerationTest.main](dumbmachine-SentenceGenerationTest-classdumbmachine-1-1-sentence-gener-d0e034f5a2.md), [dumbmachine.UnifiedEngineTest.overlappingAndLearnedColor](dumbmachine-UnifiedEngineTest-classdumbmachine-1-1-unified-engine-test-acba482989.md), [dumbmachine.UnifiedEngineTest.recursion](dumbmachine-UnifiedEngineTest-classdumbmachine-1-1-unified-engine-test-acba482989.md), [dumbmachine.UnifiedEngineTest.repeat](dumbmachine-UnifiedEngineTest-classdumbmachine-1-1-unified-engine-test-acba482989.md), [dumbmachine.UnifiedEngineTest.unify](dumbmachine-UnifiedEngineTest-classdumbmachine-1-1-unified-engine-test-acba482989.md)
- long dumbmachine.fragments.Fragments.atom(Tokenizer.Token token) — snapshot line 17
  - References: [dumbmachine.fragments.Fragments.atomInTransaction](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.fragments.Fragments.c](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.persistence.Sql.transaction](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- long dumbmachine.fragments.Fragments.atomInTransaction(Tokenizer.Token token) — snapshot line 20
  - References: [dumbmachine.fragments.Fragments.c](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.fragments.Fragments.atom](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md)
- long dumbmachine.fragments.Fragments.compose(List\< Long \> children) — snapshot line 27
  - References: [dumbmachine.fragments.Fragments.c](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.fragments.Fragments.composeInTransaction](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.persistence.Sql.transaction](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- long dumbmachine.fragments.Fragments.literal(String material) — snapshot line 34
  - A fixed literal material as a fragment: exact surface carried as its one token leaf (the same leaf shape as an atom, so the schema CHECK constraints hold), distinct structural key l: so it never collides with corpus atoms. composeMaterial records the byte-for-byte concatenation for canonical sequence rules (spec §3.3).
  - References: [dumbmachine.fragments.Fragments.c](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.fragments.Fragments.literalInTransaction](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.persistence.Sql.transaction](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.ActiveSweepScaleTest.main](dumbmachine-ActiveSweepScaleTest-classdumbmachine-1-1-active-sweep-sca-0433cd6afc.md)
- long dumbmachine.fragments.Fragments.literalInTransaction(String material) — snapshot line 37
  - References: [dumbmachine.fragments.Fragments.c](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.fragments.Fragments.hex](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.fragments.Fragments.literal](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md)
- long dumbmachine.fragments.Fragments.composeMaterial(List\< Long \> children, String material) — snapshot line 48
  - Compose ordered children under an explicitly supplied exact material (canonical sequence rules), instead of the lossy tokenizer render. Accepts a single child.
  - References: [dumbmachine.fragments.Fragments.c](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.fragments.Fragments.composeMaterialInTransaction](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.persistence.Sql.transaction](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- long dumbmachine.fragments.Fragments.composeMaterialInTransaction(List\< Long \> children, String material) — snapshot line 51
  - References: [dumbmachine.fragments.Fragments.c](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.fragments.Fragments.composeMaterial](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md)
- long dumbmachine.fragments.Fragments.composeInTransaction(List\< Long \> children) — snapshot line 77
  - References: [dumbmachine.fragments.Fragments.appendTokens](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.fragments.Fragments.c](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.corpus.Tokenizer.render](dumbmachine-corpus-Tokenizer-classdumbmachine-1-1corpus-1-1-tokenizer-84f32f9365.md), [dumbmachine.fragments.Fragments.tokens](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.fragments.Fragments.compose](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md)
- List\< String \> dumbmachine.fragments.Fragments.tokens(long id) — snapshot line 105
  - References: [dumbmachine.fragments.Fragments.appendTokens](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md)
  - Referenced by: [dumbmachine.fragments.Fragments.composeInTransaction](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md)
- static String dumbmachine.fragments.Fragments.hex(byte\[\] b) — snapshot line 76
  - Referenced by: [dumbmachine.fragments.Fragments.literalInTransaction](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md)
- void dumbmachine.fragments.Fragments.appendTokens(long id, List\< String \> out) — snapshot line 110
  - References: [dumbmachine.fragments.Fragments.appendTokens](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.fragments.Fragments.c](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.fragments.Fragments.appendTokens](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.fragments.Fragments.composeInTransaction](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.fragments.Fragments.tokens](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md)
