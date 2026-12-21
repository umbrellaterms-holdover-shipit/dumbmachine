<!-- Ratchet generated index; do not edit. -->
# dumbmachine::RuleTaskCorrectnessTest

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/test/java/dumbmachine/RuleTaskCorrectnessTest.java](../../../../src/test/java/dumbmachine/RuleTaskCorrectnessTest.java) (snapshot line 24)

STANDALONE P2 correctness of the machine rule-task pipeline (offline, in-memory, scripted author, zero oracle calls). Verifies: Score metrics are computed over TR
...\[excerpt omitted\]...
not automatic success — if a rule generalizes on train but cannot be checked on a non-empty holdout, promotion is refused (deferred).

Doxygen XML: [classdumbmachine\_1\_1\_rule\_task\_correctness\_test.xml](../../doxygen/xml/classdumbmachine_1_1_rule_task_correctness_test.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [fragments](../database/fragments-d1525eb2d2.md) — source line 6
- [sentences](../database/sentences-523411ab0c.md) — source line 38
- [dm\_v2\_rule\_task\_authors](../database/dm-v2-rule-task-authors-991886fb38.md) — source line 92

## Tests mentioning this source symbol

(none found)

## Members

- static void dumbmachine.RuleTaskCorrectnessTest.check(boolean ok, String message) — snapshot line 25
  - Referenced by: [dumbmachine.RuleTaskCorrectnessTest.main](dumbmachine-RuleTaskCorrectnessTest-classdumbmachine-1-1-rule-task-cor-ad0a259c13.md)
- static void dumbmachine.RuleTaskCorrectnessTest.main(String\[\] args) — snapshot line 27
  - References: [dumbmachine.RuleTaskCorrectnessTest.check](dumbmachine-RuleTaskCorrectnessTest-classdumbmachine-1-1-rule-task-cor-ad0a259c13.md), [dumbmachine.corpus.CorpusImporter.CorpusImporter](dumbmachine-corpus-CorpusImporter-classdumbmachine-1-1corpus-1-1-corpu-9c0b04e255.md), [dumbmachine.learning.EvidenceStoreV2.EvidenceStoreV2](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md), [dumbmachine.fragments.Fragments.Fragments](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.constraints.GrammarMiner.GrammarMiner](dumbmachine-constraints-GrammarMiner-classdumbmachine-1-1constraints-1-a039f11319.md), [dumbmachine.generation.DemoGrammar.install](dumbmachine-generation-DemoGrammar-classdumbmachine-1-1generation-1-1--4e36fb3685.md), [dumbmachine.learning.EvidenceStoreV2.Judgment.INVALID](dumbmachine-learning-EvidenceStoreV2-Judgment-enumdumbmachine-1-1learn-d2a4e416c7.md), [dumbmachine.persistence.Database.memory](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.learning.EvidenceStoreV2.Observation](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md), [dumbmachine.learning.EvidenceStoreV2.Source.ORACLE](dumbmachine-learning-EvidenceStoreV2-Source-enumdumbmachine-1-1learnin-c801e22ea6.md), [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.learning.EvidenceStoreV2.Source.PROVENANCE](dumbmachine-learning-EvidenceStoreV2-Source-enumdumbmachine-1-1learnin-c801e22ea6.md), [dumbmachine.learning.QueryStore.QueryStore](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.learning.QueryStore.Kind.RULE\_TARGET](dumbmachine-learning-QueryStore-Kind-enumdumbmachine-1-1learning-1-1-q-4ba01798a6.md), [dumbmachine.constraints.RuleTaskService.RuleTaskService](dumbmachine-constraints-RuleTaskService-classdumbmachine-1-1constraint-c0173dc797.md), [dumbmachine.constraints.RuleTestFactory.RuleTestFactory](dumbmachine-constraints-RuleTestFactory-classdumbmachine-1-1constraint-2baf75c832.md), [dumbmachine.learning.QueryStore.OriginType.SENTENCE](dumbmachine-learning-QueryStore-OriginType-enumdumbmachine-1-1learning-b1c97d3805.md), [dumbmachine.persistence.Sql.string](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.learning.QueryStore.tokenByteSpan](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md), [dumbmachine.learning.EvidenceStoreV2.Judgment.VALID](dumbmachine-learning-EvidenceStoreV2-Judgment-enumdumbmachine-1-1learn-d2a4e416c7.md)
