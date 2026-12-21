<!-- Ratchet generated index; do not edit. -->
# dumbmachine::corpus::ArchiveImporter::SentenceWriter

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/corpus/ArchiveImporter.java](../../../../src/main/java/dumbmachine/corpus/ArchiveImporter.java) (snapshot line 89)

Reused prepared statements and bounded lexical cache avoid per-token SQL preparation.

Doxygen XML: [classdumbmachine\_1\_1corpus\_1\_1\_archive\_importer\_1\_1\_sentence\_writer.xml](../../doxygen/xml/classdumbmachine_1_1corpus_1_1_archive_importer_1_1_sentence_writer.xml)

## Related documentation

(none found)

## SQL object mentions in current source

- [corpus\_sources](../database/corpus-sources-8e1383afa8.md) — source line 38
- [archive\_messages](../database/archive-messages-f697724781.md) — source line 62
- [archive\_message\_sentences](../database/archive-message-sentences-9b2a4d95cc.md) — source line 74
- [archive\_message\_occurrences](../database/archive-message-occurrences-1164425447.md) — source line 82
- [source\_sentences](../database/source-sentences-2575a68cc2.md) — source line 83
- [sentences](../database/sentences-523411ab0c.md) — source line 97
- [tokens](../database/tokens-c51e455b41.md) — source line 99
- [fragments](../database/fragments-d1525eb2d2.md) — source line 101
- [sentence\_tokens](../database/sentence-tokens-8b7076447d.md) — source line 102

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/ArchiveTest.java](../../../../src/test/java/dumbmachine/ArchiveTest.java) — line 48

## Members

- final CorpusImporter.Split dumbmachine.corpus.ArchiveImporter.SentenceWriter.split — snapshot line 90
  - Referenced by: [dumbmachine.corpus.ArchiveImporter.SentenceWriter.SentenceWriter](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.write](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md)
- final PreparedStatement dumbmachine.corpus.ArchiveImporter.SentenceWriter.lookup — snapshot line 91
  - Referenced by: [dumbmachine.corpus.ArchiveImporter.SentenceWriter.close](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.SentenceWriter](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.write](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md)
- final PreparedStatement dumbmachine.corpus.ArchiveImporter.SentenceWriter.insert — snapshot line 91
  - Referenced by: [dumbmachine.corpus.ArchiveImporter.SentenceWriter.close](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.SentenceWriter](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.write](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md)
- final PreparedStatement dumbmachine.corpus.ArchiveImporter.SentenceWriter.addToken — snapshot line 91
  - Referenced by: [dumbmachine.corpus.ArchiveImporter.SentenceWriter.close](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.SentenceWriter](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.token](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md)
- final PreparedStatement dumbmachine.corpus.ArchiveImporter.SentenceWriter.getToken — snapshot line 91
  - Referenced by: [dumbmachine.corpus.ArchiveImporter.SentenceWriter.close](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.SentenceWriter](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.token](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md)
- final PreparedStatement dumbmachine.corpus.ArchiveImporter.SentenceWriter.addAtom — snapshot line 91
  - Referenced by: [dumbmachine.corpus.ArchiveImporter.SentenceWriter.close](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.SentenceWriter](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.token](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md)
- final PreparedStatement dumbmachine.corpus.ArchiveImporter.SentenceWriter.link — snapshot line 91
  - Referenced by: [dumbmachine.corpus.ArchiveImporter.SentenceWriter.close](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.SentenceWriter](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.write](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md)
- final Map\<String,Long\> dumbmachine.corpus.ArchiveImporter.SentenceWriter.cache — snapshot line 92
  - Referenced by: [dumbmachine.corpus.ArchiveImporter.SentenceWriter.token](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md)
- dumbmachine.corpus.ArchiveImporter.SentenceWriter.SentenceWriter(Connection c, CorpusImporter.Split split) — snapshot line 95
  - References: [dumbmachine.corpus.ArchiveImporter.SentenceWriter.addAtom](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.addToken](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.c](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.getToken](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.insert](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.link](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.lookup](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.split](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md)
  - Referenced by: [dumbmachine.corpus.ArchiveImporter.importMessages](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md)
- Sentence dumbmachine.corpus.ArchiveImporter.SentenceWriter.write(String surface) — snapshot line 104
  - References: [dumbmachine.corpus.ArchiveImporter.SentenceWriter.insert](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.link](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.lookup](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.Sentence](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.split](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.token](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.Tokenizer.tokenize](dumbmachine-corpus-Tokenizer-classdumbmachine-1-1corpus-1-1-tokenizer-84f32f9365.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md)
- long dumbmachine.corpus.ArchiveImporter.SentenceWriter.token(Tokenizer.Token token) — snapshot line 124
  - References: [dumbmachine.corpus.ArchiveImporter.SentenceWriter.addAtom](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.addToken](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.cache](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.getToken](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.token](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md)
  - Referenced by: [dumbmachine.corpus.ArchiveImporter.SentenceWriter.token](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.write](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md)
- void dumbmachine.corpus.ArchiveImporter.SentenceWriter.close() — snapshot line 132
  - References: [dumbmachine.corpus.ArchiveImporter.SentenceWriter.addAtom](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.addToken](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.getToken](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.insert](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.link](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.lookup](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md)
