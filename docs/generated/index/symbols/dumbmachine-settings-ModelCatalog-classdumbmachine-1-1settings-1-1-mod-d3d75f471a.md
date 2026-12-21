<!-- Ratchet generated index; do not edit. -->
# dumbmachine::settings::ModelCatalog

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/settings/ModelCatalog.java](../../../../src/main/java/dumbmachine/settings/ModelCatalog.java) (snapshot line 11)

Doxygen XML: [classdumbmachine\_1\_1settings\_1\_1\_model\_catalog.xml](../../doxygen/xml/classdumbmachine_1_1settings_1_1_model_catalog.xml)

## Related documentation

(none found)

## SQL object mentions in current source

- [settings](../database/settings-cde0fb0dec.md) — source line 1

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/ModelSettingsTest.java](../../../../src/test/java/dumbmachine/ModelSettingsTest.java) — line 29

## Members

- final int dumbmachine.settings.ModelCatalog.MAX\_BYTES — snapshot line 12
  - Referenced by: [dumbmachine.settings.ModelCatalog.load](dumbmachine-settings-ModelCatalog-classdumbmachine-1-1settings-1-1-mod-d3d75f471a.md)
- volatile List\<String\> dumbmachine.settings.ModelCatalog.catalog — snapshot line 13
  - Referenced by: [dumbmachine.settings.ModelCatalog.cached](dumbmachine-settings-ModelCatalog-classdumbmachine-1-1settings-1-1-mod-d3d75f471a.md), [dumbmachine.settings.ModelCatalog.load](dumbmachine-settings-ModelCatalog-classdumbmachine-1-1settings-1-1-mod-d3d75f471a.md)
- dumbmachine.settings.ModelCatalog.ModelCatalog() — snapshot line 14
- static List\< String \> dumbmachine.settings.ModelCatalog.cached() — snapshot line 15
  - References: [dumbmachine.settings.ModelCatalog.catalog](dumbmachine-settings-ModelCatalog-classdumbmachine-1-1settings-1-1-mod-d3d75f471a.md)
  - Referenced by: [dumbmachine.ui.ModelPicker.ModelPicker](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md), [dumbmachine.ui.ModelPicker.select](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md)
- static List\< String \> dumbmachine.settings.ModelCatalog.parse(String json) — snapshot line 16
  - References: [dumbmachine.settings.ModelSettings](dumbmachine-settings-namespacedumbmachine-1-1settings-9112efbe5d.md), [dumbmachine.oracle.Json.object](dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md), [dumbmachine.oracle.Json.parse](dumbmachine-oracle-Json-classdumbmachine-1-1oracle-1-1-json-814c68e2dd.md)
  - Referenced by: [dumbmachine.settings.ModelCatalog.load](dumbmachine-settings-ModelCatalog-classdumbmachine-1-1settings-1-1-mod-d3d75f471a.md), [dumbmachine.ModelSettingsTest.main](dumbmachine-ModelSettingsTest-classdumbmachine-1-1-model-settings-test-8f999270b2.md)
- static synchronized List\< String \> dumbmachine.settings.ModelCatalog.load() — snapshot line 25
  - References: [dumbmachine.settings.ModelCatalog.catalog](dumbmachine-settings-ModelCatalog-classdumbmachine-1-1settings-1-1-mod-d3d75f471a.md), [dumbmachine.settings.ModelCatalog.MAX\_BYTES](dumbmachine-settings-ModelCatalog-classdumbmachine-1-1settings-1-1-mod-d3d75f471a.md), [dumbmachine.settings.ModelCatalog.parse](dumbmachine-settings-ModelCatalog-classdumbmachine-1-1settings-1-1-mod-d3d75f471a.md)
  - Referenced by: [dumbmachine.ui.ModelPicker.loadCatalog](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md)
