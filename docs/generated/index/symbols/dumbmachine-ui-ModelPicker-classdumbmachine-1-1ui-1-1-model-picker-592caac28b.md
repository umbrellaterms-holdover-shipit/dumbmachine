<!-- Ratchet generated index; do not edit. -->
# dumbmachine::ui::ModelPicker

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/ui/ModelPicker.java](../../../../src/main/java/dumbmachine/ui/ModelPicker.java) (snapshot line 10)

AnaCat-style editable model selector. Public catalog requests are explicit, never inference.

Doxygen XML: [classdumbmachine\_1\_1ui\_1\_1\_model\_picker.xml](../../doxygen/xml/classdumbmachine_1_1ui_1_1_model_picker.xml)

## Related documentation

(none found)

## SQL object mentions in current source

- [settings](../database/settings-cde0fb0dec.md) — source line 3

## Tests mentioning this source symbol

(none found)

## Members

- final ComboBox\<String\> dumbmachine.ui.ModelPicker.choices — snapshot line 11
  - Referenced by: [dumbmachine.ui.ModelPicker.ModelPicker](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md), [dumbmachine.ui.ModelPicker.select](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md), [dumbmachine.ui.ModelPicker.value](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md)
- final Button dumbmachine.ui.ModelPicker.load — snapshot line 12
  - Referenced by: [dumbmachine.ui.ModelPicker.loadCatalog](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md), [dumbmachine.ui.ModelPicker.ModelPicker](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md)
- final Label dumbmachine.ui.ModelPicker.status — snapshot line 13
  - Referenced by: [dumbmachine.ui.ModelPicker.loadCatalog](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md), [dumbmachine.ui.ModelPicker.ModelPicker](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md)
- final boolean dumbmachine.ui.ModelPicker.synthetic — snapshot line 14
  - Referenced by: [dumbmachine.ui.ModelPicker.ModelPicker](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md), [dumbmachine.ui.ModelPicker.select](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md)
- dumbmachine.ui.ModelPicker.ModelPicker(String selected, boolean synthetic) — snapshot line 15
  - References: [dumbmachine.settings.ModelCatalog.cached](dumbmachine-settings-ModelCatalog-classdumbmachine-1-1settings-1-1-mod-d3d75f471a.md), [dumbmachine.ui.ModelPicker.choices](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md), [dumbmachine.ui.ModelPicker.load](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md), [dumbmachine.ui.ModelPicker.select](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md), [dumbmachine.ui.ModelPicker.status](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md), [dumbmachine.ui.ModelPicker.synthetic](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md), [dumbmachine.ui.ModelPicker.value](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md)
  - Referenced by: [dumbmachine.ui.PerformanceView.open](dumbmachine-ui-PerformanceView-classdumbmachine-1-1ui-1-1-performance--71974106ea.md), [dumbmachine.ui.SettingsView.open](dumbmachine-ui-SettingsView-classdumbmachine-1-1ui-1-1-settings-view-48f8a68554.md)
- String dumbmachine.ui.ModelPicker.value() — snapshot line 27
  - References: [dumbmachine.ui.ModelPicker.choices](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md)
  - Referenced by: [dumbmachine.ui.ModelPicker.loadCatalog](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md), [dumbmachine.ui.ModelPicker.ModelPicker](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md)
- void dumbmachine.ui.ModelPicker.select(String model) — snapshot line 28
  - References: [dumbmachine.settings.ModelCatalog.cached](dumbmachine-settings-ModelCatalog-classdumbmachine-1-1settings-1-1-mod-d3d75f471a.md), [dumbmachine.ui.ModelPicker.choices](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md), [dumbmachine.settings.ModelSettings](dumbmachine-settings-namespacedumbmachine-1-1settings-9112efbe5d.md), [dumbmachine.ui.ModelPicker.synthetic](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md)
  - Referenced by: [dumbmachine.ui.ModelPicker.loadCatalog](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md), [dumbmachine.ui.ModelPicker.ModelPicker](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md)
- void dumbmachine.ui.ModelPicker.loadCatalog() — snapshot line 35
  - References: [dumbmachine.settings.ModelCatalog.load](dumbmachine-settings-ModelCatalog-classdumbmachine-1-1settings-1-1-mod-d3d75f471a.md), [dumbmachine.ui.ModelPicker.load](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md), [dumbmachine.ui.ModelPicker.select](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md), [dumbmachine.ui.ModelPicker.status](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md), [dumbmachine.ui.ModelPicker.value](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md)
