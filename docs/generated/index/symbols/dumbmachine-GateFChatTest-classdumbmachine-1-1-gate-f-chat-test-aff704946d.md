<!-- Ratchet generated index; do not edit. -->
# dumbmachine::GateFChatTest

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/test/java/dumbmachine/GateFChatTest.java](../../../../src/test/java/dumbmachine/GateFChatTest.java) (snapshot line 19)

Gate F — integrated Chat (spec §7): the hand-authored chat fixture grammar loaded through the common fragment/color/rule machine, two recognized inputs under the 
...\[excerpt omitted\]...
ply from its production derivation, truthful unknown-input diagnostics, and no provider requests and no writes from the chat queries.

Doxygen XML: [classdumbmachine\_1\_1\_gate\_f\_chat\_test.xml](../../doxygen/xml/classdumbmachine_1_1_gate_f_chat_test.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [queries](../database/queries-07193df400.md) — source line 18
- [sentences](../database/sentences-523411ab0c.md) — source line 33
- [grammar\_versions](../database/grammar-versions-d209d25486.md) — source line 38
- [colors](../database/colors-5f40adcebb.md) — source line 39
- [fragments](../database/fragments-d1525eb2d2.md) — source line 40
- [derivations](../database/derivations-4008117351.md) — source line 41
- [productions](../database/productions-1754e706ee.md) — source line 52

## Tests mentioning this source symbol

(none found)

## Members

- final Mechanics.Bounds dumbmachine.GateFChatTest.BOUNDS — snapshot line 21
  - Referenced by: [dumbmachine.GateFChatTest.main](dumbmachine-GateFChatTest-classdumbmachine-1-1-gate-f-chat-test-aff704946d.md)
- static void dumbmachine.GateFChatTest.check(boolean b, String s) — snapshot line 20
  - Referenced by: [dumbmachine.GateFChatTest.main](dumbmachine-GateFChatTest-classdumbmachine-1-1-gate-f-chat-test-aff704946d.md)
- static Mechanics.Parse dumbmachine.GateFChatTest.parse(List\< Mechanics.Parse \> parses, long color) — snapshot line 125
  - References: [dumbmachine.generation.Mechanics.Parse](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md)
  - Referenced by: [dumbmachine.GateFChatTest.childColor](dumbmachine-GateFChatTest-classdumbmachine-1-1-gate-f-chat-test-aff704946d.md), [dumbmachine.GateFChatTest.main](dumbmachine-GateFChatTest-classdumbmachine-1-1-gate-f-chat-test-aff704946d.md)
- static long dumbmachine.GateFChatTest.childColor(Mechanics.Parse parse, int index) — snapshot line 129
  - References: [dumbmachine.GateFChatTest.parse](dumbmachine-GateFChatTest-classdumbmachine-1-1-gate-f-chat-test-aff704946d.md)
  - Referenced by: [dumbmachine.GateFChatTest.main](dumbmachine-GateFChatTest-classdumbmachine-1-1-gate-f-chat-test-aff704946d.md)
- static void dumbmachine.GateFChatTest.main(String\[\] args) — snapshot line 23
  - References: [dumbmachine.GateFChatTest.BOUNDS](dumbmachine-GateFChatTest-classdumbmachine-1-1-gate-f-chat-test-aff704946d.md), [dumbmachine.GateFChatTest.check](dumbmachine-GateFChatTest-classdumbmachine-1-1-gate-f-chat-test-aff704946d.md), [dumbmachine.GateFChatTest.childColor](dumbmachine-GateFChatTest-classdumbmachine-1-1-gate-f-chat-test-aff704946d.md), [dumbmachine.generation.Mechanics.CompleteRequest](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.ChatFixture.install](dumbmachine-generation-ChatFixture-classdumbmachine-1-1generation-1-1--64e73ec0d0.md), [dumbmachine.generation.Mechanics.Mechanics](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.GateFChatTest.parse](dumbmachine-GateFChatTest-classdumbmachine-1-1-gate-f-chat-test-aff704946d.md), [dumbmachine.generation.Mechanics.RecognizeRequest](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.Mechanics.reconstructMaterial](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.Mechanics.STATUS\_HYPOTHESIS](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.Mechanics.STATUS\_IMPOSSIBLE](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.Mechanics.STATUS\_NONE](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.Mechanics.STATUS\_SUPPORTED](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.Mechanics.STATUS\_VERIFIED](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md), [dumbmachine.corpus.TranscriptImporter.TranscriptImporter](dumbmachine-corpus-TranscriptImporter-classdumbmachine-1-1corpus-1-1-t-9ae1f5b7af.md)
