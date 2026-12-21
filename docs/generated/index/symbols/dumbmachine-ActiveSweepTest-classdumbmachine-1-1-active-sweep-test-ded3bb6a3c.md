<!-- Ratchet generated index; do not edit. -->
# dumbmachine::ActiveSweepTest

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/test/java/dumbmachine/ActiveSweepTest.java](../../../../src/test/java/dumbmachine/ActiveSweepTest.java) (snapshot line 16)

Phase 4 acceptance (offline, in-memory, deterministic fake oracle, no paid inference): the restored bidirectional active-sweep. Verifies budgeted, resumable, dedu
...\[excerpt omitted\]...
-reach model (correction 8), exploration lanes, already-observed pairs never re-bought, and a rendered report with consistent counts.

Doxygen XML: [classdumbmachine\_1\_1\_active\_sweep\_test.xml](../../doxygen/xml/classdumbmachine_1_1_active_sweep_test.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [fragments](../database/fragments-d1525eb2d2.md) — source line 4
- [observations](../database/observations-bfc5a6b45b.md) — source line 13
- [sentences](../database/sentences-523411ab0c.md) — source line 26
- [dm\_v2\_runs](../database/dm-v2-runs-c84d34cdff.md) — source line 79
- [dm\_v2\_pairs](../database/dm-v2-pairs-7c4d0b70e5.md) — source line 82
- [dm\_v2\_observations](../database/dm-v2-observations-73ed7ba95f.md) — source line 87

## Tests mentioning this source symbol

(none found)

## Members

- final EvidenceStoreV2.Judgment dumbmachine.ActiveSweepTest.VALID — snapshot line 121
  - Referenced by: [dumbmachine.ActiveSweepTest.main](dumbmachine-ActiveSweepTest-classdumbmachine-1-1-active-sweep-test-ded3bb6a3c.md)
- final EvidenceStoreV2.Judgment dumbmachine.ActiveSweepTest.INVALID — snapshot line 122
- final EvidenceStoreV2.Source dumbmachine.ActiveSweepTest.PROVENANCE — snapshot line 123
  - Referenced by: [dumbmachine.ActiveSweepTest.main](dumbmachine-ActiveSweepTest-classdumbmachine-1-1-active-sweep-test-ded3bb6a3c.md)
- static void dumbmachine.ActiveSweepTest.check(boolean ok, String message) — snapshot line 17
  - Referenced by: [dumbmachine.ActiveSweepTest.main](dumbmachine-ActiveSweepTest-classdumbmachine-1-1-active-sweep-test-ded3bb6a3c.md)
- static EvidenceStoreV2.Observation dumbmachine.ActiveSweepTest.obs(EvidenceStoreV2.Judgment j, EvidenceStoreV2.Source s, String rendered) — snapshot line 109
  - References: [dumbmachine.learning.EvidenceStoreV2.Observation](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md)
  - Referenced by: [dumbmachine.ActiveSweepTest.main](dumbmachine-ActiveSweepTest-classdumbmachine-1-1-active-sweep-test-ded3bb6a3c.md)
- static String dumbmachine.ActiveSweepTest.middle(String surface) — snapshot line 112
  - Referenced by: [dumbmachine.ActiveSweepTest.main](dumbmachine-ActiveSweepTest-classdumbmachine-1-1-active-sweep-test-ded3bb6a3c.md)
- static SweepModel.Prediction dumbmachine.ActiveSweepTest.sweepClassify(ActiveSweep sweep, RuleInformedSweepModel model, java.sql.Connection c, long fragId, long queryId) — snapshot line 117
  - References: [dumbmachine.learning.SweepModel.Prediction](dumbmachine-learning-SweepModel-interfacedumbmachine-1-1learning-1-1-s-2988d55a36.md)
  - Referenced by: [dumbmachine.ActiveSweepTest.main](dumbmachine-ActiveSweepTest-classdumbmachine-1-1-active-sweep-test-ded3bb6a3c.md)
- static void dumbmachine.ActiveSweepTest.main(String\[\] args) — snapshot line 19
  - References: [dumbmachine.learning.ActiveSweep.ActiveSweep](dumbmachine-learning-ActiveSweep-classdumbmachine-1-1learning-1-1-acti-8b4395de16.md), [dumbmachine.learning.QueryStore.Kind.CANDIDATE](dumbmachine-learning-QueryStore-Kind-enumdumbmachine-1-1learning-1-1-q-4ba01798a6.md), [dumbmachine.ActiveSweepTest.check](dumbmachine-ActiveSweepTest-classdumbmachine-1-1-active-sweep-test-ded3bb6a3c.md), [dumbmachine.corpus.CorpusImporter.CorpusImporter](dumbmachine-corpus-CorpusImporter-classdumbmachine-1-1corpus-1-1-corpu-9c0b04e255.md), [dumbmachine.learning.EvidenceStoreV2.EvidenceStoreV2](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md), [dumbmachine.fragments.Fragments.Fragments](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.learning.EvidenceStoreV2.Judgment.INVALID](dumbmachine-learning-EvidenceStoreV2-Judgment-enumdumbmachine-1-1learn-d2a4e416c7.md), [dumbmachine.persistence.Database.memory](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.ActiveSweepTest.middle](dumbmachine-ActiveSweepTest-classdumbmachine-1-1-active-sweep-test-ded3bb6a3c.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.ActiveSweepTest.obs](dumbmachine-ActiveSweepTest-classdumbmachine-1-1-active-sweep-test-ded3bb6a3c.md), [dumbmachine.ActiveSweepTest.PROVENANCE](dumbmachine-ActiveSweepTest-classdumbmachine-1-1-active-sweep-test-ded3bb6a3c.md), [dumbmachine.learning.QueryStore.QueryStore](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.learning.RuleInformedSweepModel.RuleInformedSweepModel](dumbmachine-learning-RuleInformedSweepModel-classdumbmachine-1-1learni-fba4aecc7b.md), [dumbmachine.learning.QueryStore.OriginType.SENTENCE](dumbmachine-learning-QueryStore-OriginType-enumdumbmachine-1-1learning-b1c97d3805.md), [dumbmachine.persistence.Sql.string](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.ActiveSweepTest.sweepClassify](dumbmachine-ActiveSweepTest-classdumbmachine-1-1-active-sweep-test-ded3bb6a3c.md), [dumbmachine.learning.QueryStore.tokenByteSpan](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md), [dumbmachine.ActiveSweepTest.VALID](dumbmachine-ActiveSweepTest-classdumbmachine-1-1-active-sweep-test-ded3bb6a3c.md), [dumbmachine.learning.EvidenceStoreV2.Judgment.VALID](dumbmachine-learning-EvidenceStoreV2-Judgment-enumdumbmachine-1-1learn-d2a4e416c7.md)
