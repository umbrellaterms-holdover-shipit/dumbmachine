<!-- Ratchet generated index; do not edit. -->
# dumbmachine::GateSweepUiSmoke

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/testfx/java/dumbmachine/GateSweepUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateSweepUiSmoke.java) (snapshot line 30)

INTEGRATION\_COMPLETION §3.6 acceptance on a REAL JavaFX toolkit: open the actual SweepView on an off-screen Stage, inject scripted providers ONLY at the external 
...\[excerpt omitted\]...
ew sealed head. Real glass/event-loop/layout/skins; no mocks of the coordinator; no provider call, no payment; offline database only.

Doxygen XML: [classdumbmachine\_1\_1\_gate\_sweep\_ui\_smoke.xml](../../doxygen/xml/classdumbmachine_1_1_gate_sweep_ui_smoke.xml)

## Related documentation

- [Standalone learning: operational and correctness repair — 2026-12-19](../../../STANDALONE_COMPLETION.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [learners](../database/learners-dc2ae85746.md) — source line 89
- [dm\_v2\_rule\_task\_authors](../database/dm-v2-rule-task-authors-991886fb38.md) — source line 90
- [version\_productions](../database/version-productions-dc40c785fe.md) — source line 91
- [productions](../database/productions-1754e706ee.md) — source line 91

## Tests mentioning this source symbol

(none found)

## Members

- final Set\<String\> dumbmachine.GateSweepUiSmoke.animals — snapshot line 32
- static void dumbmachine.GateSweepUiSmoke.check(boolean b, String s) — snapshot line 31
  - Referenced by: [dumbmachine.GateSweepUiSmoke.onFx](dumbmachine-GateSweepUiSmoke-classdumbmachine-1-1-gate-sweep-ui-smoke-48613c2f8d.md)
- static void dumbmachine.GateSweepUiSmoke.main2(Path dir) — snapshot line 40
  - Referenced by: [dumbmachine.GateSweepUiSmoke.main](dumbmachine-GateSweepUiSmoke-classdumbmachine-1-1-gate-sweep-ui-smoke-48613c2f8d.md)
- static long dumbmachine.GateSweepUiSmoke.buildFixture(Path db) — snapshot line 107
  - Ordinary imported TRAIN corpus + a real learner on the demo grammar head (the loop must fork strictly from here; no hand-seeded rules, no installed grammar added by this fixture).
  - References: [dumbmachine.corpus.CorpusImporter.importFile](dumbmachine-corpus-CorpusImporter-classdumbmachine-1-1corpus-1-1-corpu-9c0b04e255.md), [dumbmachine.generation.DemoGrammar.install](dumbmachine-generation-DemoGrammar-classdumbmachine-1-1generation-1-1--4e36fb3685.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md)
- static\< T \> T dumbmachine.GateSweepUiSmoke.onFx(Callable\< T \> work) — snapshot line 125
  - References: [dumbmachine.GateSweepUiSmoke.check](dumbmachine-GateSweepUiSmoke-classdumbmachine-1-1-gate-sweep-ui-smoke-48613c2f8d.md)
  - Referenced by: [dumbmachine.GateSweepUiSmoke.fxBool](dumbmachine-GateSweepUiSmoke-classdumbmachine-1-1-gate-sweep-ui-smoke-48613c2f8d.md), [dumbmachine.GateSweepUiSmoke.onFxQuietly](dumbmachine-GateSweepUiSmoke-classdumbmachine-1-1-gate-sweep-ui-smoke-48613c2f8d.md)
- static void dumbmachine.GateSweepUiSmoke.onFxQuietly(Runnable work) — snapshot line 133
  - References: [dumbmachine.GateSweepUiSmoke.onFx](dumbmachine-GateSweepUiSmoke-classdumbmachine-1-1-gate-sweep-ui-smoke-48613c2f8d.md)
- static boolean dumbmachine.GateSweepUiSmoke.fxBool(Callable\< Boolean \> work) — snapshot line 136
  - References: [dumbmachine.GateSweepUiSmoke.onFx](dumbmachine-GateSweepUiSmoke-classdumbmachine-1-1-gate-sweep-ui-smoke-48613c2f8d.md)
- static boolean dumbmachine.GateSweepUiSmoke.waitUntil(Supplier\< Boolean \> cond, int timeoutSec) — snapshot line 139
- static List\< Node \> dumbmachine.GateSweepUiSmoke.nodes(Stage stage) — snapshot line 147
  - References: [dumbmachine.GateSweepUiSmoke.collect](dumbmachine-GateSweepUiSmoke-classdumbmachine-1-1-gate-sweep-ui-smoke-48613c2f8d.md)
  - Referenced by: [dumbmachine.GateSweepUiSmoke.button](dumbmachine-GateSweepUiSmoke-classdumbmachine-1-1-gate-sweep-ui-smoke-48613c2f8d.md), [dumbmachine.GateSweepUiSmoke.cycleReport](dumbmachine-GateSweepUiSmoke-classdumbmachine-1-1-gate-sweep-ui-smoke-48613c2f8d.md), [dumbmachine.GateSweepUiSmoke.spinners](dumbmachine-GateSweepUiSmoke-classdumbmachine-1-1-gate-sweep-ui-smoke-48613c2f8d.md), [dumbmachine.GateSweepUiSmoke.status](dumbmachine-GateSweepUiSmoke-classdumbmachine-1-1-gate-sweep-ui-smoke-48613c2f8d.md)
- static void dumbmachine.GateSweepUiSmoke.collect(Node n, List\< Node \> out) — snapshot line 152
  - References: [dumbmachine.GateSweepUiSmoke.collect](dumbmachine-GateSweepUiSmoke-classdumbmachine-1-1-gate-sweep-ui-smoke-48613c2f8d.md)
  - Referenced by: [dumbmachine.GateSweepUiSmoke.collect](dumbmachine-GateSweepUiSmoke-classdumbmachine-1-1-gate-sweep-ui-smoke-48613c2f8d.md), [dumbmachine.GateSweepUiSmoke.nodes](dumbmachine-GateSweepUiSmoke-classdumbmachine-1-1-gate-sweep-ui-smoke-48613c2f8d.md)
- static List\< Spinner \> dumbmachine.GateSweepUiSmoke.spinners(Stage stage) — snapshot line 157
  - References: [dumbmachine.GateSweepUiSmoke.nodes](dumbmachine-GateSweepUiSmoke-classdumbmachine-1-1-gate-sweep-ui-smoke-48613c2f8d.md), [dumbmachine.GateSweepUiSmoke.spinners](dumbmachine-GateSweepUiSmoke-classdumbmachine-1-1-gate-sweep-ui-smoke-48613c2f8d.md)
  - Referenced by: [dumbmachine.GateSweepUiSmoke.spinners](dumbmachine-GateSweepUiSmoke-classdumbmachine-1-1-gate-sweep-ui-smoke-48613c2f8d.md)
- static Button dumbmachine.GateSweepUiSmoke.button(Stage stage, String text) — snapshot line 162
  - References: [dumbmachine.GateSweepUiSmoke.nodes](dumbmachine-GateSweepUiSmoke-classdumbmachine-1-1-gate-sweep-ui-smoke-48613c2f8d.md)
- static String dumbmachine.GateSweepUiSmoke.status(Stage stage) — snapshot line 166
  - References: [dumbmachine.GateSweepUiSmoke.nodes](dumbmachine-GateSweepUiSmoke-classdumbmachine-1-1-gate-sweep-ui-smoke-48613c2f8d.md)
- static String dumbmachine.GateSweepUiSmoke.cycleReport(Stage stage) — snapshot line 170
  - References: [dumbmachine.GateSweepUiSmoke.nodes](dumbmachine-GateSweepUiSmoke-classdumbmachine-1-1-gate-sweep-ui-smoke-48613c2f8d.md)
- static void dumbmachine.GateSweepUiSmoke.deleteBestEffort(Path dir) — snapshot line 176
  - Windows keeps WAL handles briefly after the last close; deleting is best-effort here.
  - Referenced by: [dumbmachine.GateSweepUiSmoke.main](dumbmachine-GateSweepUiSmoke-classdumbmachine-1-1-gate-sweep-ui-smoke-48613c2f8d.md)
- static void dumbmachine.GateSweepUiSmoke.main(String\[\] args) — snapshot line 34
  - References: [dumbmachine.GateSweepUiSmoke.deleteBestEffort](dumbmachine-GateSweepUiSmoke-classdumbmachine-1-1-gate-sweep-ui-smoke-48613c2f8d.md), [dumbmachine.GateSweepUiSmoke.main2](dumbmachine-GateSweepUiSmoke-classdumbmachine-1-1-gate-sweep-ui-smoke-48613c2f8d.md)
