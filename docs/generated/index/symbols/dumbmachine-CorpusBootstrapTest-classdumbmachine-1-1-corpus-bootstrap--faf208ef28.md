<!-- Ratchet generated index; do not edit. -->
# dumbmachine::CorpusBootstrapTest

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/test/java/dumbmachine/CorpusBootstrapTest.java](../../../../src/test/java/dumbmachine/CorpusBootstrapTest.java) (snapshot line 15)

INTEGRATION\_COMPLETION §2.A cold start (offline, in-memory, zero oracle): from ordinary imported TRAIN corpus material after invalidation — no installed grammar, 
...\[excerpt omitted\]...
e. Verifies the bootstrap is corpus-backed, correct and idempotent, and that the sweep then has non-empty pools from a fresh context.

Doxygen XML: [classdumbmachine\_1\_1\_corpus\_bootstrap\_test.xml](../../doxygen/xml/classdumbmachine_1_1_corpus_bootstrap_test.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [queries](../database/queries-07193df400.md) — source line 28
- [fragments](../database/fragments-d1525eb2d2.md) — source line 29
- [sentences](../database/sentences-523411ab0c.md) — source line 32
- [tokens](../database/tokens-c51e455b41.md) — source line 32
- [dm\_v2\_queries](../database/dm-v2-queries-bd0cf395ff.md) — source line 33
- [dm\_v2\_observations](../database/dm-v2-observations-73ed7ba95f.md) — source line 36
- [observations](../database/observations-bfc5a6b45b.md) — source line 37
- [sentence\_tokens](../database/sentence-tokens-8b7076447d.md) — source line 55

## Tests mentioning this source symbol

(none found)

## Members

- static void dumbmachine.CorpusBootstrapTest.check(boolean ok, String message) — snapshot line 16
  - Referenced by: [dumbmachine.CorpusBootstrapTest.main](dumbmachine-CorpusBootstrapTest-classdumbmachine-1-1-corpus-bootstrap--faf208ef28.md)
- static List\< Long \> dumbmachine.CorpusBootstrapTest.qsIds(Connection c) — snapshot line 72
  - References: [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.CorpusBootstrapTest.main](dumbmachine-CorpusBootstrapTest-classdumbmachine-1-1-corpus-bootstrap--faf208ef28.md)
- static void dumbmachine.CorpusBootstrapTest.main(String\[\] args) — snapshot line 18
  - References: [dumbmachine.learning.ActiveSweep.ActiveSweep](dumbmachine-learning-ActiveSweep-classdumbmachine-1-1learning-1-1-acti-8b4395de16.md), [dumbmachine.CorpusBootstrapTest.check](dumbmachine-CorpusBootstrapTest-classdumbmachine-1-1-corpus-bootstrap--faf208ef28.md), [dumbmachine.learning.CorpusBootstrap.CorpusBootstrap](dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md), [dumbmachine.corpus.CorpusImporter.CorpusImporter](dumbmachine-corpus-CorpusImporter-classdumbmachine-1-1corpus-1-1-corpu-9c0b04e255.md), [dumbmachine.learning.EvidenceStoreV2.Judgment.INVALID](dumbmachine-learning-EvidenceStoreV2-Judgment-enumdumbmachine-1-1learn-d2a4e416c7.md), [dumbmachine.persistence.Database.memory](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.CorpusBootstrapTest.qsIds](dumbmachine-CorpusBootstrapTest-classdumbmachine-1-1-corpus-bootstrap--faf208ef28.md), [dumbmachine.learning.QueryStore.QueryStore](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.learning.RuleInformedSweepModel.RuleInformedSweepModel](dumbmachine-learning-RuleInformedSweepModel-classdumbmachine-1-1learni-fba4aecc7b.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md)
