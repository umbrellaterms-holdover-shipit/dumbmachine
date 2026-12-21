<!-- Ratchet generated index; do not edit. -->
# dumbmachine::ColdStartAcceptanceTest

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/test/java/dumbmachine/ColdStartAcceptanceTest.java](../../../../src/test/java/dumbmachine/ColdStartAcceptanceTest.java) (snapshot line 26)

STANDALONE acceptance §3 — genuinely cold-start production learning (offline, in-memory, real native CLIPS, scripted oracle/author ONLY at the external inference 
...\[excerpt omitted\]...
the final learned head yields NOVEL grammatical sentences (not copied corpus, no preinstalled grammar). No fixture rule installation.

Doxygen XML: [classdumbmachine\_1\_1\_cold\_start\_acceptance\_test.xml](../../doxygen/xml/classdumbmachine_1_1_cold_start_acceptance_test.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [fragments](../database/fragments-d1525eb2d2.md) — source line 20
- [queries](../database/queries-07193df400.md) — source line 20
- [sentences](../database/sentences-523411ab0c.md) — source line 25
- [version\_productions](../database/version-productions-dc40c785fe.md) — source line 45
- [productions](../database/productions-1754e706ee.md) — source line 46
- [colors](../database/colors-5f40adcebb.md) — source line 127

## Tests mentioning this source symbol

(none found)

## Members

- final Set\<String\> dumbmachine.ColdStartAcceptanceTest.animals — snapshot line 28
  - Referenced by: [dumbmachine.ColdStartAcceptanceTest.main](dumbmachine-ColdStartAcceptanceTest-classdumbmachine-1-1-cold-start-ac-ab800fcb9e.md)
- static void dumbmachine.ColdStartAcceptanceTest.check(boolean ok, String message) — snapshot line 27
  - Referenced by: [dumbmachine.ColdStartAcceptanceTest.main](dumbmachine-ColdStartAcceptanceTest-classdumbmachine-1-1-cold-start-ac-ab800fcb9e.md)
- static void dumbmachine.ColdStartAcceptanceTest.main(String\[\] args) — snapshot line 30
  - References: [dumbmachine.ColdStartAcceptanceTest.animals](dumbmachine-ColdStartAcceptanceTest-classdumbmachine-1-1-cold-start-ac-ab800fcb9e.md), [dumbmachine.ColdStartAcceptanceTest.check](dumbmachine-ColdStartAcceptanceTest-classdumbmachine-1-1-cold-start-ac-ab800fcb9e.md), [dumbmachine.corpus.CorpusImporter.CorpusImporter](dumbmachine-corpus-CorpusImporter-classdumbmachine-1-1corpus-1-1-corpu-9c0b04e255.md), [dumbmachine.generation.Generator.Generator](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.production.GrammarStore.GrammarStore](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md), [dumbmachine.learning.EvidenceStoreV2.Judgment.INVALID](dumbmachine-learning-EvidenceStoreV2-Judgment-enumdumbmachine-1-1learn-d2a4e416c7.md), [dumbmachine.learning.LearningCoordinator.LearningCoordinator](dumbmachine-learning-LearningCoordinator-classdumbmachine-1-1learning--5ad9534eb1.md), [dumbmachine.persistence.Database.memory](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.generation.Generator.Request](dumbmachine-generation-Generator-classdumbmachine-1-1generation-1-1-ge-972d2ea8fc.md), [dumbmachine.learning.LearningCoordinator.Spec](dumbmachine-learning-LearningCoordinator-classdumbmachine-1-1learning--5ad9534eb1.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md), [dumbmachine.learning.EvidenceStoreV2.Judgment.VALID](dumbmachine-learning-EvidenceStoreV2-Judgment-enumdumbmachine-1-1learn-d2a4e416c7.md)
