<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning::QuerySelector

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/learning/QuerySelector.java](../../../../src/main/java/dumbmachine/learning/QuerySelector.java) (snapshot line 10)

Query scoring ported at equation parity from the reference queries/selector.py (score\_query): the expected binary information of a query's partition spread over t
...\[excerpt omitted\]...
s = \|valid\| + sum p; invalid\_mass = \|invalid\| + sum (1-p); uncertain = \|uncertain\| utility = EBI(valid\_mass, invalid\_mass, uncertain)

Doxygen XML: [classdumbmachine\_1\_1learning\_1\_1\_query\_selector.xml](../../doxygen/xml/classdumbmachine_1_1learning_1_1_query_selector.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [queries](../database/queries-07193df400.md) — source line 5

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/QuerySubstrateTest.java](../../../../src/test/java/dumbmachine/QuerySubstrateTest.java) — line 121

## Members

- final Connection dumbmachine.learning.QuerySelector.c — snapshot line 11
  - Referenced by: [dumbmachine.learning.QuerySelector.QuerySelector](dumbmachine-learning-QuerySelector-classdumbmachine-1-1learning-1-1-qu-c2996d54f6.md)
- dumbmachine.learning.QuerySelector.QuerySelector(Connection c) — snapshot line 12
  - References: [dumbmachine.learning.QuerySelector.c](dumbmachine-learning-QuerySelector-classdumbmachine-1-1learning-1-1-qu-c2996d54f6.md)
  - Referenced by: [dumbmachine.QuerySubstrateTest.main](dumbmachine-QuerySubstrateTest-classdumbmachine-1-1-query-substrate-te-03d31ca9f4.md)
- CandidatePopulation.QueryScore dumbmachine.learning.QuerySelector.scoreQuery(long queryId, CandidatePopulation population, BayesianMembershipEstimator estimator) — snapshot line 14
  - References: [dumbmachine.learning.Information.expectedBinaryInformation](dumbmachine-learning-Information-classdumbmachine-1-1learning-1-1-info-fd865dc642.md), [dumbmachine.learning.CandidatePopulation.QueryScore](dumbmachine-learning-CandidatePopulation-classdumbmachine-1-1learning--aa488c5a9e.md)
