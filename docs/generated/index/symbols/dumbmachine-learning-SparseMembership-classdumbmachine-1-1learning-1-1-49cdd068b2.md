<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning::SparseMembership

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/learning/SparseMembership.java](../../../../src/main/java/dumbmachine/learning/SparseMembership.java) (snapshot line 9)

Bounded regularized logistic matrix factorization. Unknown cells are not negative examples. Only binary observations enter training.

Doxygen XML: [classdumbmachine\_1\_1learning\_1\_1\_sparse\_membership.xml](../../doxygen/xml/classdumbmachine_1_1learning_1_1_sparse_membership.xml)

## Related documentation

- [DumbMachine — restore bidirectional learning with executable colors](../../../BIDIRECTIONAL_RULE_LEARNING.md)
- [DumbMachine domain generalization — architecture plan](../../../DOMAIN_GENERALIZATION_PLAN.md)

## SQL object mentions in current source

- [observations](../database/observations-bfc5a6b45b.md) — source line 7

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/ActiveLearningTest.java](../../../../src/test/java/dumbmachine/ActiveLearningTest.java) — line 19

## Members

- final Map\<String,Integer\> dumbmachine.learning.SparseMembership.words — snapshot line 12
  - Referenced by: [dumbmachine.learning.SparseMembership.estimate](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.SparseMembership](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md)
- final Map\<String,Integer\> dumbmachine.learning.SparseMembership.contexts — snapshot line 12
  - Referenced by: [dumbmachine.learning.SparseMembership.estimate](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.SparseMembership](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md)
- final double \[\]\[\] dumbmachine.learning.SparseMembership.a — snapshot line 13
  - Referenced by: [dumbmachine.learning.SparseMembership.prob](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.SparseMembership](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md)
- final double \[\]\[\] dumbmachine.learning.SparseMembership.b — snapshot line 13
  - Referenced by: [dumbmachine.learning.SparseMembership.prob](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.SparseMembership](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md)
- final double \[\] dumbmachine.learning.SparseMembership.ab — snapshot line 14
  - Referenced by: [dumbmachine.learning.SparseMembership.prob](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.SparseMembership](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md)
- final double \[\] dumbmachine.learning.SparseMembership.bb — snapshot line 14
  - Referenced by: [dumbmachine.learning.SparseMembership.prob](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.SparseMembership](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md)
- final int \[\] dumbmachine.learning.SparseMembership.ac — snapshot line 15
  - Referenced by: [dumbmachine.learning.SparseMembership.estimate](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.SparseMembership](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md)
- final int \[\] dumbmachine.learning.SparseMembership.bc — snapshot line 15
  - Referenced by: [dumbmachine.learning.SparseMembership.estimate](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.SparseMembership](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md)
- final int dumbmachine.learning.SparseMembership.rank — snapshot line 16
  - Referenced by: [dumbmachine.learning.SparseMembership.prob](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.SparseMembership](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md)
- double dumbmachine.learning.SparseMembership.intercept — snapshot line 17
  - Referenced by: [dumbmachine.learning.SparseMembership.prob](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.SparseMembership](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md)
- record dumbmachine.learning.SparseMembership.Cell(String entity, String context, boolean valid) — snapshot line 10
  - Referenced by: [dumbmachine.ActiveLearningTest.main](dumbmachine-ActiveLearningTest-classdumbmachine-1-1-active-learning-te-882ac9fb4c.md), [dumbmachine.learning.ActiveScoring.refresh](dumbmachine-learning-ActiveScoring-classdumbmachine-1-1learning-1-1-ac-7587f37147.md)
- record dumbmachine.learning.SparseMembership.Estimate(double probability, double support, double uncertainty) — snapshot line 11
  - Referenced by: [dumbmachine.learning.SparseMembership.estimate](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md)
- dumbmachine.learning.SparseMembership.SparseMembership(List\< Cell \> cells, int rank, int epochs, long seed) — snapshot line 18
  - References: [dumbmachine.learning.SparseMembership.a](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.ab](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.ac](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.b](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.bb](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.bc](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.contexts](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.intercept](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.prob](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.rank](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.words](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md)
  - Referenced by: [dumbmachine.ActiveLearningTest.main](dumbmachine-ActiveLearningTest-classdumbmachine-1-1-active-learning-te-882ac9fb4c.md), [dumbmachine.learning.ActiveScoring.refresh](dumbmachine-learning-ActiveScoring-classdumbmachine-1-1learning-1-1-ac-7587f37147.md)
- Estimate dumbmachine.learning.SparseMembership.estimate(String entity, String context) — snapshot line 53
  - References: [dumbmachine.learning.SparseMembership.ac](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.bc](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.contexts](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.Committee.entropy](dumbmachine-learning-Committee-classdumbmachine-1-1learning-1-1-commit-5a3bb0587b.md), [dumbmachine.learning.SparseMembership.Estimate](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.prob](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.words](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md)
- double dumbmachine.learning.SparseMembership.prob(Integer i, Integer j) — snapshot line 47
  - References: [dumbmachine.learning.SparseMembership.a](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.ab](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.b](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.bb](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.intercept](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.rank](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md)
  - Referenced by: [dumbmachine.learning.SparseMembership.estimate](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md), [dumbmachine.learning.SparseMembership.SparseMembership](dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md)
