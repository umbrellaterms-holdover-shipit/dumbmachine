<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning::BayesianMembershipEstimator

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/learning/BayesianMembershipEstimator.java](../../../../src/main/java/dumbmachine/learning/BayesianMembershipEstimator.java) (snapshot line 13)

Beta-smoothed blend of query-local and fragment-side observed frequencies, ported at equation parity from the reference learning/membership.py ( BayesianMembershi
...\[excerpt omitted\]...
§5 evidence isolation (no cross-context evidence). UNKNOWN and UNCERTAIN contribute nothing; the estimator never manufactures labels.

Doxygen XML: [classdumbmachine\_1\_1learning\_1\_1\_bayesian\_membership\_estimator.xml](../../doxygen/xml/classdumbmachine_1_1learning_1_1_bayesian_membership_estimator.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

(none found)

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/QuerySubstrateTest.java](../../../../src/test/java/dumbmachine/QuerySubstrateTest.java) — line 112

## Members

- final String dumbmachine.learning.BayesianMembershipEstimator.NAME — snapshot line 14
- final EvidenceStoreV2 dumbmachine.learning.BayesianMembershipEstimator.store — snapshot line 15
  - Referenced by: [dumbmachine.learning.BayesianMembershipEstimator.BayesianMembershipEstimator](dumbmachine-learning-BayesianMembershipEstimator-classdumbmachine-1-1l-7f1c2562a0.md), [dumbmachine.learning.BayesianMembershipEstimator.probabilityValid](dumbmachine-learning-BayesianMembershipEstimator-classdumbmachine-1-1l-7f1c2562a0.md)
- final double dumbmachine.learning.BayesianMembershipEstimator.alpha — snapshot line 16
  - Referenced by: [dumbmachine.learning.BayesianMembershipEstimator.BayesianMembershipEstimator](dumbmachine-learning-BayesianMembershipEstimator-classdumbmachine-1-1l-7f1c2562a0.md), [dumbmachine.learning.BayesianMembershipEstimator.probabilityValid](dumbmachine-learning-BayesianMembershipEstimator-classdumbmachine-1-1l-7f1c2562a0.md)
- final double dumbmachine.learning.BayesianMembershipEstimator.beta — snapshot line 16
  - Referenced by: [dumbmachine.learning.BayesianMembershipEstimator.BayesianMembershipEstimator](dumbmachine-learning-BayesianMembershipEstimator-classdumbmachine-1-1l-7f1c2562a0.md), [dumbmachine.learning.BayesianMembershipEstimator.probabilityValid](dumbmachine-learning-BayesianMembershipEstimator-classdumbmachine-1-1l-7f1c2562a0.md)
- dumbmachine.learning.BayesianMembershipEstimator.BayesianMembershipEstimator(Connection c) — snapshot line 18
  - References: [dumbmachine.learning.EvidenceStoreV2.EvidenceStoreV2](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md)
  - Referenced by: [dumbmachine.QuerySubstrateTest.main](dumbmachine-QuerySubstrateTest-classdumbmachine-1-1-query-substrate-te-03d31ca9f4.md), [dumbmachine.learning.RuleInformedSweepModel.RuleInformedSweepModel](dumbmachine-learning-RuleInformedSweepModel-classdumbmachine-1-1learni-fba4aecc7b.md)
- dumbmachine.learning.BayesianMembershipEstimator.BayesianMembershipEstimator(EvidenceStoreV2 store, double alpha, double beta) — snapshot line 19
  - References: [dumbmachine.learning.BayesianMembershipEstimator.alpha](dumbmachine-learning-BayesianMembershipEstimator-classdumbmachine-1-1l-7f1c2562a0.md), [dumbmachine.learning.BayesianMembershipEstimator.beta](dumbmachine-learning-BayesianMembershipEstimator-classdumbmachine-1-1l-7f1c2562a0.md), [dumbmachine.learning.BayesianMembershipEstimator.store](dumbmachine-learning-BayesianMembershipEstimator-classdumbmachine-1-1l-7f1c2562a0.md)
- double dumbmachine.learning.BayesianMembershipEstimator.probabilityValid(long fragmentId, long queryId, String contextKey) — snapshot line 26
  - Probability that fragment fills this query's hole as VALID, blended over the query's observed partition and the fragment's own context-scoped binary evidence.
  - References: [dumbmachine.learning.BayesianMembershipEstimator.alpha](dumbmachine-learning-BayesianMembershipEstimator-classdumbmachine-1-1l-7f1c2562a0.md), [dumbmachine.learning.BayesianMembershipEstimator.beta](dumbmachine-learning-BayesianMembershipEstimator-classdumbmachine-1-1l-7f1c2562a0.md), [dumbmachine.learning.EvidenceStoreV2.binaryCounts](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md), [dumbmachine.learning.EvidenceStoreV2.fragmentBinaryCounts](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md), [dumbmachine.learning.BayesianMembershipEstimator.store](dumbmachine-learning-BayesianMembershipEstimator-classdumbmachine-1-1l-7f1c2562a0.md)
  - Referenced by: [dumbmachine.learning.RuleInformedSweepModel.predict](dumbmachine-learning-RuleInformedSweepModel-classdumbmachine-1-1learni-fba4aecc7b.md)
