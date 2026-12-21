<!-- Ratchet generated index; do not edit. -->
# dumbmachine::ui::GenerateView

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/ui/GenerateView.java](../../../../src/main/java/dumbmachine/ui/GenerateView.java) (snapshot line 34)

Simple Generate screen in the primary navigation: pick a learner (follow-latest head version), choose how many sentences, press Generate, and read the machine's o
...\[excerpt omitted\]...
istinct sentences, the shortfall is reported honestly — no canned text is ever substituted. The advanced Generator view is unchanged.

Doxygen XML: [classdumbmachine\_1\_1ui\_1\_1\_generate\_view.xml](../../doxygen/xml/classdumbmachine_1_1ui_1_1_generate_view.xml)

## Related documentation

- [DumbMachine — restore bidirectional learning with executable colors](../../../BIDIRECTIONAL_RULE_LEARNING.md)
- [Implementation status](../../../STATUS.md)
- [Responsive JavaFX UI Assertions and Thresholds](../../../ratchet/knowledge/04-responsive-ui.md)

## SQL object mentions in current source

- [sentences](../database/sentences-523411ab0c.md) — source line 27
- [learners](../database/learners-dc2ae85746.md) — source line 60

## Tests mentioning this source symbol

- [src/testfx/java/dumbmachine/GateGenerateUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateGenerateUiSmoke.java) — line 7
- [src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java) — line 12

## Members

- final int dumbmachine.ui.GenerateView.MAX\_COUNT — snapshot line 36
  - Referenced by: [dumbmachine.ui.GenerateView.open](dumbmachine-ui-GenerateView-classdumbmachine-1-1ui-1-1-generate-view-11b063348e.md)
- dumbmachine.ui.GenerateView.GenerateView() — snapshot line 35
- static VBox dumbmachine.ui.GenerateView.open(Executor executor, Path db) — snapshot line 38
  - References: [dumbmachine.telemetry.SessionTelemetry.event](dumbmachine-telemetry-SessionTelemetry-classdumbmachine-1-1telemetry-1-8e5ca0db38.md), [dumbmachine.generation.Prose.layout](dumbmachine-generation-Prose-classdumbmachine-1-1generation-1-1-prose-53d2a28f63.md), [dumbmachine.ui.GenerateView.MAX\_COUNT](dumbmachine-ui-GenerateView-classdumbmachine-1-1ui-1-1-generate-view-11b063348e.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.generation.SentenceGenerator.Request](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md), [dumbmachine.generation.SentenceGenerator.Result](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md), [dumbmachine.generation.SentenceGenerator.SentenceGenerator](dumbmachine-generation-SentenceGenerator-classdumbmachine-1-1generatio-c13c106f7c.md)
  - Referenced by: [dumbmachine.GateResponsiveUiSmoke.main](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md), [dumbmachine.app.DumbmachineApp.start](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md)
