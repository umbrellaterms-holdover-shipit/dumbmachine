<!-- Ratchet generated index; do not edit. -->
# dumbmachine::GateLearnUiSmoke

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/testfx/java/dumbmachine/GateLearnUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnUiSmoke.java) (snapshot line 27)

Learn screen exercise on a REAL JavaFX toolkit (Phase 1): open the actual LearnView on a real off-screen Stage, wait for the async reload, verify the learning-con
...\[excerpt omitted\]...
the corpus row count stays byte-identical. Real glass/event-loop/layout/skins; no mocks; no provider requests; offline database only.

Doxygen XML: [classdumbmachine\_1\_1\_gate\_learn\_ui\_smoke.xml](../../doxygen/xml/classdumbmachine_1_1_gate_learn_ui_smoke.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [learners](../database/learners-dc2ae85746.md) — source line 60
- [sentences](../database/sentences-523411ab0c.md) — source line 77

## Tests mentioning this source symbol

(none found)

## Members

- static void dumbmachine.GateLearnUiSmoke.check(boolean b, String s) — snapshot line 28
  - Referenced by: [dumbmachine.GateLearnUiSmoke.buildFixture](dumbmachine-GateLearnUiSmoke-classdumbmachine-1-1-gate-learn-ui-smoke-e53c1e6b29.md), [dumbmachine.GateLearnUiSmoke.onFx](dumbmachine-GateLearnUiSmoke-classdumbmachine-1-1-gate-learn-ui-smoke-e53c1e6b29.md)
- static void dumbmachine.GateLearnUiSmoke.main2(Path dir) — snapshot line 36
  - Referenced by: [dumbmachine.GateLearnUiSmoke.main](dumbmachine-GateLearnUiSmoke-classdumbmachine-1-1-gate-learn-ui-smoke-e53c1e6b29.md)
- static long dumbmachine.GateLearnUiSmoke.buildFixture(Path db) — snapshot line 93
  - Headless fixture on core APIs: install the tiny demo grammar, import a corpus so the view has real counts, and return the training-sentence count for byte-identity checking.
  - References: [dumbmachine.GateLearnUiSmoke.check](dumbmachine-GateLearnUiSmoke-classdumbmachine-1-1-gate-learn-ui-smoke-e53c1e6b29.md), [dumbmachine.corpus.CorpusImporter.importFile](dumbmachine-corpus-CorpusImporter-classdumbmachine-1-1corpus-1-1-corpu-9c0b04e255.md), [dumbmachine.generation.DemoGrammar.install](dumbmachine-generation-DemoGrammar-classdumbmachine-1-1generation-1-1--4e36fb3685.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md)
- static\< T \> T dumbmachine.GateLearnUiSmoke.onFx(Callable\< T \> work) — snapshot line 111
  - References: [dumbmachine.GateLearnUiSmoke.check](dumbmachine-GateLearnUiSmoke-classdumbmachine-1-1-gate-learn-ui-smoke-e53c1e6b29.md)
  - Referenced by: [dumbmachine.GateLearnUiSmoke.fxBool](dumbmachine-GateLearnUiSmoke-classdumbmachine-1-1-gate-learn-ui-smoke-e53c1e6b29.md), [dumbmachine.GateLearnUiSmoke.onFxQuietly](dumbmachine-GateLearnUiSmoke-classdumbmachine-1-1-gate-learn-ui-smoke-e53c1e6b29.md)
- static void dumbmachine.GateLearnUiSmoke.onFxQuietly(Runnable work) — snapshot line 119
  - References: [dumbmachine.GateLearnUiSmoke.onFx](dumbmachine-GateLearnUiSmoke-classdumbmachine-1-1-gate-learn-ui-smoke-e53c1e6b29.md)
- static boolean dumbmachine.GateLearnUiSmoke.fxBool(Callable\< Boolean \> work) — snapshot line 122
  - References: [dumbmachine.GateLearnUiSmoke.onFx](dumbmachine-GateLearnUiSmoke-classdumbmachine-1-1-gate-learn-ui-smoke-e53c1e6b29.md)
- static boolean dumbmachine.GateLearnUiSmoke.waitUntil(Supplier\< Boolean \> cond, int timeoutSec) — snapshot line 125
- static List\< Node \> dumbmachine.GateLearnUiSmoke.nodes(Stage stage) — snapshot line 133
  - References: [dumbmachine.GateLearnUiSmoke.collect](dumbmachine-GateLearnUiSmoke-classdumbmachine-1-1-gate-learn-ui-smoke-e53c1e6b29.md)
  - Referenced by: [dumbmachine.GateLearnUiSmoke.button](dumbmachine-GateLearnUiSmoke-classdumbmachine-1-1-gate-learn-ui-smoke-e53c1e6b29.md), [dumbmachine.GateLearnUiSmoke.contextLabel](dumbmachine-GateLearnUiSmoke-classdumbmachine-1-1-gate-learn-ui-smoke-e53c1e6b29.md), [dumbmachine.GateLearnUiSmoke.learnerTable](dumbmachine-GateLearnUiSmoke-classdumbmachine-1-1-gate-learn-ui-smoke-e53c1e6b29.md)
- static void dumbmachine.GateLearnUiSmoke.collect(Node n, List\< Node \> out) — snapshot line 138
  - References: [dumbmachine.GateLearnUiSmoke.collect](dumbmachine-GateLearnUiSmoke-classdumbmachine-1-1-gate-learn-ui-smoke-e53c1e6b29.md)
  - Referenced by: [dumbmachine.GateLearnUiSmoke.collect](dumbmachine-GateLearnUiSmoke-classdumbmachine-1-1-gate-learn-ui-smoke-e53c1e6b29.md), [dumbmachine.GateLearnUiSmoke.nodes](dumbmachine-GateLearnUiSmoke-classdumbmachine-1-1-gate-learn-ui-smoke-e53c1e6b29.md)
- static TableView dumbmachine.GateLearnUiSmoke.learnerTable(Stage stage) — snapshot line 143
  - References: [dumbmachine.GateLearnUiSmoke.learnerTable](dumbmachine-GateLearnUiSmoke-classdumbmachine-1-1-gate-learn-ui-smoke-e53c1e6b29.md), [dumbmachine.GateLearnUiSmoke.nodes](dumbmachine-GateLearnUiSmoke-classdumbmachine-1-1-gate-learn-ui-smoke-e53c1e6b29.md)
  - Referenced by: [dumbmachine.GateLearnUiSmoke.learnerTable](dumbmachine-GateLearnUiSmoke-classdumbmachine-1-1-gate-learn-ui-smoke-e53c1e6b29.md)
- static Button dumbmachine.GateLearnUiSmoke.button(Stage stage, String text) — snapshot line 147
  - References: [dumbmachine.GateLearnUiSmoke.nodes](dumbmachine-GateLearnUiSmoke-classdumbmachine-1-1-gate-learn-ui-smoke-e53c1e6b29.md)
- static String dumbmachine.GateLearnUiSmoke.contextLabel(Stage stage) — snapshot line 151
  - References: [dumbmachine.GateLearnUiSmoke.nodes](dumbmachine-GateLearnUiSmoke-classdumbmachine-1-1-gate-learn-ui-smoke-e53c1e6b29.md)
- static boolean dumbmachine.GateLearnUiSmoke.clickConfirm(String textContains) — snapshot line 158
  - Find the modal confirmation dialog (a DialogPane window) whose header or content contains the expected text and fire its OK button. Runs on the FX thread inside the dialog's nested event loop.
- static void dumbmachine.GateLearnUiSmoke.deleteBestEffort(Path dir) — snapshot line 173
  - Windows keeps WAL handles briefly after the last close; deleting is best-effort here.
  - Referenced by: [dumbmachine.GateLearnUiSmoke.main](dumbmachine-GateLearnUiSmoke-classdumbmachine-1-1-gate-learn-ui-smoke-e53c1e6b29.md)
- static void dumbmachine.GateLearnUiSmoke.main(String\[\] args) — snapshot line 30
  - References: [dumbmachine.GateLearnUiSmoke.deleteBestEffort](dumbmachine-GateLearnUiSmoke-classdumbmachine-1-1-gate-learn-ui-smoke-e53c1e6b29.md), [dumbmachine.GateLearnUiSmoke.main2](dumbmachine-GateLearnUiSmoke-classdumbmachine-1-1-gate-learn-ui-smoke-e53c1e6b29.md)
