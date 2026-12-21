<!-- Ratchet generated index; do not edit. -->
# dumbmachine::GateF2ChatTest

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/test/java/dumbmachine/GateF2ChatTest.java](../../../../src/test/java/dumbmachine/GateF2ChatTest.java) (snapshot line 19)

Gate F2 — the REAL persistent Chat (spec §3, §5-F2): no fixture in the normal workflow, every user contribution is durable even when a reply is unavailable/fails/
...\[excerpt omitted\]...
venance, the transcript round-trips from stored contributions, and chat queries never write fragments/derivations or call a provider.

Doxygen XML: [classdumbmachine\_1\_1\_gate\_f2\_chat\_test.xml](../../doxygen/xml/classdumbmachine_1_1_gate_f2_chat_test.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [queries](../database/queries-07193df400.md) — source line 18
- [fragments](../database/fragments-d1525eb2d2.md) — source line 18
- [derivations](../database/derivations-4008117351.md) — source line 18
- [grammar\_versions](../database/grammar-versions-d209d25486.md) — source line 36
- [learners](../database/learners-dc2ae85746.md) — source line 46
- [conversations](../database/conversations-5c0dc93918.md) — source line 76
- [chat\_messages](../database/chat-messages-5346bab86a.md) — source line 82

## Tests mentioning this source symbol

(none found)

## Members

- final Mechanics.Bounds dumbmachine.GateF2ChatTest.BOUNDS — snapshot line 21
  - Referenced by: [dumbmachine.GateF2ChatTest.complete](dumbmachine-GateF2ChatTest-classdumbmachine-1-1-gate-f2-chat-test-8343ee66c8.md), [dumbmachine.GateF2ChatTest.main](dumbmachine-GateF2ChatTest-classdumbmachine-1-1-gate-f2-chat-test-8343ee66c8.md)
- static void dumbmachine.GateF2ChatTest.check(boolean b, String s) — snapshot line 20
  - Referenced by: [dumbmachine.GateF2ChatTest.main](dumbmachine-GateF2ChatTest-classdumbmachine-1-1-gate-f2-chat-test-8343ee66c8.md)
- static Mechanics.CompleteResult dumbmachine.GateF2ChatTest.complete(Connection c, long version, String prefix) — snapshot line 23
  - References: [dumbmachine.GateF2ChatTest.BOUNDS](dumbmachine-GateF2ChatTest-classdumbmachine-1-1-gate-f2-chat-test-8343ee66c8.md), [dumbmachine.generation.Mechanics.CompleteRequest](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.Mechanics.CompleteResult](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.Mechanics.Mechanics](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md)
  - Referenced by: [dumbmachine.GateF2ChatTest.main](dumbmachine-GateF2ChatTest-classdumbmachine-1-1-gate-f2-chat-test-8343ee66c8.md)
- static String dumbmachine.GateF2ChatTest.assistantText(Mechanics.CompleteResult r, String prefix) — snapshot line 141
  - Extract the new assistant reply text from a completion: strip the leading boundary and final newline.
  - Referenced by: [dumbmachine.GateF2ChatTest.main](dumbmachine-GateF2ChatTest-classdumbmachine-1-1-gate-f2-chat-test-8343ee66c8.md)
- static void dumbmachine.GateF2ChatTest.main(String\[\] args) — snapshot line 27
  - References: [dumbmachine.generation.ChatStore.appendAssistant](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.generation.ChatStore.appendUser](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.GateF2ChatTest.assistantText](dumbmachine-GateF2ChatTest-classdumbmachine-1-1-gate-f2-chat-test-8343ee66c8.md), [dumbmachine.GateF2ChatTest.BOUNDS](dumbmachine-GateF2ChatTest-classdumbmachine-1-1-gate-f2-chat-test-8343ee66c8.md), [dumbmachine.GateF2ChatTest.check](dumbmachine-GateF2ChatTest-classdumbmachine-1-1-gate-f2-chat-test-8343ee66c8.md), [dumbmachine.GateF2ChatTest.complete](dumbmachine-GateF2ChatTest-classdumbmachine-1-1-gate-f2-chat-test-8343ee66c8.md), [dumbmachine.generation.ChatStore.conversations](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.generation.ChatStore.createConversation](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.generation.ChatFixture.install](dumbmachine-generation-ChatFixture-classdumbmachine-1-1generation-1-1--64e73ec0d0.md), [dumbmachine.generation.ChatStore.messages](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.generation.ChatStore.resolveUser](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.generation.Mechanics.STATUS\_CANCELLED](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.Mechanics.STATUS\_NONE](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.Mechanics.STATUS\_SUPPORTED](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.persistence.Sql.string](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.generation.ChatStore.suffixPrefix](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md), [dumbmachine.corpus.TranscriptImporter.TranscriptImporter](dumbmachine-corpus-TranscriptImporter-classdumbmachine-1-1corpus-1-1-t-9ae1f5b7af.md), [dumbmachine.generation.ChatStore.transcriptMaterial](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md)
