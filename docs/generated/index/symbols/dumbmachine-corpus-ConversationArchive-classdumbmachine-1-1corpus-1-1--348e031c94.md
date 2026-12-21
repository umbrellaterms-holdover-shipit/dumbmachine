<!-- Ratchet generated index; do not edit. -->
# dumbmachine::corpus::ConversationArchive

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/corpus/ConversationArchive.java](../../../../src/main/java/dumbmachine/corpus/ConversationArchive.java) (snapshot line 11)

Read only visible chat text from supported exports, never extract entries onto disk.

Doxygen XML: [classdumbmachine\_1\_1corpus\_1\_1\_conversation\_archive.xml](../../doxygen/xml/classdumbmachine_1_1corpus_1_1_conversation_archive.xml)

## Related documentation

- [Audit and removal plan — unified fragment/color/production machine](../../../AUDIT_REMOVAL_PLAN.md)

## SQL object mentions in current source

- [conversations](../database/conversations-5c0dc93918.md) — source line 84

## Tests mentioning this source symbol

- [src/test-retired/java/dumbmachine/GateDLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateDLearningTest.java) — line 127

## Members

- final int dumbmachine.corpus.ConversationArchive.MAX\_RECORD — snapshot line 14
  - Referenced by: [dumbmachine.corpus.ConversationArchive.read](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md), [dumbmachine.corpus.ConversationArchive.readObject](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md)
- final long dumbmachine.corpus.ConversationArchive.MAX\_ENTRY — snapshot line 15
  - Referenced by: [dumbmachine.corpus.ConversationArchive.read](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md)
- final long dumbmachine.corpus.ConversationArchive.MAX\_TOTAL — snapshot line 15
  - Referenced by: [dumbmachine.corpus.ConversationArchive.read](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md)
- record dumbmachine.corpus.ConversationArchive.Message(String entry, String conversation, String id, String role, String text) — snapshot line 12
  - References: [dumbmachine.corpus.ConversationArchive.text](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md)
  - Referenced by: [dumbmachine.corpus.ConversationArchive.Sink.accept](dumbmachine-corpus-ConversationArchive-Sink-interfacedumbmachine-1-1co-02daa7f98a.md), [dumbmachine.corpus.ArchiveImporter.importFile](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md), [dumbmachine.corpus.TranscriptImporter.importFile](dumbmachine-corpus-TranscriptImporter-classdumbmachine-1-1corpus-1-1-t-9ae1f5b7af.md), [dumbmachine.corpus.TranscriptImporter.parse](dumbmachine-corpus-TranscriptImporter-classdumbmachine-1-1corpus-1-1-t-9ae1f5b7af.md), [dumbmachine.corpus.ConversationArchive.read](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md)
- dumbmachine.corpus.ConversationArchive.ConversationArchive() — snapshot line 16
- static long dumbmachine.corpus.ConversationArchive.read(Path archive, Sink sink) — snapshot line 17
  - References: [dumbmachine.corpus.ConversationArchive.BoundedInput.BoundedInput](dumbmachine-corpus-ConversationArchive-BoundedInput-classdumbmachine-1-d29f628af5.md), [dumbmachine.corpus.ConversationArchive.interrupt](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md), [dumbmachine.corpus.ConversationArchive.MAX\_ENTRY](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md), [dumbmachine.corpus.ConversationArchive.MAX\_RECORD](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md), [dumbmachine.corpus.ConversationArchive.MAX\_TOTAL](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md), [dumbmachine.corpus.ConversationArchive.Message](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md), [dumbmachine.corpus.ConversationArchive.nonspace](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md), [dumbmachine.corpus.ConversationArchive.object](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md), [dumbmachine.oracle.Json.parse](dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md), [dumbmachine.corpus.ConversationArchive.readObject](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md), [dumbmachine.corpus.ConversationArchive.recognized](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md), [dumbmachine.corpus.ConversationArchive.text](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md), [dumbmachine.corpus.ConversationArchive.visible](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md)
  - Referenced by: [dumbmachine.corpus.ArchiveImporter.importFile](dumbmachine-corpus-ArchiveImporter-classdumbmachine-1-1corpus-1-1-arch-4d9cd46a0b.md)
- static boolean dumbmachine.corpus.ConversationArchive.recognized(String path) — snapshot line 82
  - Referenced by: [dumbmachine.corpus.ConversationArchive.read](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md)
- static boolean dumbmachine.corpus.ConversationArchive.visible(String role) — snapshot line 87
  - Referenced by: [dumbmachine.corpus.ConversationArchive.read](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md)
- static Map\<?,?\> dumbmachine.corpus.ConversationArchive.object(Object value) — snapshot line 88
  - Referenced by: [dumbmachine.corpus.ConversationArchive.read](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md)
- static String dumbmachine.corpus.ConversationArchive.text(Object value) — snapshot line 89
  - Referenced by: [dumbmachine.corpus.ConversationArchive.Message](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md), [dumbmachine.corpus.ConversationArchive.read](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md)
- static void dumbmachine.corpus.ConversationArchive.interrupt() — snapshot line 90
  - Referenced by: [dumbmachine.corpus.ConversationArchive.read](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md)
- static int dumbmachine.corpus.ConversationArchive.nonspace(Reader r) — snapshot line 91
  - Referenced by: [dumbmachine.corpus.ConversationArchive.read](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md)
- static String dumbmachine.corpus.ConversationArchive.readObject(Reader r) — snapshot line 95
  - Stream one top-level object at a time (opening brace already consumed).
  - References: [dumbmachine.corpus.ConversationArchive.MAX\_RECORD](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md)
  - Referenced by: [dumbmachine.corpus.ConversationArchive.read](dumbmachine-corpus-ConversationArchive-classdumbmachine-1-1corpus-1-1--348e031c94.md)
