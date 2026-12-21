<!-- Ratchet generated index; do not edit. -->
# dumbmachine::SourceCorpusTest

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/test/java/dumbmachine/SourceCorpusTest.java](../../../../src/test/java/dumbmachine/SourceCorpusTest.java) (snapshot line 14)

Gate B — lossless corpus snapshots, exact arbitrary spans, reversible segmentation, ordered transcript ingestion and encoding/secret handling. Pure Java; no CLIPS or provider.

Doxygen XML: [classdumbmachine\_1\_1\_source\_corpus\_test.xml](../../doxygen/xml/classdumbmachine_1_1_source_corpus_test.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [source\_files](../database/source-files-b2983be8c3.md) — source line 52
- [corpus\_sources](../database/corpus-sources-8e1383afa8.md) — source line 80
- [archive\_message\_occurrences](../database/archive-message-occurrences-1164425447.md) — source line 140
- [archive\_messages](../database/archive-messages-f697724781.md) — source line 146
- [sentences](../database/sentences-523411ab0c.md) — source line 186
- [source\_sentences](../database/source-sentences-2575a68cc2.md) — source line 187
- [sentence\_tokens](../database/sentence-tokens-8b7076447d.md) — source line 188
- [tokens](../database/tokens-c51e455b41.md) — source line 204

## Tests mentioning this source symbol

(none found)

## Members

- static void dumbmachine.SourceCorpusTest.check(boolean value, String message) — snapshot line 15
  - Referenced by: [dumbmachine.SourceCorpusTest.englishLinesAndSplits](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md), [dumbmachine.SourceCorpusTest.folderLosslessAndSpans](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md), [dumbmachine.SourceCorpusTest.tokenizerRoundTrip](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md), [dumbmachine.SourceCorpusTest.transcriptOrderingAndRoles](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md), [dumbmachine.SourceCorpusTest.verifySegments](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md)
- static String dumbmachine.SourceCorpusTest.textOf(byte\[\] bytes) — snapshot line 16
- static void dumbmachine.SourceCorpusTest.folderLosslessAndSpans() — snapshot line 18
  - References: [dumbmachine.SourceCorpusTest.byPath](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md), [dumbmachine.SourceCorpusTest.check](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md), [dumbmachine.SourceCorpusTest.concat](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md), [dumbmachine.corpus.SourceFiles.FileRow](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.corpus.FolderImporter.FolderImporter](dumbmachine-corpus-FolderImporter-classdumbmachine-1-1corpus-1-1-folde-a900e381af.md), [dumbmachine.SourceCorpusTest.indexOf](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md), [dumbmachine.persistence.Database.memory](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.corpus.SourceFiles.SourceFiles](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md), [dumbmachine.persistence.Sql.string](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.SourceCorpusTest.verifySegments](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md)
  - Referenced by: [dumbmachine.SourceCorpusTest.main](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md)
- static void dumbmachine.SourceCorpusTest.verifySegments(SourceFiles sf, List\< SourceFiles.FileRow \> files) — snapshot line 101
  - References: [dumbmachine.SourceCorpusTest.check](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md)
  - Referenced by: [dumbmachine.SourceCorpusTest.folderLosslessAndSpans](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md)
- static SourceFiles.FileRow dumbmachine.SourceCorpusTest.byPath(List\< SourceFiles.FileRow \> files, String path) — snapshot line 119
  - References: [dumbmachine.corpus.SourceFiles.FileRow](dumbmachine-corpus-SourceFiles-classdumbmachine-1-1corpus-1-1-source-f-b89bfc936e.md)
  - Referenced by: [dumbmachine.SourceCorpusTest.folderLosslessAndSpans](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md)
- static void dumbmachine.SourceCorpusTest.transcriptOrderingAndRoles() — snapshot line 124
  - References: [dumbmachine.SourceCorpusTest.check](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md), [dumbmachine.SourceCorpusTest.contributions](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md), [dumbmachine.SourceCorpusTest.deleteTree](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md), [dumbmachine.persistence.Database.memory](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.string](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.corpus.CorpusImporter.Split.TEST](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md), [dumbmachine.corpus.TranscriptImporter.TranscriptImporter](dumbmachine-corpus-TranscriptImporter-classdumbmachine-1-1corpus-1-1-t-9ae1f5b7af.md)
  - Referenced by: [dumbmachine.SourceCorpusTest.main](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md)
- static List\< List\< String \> \> dumbmachine.SourceCorpusTest.contributions(Connection c, long sourceId) — snapshot line 170
  - References: [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.SourceCorpusTest.transcriptOrderingAndRoles](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md)
- static void dumbmachine.SourceCorpusTest.englishLinesAndSplits() — snapshot line 178
  - References: [dumbmachine.SourceCorpusTest.check](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md), [dumbmachine.corpus.CorpusImporter.CorpusImporter](dumbmachine-corpus-CorpusImporter-classdumbmachine-1-1corpus-1-1-corpu-9c0b04e255.md), [dumbmachine.SourceCorpusTest.deleteTree](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md), [dumbmachine.persistence.Database.memory](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.corpus.CorpusImporter.Split.TEST](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md)
  - Referenced by: [dumbmachine.SourceCorpusTest.main](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md)
- static void dumbmachine.SourceCorpusTest.tokenizerRoundTrip() — snapshot line 198
  - References: [dumbmachine.SourceCorpusTest.check](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md), [dumbmachine.corpus.Tokenizer.normalize](dumbmachine-corpus-Tokenizer-classdumbmachine-1-1corpus-1-1-tokenizer-84f32f9365.md), [dumbmachine.corpus.Tokenizer.render](dumbmachine-corpus-Tokenizer-classdumbmachine-1-1corpus-1-1-tokenizer-84f32f9365.md), [dumbmachine.corpus.Tokenizer.tokenize](dumbmachine-corpus-Tokenizer-classdumbmachine-1-1corpus-1-1-tokenizer-84f32f9365.md)
  - Referenced by: [dumbmachine.SourceCorpusTest.main](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md)
- static byte\[\] dumbmachine.SourceCorpusTest.concat(byte\[\] a, byte\[\] b) — snapshot line 214
  - Referenced by: [dumbmachine.SourceCorpusTest.folderLosslessAndSpans](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md)
- static int dumbmachine.SourceCorpusTest.indexOf(byte\[\] hay, byte\[\] needle) — snapshot line 215
  - Referenced by: [dumbmachine.SourceCorpusTest.folderLosslessAndSpans](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md)
- static void dumbmachine.SourceCorpusTest.deleteTree(Path root) — snapshot line 223
  - Referenced by: [dumbmachine.SourceCorpusTest.englishLinesAndSplits](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md), [dumbmachine.SourceCorpusTest.transcriptOrderingAndRoles](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md)
- static void dumbmachine.SourceCorpusTest.main(String\[\] args) — snapshot line 227
  - References: [dumbmachine.SourceCorpusTest.englishLinesAndSplits](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md), [dumbmachine.SourceCorpusTest.folderLosslessAndSpans](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md), [dumbmachine.SourceCorpusTest.tokenizerRoundTrip](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md), [dumbmachine.SourceCorpusTest.transcriptOrderingAndRoles](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md)
