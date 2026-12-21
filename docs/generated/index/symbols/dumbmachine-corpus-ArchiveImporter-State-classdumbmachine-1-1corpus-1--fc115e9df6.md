<!-- Ratchet generated index; do not edit. -->
# dumbmachine::corpus::ArchiveImporter::State

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/corpus/ArchiveImporter.java](../../../../src/main/java/dumbmachine/corpus/ArchiveImporter.java) (snapshot line 53)

Doxygen XML: [classdumbmachine\_1\_1corpus\_1\_1\_archive\_importer\_1\_1\_state.xml](../../doxygen/xml/classdumbmachine_1_1corpus_1_1_archive_importer_1_1_state.xml)

## Related documentation

- [Gate G2 — corrected owner handoff (§7)](../../../GATE_G2_OWNER_HANDOFF.md)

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

- final long dumbmachine.corpus.ArchiveImporter.State.source — snapshot line 54
  - Referenced by: [dumbmachine.corpus.ArchiveImporter.State.message](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md), [dumbmachine.corpus.ArchiveImporter.State.State](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md)
- final CorpusImporter.Split dumbmachine.corpus.ArchiveImporter.State.split — snapshot line 54
  - Referenced by: [dumbmachine.corpus.ArchiveImporter.State.message](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md), [dumbmachine.corpus.ArchiveImporter.State.State](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md)
- final Consumer\<Progress\> dumbmachine.corpus.ArchiveImporter.State.report — snapshot line 54
  - Referenced by: [dumbmachine.corpus.ArchiveImporter.State.message](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md), [dumbmachine.corpus.ArchiveImporter.State.State](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md)
- long dumbmachine.corpus.ArchiveImporter.State.messages — snapshot line 55
  - Referenced by: [dumbmachine.corpus.ArchiveImporter.State.message](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md), [dumbmachine.corpus.ArchiveImporter.State.progress](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md)
- long dumbmachine.corpus.ArchiveImporter.State.duplicates — snapshot line 55
  - Referenced by: [dumbmachine.corpus.ArchiveImporter.State.message](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md), [dumbmachine.corpus.ArchiveImporter.State.progress](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md)
- long dumbmachine.corpus.ArchiveImporter.State.utterances — snapshot line 55
  - Referenced by: [dumbmachine.corpus.ArchiveImporter.State.message](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md), [dumbmachine.corpus.ArchiveImporter.State.progress](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md)
- long dumbmachine.corpus.ArchiveImporter.State.added — snapshot line 55
  - Referenced by: [dumbmachine.corpus.ArchiveImporter.State.message](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md), [dumbmachine.corpus.ArchiveImporter.State.progress](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md)
- dumbmachine.corpus.ArchiveImporter.State.State(long source, CorpusImporter.Split split, Consumer\< Progress \> report) — snapshot line 56
  - References: [dumbmachine.corpus.ArchiveImporter.State.report](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md), [dumbmachine.corpus.ArchiveImporter.State.source](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md), [dumbmachine.corpus.ArchiveImporter.State.split](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md)
  - Referenced by: [dumbmachine.corpus.ArchiveImporter.importMessages](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md)
- Progress dumbmachine.corpus.ArchiveImporter.State.progress() — snapshot line 57
  - References: [dumbmachine.corpus.ArchiveImporter.State.added](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md), [dumbmachine.corpus.ArchiveImporter.State.duplicates](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md), [dumbmachine.corpus.ArchiveImporter.State.messages](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md), [dumbmachine.corpus.ArchiveImporter.Progress](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md), [dumbmachine.corpus.ArchiveImporter.State.utterances](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md)
  - Referenced by: [dumbmachine.corpus.ArchiveImporter.State.message](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md)
- void dumbmachine.corpus.ArchiveImporter.State.message(ConversationArchive.Message m, SentenceWriter writer) — snapshot line 58
  - References: [dumbmachine.corpus.ArchiveImporter.State.added](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md), [dumbmachine.corpus.ArchiveImporter.c](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md), [dumbmachine.corpus.ArchiveImporter.digest](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md), [dumbmachine.corpus.ArchiveImporter.State.duplicates](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md), [dumbmachine.corpus.Utterances.fromMessage](dumbmachine-corpus-Utterances-classdumbmachine-1-1corpus-1-1-utterance-fadf5aa2dc.md), [dumbmachine.persistence.Sql.insert](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.corpus.ArchiveImporter.State.messages](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.corpus.ArchiveImporter.State.progress](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md), [dumbmachine.corpus.ArchiveImporter.State.report](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md), [dumbmachine.corpus.ArchiveImporter.sha](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md), [dumbmachine.corpus.ArchiveImporter.State.source](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md), [dumbmachine.corpus.ArchiveImporter.State.split](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.corpus.ArchiveImporter.State.utterances](dumbmachine-corpus-ArchiveImporter-State-classdumbmachine-1-1corpus-1--fc115e9df6.md)
