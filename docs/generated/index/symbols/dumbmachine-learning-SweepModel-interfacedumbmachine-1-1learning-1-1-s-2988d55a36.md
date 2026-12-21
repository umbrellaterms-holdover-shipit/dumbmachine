<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning::SweepModel

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/learning/SweepModel.java](../../../../src/main/java/dumbmachine/learning/SweepModel.java) (snapshot line 13)

Prediction model consumed by the bidirectional active-sweep (plan Section 4.1). For a candidate (query q, fragment f) it produces a predicted probability of VALID
...\[excerpt omitted\]...
color and every fragment the classifier derives it for. A pair with zero color-reach is never bought on individual uncertainty alone.

Doxygen XML: [interfacedumbmachine\_1\_1learning\_1\_1\_sweep\_model.xml](../../doxygen/xml/interfacedumbmachine_1_1learning_1_1_sweep_model.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)
- [Scale-Safe Prediction Model (RuleInformedSweepModel)](../../../ratchet/knowledge/03-sweep-model.md)

## SQL object mentions in current source

(none found)

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/ActiveSweepTest.java](../../../../src/test/java/dumbmachine/ActiveSweepTest.java) — line 117

## Members

- Prediction dumbmachine.learning.SweepModel.predict(String contextKey, long fragmentId, long queryId) — snapshot line 14
  - References: [dumbmachine.learning.SweepModel.Prediction](dumbmachine-learning-SweepModel-interfacedumbmachine-1-1learning-1-1-s-2988d55a36.md)
  - Referenced by: [dumbmachine.learning.ActiveSweep.activeCandidates](dumbmachine-learning-ActiveSweep-classdumbmachine-1-1learning-1-1-acti-8b4395de16.md)
- default void dumbmachine.learning.SweepModel.observationsSettled() — snapshot line 20
  - Called by the sweep AFTER new observation rows are durably settled, so models maintaining cross-population aggregates can refresh from the delta ONCE per settleme
...\[excerpt omitted\]...
\_ACCEPTANCE P0: no hidden all-population work in the per-predict path). Default no-op for stateless models. Same-thread as selection.
  - Referenced by: [dumbmachine.learning.ActiveSweep.run](dumbmachine-learning-ActiveSweep-classdumbmachine-1-1learning-1-1-acti-8b4395de16.md), [dumbmachine.learning.ActiveSweep.settleNext](dumbmachine-learning-ActiveSweep-classdumbmachine-1-1learning-1-1-acti-8b4395de16.md)
- record dumbmachine.learning.SweepModel.Prediction(double probability, double score, boolean ruleInformed) — snapshot line 24
  - Predicted probability (0..1) plus the acquisition score used for greedy selection. ruleInformed is true when the prediction leaned on a rule-derived color.
  - References: [dumbmachine.learning.SweepModel.Prediction](dumbmachine-learning-SweepModel-interfacedumbmachine-1-1learning-1-1-s-2988d55a36.md)
  - Referenced by: [dumbmachine.learning.RuleInformedSweepModel.predict](dumbmachine-learning-RuleInformedSweepModel-classdumbmachine-1-1learni-fba4aecc7b.md), [dumbmachine.learning.SweepModel.predict](dumbmachine-learning-SweepModel-interfacedumbmachine-1-1learning-1-1-s-2988d55a36.md), [dumbmachine.learning.SweepModel.Prediction](dumbmachine-learning-SweepModel-interfacedumbmachine-1-1learning-1-1-s-2988d55a36.md), [dumbmachine.ActiveSweepTest.sweepClassify](dumbmachine-ActiveSweepTest-classdumbmachine-1-1-active-sweep-test-ded3bb6a3c.md)
