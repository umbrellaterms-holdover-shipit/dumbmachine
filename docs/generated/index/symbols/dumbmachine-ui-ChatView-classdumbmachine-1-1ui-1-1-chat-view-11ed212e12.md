<!-- Ratchet generated index; do not edit. -->
# dumbmachine::ui::ChatView

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/ui/ChatView.java](../../../../src/main/java/dumbmachine/ui/ChatView.java) (snapshot line 40)

Gate F2 — the REAL integrated Chat (spec §3, §5-F2): a persistent JavaFX conversation view over the SAME common completion operation and telemetry as generation/r
...\[excerpt omitted\]...
ght request, and no provider call ever occurs on the reply path. A clearly-labeled laboratory fixture remains only for demonstration.

Doxygen XML: [classdumbmachine\_1\_1ui\_1\_1\_chat\_view.xml](../../doxygen/xml/classdumbmachine_1_1ui_1_1_chat_view.xml)

## Related documentation

- [Gate G2 — corrected owner handoff (§7)](../../../GATE_G2_OWNER_HANDOFF.md)
- [Standalone completion: playable online learning and outstanding defects](../../../STANDALONE_ONLINE_LEARNING_COMPLETION.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [conversations](../database/conversations-5c0dc93918.md) — source line 43
- [productions](../database/productions-1754e706ee.md) — source line 69
- [hypotheses](../database/hypotheses-3eb74861c9.md) — source line 75
- [learners](../database/learners-dc2ae85746.md) — source line 146
- [chat\_messages](../database/chat-messages-5346bab86a.md) — source line 334

## Tests mentioning this source symbol

- [src/testfx/java/dumbmachine/GateFUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateFUiSmoke.java) — line 8

## Members

- final Mechanics.Bounds dumbmachine.ui.ChatView.BOUNDS — snapshot line 42
  - Referenced by: [dumbmachine.ui.ChatView.completeOnce](dumbmachine-ui-ChatView-classdumbmachine-1-1ui-1-1-chat-view-11ed212e12.md)
- final int dumbmachine.ui.ChatView.MAX\_SUFFIX\_TURNS — snapshot line 44
  - Keep a bounded suffix of prior complete turns so long conversations stay within Mechanics ' prefix cap.
- dumbmachine.ui.ChatView.ChatView() — snapshot line 41
- record dumbmachine.ui.ChatView.Reply(String status, String replyText, String productionName, long production, int firings, long elapsedMs, boolean truncated, String diagnostic, long version) — snapshot line 46
  - Referenced by: [dumbmachine.ui.ChatView.completeOnce](dumbmachine-ui-ChatView-classdumbmachine-1-1ui-1-1-chat-view-11ed212e12.md)
- static Reply dumbmachine.ui.ChatView.completeOnce(Connection c, long version, String prefix) — snapshot line 50
  - One local completion/recognition pass: no provider, no writes (persistence is done by the view).
  - References: [dumbmachine.ui.ChatView.BOUNDS](dumbmachine-ui-ChatView-classdumbmachine-1-1ui-1-1-chat-view-11ed212e12.md), [dumbmachine.generation.Mechanics.CompleteRequest](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.Mechanics.Mechanics](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.Mechanics.RecognizeRequest](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.Mechanics.reconstructMaterial](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.ui.ChatView.Reply](dumbmachine-ui-ChatView-classdumbmachine-1-1ui-1-1-chat-view-11ed212e12.md), [dumbmachine.generation.Mechanics.STATUS\_HYPOTHESIS](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.Mechanics.STATUS\_NONE](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.Mechanics.STATUS\_SUPPORTED](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.persistence.Sql.string](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- static VBox dumbmachine.ui.ChatView.open(Path db) — snapshot line 82
  - Referenced by: [dumbmachine.GateFUiSmoke.main2](dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md), [dumbmachine.app.DumbmachineApp.start](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md)
