<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning::MembershipSource

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/learning/MembershipSource.java](../../../../src/main/java/dumbmachine/learning/MembershipSource.java) (snapshot line 6)

Basis of a membership/probability answer (reference representation/membership.py ). UNKNOWN is a first-class source: absent evidence is never a label. Predictions derived from executable rules are INFERRED and are experimentation candidates, never evidence.

Doxygen XML: [enumdumbmachine\_1\_1learning\_1\_1\_membership\_source.xml](../../doxygen/xml/enumdumbmachine_1_1learning_1_1_membership_source.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

(none found)

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/ClassificationTest.java](../../../../src/test/java/dumbmachine/ClassificationTest.java) — line 6

## Members

- dumbmachine.learning.MembershipSource.OBSERVED — snapshot line 8
  - Direct oracle judgment of the exact pair.
- dumbmachine.learning.MembershipSource.PROVENANCE — snapshot line 10
  - Evidence derived from exact source material (the origin's own material at the hole).
- dumbmachine.learning.MembershipSource.INFERRED — snapshot line 12
  - Rule-derived prediction; never evidence, never an expected label.
  - Referenced by: [dumbmachine.learning.PredictionCache.statusOf](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md)
- dumbmachine.learning.MembershipSource.UNKNOWN — snapshot line 14
  - No evidence and no prediction for the pair.
  - Referenced by: [dumbmachine.ClassificationTest.main](dumbmachine-ClassificationTest-classdumbmachine-1-1-classification-tes-ad50751929.md), [dumbmachine.learning.PredictionCache.statusOf](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md)
