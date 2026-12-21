<!-- Ratchet generated index; do not edit. -->
# dumbmachine::GateLearnContinuousUiSmoke

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java) (snapshot line 29)

STANDALONE P1 acceptance on a REAL JavaFX toolkit: open the actual primary LearnView on an off-screen Stage, inject scripted providers ONLY at the external infere
...\[excerpt omitted\]...
achine COMPOSE. Real glass/event-loop/layout/skins; no mocks of the coordinator; no provider call, no payment; offline database only.

Doxygen XML: [classdumbmachine\_1\_1\_gate\_learn\_continuous\_ui\_smoke.xml](../../doxygen/xml/classdumbmachine_1_1_gate_learn_continuous_ui_smoke.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [learners](../database/learners-dc2ae85746.md) — source line 107
- [dm\_v2\_rule\_task\_authors](../database/dm-v2-rule-task-authors-991886fb38.md) — source line 108
- [version\_productions](../database/version-productions-dc40c785fe.md) — source line 109
- [productions](../database/productions-1754e706ee.md) — source line 109

## Tests mentioning this source symbol

(none found)

## Members

- final Set\<String\> dumbmachine.GateLearnContinuousUiSmoke.animals — snapshot line 38
- static void dumbmachine.GateLearnContinuousUiSmoke.check(boolean b, String s) — snapshot line 30
  - Referenced by: [dumbmachine.GateLearnContinuousUiSmoke.onFx](dumbmachine-GateLearnContinuousUiSmoke-classdumbmachine-1-1-gate-learn-d0f8db73b8.md)
- static boolean dumbmachine.GateLearnContinuousUiSmoke.dialogShowing() — snapshot line 32
  - Any modal confirmation still open? (renewal dialog health check)
- static void dumbmachine.GateLearnContinuousUiSmoke.main2(Path dir) — snapshot line 46
  - Referenced by: [dumbmachine.GateLearnContinuousUiSmoke.main](dumbmachine-GateLearnContinuousUiSmoke-classdumbmachine-1-1-gate-learn-d0f8db73b8.md)
- static long dumbmachine.GateLearnContinuousUiSmoke.buildFixture(Path db) — snapshot line 123
  - References: [dumbmachine.corpus.CorpusImporter.importFile](dumbmachine-corpus-CorpusImporter-classdumbmachine-1-1corpus-1-1-corpu-9c0b04e255.md), [dumbmachine.generation.DemoGrammar.install](dumbmachine-generation-DemoGrammar-classdumbmachine-1-1generation-1-1--4e36fb3685.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md)
- static\< T \> T dumbmachine.GateLearnContinuousUiSmoke.onFx(Callable\< T \> work) — snapshot line 140
  - References: [dumbmachine.GateLearnContinuousUiSmoke.check](dumbmachine-GateLearnContinuousUiSmoke-classdumbmachine-1-1-gate-learn-d0f8db73b8.md)
  - Referenced by: [dumbmachine.GateLearnContinuousUiSmoke.fxBool](dumbmachine-GateLearnContinuousUiSmoke-classdumbmachine-1-1-gate-learn-d0f8db73b8.md), [dumbmachine.GateLearnContinuousUiSmoke.onFxQuietly](dumbmachine-GateLearnContinuousUiSmoke-classdumbmachine-1-1-gate-learn-d0f8db73b8.md)
- static void dumbmachine.GateLearnContinuousUiSmoke.onFxQuietly(Runnable work) — snapshot line 148
  - References: [dumbmachine.GateLearnContinuousUiSmoke.onFx](dumbmachine-GateLearnContinuousUiSmoke-classdumbmachine-1-1-gate-learn-d0f8db73b8.md)
- static boolean dumbmachine.GateLearnContinuousUiSmoke.fxBool(Callable\< Boolean \> work) — snapshot line 149
  - References: [dumbmachine.GateLearnContinuousUiSmoke.onFx](dumbmachine-GateLearnContinuousUiSmoke-classdumbmachine-1-1-gate-learn-d0f8db73b8.md)
- static boolean dumbmachine.GateLearnContinuousUiSmoke.waitUntil(Supplier\< Boolean \> cond, int timeoutSec) — snapshot line 150
- static List\< Node \> dumbmachine.GateLearnContinuousUiSmoke.nodes(Stage stage) — snapshot line 155
  - References: [dumbmachine.GateLearnContinuousUiSmoke.collect](dumbmachine-GateLearnContinuousUiSmoke-classdumbmachine-1-1-gate-learn-d0f8db73b8.md)
  - Referenced by: [dumbmachine.GateLearnContinuousUiSmoke.button](dumbmachine-GateLearnContinuousUiSmoke-classdumbmachine-1-1-gate-learn-d0f8db73b8.md), [dumbmachine.GateLearnContinuousUiSmoke.hasButton](dumbmachine-GateLearnContinuousUiSmoke-classdumbmachine-1-1-gate-learn-d0f8db73b8.md), [dumbmachine.GateLearnContinuousUiSmoke.labels](dumbmachine-GateLearnContinuousUiSmoke-classdumbmachine-1-1-gate-learn-d0f8db73b8.md), [dumbmachine.GateLearnContinuousUiSmoke.spinners](dumbmachine-GateLearnContinuousUiSmoke-classdumbmachine-1-1-gate-learn-d0f8db73b8.md), [dumbmachine.GateLearnContinuousUiSmoke.status](dumbmachine-GateLearnContinuousUiSmoke-classdumbmachine-1-1-gate-learn-d0f8db73b8.md)
- static void dumbmachine.GateLearnContinuousUiSmoke.collect(Node n, List\< Node \> out) — snapshot line 156
  - References: [dumbmachine.GateLearnContinuousUiSmoke.collect](dumbmachine-GateLearnContinuousUiSmoke-classdumbmachine-1-1-gate-learn-d0f8db73b8.md)
  - Referenced by: [dumbmachine.GateLearnContinuousUiSmoke.collect](dumbmachine-GateLearnContinuousUiSmoke-classdumbmachine-1-1-gate-learn-d0f8db73b8.md), [dumbmachine.GateLearnContinuousUiSmoke.nodes](dumbmachine-GateLearnContinuousUiSmoke-classdumbmachine-1-1-gate-learn-d0f8db73b8.md)
- static boolean dumbmachine.GateLearnContinuousUiSmoke.hasButton(Stage stage, String text) — snapshot line 157
  - References: [dumbmachine.GateLearnContinuousUiSmoke.nodes](dumbmachine-GateLearnContinuousUiSmoke-classdumbmachine-1-1-gate-learn-d0f8db73b8.md)
- static Button dumbmachine.GateLearnContinuousUiSmoke.button(Stage stage, String text) — snapshot line 158
  - References: [dumbmachine.GateLearnContinuousUiSmoke.nodes](dumbmachine-GateLearnContinuousUiSmoke-classdumbmachine-1-1-gate-learn-d0f8db73b8.md)
- static List\< Spinner \> dumbmachine.GateLearnContinuousUiSmoke.spinners(Stage stage) — snapshot line 163
  - References: [dumbmachine.GateLearnContinuousUiSmoke.nodes](dumbmachine-GateLearnContinuousUiSmoke-classdumbmachine-1-1-gate-learn-d0f8db73b8.md), [dumbmachine.GateLearnContinuousUiSmoke.spinners](dumbmachine-GateLearnContinuousUiSmoke-classdumbmachine-1-1-gate-learn-d0f8db73b8.md)
  - Referenced by: [dumbmachine.GateLearnContinuousUiSmoke.spinners](dumbmachine-GateLearnContinuousUiSmoke-classdumbmachine-1-1-gate-learn-d0f8db73b8.md)
- static String dumbmachine.GateLearnContinuousUiSmoke.status(Stage stage) — snapshot line 168
  - References: [dumbmachine.GateLearnContinuousUiSmoke.nodes](dumbmachine-GateLearnContinuousUiSmoke-classdumbmachine-1-1-gate-learn-d0f8db73b8.md)
- static String dumbmachine.GateLearnContinuousUiSmoke.labels(Stage stage) — snapshot line 173
  - All label texts — failure diagnostics (the informative status may not contain "cycles=").
  - References: [dumbmachine.GateLearnContinuousUiSmoke.nodes](dumbmachine-GateLearnContinuousUiSmoke-classdumbmachine-1-1-gate-learn-d0f8db73b8.md)
- static void dumbmachine.GateLearnContinuousUiSmoke.deleteBestEffort(Path dir) — snapshot line 179
  - Referenced by: [dumbmachine.GateLearnContinuousUiSmoke.main](dumbmachine-GateLearnContinuousUiSmoke-classdumbmachine-1-1-gate-learn-d0f8db73b8.md)
- static void dumbmachine.GateLearnContinuousUiSmoke.main(String\[\] args) — snapshot line 40
  - References: [dumbmachine.GateLearnContinuousUiSmoke.deleteBestEffort](dumbmachine-GateLearnContinuousUiSmoke-classdumbmachine-1-1-gate-learn-d0f8db73b8.md), [dumbmachine.GateLearnContinuousUiSmoke.main2](dumbmachine-GateLearnContinuousUiSmoke-classdumbmachine-1-1-gate-learn-d0f8db73b8.md)
