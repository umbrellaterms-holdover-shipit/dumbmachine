<!-- Ratchet generated index; do not edit. -->
# dumbmachine::corpus::TranscriptImporter

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/corpus/TranscriptImporter.java](../../../../src/main/java/dumbmachine/corpus/TranscriptImporter.java) (snapshot line 18)

Ordered transcript ingestion with explicit role delimiters. Format (one contribution per marker): a line starting with USER: or ASSISTANT: opens a contribution (o
...\[excerpt omitted\]...
Role delimiters are unambiguous and never leak into stored message text. Contributions are stored in file order with stable ordinals.

Doxygen XML: [classdumbmachine\_1\_1corpus\_1\_1\_transcript\_importer.xml](../../doxygen/xml/classdumbmachine_1_1corpus_1_1_transcript_importer.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

(none found)

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/GateF2ChatTest.java](../../../../src/test/java/dumbmachine/GateF2ChatTest.java) — line 4
- [src/test/java/dumbmachine/GateFChatTest.java](../../../../src/test/java/dumbmachine/GateFChatTest.java) — line 4
- [src/test/java/dumbmachine/SourceCorpusTest.java](../../../../src/test/java/dumbmachine/SourceCorpusTest.java) — line 130
- [src/test-retired/java/dumbmachine/GateD2ScopeTest.java](../../../../src/test-retired/java/dumbmachine/GateD2ScopeTest.java) — line 91
- [src/test-retired/java/dumbmachine/GateDLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateDLearningTest.java) — line 55
- [src/test-retired/java/dumbmachine/GateESourceTest.java](../../../../src/test-retired/java/dumbmachine/GateESourceTest.java) — line 51
- [src/testfx/java/dumbmachine/GateEUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateEUiSmoke.java) — line 139
- [src/testfx/java/dumbmachine/GateFUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateFUiSmoke.java) — line 119

## Members

- final Pattern dumbmachine.corpus.TranscriptImporter.DELIMITER — snapshot line 19
  - Referenced by: [dumbmachine.corpus.TranscriptImporter.parse](dumbmachine-corpus-TranscriptImporter-classdumbmachine-1-1corpus-1-1-t-9ae1f5b7af.md)
- final Connection dumbmachine.corpus.TranscriptImporter.c — snapshot line 20
  - Referenced by: [dumbmachine.corpus.TranscriptImporter.importFile](dumbmachine-corpus-TranscriptImporter-classdumbmachine-1-1corpus-1-1-t-9ae1f5b7af.md), [dumbmachine.corpus.TranscriptImporter.TranscriptImporter](dumbmachine-corpus-TranscriptImporter-classdumbmachine-1-1corpus-1-1-t-9ae1f5b7af.md)
- dumbmachine.corpus.TranscriptImporter.TranscriptImporter(Connection c) — snapshot line 21
  - References: [dumbmachine.corpus.TranscriptImporter.c](dumbmachine-corpus-TranscriptImporter-classdumbmachine-1-1corpus-1-1-t-9ae1f5b7af.md)
  - Referenced by: [dumbmachine.GateEUiSmoke.buildFixture](dumbmachine-GateEUiSmoke-classdumbmachine-1-1-gate-e-ui-smoke-0dd5bc5558.md), [dumbmachine.GateD2ScopeTest.main](dumbmachine-GateD2ScopeTest-classdumbmachine-1-1-gate-d2-scope-test-c07a3280a0.md), [dumbmachine.GateDLearningTest.main](dumbmachine-GateDLearningTest-classdumbmachine-1-1-gate-d-learning-tes-247b36fd70.md), [dumbmachine.GateESourceTest.main](dumbmachine-GateESourceTest-classdumbmachine-1-1-gate-e-source-test-08e5b69551.md), [dumbmachine.GateF2ChatTest.main](dumbmachine-GateF2ChatTest-classdumbmachine-1-1-gate-f2-chat-test-8343ee66c8.md), [dumbmachine.GateFChatTest.main](dumbmachine-GateFChatTest-classdumbmachine-1-1-gate-f-chat-test-aff704946d.md), [dumbmachine.SourceCorpusTest.transcriptOrderingAndRoles](dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md)
- ArchiveImporter.Result dumbmachine.corpus.TranscriptImporter.importFile(Path file, CorpusImporter.Split split) — snapshot line 56
  - Import an ordered role-delimited transcript into the archive pipeline (dedupe + sentence links).
  - References: [dumbmachine.corpus.TranscriptImporter.importFile](dumbmachine-corpus-TranscriptImporter-classdumbmachine-1-1corpus-1-1-t-9ae1f5b7af.md), [dumbmachine.corpus.ArchiveImporter.Result](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md)
  - Referenced by: [dumbmachine.GateFUiSmoke.buildFixture](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.corpus.TranscriptImporter.importFile](dumbmachine-corpus-TranscriptImporter-classdumbmachine-1-1corpus-1-1-t-9ae1f5b7af.md)
- ArchiveImporter.Result dumbmachine.corpus.TranscriptImporter.importFile(Path file, CorpusImporter.Split split, Consumer\< ArchiveImporter.Progress \> progress) — snapshot line 59
  - References: [dumbmachine.corpus.ArchiveImporter.ArchiveImporter](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md), [dumbmachine.corpus.TranscriptImporter.c](dumbmachine-corpus-TranscriptImporter-classdumbmachine-1-1corpus-1-1-t-9ae1f5b7af.md), [dumbmachine.corpus.ConversationArchive.Message](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md), [dumbmachine.corpus.TranscriptImporter.parse](dumbmachine-corpus-TranscriptImporter-classdumbmachine-1-1corpus-1-1-t-9ae1f5b7af.md), [dumbmachine.corpus.ArchiveImporter.Result](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md), [dumbmachine.corpus.ArchiveImporter.transcriptHash](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md)
- static List\< ConversationArchive.Message \> dumbmachine.corpus.TranscriptImporter.parse(String name, Path file) — snapshot line 23
  - References: [dumbmachine.corpus.TranscriptImporter.DELIMITER](dumbmachine-corpus-TranscriptImporter-classdumbmachine-1-1corpus-1-1-t-9ae1f5b7af.md), [dumbmachine.corpus.ConversationArchive.Message](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md)
  - Referenced by: [dumbmachine.corpus.TranscriptImporter.importFile](dumbmachine-corpus-TranscriptImporter-classdumbmachine-1-1corpus-1-1-t-9ae1f5b7af.md)
