<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning::Information

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/learning/Information.java](../../../../src/main/java/dumbmachine/learning/Information.java) (snapshot line 6)

Information-theoretic utilities ported at equation parity from the reference V2 learner ( learning/information.py and learning/game.py ). No massaging: these functions reproduce the reference numbers exactly on the same inputs.

Doxygen XML: [classdumbmachine\_1\_1learning\_1\_1\_information.xml](../../doxygen/xml/classdumbmachine_1_1learning_1_1_information.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)
- [Scale-Safe Prediction Model (RuleInformedSweepModel)](../../../ratchet/knowledge/03-sweep-model.md)

## SQL object mentions in current source

(none found)

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/QuerySubstrateTest.java](../../../../src/test/java/dumbmachine/QuerySubstrateTest.java) — line 126

## Members

- dumbmachine.learning.Information.Information() — snapshot line 7
- static double dumbmachine.learning.Information.entropy(double... probabilities) — snapshot line 10
  - Shannon entropy in bits, ignoring zero-mass outcomes.
  - Referenced by: [dumbmachine.learning.Information.expectedBinaryInformation](dumbmachine-learning-Information-classdumbmachine-1-1learning-1-1-info-fd865dc642.md), [dumbmachine.QuerySubstrateTest.main](dumbmachine-QuerySubstrateTest-classdumbmachine-1-1-query-substrate-te-03d31ca9f4.md)
- static double dumbmachine.learning.Information.expectedBinaryInformation(double validMass, double invalidMass, double uncertainMass) — snapshot line 19
  - Expected binary information over the (normalized) valid/invalid/uncertain mass.
  - References: [dumbmachine.learning.Information.entropy](dumbmachine-learning-Information-classdumbmachine-1-1learning-1-1-info-fd865dc642.md)
  - Referenced by: [dumbmachine.learning.Information.knownPartitionUtility](dumbmachine-learning-Information-classdumbmachine-1-1learning-1-1-info-fd865dc642.md), [dumbmachine.QuerySubstrateTest.main](dumbmachine-QuerySubstrateTest-classdumbmachine-1-1-query-substrate-te-03d31ca9f4.md), [dumbmachine.learning.RuleInformedSweepModel.predict](dumbmachine-learning-RuleInformedSweepModel-classdumbmachine-1-1learni-fba4aecc7b.md), [dumbmachine.learning.QuerySelector.scoreQuery](dumbmachine-learning-QuerySelector-classdumbmachine-1-1learning-1-1-qu-c2996d54f6.md)
- static double dumbmachine.learning.Information.knownPartitionUtility(long valid, long invalid, long uncertain, long unknown) — snapshot line 26
  - Observed split utility discounted by coverage; UNKNOWN contributes no fake labels.
  - References: [dumbmachine.learning.Information.expectedBinaryInformation](dumbmachine-learning-Information-classdumbmachine-1-1learning-1-1-info-fd865dc642.md)
  - Referenced by: [dumbmachine.QuerySubstrateTest.main](dumbmachine-QuerySubstrateTest-classdumbmachine-1-1-query-substrate-te-03d31ca9f4.md)
- static double dumbmachine.learning.Information.sparseExplorationValue(long valid, long invalid, long uncertain, long unknown) — snapshot line 34
  - Value of buying evidence, kept separate from known partition utility.
  - Referenced by: [dumbmachine.QuerySubstrateTest.main](dumbmachine-QuerySubstrateTest-classdumbmachine-1-1-query-substrate-te-03d31ca9f4.md)
