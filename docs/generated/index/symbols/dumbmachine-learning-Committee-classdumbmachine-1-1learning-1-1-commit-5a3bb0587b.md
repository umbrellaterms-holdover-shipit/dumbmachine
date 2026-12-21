<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning::Committee

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/learning/Committee.java](../../../../src/main/java/dumbmachine/learning/Committee.java) (snapshot line 6)

Noisy binary hypotheses, with abstention. Recompute from evidence to avoid double-counting on resume.

Doxygen XML: [classdumbmachine\_1\_1learning\_1\_1\_committee.xml](../../doxygen/xml/classdumbmachine_1_1learning_1_1_committee.xml)

## Related documentation

- [DumbMachine — restore bidirectional learning with executable colors](../../../BIDIRECTIONAL_RULE_LEARNING.md)
- [DumbMachine domain generalization — architecture plan](../../../DOMAIN_GENERALIZATION_PLAN.md)

## SQL object mentions in current source

- [hypotheses](../database/hypotheses-3eb74861c9.md) — source line 5

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/ActiveLearningTest.java](../../../../src/test/java/dumbmachine/ActiveLearningTest.java) — line 11

## Members

- final List\<Posterior\> dumbmachine.learning.Committee.posterior — snapshot line 16
  - Referenced by: [dumbmachine.learning.Committee.Committee](dumbmachine-learning-Committee-classdumbmachine-1-1learning-1-1-commit-5a3bb0587b.md), [dumbmachine.learning.Committee.posterior](dumbmachine-learning-Committee-classdumbmachine-1-1learning-1-1-commit-5a3bb0587b.md), [dumbmachine.learning.Committee.score](dumbmachine-learning-Committee-classdumbmachine-1-1learning-1-1-commit-5a3bb0587b.md)
- final double dumbmachine.learning.Committee.error — snapshot line 17
  - Referenced by: [dumbmachine.learning.Committee.Committee](dumbmachine-learning-Committee-classdumbmachine-1-1learning-1-1-commit-5a3bb0587b.md), [dumbmachine.learning.Committee.score](dumbmachine-learning-Committee-classdumbmachine-1-1learning-1-1-commit-5a3bb0587b.md)
- record dumbmachine.learning.Committee.Hypothesis(long id, double prior, Map\< Long, Prediction \> predictions) — snapshot line 8
  - References: [dumbmachine.learning.Committee.Hypothesis](dumbmachine-learning-Committee-classdumbmachine-1-1learning-1-1-commit-5a3bb0587b.md)
  - Referenced by: [dumbmachine.learning.Committee.Hypothesis](dumbmachine-learning-Committee-classdumbmachine-1-1learning-1-1-commit-5a3bb0587b.md), [dumbmachine.learning.CommitteeStore.load](dumbmachine-learning-CommitteeStore-classdumbmachine-1-1learning-1-1-c-642dbfdab1.md), [dumbmachine.ActiveLearningTest.main](dumbmachine-ActiveLearningTest-classdumbmachine-1-1-active-learning-te-882ac9fb4c.md), [dumbmachine.learning.Committee.Posterior](dumbmachine-learning-Committee-classdumbmachine-1-1learning-1-1-commit-5a3bb0587b.md)
- record dumbmachine.learning.Committee.Posterior(Hypothesis hypothesis, double weight) — snapshot line 14
  - References: [dumbmachine.learning.Committee.Hypothesis](dumbmachine-learning-Committee-classdumbmachine-1-1learning-1-1-commit-5a3bb0587b.md)
  - Referenced by: [dumbmachine.learning.Committee.Committee](dumbmachine-learning-Committee-classdumbmachine-1-1learning-1-1-commit-5a3bb0587b.md)
- record dumbmachine.learning.Committee.Score(double probability, double information, double coverage) — snapshot line 15
  - Referenced by: [dumbmachine.learning.Committee.score](dumbmachine-learning-Committee-classdumbmachine-1-1learning-1-1-commit-5a3bb0587b.md)
- dumbmachine.learning.Committee.Committee(List\< Hypothesis \> hypotheses, Map\< Long, EvidenceStore.Judgment \> evidence, double error) — snapshot line 18
  - References: [dumbmachine.learning.Committee.Prediction.ALLOW](dumbmachine-learning-Committee-Prediction-enumdumbmachine-1-1learning--7fe79a59e3.md), [dumbmachine.learning.Committee.error](dumbmachine-learning-Committee-classdumbmachine-1-1learning-1-1-commit-5a3bb0587b.md), [dumbmachine.learning.Committee.Posterior](dumbmachine-learning-Committee-classdumbmachine-1-1learning-1-1-commit-5a3bb0587b.md), [dumbmachine.learning.Committee.posterior](dumbmachine-learning-Committee-classdumbmachine-1-1learning-1-1-commit-5a3bb0587b.md), [dumbmachine.learning.EvidenceStore.Judgment.UNCERTAIN](dumbmachine-learning-EvidenceStore-Judgment-enumdumbmachine-1-1learnin-9436a26b3e.md), [dumbmachine.learning.Committee.Prediction.UNKNOWN](dumbmachine-learning-Committee-Prediction-enumdumbmachine-1-1learning--7fe79a59e3.md), [dumbmachine.learning.EvidenceStore.Judgment.VALID](dumbmachine-learning-EvidenceStore-Judgment-enumdumbmachine-1-1learnin-9436a26b3e.md)
  - Referenced by: [dumbmachine.learning.CommitteeStore.load](dumbmachine-learning-CommitteeStore-classdumbmachine-1-1learning-1-1-c-642dbfdab1.md), [dumbmachine.ActiveLearningTest.main](dumbmachine-ActiveLearningTest-classdumbmachine-1-1-active-learning-te-882ac9fb4c.md)
- List\< Posterior \> dumbmachine.learning.Committee.posterior() — snapshot line 38
  - References: [dumbmachine.learning.Committee.posterior](dumbmachine-learning-Committee-classdumbmachine-1-1learning-1-1-commit-5a3bb0587b.md)
- Score dumbmachine.learning.Committee.score(long query) — snapshot line 39
  - References: [dumbmachine.learning.Committee.entropy](dumbmachine-learning-Committee-classdumbmachine-1-1learning-1-1-commit-5a3bb0587b.md), [dumbmachine.learning.Committee.error](dumbmachine-learning-Committee-classdumbmachine-1-1learning-1-1-commit-5a3bb0587b.md), [dumbmachine.learning.Committee.posterior](dumbmachine-learning-Committee-classdumbmachine-1-1learning-1-1-commit-5a3bb0587b.md), [dumbmachine.learning.Committee.Score](dumbmachine-learning-Committee-classdumbmachine-1-1learning-1-1-commit-5a3bb0587b.md), [dumbmachine.learning.Committee.Prediction.UNKNOWN](dumbmachine-learning-Committee-Prediction-enumdumbmachine-1-1learning--7fe79a59e3.md)
- static double dumbmachine.learning.Committee.entropy(double p) — snapshot line 51
  - Referenced by: [dumbmachine.learning.SparseMembership.estimate](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.Committee.score](dumbmachine-learning-Committee-classdumbmachine-1-1learning-1-1-commit-5a3bb0587b.md)
