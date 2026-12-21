<!-- Ratchet generated index; do not edit. -->
# dumbmachine::GateFUiSmoke

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/testfx/java/dumbmachine/GateFUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateFUiSmoke.java) (snapshot line 26)

Gate F2 UX exercise on a REAL JavaFX toolkit: the actual ChatView in a real off-screen Stage. The normal workflow requires no fixture install — the user pins a se
...\[excerpt omitted\]...
i-turn transcript is reconstructed from the durable conversation. Real glass/event-loop/layout/skins; no mocks; no provider requests.

Doxygen XML: [classdumbmachine\_1\_1\_gate\_f\_ui\_smoke.xml](../../doxygen/xml/classdumbmachine_1_1_gate_f_ui_smoke.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [conversations](../database/conversations-5c0dc93918.md) — source line 79
- [chat\_feedback](../database/chat-feedback-c761f26eb6.md) — source line 103

## Tests mentioning this source symbol

(none found)

## Members

- final String dumbmachine.GateFUiSmoke.FOLLOW — snapshot line 27
  - Referenced by: [dumbmachine.GateFUiSmoke.main2](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
- static void dumbmachine.GateFUiSmoke.check(boolean b, String s) — snapshot line 28
  - Referenced by: [dumbmachine.GateFUiSmoke.buildFixture](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.GateFUiSmoke.main2](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.GateFUiSmoke.onFx](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
- static void dumbmachine.GateFUiSmoke.main2(Path dir) — snapshot line 36
  - References: [dumbmachine.GateFUiSmoke.buildFixture](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.GateFUiSmoke.button](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.GateFUiSmoke.check](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.GateFUiSmoke.checkbox](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.generation.ChatStore.conversations](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.generation.ChatStore.feedbackEvidence](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.GateFUiSmoke.feedbackStatus](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.GateFUiSmoke.FOLLOW](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.GateFUiSmoke.fxBool](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.GateFUiSmoke.input](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.generation.ChatStore.messages](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.GateFUiSmoke.onFx](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.GateFUiSmoke.onFxQuietly](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.ui.ChatView.open](dumbmachine-ui-ChatView-classdumbmachine-1-1ui-1-1-chat-view-11ed212e12.md), [dumbmachine.GateFUiSmoke.pinField](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.GateFUiSmoke.status](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.generation.Mechanics.STATUS\_NONE](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.GateFUiSmoke.transcript](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.generation.ChatStore.transcriptMaterial](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.GateFUiSmoke.waitUntil](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
  - Referenced by: [dumbmachine.GateFUiSmoke.main](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
- static long dumbmachine.GateFUiSmoke.buildFixture(Path dir, Path db) — snapshot line 115
  - Headless fixture on core APIs: import a tiny conversation corpus and install the labeled chat fixture grammar; return its sealed version id (used only as a pinned demo version here).
  - References: [dumbmachine.GateFUiSmoke.check](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.corpus.TranscriptImporter.importFile](dumbmachine-corpus-TranscriptImporter-classdumbmachine-1-1corpus-1-1-t-9ae1f5b7af.md), [dumbmachine.generation.ChatFixture.install](dumbmachine-generation-ChatFixture-classdumbmachine-1-1generation-1-1--64e73ec0d0.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md)
  - Referenced by: [dumbmachine.GateFUiSmoke.main2](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
- static\< T \> T dumbmachine.GateFUiSmoke.onFx(Callable\< T \> work) — snapshot line 127
  - References: [dumbmachine.GateFUiSmoke.check](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
  - Referenced by: [dumbmachine.GateFUiSmoke.fxBool](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.GateFUiSmoke.main2](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.GateFUiSmoke.onFxQuietly](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
- static void dumbmachine.GateFUiSmoke.onFxQuietly(Runnable work) — snapshot line 135
  - References: [dumbmachine.GateFUiSmoke.onFx](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
  - Referenced by: [dumbmachine.GateFUiSmoke.main2](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
- static boolean dumbmachine.GateFUiSmoke.fxBool(Callable\< Boolean \> work) — snapshot line 138
  - References: [dumbmachine.GateFUiSmoke.onFx](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
  - Referenced by: [dumbmachine.GateFUiSmoke.main2](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
- static boolean dumbmachine.GateFUiSmoke.waitUntil(Supplier\< Boolean \> cond, int timeoutSec) — snapshot line 141
  - Referenced by: [dumbmachine.GateFUiSmoke.main2](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
- static List\< Node \> dumbmachine.GateFUiSmoke.nodes(Stage stage) — snapshot line 149
  - References: [dumbmachine.GateFUiSmoke.collect](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
  - Referenced by: [dumbmachine.GateFUiSmoke.button](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.GateFUiSmoke.checkbox](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.GateFUiSmoke.feedbackStatus](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.GateFUiSmoke.input](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.GateFUiSmoke.pinField](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.GateFUiSmoke.status](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.GateFUiSmoke.transcript](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
- static void dumbmachine.GateFUiSmoke.collect(Node n, List\< Node \> out) — snapshot line 154
  - References: [dumbmachine.GateFUiSmoke.collect](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
  - Referenced by: [dumbmachine.GateFUiSmoke.collect](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.GateFUiSmoke.nodes](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
- static TextField dumbmachine.GateFUiSmoke.pinField(Stage stage) — snapshot line 158
  - References: [dumbmachine.GateFUiSmoke.nodes](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
  - Referenced by: [dumbmachine.GateFUiSmoke.main2](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
- static CheckBox dumbmachine.GateFUiSmoke.checkbox(Stage stage, String text) — snapshot line 162
  - References: [dumbmachine.GateFUiSmoke.nodes](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
  - Referenced by: [dumbmachine.GateFUiSmoke.main2](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
- static TextArea dumbmachine.GateFUiSmoke.input(Stage stage) — snapshot line 166
  - References: [dumbmachine.GateFUiSmoke.nodes](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
  - Referenced by: [dumbmachine.GateFUiSmoke.main2](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
- static TextArea dumbmachine.GateFUiSmoke.transcript(Stage stage) — snapshot line 170
  - References: [dumbmachine.GateFUiSmoke.nodes](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
  - Referenced by: [dumbmachine.GateFUiSmoke.main2](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
- static Button dumbmachine.GateFUiSmoke.button(Stage stage, String text) — snapshot line 174
  - References: [dumbmachine.GateFUiSmoke.nodes](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
  - Referenced by: [dumbmachine.GateFUiSmoke.main2](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
- static String dumbmachine.GateFUiSmoke.status(Stage stage) — snapshot line 178
  - References: [dumbmachine.GateFUiSmoke.nodes](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
  - Referenced by: [dumbmachine.GateFUiSmoke.main2](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
- static String dumbmachine.GateFUiSmoke.feedbackStatus(Stage stage) — snapshot line 182
  - References: [dumbmachine.GateFUiSmoke.nodes](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
  - Referenced by: [dumbmachine.GateFUiSmoke.main2](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
- static void dumbmachine.GateFUiSmoke.deleteBestEffort(Path dir) — snapshot line 188
  - Windows keeps WAL handles briefly after the last close; deleting is best-effort here.
  - Referenced by: [dumbmachine.GateFUiSmoke.main](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
- static void dumbmachine.GateFUiSmoke.main(String\[\] args) — snapshot line 30
  - References: [dumbmachine.GateFUiSmoke.deleteBestEffort](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.GateFUiSmoke.main2](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md)
