<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning::RuleInformedSweepModel

## Symbols

- [dumbmachine::learning::RuleInformedSweepModel::ColorClassifier](../symbols/dumbmachine-learning-RuleInformedSweepModel-ColorClassifier-interfaced-d8a8541173.md) (interface, 1 members) — [src/main/java/dumbmachine/learning/RuleInformedSweepModel.java](../../../../src/main/java/dumbmachine/learning/RuleInformedSweepModel.java)
  - Lazy classifier: the derived color set of a fragment under the active head. Implemented against PredictionCache by the sweep (cached per fragment, rules\_hash-keyed).
  - Members: colorsOf
- [dumbmachine::learning::RuleInformedSweepModel::UncheckedSQL](../symbols/dumbmachine-learning-RuleInformedSweepModel-UncheckedSQL-classdumbmach-9336edb931.md) (class, 1 members) — [src/main/java/dumbmachine/learning/RuleInformedSweepModel.java](../../../../src/main/java/dumbmachine/learning/RuleInformedSweepModel.java)
  - Members: UncheckedSQL

## Related documentation

- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)
- [Scale-Safe Prediction Model (RuleInformedSweepModel)](../../../ratchet/knowledge/03-sweep-model.md)

## SQL object mentions

- [colors](../database/colors-5f40adcebb.md)
- [dm\_v2\_observations](../database/dm-v2-observations-73ed7ba95f.md)
- [dm\_v2\_predictions](../database/dm-v2-predictions-989c72db61.md)
- [fragments](../database/fragments-d1525eb2d2.md)
- [observations](../database/observations-bfc5a6b45b.md)
- [queries](../database/queries-07193df400.md)

## Tests mentioning source symbols

- [src/test/java/dumbmachine/ActiveSweepScaleTest.java](../../../../src/test/java/dumbmachine/ActiveSweepScaleTest.java)
- [src/test/java/dumbmachine/ActiveSweepTest.java](../../../../src/test/java/dumbmachine/ActiveSweepTest.java)
- [src/test/java/dumbmachine/CorpusBootstrapTest.java](../../../../src/test/java/dumbmachine/CorpusBootstrapTest.java)
- [src/test/java/dumbmachine/RealCorpusScaleAcceptanceTest.java](../../../../src/test/java/dumbmachine/RealCorpusScaleAcceptanceTest.java)
