<!-- Ratchet generated index; do not edit. -->
# dumbmachine::app::DumbmachineApp

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/app/DumbmachineApp.java](../../../../src/main/java/dumbmachine/app/DumbmachineApp.java) (snapshot line 25)

Doxygen XML: [classdumbmachine\_1\_1app\_1\_1\_dumbmachine\_app.xml](../../doxygen/xml/classdumbmachine_1_1app_1_1_dumbmachine_app.xml)

## Related documentation

- [Standalone completion: playable online learning and outstanding defects](../../../STANDALONE_ONLINE_LEARNING_COMPLETION.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [settings](../database/settings-cde0fb0dec.md) — source line 41
- [colors](../database/colors-5f40adcebb.md) — source line 44
- [fragments](../database/fragments-d1525eb2d2.md) — source line 44
- [productions](../database/productions-1754e706ee.md) — source line 44
- [experiments](../database/experiments-8b2df81cc3.md) — source line 44

## Tests mentioning this source symbol

(none found)

## Members

- final ExecutorService dumbmachine.app.DumbmachineApp.worker — snapshot line 26
  - Referenced by: [dumbmachine.app.DumbmachineApp.check](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md), [dumbmachine.app.DumbmachineApp.start](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md), [dumbmachine.app.DumbmachineApp.stop](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md)
- javafx.animation.Timeline dumbmachine.app.DumbmachineApp.telemetrySamples — snapshot line 31
  - Referenced by: [dumbmachine.app.DumbmachineApp.start](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md), [dumbmachine.app.DumbmachineApp.stop](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md)
- final TextArea dumbmachine.app.DumbmachineApp.diagnostics — snapshot line 32
  - Referenced by: [dumbmachine.app.DumbmachineApp.check](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md), [dumbmachine.app.DumbmachineApp.start](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md)
- final Label dumbmachine.app.DumbmachineApp.status — snapshot line 33
  - Referenced by: [dumbmachine.app.DumbmachineApp.check](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md), [dumbmachine.app.DumbmachineApp.start](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md)
- final Button dumbmachine.app.DumbmachineApp.run — snapshot line 34
  - Referenced by: [dumbmachine.app.DumbmachineApp.check](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md), [dumbmachine.app.DumbmachineApp.start](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md)
- void dumbmachine.app.DumbmachineApp.start(Stage stage) — snapshot line 36
  - References: [dumbmachine.app.DumbmachineApp.check](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md), [dumbmachine.ui.TelemetryControls.create](dumbmachine-ui-TelemetryControls-classdumbmachine-1-1ui-1-1-telemetry--462778bf79.md), [dumbmachine.app.DumbmachineApp.diagnostics](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md), [dumbmachine.telemetry.SessionTelemetry.error](dumbmachine-telemetry-SessionTelemetry-classdumbmachine-1-1telemetry-1-8e5ca0db38.md), [dumbmachine.telemetry.SessionTelemetry.event](dumbmachine-telemetry-SessionTelemetry-classdumbmachine-1-1telemetry-1-8e5ca0db38.md), [dumbmachine.ui.LibraryViews.LibraryViews](dumbmachine-ui-LibraryViews-classdumbmachine-1-1ui-1-1-library-views-ec2c6016e0.md), [dumbmachine.ui.ChatView.open](dumbmachine-ui-ChatView-classdumbmachine-1-1ui-1-1-chat-view-11ed212e12.md), [dumbmachine.ui.GenerateView.open](dumbmachine-ui-GenerateView-classdumbmachine-1-1ui-1-1-generate-view-11b063348e.md), [dumbmachine.ui.GeneratorView.open](dumbmachine-ui-GeneratorView-classdumbmachine-1-1ui-1-1-generator-view-b04a320e5e.md), [dumbmachine.ui.LearnView.open](dumbmachine-ui-LearnView-classdumbmachine-1-1ui-1-1-learn-view-eab5b755fe.md), [dumbmachine.ui.OracleView.open](dumbmachine-ui-OracleView-classdumbmachine-1-1ui-1-1-oracle-view-b0380462b5.md), [dumbmachine.ui.PerformanceView.open](dumbmachine-ui-PerformanceView-classdumbmachine-1-1ui-1-1-performance--71974106ea.md), [dumbmachine.ui.SettingsView.open](dumbmachine-ui-SettingsView-classdumbmachine-1-1ui-1-1-settings-view-48f8a68554.md), [dumbmachine.ui.SweepView.open](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md), [dumbmachine.app.DumbmachineApp.run](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md), [dumbmachine.telemetry.SessionTelemetry.start](dumbmachine-telemetry-SessionTelemetry-classdumbmachine-1-1telemetry-1-8e5ca0db38.md), [dumbmachine.app.DumbmachineApp.status](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md), [dumbmachine.app.DumbmachineApp.telemetrySamples](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md), [dumbmachine.app.DumbmachineApp.worker](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md), [dumbmachine.ui.PageShell.wrap](dumbmachine-ui-PageShell-classdumbmachine-1-1ui-1-1-page-shell-9519a12935.md)
- void dumbmachine.app.DumbmachineApp.stop() — snapshot line 162
  - References: [dumbmachine.telemetry.SessionTelemetry.stop](dumbmachine-telemetry-SessionTelemetry-classdumbmachine-1-1telemetry-1-8e5ca0db38.md), [dumbmachine.app.DumbmachineApp.telemetrySamples](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md), [dumbmachine.app.DumbmachineApp.worker](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md)
- void dumbmachine.app.DumbmachineApp.check() — snapshot line 127
  - References: [dumbmachine.app.DumbmachineApp.diagnostics](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md), [dumbmachine.telemetry.SessionTelemetry.event](dumbmachine-telemetry-SessionTelemetry-classdumbmachine-1-1telemetry-1-8e5ca0db38.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.app.DumbmachineApp.run](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md), [dumbmachine.clips.NativeSmoke.run](dumbmachine-clips-NativeSmoke-classdumbmachine-1-1clips-1-1-native-smo-fe3f7d3cfa.md), [dumbmachine.app.DumbmachineApp.status](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md), [dumbmachine.persistence.Database.verify](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.app.DumbmachineApp.worker](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md)
  - Referenced by: [dumbmachine.app.DumbmachineApp.start](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md)
