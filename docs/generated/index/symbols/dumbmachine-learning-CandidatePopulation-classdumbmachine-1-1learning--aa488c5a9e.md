<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning::CandidatePopulation

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/learning/CandidatePopulation.java](../../../../src/main/java/dumbmachine/learning/CandidatePopulation.java) (snapshot line 12)

The fragment population the learner explores, partitioned per query into valid/invalid/ uncertain/unknown from context-scoped sparse observations (reference learn
...\[excerpt omitted\]...
ups each population fragment by its judgment for that query, with unobserved pairs grouped under UNKNOWN (absent row, never a label).

Doxygen XML: [classdumbmachine\_1\_1learning\_1\_1\_candidate\_population.xml](../../doxygen/xml/classdumbmachine_1_1learning_1_1_candidate_population.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [observations](../database/observations-bfc5a6b45b.md) — source line 8
- [queries](../database/queries-07193df400.md) — source line 9
- [fragments](../database/fragments-d1525eb2d2.md) — source line 36
- [dm\_v2\_observations](../database/dm-v2-observations-73ed7ba95f.md) — source line 43

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/QuerySubstrateTest.java](../../../../src/test/java/dumbmachine/QuerySubstrateTest.java) — line 100

## Members

- final Connection dumbmachine.learning.CandidatePopulation.c — snapshot line 22
  - Referenced by: [dumbmachine.learning.CandidatePopulation.CandidatePopulation](dumbmachine-learning-CandidatePopulation-classdumbmachine-1-1learning--aa488c5a9e.md), [dumbmachine.learning.CandidatePopulation.partition](dumbmachine-learning-CandidatePopulation-classdumbmachine-1-1learning--aa488c5a9e.md)
- final EvidenceStoreV2 dumbmachine.learning.CandidatePopulation.store — snapshot line 23
- final String dumbmachine.learning.CandidatePopulation.contextKey — snapshot line 24
  - Referenced by: [dumbmachine.learning.CandidatePopulation.CandidatePopulation](dumbmachine-learning-CandidatePopulation-classdumbmachine-1-1learning--aa488c5a9e.md), [dumbmachine.learning.CandidatePopulation.contextKey](dumbmachine-learning-CandidatePopulation-classdumbmachine-1-1learning--aa488c5a9e.md), [dumbmachine.learning.CandidatePopulation.partition](dumbmachine-learning-CandidatePopulation-classdumbmachine-1-1learning--aa488c5a9e.md)
- final List\<Long\> dumbmachine.learning.CandidatePopulation.fragmentIds — snapshot line 25
  - Referenced by: [dumbmachine.learning.CandidatePopulation.CandidatePopulation](dumbmachine-learning-CandidatePopulation-classdumbmachine-1-1learning--aa488c5a9e.md), [dumbmachine.learning.CandidatePopulation.fragmentIds](dumbmachine-learning-CandidatePopulation-classdumbmachine-1-1learning--aa488c5a9e.md), [dumbmachine.learning.CandidatePopulation.partition](dumbmachine-learning-CandidatePopulation-classdumbmachine-1-1learning--aa488c5a9e.md)
- record dumbmachine.learning.CandidatePopulation.Partition(List\< Long \> valid, List\< Long \> invalid, List\< Long \> uncertain, List\< Long \> unknown) — snapshot line 13
  - References: [dumbmachine.learning.CandidatePopulation.Partition](dumbmachine-learning-CandidatePopulation-classdumbmachine-1-1learning--aa488c5a9e.md)
  - Referenced by: [dumbmachine.learning.CandidatePopulation.Partition](dumbmachine-learning-CandidatePopulation-classdumbmachine-1-1learning--aa488c5a9e.md), [dumbmachine.learning.CandidatePopulation.partition](dumbmachine-learning-CandidatePopulation-classdumbmachine-1-1learning--aa488c5a9e.md)
- record dumbmachine.learning.CandidatePopulation.QueryScore(long queryId, double utility, int valid, int invalid, int uncertain, int unknown) — snapshot line 20
  - Referenced by: [dumbmachine.learning.QuerySelector.scoreQuery](dumbmachine-learning-QuerySelector-classdumbmachine-1-1learning-1-1-qu-c2996d54f6.md)
- dumbmachine.learning.CandidatePopulation.CandidatePopulation(Connection c, String contextKey, List\< Long \> fragmentIds) — snapshot line 27
  - References: [dumbmachine.learning.CandidatePopulation.c](dumbmachine-learning-CandidatePopulation-classdumbmachine-1-1learning--aa488c5a9e.md), [dumbmachine.learning.CandidatePopulation.contextKey](dumbmachine-learning-CandidatePopulation-classdumbmachine-1-1learning--aa488c5a9e.md), [dumbmachine.learning.EvidenceStoreV2.EvidenceStoreV2](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md), [dumbmachine.learning.CandidatePopulation.fragmentIds](dumbmachine-learning-CandidatePopulation-classdumbmachine-1-1learning--aa488c5a9e.md)
  - Referenced by: [dumbmachine.QuerySubstrateTest.main](dumbmachine-QuerySubstrateTest-classdumbmachine-1-1-query-substrate-te-03d31ca9f4.md)
- String dumbmachine.learning.CandidatePopulation.contextKey() — snapshot line 33
  - References: [dumbmachine.learning.CandidatePopulation.contextKey](dumbmachine-learning-CandidatePopulation-classdumbmachine-1-1learning--aa488c5a9e.md)
- List\< Long \> dumbmachine.learning.CandidatePopulation.fragmentIds() — snapshot line 34
  - References: [dumbmachine.learning.CandidatePopulation.fragmentIds](dumbmachine-learning-CandidatePopulation-classdumbmachine-1-1learning--aa488c5a9e.md)
- Partition dumbmachine.learning.CandidatePopulation.partition(long queryId) — snapshot line 37
  - Partition of the population's fragments by their judgment for this query.
  - References: [dumbmachine.learning.CandidatePopulation.c](dumbmachine-learning-CandidatePopulation-classdumbmachine-1-1learning--aa488c5a9e.md), [dumbmachine.learning.CandidatePopulation.contextKey](dumbmachine-learning-CandidatePopulation-classdumbmachine-1-1learning--aa488c5a9e.md), [dumbmachine.learning.CandidatePopulation.fragmentIds](dumbmachine-learning-CandidatePopulation-classdumbmachine-1-1learning--aa488c5a9e.md), [dumbmachine.learning.CandidatePopulation.Partition](dumbmachine-learning-CandidatePopulation-classdumbmachine-1-1learning--aa488c5a9e.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
