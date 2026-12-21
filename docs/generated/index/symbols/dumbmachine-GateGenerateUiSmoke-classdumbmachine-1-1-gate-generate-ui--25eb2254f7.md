<!-- Ratchet generated index; do not edit. -->
# dumbmachine::GateGenerateUiSmoke

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/testfx/java/dumbmachine/GateGenerateUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateGenerateUiSmoke.java) (snapshot line 25)

Generate screen exercise on a REAL JavaFX toolkit: the actual GenerateView in a real off-screen Stage. Opens with a real (demo) grammar and a real learner, reques
...\[excerpt omitted\]...
raph-formatted prose in the selectable text area. Real glass/event-loop/layout/skins; no mocks; no provider requests; no canned text.

Doxygen XML: [classdumbmachine\_1\_1\_gate\_generate\_ui\_smoke.xml](../../doxygen/xml/classdumbmachine_1_1_gate_generate_ui_smoke.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [sentences](../database/sentences-523411ab0c.md) — source line 23
- [colors](../database/colors-5f40adcebb.md) — source line 111

## Tests mentioning this source symbol

(none found)

## Members

- static void dumbmachine.GateGenerateUiSmoke.check(boolean b, String s) — snapshot line 26
  - Referenced by: [dumbmachine.GateGenerateUiSmoke.buildFixture](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md), [dumbmachine.GateGenerateUiSmoke.onFx](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md)
- static void dumbmachine.GateGenerateUiSmoke.main2(Path dir) — snapshot line 34
  - Referenced by: [dumbmachine.GateGenerateUiSmoke.main](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md)
- static long dumbmachine.GateGenerateUiSmoke.buildFixture(Path db) — snapshot line 108
  - Headless fixture on core APIs: install the tiny demo grammar and fork a sentence grammar with learned terminal punctuation onto the smoke learner's head, so the sentence path ( GenerateView ) produces genuine complete sentence compositions ending in a period.
  - References: [dumbmachine.GateGenerateUiSmoke.check](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md), [dumbmachine.production.GrammarStore.colorBy](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md), [dumbmachine.generation.DemoGrammar.install](dumbmachine-generation-DemoGrammar-classdumbmachine-1-1generation-1-1--4e36fb3685.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.production.GrammarStore.Rule](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md)
- static\< T \> T dumbmachine.GateGenerateUiSmoke.onFx(Callable\< T \> work) — snapshot line 128
  - References: [dumbmachine.GateGenerateUiSmoke.check](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md)
  - Referenced by: [dumbmachine.GateGenerateUiSmoke.fxBool](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md), [dumbmachine.GateGenerateUiSmoke.onFxQuietly](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md)
- static void dumbmachine.GateGenerateUiSmoke.onFxQuietly(Runnable work) — snapshot line 136
  - References: [dumbmachine.GateGenerateUiSmoke.onFx](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md)
- static boolean dumbmachine.GateGenerateUiSmoke.fxBool(Callable\< Boolean \> work) — snapshot line 139
  - References: [dumbmachine.GateGenerateUiSmoke.onFx](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md)
- static boolean dumbmachine.GateGenerateUiSmoke.waitUntil(Supplier\< Boolean \> cond, int timeoutSec) — snapshot line 142
- static List\< Node \> dumbmachine.GateGenerateUiSmoke.nodes(Stage stage) — snapshot line 150
  - References: [dumbmachine.GateGenerateUiSmoke.collect](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md)
  - Referenced by: [dumbmachine.GateGenerateUiSmoke.button](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md), [dumbmachine.GateGenerateUiSmoke.countSpinner](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md), [dumbmachine.GateGenerateUiSmoke.learnerBox](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md), [dumbmachine.GateGenerateUiSmoke.output](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md), [dumbmachine.GateGenerateUiSmoke.status](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md)
- static void dumbmachine.GateGenerateUiSmoke.collect(Node n, List\< Node \> out) — snapshot line 155
  - References: [dumbmachine.GateGenerateUiSmoke.collect](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md)
  - Referenced by: [dumbmachine.GateGenerateUiSmoke.collect](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md), [dumbmachine.GateGenerateUiSmoke.nodes](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md)
- static ComboBox\< String \> dumbmachine.GateGenerateUiSmoke.learnerBox(Stage stage) — snapshot line 159
  - References: [dumbmachine.GateGenerateUiSmoke.nodes](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md)
- static Spinner\< Integer \> dumbmachine.GateGenerateUiSmoke.countSpinner(Stage stage) — snapshot line 164
  - References: [dumbmachine.GateGenerateUiSmoke.countSpinner](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md), [dumbmachine.GateGenerateUiSmoke.nodes](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md)
  - Referenced by: [dumbmachine.GateGenerateUiSmoke.countSpinner](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md)
- static TextArea dumbmachine.GateGenerateUiSmoke.output(Stage stage) — snapshot line 168
  - References: [dumbmachine.GateGenerateUiSmoke.nodes](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md)
- static Button dumbmachine.GateGenerateUiSmoke.button(Stage stage, String text) — snapshot line 172
  - References: [dumbmachine.GateGenerateUiSmoke.nodes](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md)
- static String dumbmachine.GateGenerateUiSmoke.status(Stage stage) — snapshot line 176
  - References: [dumbmachine.GateGenerateUiSmoke.nodes](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md)
- static void dumbmachine.GateGenerateUiSmoke.deleteBestEffort(Path dir) — snapshot line 182
  - Windows keeps WAL handles briefly after the last close; deleting is best-effort here.
  - Referenced by: [dumbmachine.GateGenerateUiSmoke.main](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md)
- static void dumbmachine.GateGenerateUiSmoke.main(String\[\] args) — snapshot line 28
  - References: [dumbmachine.GateGenerateUiSmoke.deleteBestEffort](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md), [dumbmachine.GateGenerateUiSmoke.main2](dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md)
