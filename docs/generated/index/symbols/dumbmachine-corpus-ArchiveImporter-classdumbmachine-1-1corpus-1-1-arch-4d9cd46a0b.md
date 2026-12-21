<!-- Ratchet generated index; do not edit. -->
# dumbmachine::corpus::ArchiveImporter

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/corpus/ArchiveImporter.java](../../../../src/main/java/dumbmachine/corpus/ArchiveImporter.java) (snapshot line 15)

Content-addressed messages, source occurrences, sentence-level deduplication and ordered transcript/archive ingestion. The exact contribution text is retained (lossless); role and occurrence order are stable per source.

Doxygen XML: [classdumbmachine\_1\_1corpus\_1\_1\_archive\_importer.xml](../../doxygen/xml/classdumbmachine_1_1corpus_1_1_archive_importer.xml)

## Related documentation

- [Audit and removal plan — unified fragment/color/production machine](../../../AUDIT_REMOVAL_PLAN.md)
- [Implementation status](../../../STATUS.md)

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

- final Connection dumbmachine.corpus.ArchiveImporter.c — snapshot line 18
  - Referenced by: [dumbmachine.corpus.ArchiveImporter.ArchiveImporter](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md), [dumbmachine.corpus.ArchiveImporter.importMessages](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md), [dumbmachine.corpus.ArchiveImporter.State.message](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.SentenceWriter](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md)
- record dumbmachine.corpus.ArchiveImporter.Progress(long messages, long duplicates, long utterances, long newSentences) — snapshot line 16
  - Referenced by: [dumbmachine.corpus.ArchiveImporter.importMessages](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md), [dumbmachine.corpus.ArchiveImporter.State.progress](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md), [dumbmachine.corpus.ArchiveImporter.Result](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md)
- record dumbmachine.corpus.ArchiveImporter.Result(long sourceId, Progress progress, boolean alreadyImported) — snapshot line 17
  - References: [dumbmachine.corpus.ArchiveImporter.Progress](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md)
  - Referenced by: [dumbmachine.corpus.ArchiveImporter.importFile](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md), [dumbmachine.corpus.TranscriptImporter.importFile](dumbmachine-corpus-TranscriptImporter-classdumbmachine-1-1corpus-1-1-t-9ae1f5b7af.md), [dumbmachine.corpus.TranscriptImporter.importFile](dumbmachine-corpus-TranscriptImporter-classdumbmachine-1-1corpus-1-1-t-9ae1f5b7af.md), [dumbmachine.corpus.ArchiveImporter.importMessages](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md)
- dumbmachine.corpus.ArchiveImporter.ArchiveImporter(Connection c) — snapshot line 19
  - References: [dumbmachine.corpus.ArchiveImporter.c](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md)
  - Referenced by: [dumbmachine.corpus.CorpusImporter.importFile](dumbmachine-corpus-CorpusImporter-classdumbmachine-1-1corpus-1-1-corpu-9c0b04e255.md), [dumbmachine.corpus.TranscriptImporter.importFile](dumbmachine-corpus-TranscriptImporter-classdumbmachine-1-1corpus-1-1-t-9ae1f5b7af.md), [dumbmachine.ArchiveTest.main](dumbmachine-ArchiveTest-classdumbmachine-1-1-archive-test-85cfd87f9a.md)
- Result dumbmachine.corpus.ArchiveImporter.importFile(Path source, CorpusImporter.Split split, Consumer\< Progress \> progress) — snapshot line 21
  - References: [dumbmachine.corpus.ArchiveImporter.digest](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md), [dumbmachine.corpus.ArchiveImporter.fileHash](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md), [dumbmachine.corpus.ArchiveImporter.importMessages](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md), [dumbmachine.corpus.ConversationArchive.Message](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md), [dumbmachine.corpus.ConversationArchive.read](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md), [dumbmachine.corpus.ArchiveImporter.Result](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md)
- Result dumbmachine.corpus.ArchiveImporter.importMessages(String name, List\< ConversationArchive.Message \> messages, String digest, CorpusImporter.Split split, String kind, Consumer\< Progress \> progress) — snapshot line 33
  - Ordered message sequence with stable role delimiters; shared by ZIP archives and transcripts.
  - References: [dumbmachine.corpus.ArchiveImporter.c](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md), [dumbmachine.corpus.ArchiveImporter.digest](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md), [dumbmachine.persistence.Sql.insert](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.corpus.ArchiveImporter.Progress](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md), [dumbmachine.corpus.ArchiveImporter.Result](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md), [dumbmachine.corpus.ArchiveImporter.SentenceWriter.SentenceWriter](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md), [dumbmachine.corpus.ArchiveImporter.State.State](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md), [dumbmachine.persistence.Sql.transaction](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.corpus.ArchiveImporter.importFile](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md)
- record dumbmachine.corpus.ArchiveImporter.Sentence(long id, boolean created) — snapshot line 87
  - Referenced by: [dumbmachine.corpus.ArchiveImporter.SentenceWriter.write](dumbmachine-corpus-ArchiveImporter-SentenceWriter-classdumbmachine-1-1-9a322f6ae1.md)
- static MessageDigest dumbmachine.corpus.ArchiveImporter.digest() — snapshot line 138
  - Referenced by: [dumbmachine.corpus.ArchiveImporter.fileHash](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md), [dumbmachine.corpus.ArchiveImporter.importFile](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md), [dumbmachine.corpus.ArchiveImporter.importMessages](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md), [dumbmachine.corpus.ArchiveImporter.State.message](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md), [dumbmachine.corpus.ArchiveImporter.sha](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md), [dumbmachine.corpus.ArchiveImporter.transcriptHash](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md)
- static String dumbmachine.corpus.ArchiveImporter.fileHash(Path p) — snapshot line 142
  - References: [dumbmachine.corpus.ArchiveImporter.digest](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md)
  - Referenced by: [dumbmachine.corpus.ArchiveImporter.importFile](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md)
- static String dumbmachine.corpus.ArchiveImporter.sha(String text) — snapshot line 141
  - References: [dumbmachine.corpus.ArchiveImporter.digest](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md)
  - Referenced by: [dumbmachine.corpus.ArchiveImporter.State.message](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md)
- static String dumbmachine.corpus.ArchiveImporter.transcriptHash(String name, List\< ConversationArchive.Message \> messages) — snapshot line 148
  - Ordered transcript manifest digest: name plus the ordered role/normalized-text sequence.
  - References: [dumbmachine.corpus.ArchiveImporter.digest](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md)
  - Referenced by: [dumbmachine.corpus.TranscriptImporter.importFile](dumbmachine-corpus-TranscriptImporter-classdumbmachine-1-1corpus-1-1-t-9ae1f5b7af.md)
