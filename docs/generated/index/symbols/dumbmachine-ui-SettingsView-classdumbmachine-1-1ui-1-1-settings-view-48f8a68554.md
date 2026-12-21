<!-- Ratchet generated index; do not edit. -->
# dumbmachine::ui::SettingsView

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/ui/SettingsView.java](../../../../src/main/java/dumbmachine/ui/SettingsView.java) (snapshot line 9)

Doxygen XML: [classdumbmachine\_1\_1ui\_1\_1\_settings\_view.xml](../../doxygen/xml/classdumbmachine_1_1ui_1_1_settings_view.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [settings](../database/settings-cde0fb0dec.md) — source line 3
- [tokens](../database/tokens-c51e455b41.md) — source line 29
- [experiments](../database/experiments-8b2df81cc3.md) — source line 37
- [quarantine\_history](../database/quarantine-history-ab1812063d.md) — source line 65

## Tests mentioning this source symbol

(none found)

## Members

- dumbmachine.ui.SettingsView.SettingsView() — snapshot line 10
- static VBox dumbmachine.ui.SettingsView.open() — snapshot line 12
  - Plain settings form; the secondary invalidation control needs a database path.
  - References: [dumbmachine.ui.SettingsView.open](dumbmachine-ui-SettingsView-classdumbmachine-1-1ui-1-1-settings-view-48f8a68554.md)
  - Referenced by: [dumbmachine.ui.SettingsView.open](dumbmachine-ui-SettingsView-classdumbmachine-1-1ui-1-1-settings-view-48f8a68554.md), [dumbmachine.app.DumbmachineApp.start](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md)
- static VBox dumbmachine.ui.SettingsView.open(Path db, Executor worker) — snapshot line 16
  - Settings form plus the secondary "Invalidate learning / Start fresh" control (Learn is primary).
  - References: [dumbmachine.ui.ModelPicker.ModelPicker](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md)
