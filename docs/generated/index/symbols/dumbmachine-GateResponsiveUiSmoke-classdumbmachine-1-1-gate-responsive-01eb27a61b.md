<!-- Ratchet generated index; do not edit. -->
# dumbmachine::GateResponsiveUiSmoke

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java) (snapshot line 40)

REAL\_CORPUS\_ACCEPTANCE P4 verification: the real JavaFX Learn and Generate screens rendered at the owner-relevant window sizes (1024x768, 1366x768, 1920x1080). As
...\[excerpt omitted\]...
ontrol stays sticky (visible) even with the page scrolled to the bottom. Screenshots are written to out/ui-shots/ as render evidence.

Doxygen XML: [classdumbmachine\_1\_1\_gate\_responsive\_ui\_smoke.xml](../../doxygen/xml/classdumbmachine_1_1_gate_responsive_ui_smoke.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)
- [Responsive UI Smoke Test Documentation](../../../ratchet/RESPONSIVE_UI_SMOKE.md)
- [REAL\_CORPUS\_ACCEPTANCE P1: Responsive UI Verification at Additional Viewport Sizes/DPI](../../../ratchet/gaps/04-responsive-ui-additional-sizes.md)
- [Stale / Contradictory Claims from Historical Notes vs Current Code](../../../ratchet/gaps/05-historical-claims-vs-code.md)
- [Responsive JavaFX UI Assertions and Thresholds](../../../ratchet/knowledge/04-responsive-ui.md)

## SQL object mentions in current source

(none found)

## Tests mentioning this source symbol

(none found)

## Members

- final int \[\] dumbmachine.GateResponsiveUiSmoke.WIDTHS — snapshot line 42
  - Referenced by: [dumbmachine.GateResponsiveUiSmoke.main](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md)
- final int \[\] dumbmachine.GateResponsiveUiSmoke.HEIGHTS — snapshot line 43
  - Referenced by: [dumbmachine.GateResponsiveUiSmoke.main](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md)
- static void dumbmachine.GateResponsiveUiSmoke.check(boolean b, String s) — snapshot line 41
  - Referenced by: [dumbmachine.GateResponsiveUiSmoke.main](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md), [dumbmachine.GateResponsiveUiSmoke.onFx](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md)
- static void dumbmachine.GateResponsiveUiSmoke.buildFixture(Path db) — snapshot line 122
  - References: [dumbmachine.corpus.CorpusImporter.CorpusImporter](dumbmachine-corpus-CorpusImporter-classdumbmachine-1-1corpus-1-1-corpu-9c0b04e255.md), [dumbmachine.generation.DemoGrammar.install](dumbmachine-generation-DemoGrammar-classdumbmachine-1-1generation-1-1--4e36fb3685.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md)
  - Referenced by: [dumbmachine.GateResponsiveUiSmoke.main](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md)
- static ScrollPane dumbmachine.GateResponsiveUiSmoke.findShell(Parent root) — snapshot line 136
  - The fit-to-width ScrollPane of a page shell ( LearnView nests it in a BorderPane center).
  - References: [dumbmachine.GateResponsiveUiSmoke.findShell](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md)
  - Referenced by: [dumbmachine.GateResponsiveUiSmoke.findShell](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md), [dumbmachine.GateResponsiveUiSmoke.findShell](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md), [dumbmachine.GateResponsiveUiSmoke.main](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md)
- static ScrollPane dumbmachine.GateResponsiveUiSmoke.findShell(Node n) — snapshot line 144
  - References: [dumbmachine.GateResponsiveUiSmoke.findShell](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md)
- static Button dumbmachine.GateResponsiveUiSmoke.button(Parent root, String text) — snapshot line 148
  - References: [dumbmachine.GateResponsiveUiSmoke.button](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md)
  - Referenced by: [dumbmachine.GateResponsiveUiSmoke.button](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md), [dumbmachine.GateResponsiveUiSmoke.main](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md)
- static void dumbmachine.GateResponsiveUiSmoke.snap(Scene scene, Path out) — snapshot line 155
  - Referenced by: [dumbmachine.GateResponsiveUiSmoke.main](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md)
- static\< T \> T dumbmachine.GateResponsiveUiSmoke.onFx(Callable\< T \> work) — snapshot line 161
  - References: [dumbmachine.GateResponsiveUiSmoke.check](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md)
  - Referenced by: [dumbmachine.GateResponsiveUiSmoke.main](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md)
- static void dumbmachine.GateResponsiveUiSmoke.deleteBestEffort(Path dir) — snapshot line 169
- static void dumbmachine.GateResponsiveUiSmoke.main(String\[\] args) — snapshot line 45
  - References: [dumbmachine.GateResponsiveUiSmoke.buildFixture](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md), [dumbmachine.GateResponsiveUiSmoke.button](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md), [dumbmachine.GateResponsiveUiSmoke.check](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md), [dumbmachine.ui.LearnView.clearScriptedProviders](dumbmachine-ui-LearnView-classdumbmachine-1-1ui-1-1-learn-view-eab5b755fe.md), [dumbmachine.GateResponsiveUiSmoke.findShell](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md), [dumbmachine.GateResponsiveUiSmoke.HEIGHTS](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md), [dumbmachine.ui.LearnView.injectScriptedProviders](dumbmachine-ui-LearnView-classdumbmachine-1-1ui-1-1-learn-view-eab5b755fe.md), [dumbmachine.GateResponsiveUiSmoke.onFx](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md), [dumbmachine.ui.GenerateView.open](dumbmachine-ui-GenerateView-classdumbmachine-1-1ui-1-1-generate-view-11b063348e.md), [dumbmachine.ui.LearnView.open](dumbmachine-ui-LearnView-classdumbmachine-1-1ui-1-1-learn-view-eab5b755fe.md), [dumbmachine.GateResponsiveUiSmoke.snap](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md), [dumbmachine.GateResponsiveUiSmoke.WIDTHS](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md)
