<!-- Ratchet generated index; do not edit. -->
# dumbmachine::corpus::Transcripts

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/corpus/Transcripts.java](../../../../src/main/java/dumbmachine/corpus/Transcripts.java) (snapshot line 12)

Stable reversible transcript serialization (spec §3.1): ordered contributions with literal participant boundary material, escaping collisions so exact message tex
...\[excerpt omitted\]...
al U+0001 inside a message is doubled, so a single boundary marker can never be forged by message text. restore is the exact inverse.

Doxygen XML: [classdumbmachine\_1\_1corpus\_1\_1\_transcripts.xml](../../doxygen/xml/classdumbmachine_1_1corpus_1_1_transcripts.xml)

## Related documentation

- [Gate G2 — corrected owner handoff (§7)](../../../GATE_G2_OWNER_HANDOFF.md)
- [Gate G — owner independent testing (historical handoff)](../../../GATE_G_OWNER_TESTING.md)
- [Standalone completion: playable online learning and outstanding defects](../../../STANDALONE_ONLINE_LEARNING_COMPLETION.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

(none found)

## Tests mentioning this source symbol

- [src/test-retired/java/dumbmachine/GateDLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateDLearningTest.java) — line 132

## Members

- final char dumbmachine.corpus.Transcripts.ESC — snapshot line 13
  - Referenced by: [dumbmachine.corpus.Transcripts.escape](dumbmachine-corpus-Transcripts-classdumbmachine-1-1corpus-1-1-transcri-1d1ed7e232.md), [dumbmachine.corpus.Transcripts.restore](dumbmachine-corpus-Transcripts-classdumbmachine-1-1corpus-1-1-transcri-1d1ed7e232.md)
- final String dumbmachine.corpus.Transcripts.USER\_BOUNDARY — snapshot line 14
  - Referenced by: [dumbmachine.corpus.Transcripts.boundary](dumbmachine-corpus-Transcripts-classdumbmachine-1-1corpus-1-1-transcri-1d1ed7e232.md)
- final String dumbmachine.corpus.Transcripts.ASSISTANT\_BOUNDARY — snapshot line 15
  - Referenced by: [dumbmachine.corpus.Transcripts.boundary](dumbmachine-corpus-Transcripts-classdumbmachine-1-1corpus-1-1-transcri-1d1ed7e232.md)
- final String dumbmachine.corpus.Transcripts.END\_BOUNDARY — snapshot line 16
  - Referenced by: [dumbmachine.corpus.Transcripts.serialize](dumbmachine-corpus-Transcripts-classdumbmachine-1-1corpus-1-1-transcri-1d1ed7e232.md), [dumbmachine.corpus.Transcripts.serializeTurns](dumbmachine-corpus-Transcripts-classdumbmachine-1-1corpus-1-1-transcri-1d1ed7e232.md)
- record dumbmachine.corpus.Transcripts.Turn(String role, String text) — snapshot line 17
  - Referenced by: [dumbmachine.corpus.Transcripts.restore](dumbmachine-corpus-Transcripts-classdumbmachine-1-1corpus-1-1-transcri-1d1ed7e232.md)
- dumbmachine.corpus.Transcripts.Transcripts() — snapshot line 18
- static String dumbmachine.corpus.Transcripts.boundary(String role) — snapshot line 21
  - One contribution boundary in the role of the message ('user' -\> USER\_BOUNDARY, 'assistant' -\> ASSISTANT\_BOUNDARY).
  - References: [dumbmachine.corpus.Transcripts.ASSISTANT\_BOUNDARY](dumbmachine-corpus-Transcripts-classdumbmachine-1-1corpus-1-1-transcri-1d1ed7e232.md), [dumbmachine.corpus.Transcripts.USER\_BOUNDARY](dumbmachine-corpus-Transcripts-classdumbmachine-1-1corpus-1-1-transcri-1d1ed7e232.md)
  - Referenced by: [dumbmachine.corpus.Transcripts.serialize](dumbmachine-corpus-Transcripts-classdumbmachine-1-1corpus-1-1-transcri-1d1ed7e232.md), [dumbmachine.corpus.Transcripts.serializeTurns](dumbmachine-corpus-Transcripts-classdumbmachine-1-1corpus-1-1-transcri-1d1ed7e232.md)
- static String dumbmachine.corpus.Transcripts.serialize(List\< ConversationArchive.Message \> messages) — snapshot line 29
  - Serializable exact ordered material: boundary + escaped text per contribution, then the end marker.
  - References: [dumbmachine.corpus.Transcripts.boundary](dumbmachine-corpus-Transcripts-classdumbmachine-1-1corpus-1-1-transcri-1d1ed7e232.md), [dumbmachine.corpus.Transcripts.END\_BOUNDARY](dumbmachine-corpus-Transcripts-classdumbmachine-1-1corpus-1-1-transcri-1d1ed7e232.md), [dumbmachine.corpus.Transcripts.escape](dumbmachine-corpus-Transcripts-classdumbmachine-1-1corpus-1-1-transcri-1d1ed7e232.md)
- static String dumbmachine.corpus.Transcripts.serializeTurns(List\< Turn \> turns) — snapshot line 38
  - Serialize synthesized turns (used by Chat fixture builders).
  - References: [dumbmachine.corpus.Transcripts.boundary](dumbmachine-corpus-Transcripts-classdumbmachine-1-1corpus-1-1-transcri-1d1ed7e232.md), [dumbmachine.corpus.Transcripts.END\_BOUNDARY](dumbmachine-corpus-Transcripts-classdumbmachine-1-1corpus-1-1-transcri-1d1ed7e232.md), [dumbmachine.corpus.Transcripts.escape](dumbmachine-corpus-Transcripts-classdumbmachine-1-1corpus-1-1-transcri-1d1ed7e232.md)
- static List\< Turn \> dumbmachine.corpus.Transcripts.restore(String serialized) — snapshot line 45
  - Exact inverse of serialize ; malformed input is rejected, never guessed.
  - References: [dumbmachine.corpus.Transcripts.ESC](dumbmachine-corpus-Transcripts-classdumbmachine-1-1corpus-1-1-transcri-1d1ed7e232.md), [dumbmachine.corpus.Transcripts.Turn](dumbmachine-corpus-Transcripts-classdumbmachine-1-1corpus-1-1-transcri-1d1ed7e232.md), [dumbmachine.corpus.Transcripts.unescape](dumbmachine-corpus-Transcripts-classdumbmachine-1-1corpus-1-1-transcri-1d1ed7e232.md)
- static String dumbmachine.corpus.Transcripts.escape(String s) — snapshot line 75
  - References: [dumbmachine.corpus.Transcripts.ESC](dumbmachine-corpus-Transcripts-classdumbmachine-1-1corpus-1-1-transcri-1d1ed7e232.md)
  - Referenced by: [dumbmachine.corpus.Transcripts.serialize](dumbmachine-corpus-Transcripts-classdumbmachine-1-1corpus-1-1-transcri-1d1ed7e232.md), [dumbmachine.corpus.Transcripts.serializeTurns](dumbmachine-corpus-Transcripts-classdumbmachine-1-1corpus-1-1-transcri-1d1ed7e232.md)
- static String dumbmachine.corpus.Transcripts.unescape(String s) — snapshot line 87
  - Referenced by: [dumbmachine.corpus.Transcripts.restore](dumbmachine-corpus-Transcripts-classdumbmachine-1-1corpus-1-1-transcri-1d1ed7e232.md)
