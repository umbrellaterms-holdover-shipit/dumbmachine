<!-- Ratchet generated index; do not edit. -->
# dumbmachine::AuthorTest

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/test-retired/java/dumbmachine/AuthorTest.java](../../../../src/test-retired/java/dumbmachine/AuthorTest.java) (snapshot line 11)

Doxygen XML: [classdumbmachine\_1\_1\_author\_test.xml](../../doxygen/xml/classdumbmachine_1_1_author_test.xml)

## Related documentation

- [OpenCode work order — Crimson Panda multi-learner repair](../../../CRIMSON_PANDA_REPAIR_PLAN.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [sentences](../database/sentences-523411ab0c.md) — source line 23
- [colors](../database/colors-5f40adcebb.md) — source line 25
- [version\_memberships](../database/version-memberships-50583d2c85.md) — source line 34
- [fragments](../database/fragments-d1525eb2d2.md) — source line 36
- [version\_productions](../database/version-productions-dc40c785fe.md) — source line 51
- [improvement\_cycles](../database/improvement-cycles-d5e931a50c.md) — source line 61
- [grammar\_versions](../database/grammar-versions-d209d25486.md) — source line 67

## Tests mentioning this source symbol

(none found)

## Members

- static void dumbmachine.AuthorTest.check(boolean ok, String message) — snapshot line 12
  - Referenced by: [dumbmachine.AuthorTest.independentSampling](dumbmachine-AuthorTest-classdumbmachine-1-1-author-test-b0a076968f.md), [dumbmachine.AuthorTest.main](dumbmachine-AuthorTest-classdumbmachine-1-1-author-test-b0a076968f.md)
- static void dumbmachine.AuthorTest.independentSampling(Path dir, Connection c) — snapshot line 76
  - P1: seed-aware independent TRAIN sampling — deterministic, divisible, progressing, isolated from TEST.
  - References: [dumbmachine.AuthorTest.check](dumbmachine-AuthorTest-classdumbmachine-1-1-author-test-b0a076968f.md), [dumbmachine.corpus.CorpusImporter.CorpusImporter](dumbmachine-corpus-CorpusImporter-classdumbmachine-1-1corpus-1-1-corpu-9c0b04e255.md), [dumbmachine.persistence.Database.memory](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.corpus.CorpusImporter.Split.TEST](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md)
  - Referenced by: [dumbmachine.AuthorTest.main](dumbmachine-AuthorTest-classdumbmachine-1-1-author-test-b0a076968f.md)
- static void dumbmachine.AuthorTest.main(String\[\] args) — snapshot line 13
  - References: [dumbmachine.author.AuthorStore.AuthorStore](dumbmachine-author-AuthorStore-classdumbmachine-1-1author-1-1-author-s-81c8466608.md), [dumbmachine.AuthorTest.check](dumbmachine-AuthorTest-classdumbmachine-1-1-author-test-b0a076968f.md), [dumbmachine.production.GrammarStore.color](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md), [dumbmachine.oracle.OracleQueue.Config](dumbmachine-oracle-OracleQueue-classdumbmachine-1-1oracle-1-1-oracle-q-f5f3217897.md), [dumbmachine.corpus.CorpusImporter.CorpusImporter](dumbmachine-corpus-CorpusImporter-classdumbmachine-1-1corpus-1-1-corpu-9c0b04e255.md), [dumbmachine.AuthorTest.independentSampling](dumbmachine-AuthorTest-classdumbmachine-1-1-author-test-b0a076968f.md), [dumbmachine.persistence.Database.memory](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.oracle.OracleQueue.OracleQueue](dumbmachine-oracle-OracleQueue-classdumbmachine-1-1oracle-1-1-oracle-q-f5f3217897.md), [dumbmachine.corpus.CorpusImporter.Split.TEST](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
