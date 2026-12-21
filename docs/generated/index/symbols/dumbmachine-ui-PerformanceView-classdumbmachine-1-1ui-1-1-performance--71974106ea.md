<!-- Ratchet generated index; do not edit. -->
# dumbmachine::ui::PerformanceView

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/ui/PerformanceView.java](../../../../src/main/java/dumbmachine/ui/PerformanceView.java) (snapshot line 20)

Doxygen XML: [classdumbmachine\_1\_1ui\_1\_1\_performance\_view.xml](../../doxygen/xml/classdumbmachine_1_1ui_1_1_performance_view.xml)

## Related documentation

(none found)

## SQL object mentions in current source

- [settings](../database/settings-cde0fb0dec.md) — source line 3
- [experiments](../database/experiments-8b2df81cc3.md) — source line 32
- [tokens](../database/tokens-c51e455b41.md) — source line 34
- [fragments](../database/fragments-d1525eb2d2.md) — source line 50
- [derivations](../database/derivations-4008117351.md) — source line 121
- [sentences](../database/sentences-523411ab0c.md) — source line 131

## Tests mentioning this source symbol

(none found)

## Members

- dumbmachine.ui.PerformanceView.PerformanceView() — snapshot line 21
- static VBox dumbmachine.ui.PerformanceView.open(Executor worker, Path db) — snapshot line 23
  - References: [dumbmachine.ui.PerformanceView.column](dumbmachine-ui-PerformanceView-classdumbmachine-1-1ui-1-1-performance--71974106ea.md), [dumbmachine.evaluation.Benchmark.Measurement](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.ui.ModelPicker.ModelPicker](dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md), [dumbmachine.ui.PerformanceView.Work\< T \>.run](dumbmachine-ui-PerformanceView-Work-interfacedumbmachine-1-1ui-1-1-per-a14d8ccf8c.md)
  - Referenced by: [dumbmachine.app.DumbmachineApp.start](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md)
- static void dumbmachine.ui.PerformanceView.column(TableView\< Benchmark.Measurement \> table, String title, Function\< Benchmark.Measurement, String \> format) — snapshot line 150
  - References: [dumbmachine.evaluation.Benchmark.Measurement](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md)
  - Referenced by: [dumbmachine.ui.PerformanceView.open](dumbmachine-ui-PerformanceView-classdumbmachine-1-1ui-1-1-performance--71974106ea.md)
- static String dumbmachine.ui.PerformanceView.decimal(Double x) — snapshot line 154
- static String dumbmachine.ui.PerformanceView.percent(Double x) — snapshot line 155
