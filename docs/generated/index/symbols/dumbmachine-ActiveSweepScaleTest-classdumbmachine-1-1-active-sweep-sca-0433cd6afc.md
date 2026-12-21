<!-- Ratchet generated index; do not edit. -->
# dumbmachine::ActiveSweepScaleTest

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/test/java/dumbmachine/ActiveSweepScaleTest.java](../../../../src/test/java/dumbmachine/ActiveSweepScaleTest.java) (snapshot line 24)

STANDALONE P0 acceptance — computational scale and concurrency of the active sweep (offline, in-memory, scripted oracle, no paid inference). Verifies: Bounded wor
...\[excerpt omitted\]...
batch per cycle is limited to the active+explore counts, and a large-budget run finishes without materializing the whole population).

Doxygen XML: [classdumbmachine\_1\_1\_active\_sweep\_scale\_test.xml](../../doxygen/xml/classdumbmachine_1_1_active_sweep_scale_test.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [sentences](../database/sentences-523411ab0c.md) — source line 41
- [fragments](../database/fragments-d1525eb2d2.md) — source line 49
- [colors](../database/colors-5f40adcebb.md) — source line 58

## Tests mentioning this source symbol

(none found)

## Members

- static void dumbmachine.ActiveSweepScaleTest.check(boolean ok, String message) — snapshot line 25
  - Referenced by: [dumbmachine.ActiveSweepScaleTest.main](dumbmachine-ActiveSweepScaleTest-classdumbmachine-1-1-active-sweep-sca-0433cd6afc.md)
- static String dumbmachine.ActiveSweepScaleTest.middle(String surface) — snapshot line 119
  - Referenced by: [dumbmachine.ActiveSweepScaleTest.main](dumbmachine-ActiveSweepScaleTest-classdumbmachine-1-1-active-sweep-sca-0433cd6afc.md)
- static void dumbmachine.ActiveSweepScaleTest.main(String\[\] args) — snapshot line 27
  - References: [dumbmachine.learning.ActiveSweep.ActiveSweep](dumbmachine-learning-ActiveSweep-classdumbmachine-1-1learning-1-1-acti-8b4395de16.md), [dumbmachine.learning.QueryStore.Kind.CANDIDATE](dumbmachine-learning-QueryStore-Kind-enumdumbmachine-1-1learning-1-1-q-4ba01798a6.md), [dumbmachine.ActiveSweepScaleTest.check](dumbmachine-ActiveSweepScaleTest-classdumbmachine-1-1-active-sweep-sca-0433cd6afc.md), [dumbmachine.corpus.CorpusImporter.CorpusImporter](dumbmachine-corpus-CorpusImporter-classdumbmachine-1-1corpus-1-1-corpu-9c0b04e255.md), [dumbmachine.learning.EvidenceStoreV2.EvidenceStoreV2](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md), [dumbmachine.fragments.Fragments.literal](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.persistence.Database.memory](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.ActiveSweepScaleTest.middle](dumbmachine-ActiveSweepScaleTest-classdumbmachine-1-1-active-sweep-sca-0433cd6afc.md), [dumbmachine.learning.EvidenceStoreV2.Observation](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.learning.EvidenceStoreV2.Source.PROVENANCE](dumbmachine-learning-EvidenceStoreV2-Source-enumdumbmachine-1-1learnin-c801e22ea6.md), [dumbmachine.learning.QueryStore.QueryStore](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.learning.RuleInformedSweepModel.RuleInformedSweepModel](dumbmachine-learning-RuleInformedSweepModel-classdumbmachine-1-1learni-fba4aecc7b.md), [dumbmachine.learning.QueryStore.OriginType.SENTENCE](dumbmachine-learning-QueryStore-OriginType-enumdumbmachine-1-1learning-b1c97d3805.md), [dumbmachine.learning.QueryStore.tokenByteSpan](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md), [dumbmachine.learning.EvidenceStoreV2.Judgment.VALID](dumbmachine-learning-EvidenceStoreV2-Judgment-enumdumbmachine-1-1learn-d2a4e416c7.md)
