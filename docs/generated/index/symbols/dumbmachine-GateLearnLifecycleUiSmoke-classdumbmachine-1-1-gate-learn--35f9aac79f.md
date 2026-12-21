<!-- Ratchet generated index; do not edit. -->
# dumbmachine::GateLearnLifecycleUiSmoke

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java) (snapshot line 30)

STANDALONE P1 regression on a REAL JavaFX toolkit — the Learn control lifecycle and operational safety gates. Exercises the actual primary LearnView controls: Sta
...\[excerpt omitted\]...
d run is left behind. Scripted providers ONLY at the external inference boundary; real coordinator, real controls, no paid inference.

Doxygen XML: [classdumbmachine\_1\_1\_gate\_learn\_lifecycle\_ui\_smoke.xml](../../doxygen/xml/classdumbmachine_1_1_gate_learn_lifecycle_ui_smoke.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [learners](../database/learners-dc2ae85746.md) — source line 117
- [session\_budget](../database/session-budget-a4b7c4ea61.md) — source line 149

## Tests mentioning this source symbol

(none found)

## Members

- final Set\<String\> dumbmachine.GateLearnLifecycleUiSmoke.animals — snapshot line 55
- static void dumbmachine.GateLearnLifecycleUiSmoke.check(boolean b, String s) — snapshot line 31
  - Referenced by: [dumbmachine.GateLearnLifecycleUiSmoke.fireStartAndConfirm](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md), [dumbmachine.GateLearnLifecycleUiSmoke.onFx](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md)
- static boolean dumbmachine.GateLearnLifecycleUiSmoke.anyDialogShowing() — snapshot line 33
  - Any modal confirmation (DialogPane stage) currently showing?
  - Referenced by: [dumbmachine.GateLearnLifecycleUiSmoke.fireStartAndConfirm](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md)
- static void dumbmachine.GateLearnLifecycleUiSmoke.fireStartAndConfirm(AtomicReference\< Stage \> stageRef, String buttonText, boolean expectRenewal) — snapshot line 43
  - Fire Start and answer the deliberate budget-renewal confirmation when the spinner differs from the persisted limit (operator behavior: confirm the dialog). When e
...\[excerpt omitted\]...
ay the wait continues until no dialog has been visible for ~3 s, so the post-fire assertions observe a started run, not a modal pump.
  - References: [dumbmachine.GateLearnLifecycleUiSmoke.anyDialogShowing](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md), [dumbmachine.GateLearnLifecycleUiSmoke.button](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md), [dumbmachine.GateLearnLifecycleUiSmoke.check](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md), [dumbmachine.Ui.confirmRenewalIfShowing](dumbmachine-Ui-classdumbmachine-1-1-ui-ee2b8a53f3.md), [dumbmachine.GateLearnLifecycleUiSmoke.fxBool](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md)
- static void dumbmachine.GateLearnLifecycleUiSmoke.main2(Path dir) — snapshot line 63
  - Referenced by: [dumbmachine.GateLearnLifecycleUiSmoke.main](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md)
- static long dumbmachine.GateLearnLifecycleUiSmoke.buildFixture(Path db) — snapshot line 266
  - References: [dumbmachine.corpus.CorpusImporter.importFile](dumbmachine-corpus-CorpusImporter-classdumbmachine-1-1corpus-1-1-corpu-9c0b04e255.md), [dumbmachine.generation.DemoGrammar.install](dumbmachine-generation-DemoGrammar-classdumbmachine-1-1generation-1-1--4e36fb3685.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md)
- static void dumbmachine.GateLearnLifecycleUiSmoke.close(AtomicReference\< Stage \> stage) — snapshot line 283
  - References: [dumbmachine.GateLearnLifecycleUiSmoke.onFxQuietly](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md)
- static\< T \> T dumbmachine.GateLearnLifecycleUiSmoke.onFx(Callable\< T \> work) — snapshot line 287
  - References: [dumbmachine.GateLearnLifecycleUiSmoke.check](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md)
  - Referenced by: [dumbmachine.GateLearnLifecycleUiSmoke.fxBool](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md), [dumbmachine.GateLearnLifecycleUiSmoke.onFxQuietly](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md)
- static void dumbmachine.GateLearnLifecycleUiSmoke.onFxQuietly(Runnable work) — snapshot line 295
  - References: [dumbmachine.GateLearnLifecycleUiSmoke.onFx](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md)
  - Referenced by: [dumbmachine.GateLearnLifecycleUiSmoke.close](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md)
- static boolean dumbmachine.GateLearnLifecycleUiSmoke.fxBool(Callable\< Boolean \> work) — snapshot line 296
  - References: [dumbmachine.GateLearnLifecycleUiSmoke.onFx](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md)
  - Referenced by: [dumbmachine.GateLearnLifecycleUiSmoke.fireStartAndConfirm](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md)
- static boolean dumbmachine.GateLearnLifecycleUiSmoke.waitUntil(Supplier\< Boolean \> cond, int timeoutSec) — snapshot line 297
- static List\< Node \> dumbmachine.GateLearnLifecycleUiSmoke.nodes(Stage stage) — snapshot line 302
  - References: [dumbmachine.GateLearnLifecycleUiSmoke.collect](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md)
  - Referenced by: [dumbmachine.GateLearnLifecycleUiSmoke.button](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md), [dumbmachine.GateLearnLifecycleUiSmoke.hasButton](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md), [dumbmachine.GateLearnLifecycleUiSmoke.spinners](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md), [dumbmachine.GateLearnLifecycleUiSmoke.status](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md), [dumbmachine.GateLearnLifecycleUiSmoke.sweepStatus](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md)
- static void dumbmachine.GateLearnLifecycleUiSmoke.collect(Node n, List\< Node \> out) — snapshot line 303
  - References: [dumbmachine.GateLearnLifecycleUiSmoke.collect](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md)
  - Referenced by: [dumbmachine.GateLearnLifecycleUiSmoke.collect](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md), [dumbmachine.GateLearnLifecycleUiSmoke.nodes](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md)
- static boolean dumbmachine.GateLearnLifecycleUiSmoke.hasButton(Stage stage, String text) — snapshot line 304
  - References: [dumbmachine.GateLearnLifecycleUiSmoke.nodes](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md)
- static Button dumbmachine.GateLearnLifecycleUiSmoke.button(Stage stage, String text) — snapshot line 305
  - References: [dumbmachine.GateLearnLifecycleUiSmoke.nodes](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md)
  - Referenced by: [dumbmachine.GateLearnLifecycleUiSmoke.fireStartAndConfirm](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md)
- static List\< Spinner \> dumbmachine.GateLearnLifecycleUiSmoke.spinners(Stage stage) — snapshot line 310
  - References: [dumbmachine.GateLearnLifecycleUiSmoke.nodes](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md), [dumbmachine.GateLearnLifecycleUiSmoke.spinners](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md)
  - Referenced by: [dumbmachine.GateLearnLifecycleUiSmoke.spinners](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md)
- static String dumbmachine.GateLearnLifecycleUiSmoke.status(Stage stage) — snapshot line 315
  - References: [dumbmachine.GateLearnLifecycleUiSmoke.nodes](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md)
- static String dumbmachine.GateLearnLifecycleUiSmoke.sweepStatus(Stage stage) — snapshot line 319
  - References: [dumbmachine.GateLearnLifecycleUiSmoke.nodes](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md)
- static void dumbmachine.GateLearnLifecycleUiSmoke.deleteBestEffort(Path dir) — snapshot line 324
  - Referenced by: [dumbmachine.GateLearnLifecycleUiSmoke.main](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md)
- static void dumbmachine.GateLearnLifecycleUiSmoke.main(String\[\] args) — snapshot line 57
  - References: [dumbmachine.GateLearnLifecycleUiSmoke.deleteBestEffort](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md), [dumbmachine.GateLearnLifecycleUiSmoke.main2](dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md)
