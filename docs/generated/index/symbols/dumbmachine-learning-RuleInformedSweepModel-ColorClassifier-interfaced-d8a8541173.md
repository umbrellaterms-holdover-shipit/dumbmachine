<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning::RuleInformedSweepModel::ColorClassifier

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/learning/RuleInformedSweepModel.java](../../../../src/main/java/dumbmachine/learning/RuleInformedSweepModel.java) (snapshot line 22)

Lazy classifier: the derived color set of a fragment under the active head. Implemented against PredictionCache by the sweep (cached per fragment, rules\_hash-keyed).

Doxygen XML: [interfacedumbmachine\_1\_1learning\_1\_1\_rule\_informed\_sweep\_model\_1\_1\_color\_classifier.xml](../../doxygen/xml/interfacedumbmachine_1_1learning_1_1_rule_informed_sweep_model_1_1_color_classifier.xml)

## Related documentation

- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)
- [Scale-Safe Prediction Model (RuleInformedSweepModel)](../../../ratchet/knowledge/03-sweep-model.md)

## SQL object mentions in current source

- [fragments](../database/fragments-d1525eb2d2.md) — source line 31
- [colors](../database/colors-5f40adcebb.md) — source line 44
- [queries](../database/queries-07193df400.md) — source line 44
- [observations](../database/observations-bfc5a6b45b.md) — source line 50
- [dm\_v2\_observations](../database/dm-v2-observations-73ed7ba95f.md) — source line 53
- [dm\_v2\_predictions](../database/dm-v2-predictions-989c72db61.md) — source line 171

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/ActiveSweepScaleTest.java](../../../../src/test/java/dumbmachine/ActiveSweepScaleTest.java) — line 59
- [src/test/java/dumbmachine/ActiveSweepTest.java](../../../../src/test/java/dumbmachine/ActiveSweepTest.java) — line 61
- [src/test/java/dumbmachine/CorpusBootstrapTest.java](../../../../src/test/java/dumbmachine/CorpusBootstrapTest.java) — line 56
- [src/test/java/dumbmachine/RealCorpusScaleAcceptanceTest.java](../../../../src/test/java/dumbmachine/RealCorpusScaleAcceptanceTest.java) — line 153

## Members

- Set\< Long \> dumbmachine.learning.RuleInformedSweepModel.ColorClassifier.colorsOf(long fragmentId) — snapshot line 23
  - Referenced by: [dumbmachine.learning.RuleInformedSweepModel.derivedColors](dumbmachine-learning-RuleInformedSweepModel-classdumbmachine-1-1learni-fba4aecc7b.md)
