<!-- Ratchet generated index; do not edit. -->
# dumbmachine::QuerySubstrateTest

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/test/java/dumbmachine/QuerySubstrateTest.java](../../../../src/test/java/dumbmachine/QuerySubstrateTest.java) (snapshot line 17)

Phase 2 acceptance (offline, in-memory): fragment/query substrate + sparse observation store. Byte-exact offset substitution (never tokenizer render), provenance 
...\[excerpt omitted\]...
nd-held partitions, the Beta-smoothed membership estimator, and context-scoped isolation (same pair reacquirable in a fresh context).

Doxygen XML: [classdumbmachine\_1\_1\_query\_substrate\_test.xml](../../doxygen/xml/classdumbmachine_1_1_query_substrate_test.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [fragments](../database/fragments-d1525eb2d2.md) — source line 4
- [observations](../database/observations-bfc5a6b45b.md) — source line 13
- [sentences](../database/sentences-523411ab0c.md) — source line 29
- [dm\_v2\_observations](../database/dm-v2-observations-73ed7ba95f.md) — source line 73
- [oracle\_attempts](../database/oracle-attempts-a78e69d2a1.md) — source line 92
- [reservation\_ledger](../database/reservation-ledger-4ac9612416.md) — source line 93
- [queries](../database/queries-07193df400.md) — source line 113

## Tests mentioning this source symbol

(none found)

## Members

- static void dumbmachine.QuerySubstrateTest.check(boolean ok, String message) — snapshot line 18
  - Referenced by: [dumbmachine.QuerySubstrateTest.close](dumbmachine-QuerySubstrateTest-classdumbmachine-1-1-query-substrate-te-03d31ca9f4.md), [dumbmachine.QuerySubstrateTest.main](dumbmachine-QuerySubstrateTest-classdumbmachine-1-1-query-substrate-te-03d31ca9f4.md)
- static void dumbmachine.QuerySubstrateTest.close(double a, double b, double eps, String what) — snapshot line 19
  - References: [dumbmachine.QuerySubstrateTest.check](dumbmachine-QuerySubstrateTest-classdumbmachine-1-1-query-substrate-te-03d31ca9f4.md)
  - Referenced by: [dumbmachine.QuerySubstrateTest.main](dumbmachine-QuerySubstrateTest-classdumbmachine-1-1-query-substrate-te-03d31ca9f4.md)
- static void dumbmachine.QuerySubstrateTest.main(String\[\] args) — snapshot line 21
  - References: [dumbmachine.learning.BayesianMembershipEstimator.BayesianMembershipEstimator](dumbmachine-learning-BayesianMembershipEstimator-classdumbmachine-1-1l-7f1c2562a0.md), [dumbmachine.learning.QueryStore.Kind.CANDIDATE](dumbmachine-learning-QueryStore-Kind-enumdumbmachine-1-1learning-1-1-q-4ba01798a6.md), [dumbmachine.learning.CandidatePopulation.CandidatePopulation](dumbmachine-learning-CandidatePopulation-classdumbmachine-1-1learning--aa488c5a9e.md), [dumbmachine.QuerySubstrateTest.check](dumbmachine-QuerySubstrateTest-classdumbmachine-1-1-query-substrate-te-03d31ca9f4.md), [dumbmachine.QuerySubstrateTest.close](dumbmachine-QuerySubstrateTest-classdumbmachine-1-1-query-substrate-te-03d31ca9f4.md), [dumbmachine.corpus.CorpusImporter.CorpusImporter](dumbmachine-corpus-CorpusImporter-classdumbmachine-1-1corpus-1-1-corpu-9c0b04e255.md), [dumbmachine.learning.Information.entropy](dumbmachine-learning-Information-classdumbmachine-1-1learning-1-1-info-fd865dc642.md), [dumbmachine.learning.EvidenceStoreV2.EvidenceStoreV2](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md), [dumbmachine.learning.Information.expectedBinaryInformation](dumbmachine-learning-Information-classdumbmachine-1-1learning-1-1-info-fd865dc642.md), [dumbmachine.fragments.Fragments.Fragments](dumbmachine-fragments-Fragments-classdumbmachine-1-1fragments-1-1-frag-e92ac1cd89.md), [dumbmachine.learning.EvidenceStoreV2.Judgment.INVALID](dumbmachine-learning-EvidenceStoreV2-Judgment-enumdumbmachine-1-1learn-d2a4e416c7.md), [dumbmachine.learning.Information.knownPartitionUtility](dumbmachine-learning-Information-classdumbmachine-1-1learning-1-1-info-fd865dc642.md), [dumbmachine.learning.LearningContext.LearningContext](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md), [dumbmachine.persistence.Database.memory](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.learning.EvidenceStoreV2.Observation](dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md), [dumbmachine.learning.EvidenceStoreV2.Source.ORACLE](dumbmachine-learning-EvidenceStoreV2-Source-enumdumbmachine-1-1learnin-c801e22ea6.md), [dumbmachine.learning.EvidenceStoreV2.Source.PROVENANCE](dumbmachine-learning-EvidenceStoreV2-Source-enumdumbmachine-1-1learnin-c801e22ea6.md), [dumbmachine.learning.QuerySelector.QuerySelector](dumbmachine-learning-QuerySelector-classdumbmachine-1-1learning-1-1-qu-c2996d54f6.md), [dumbmachine.learning.QueryStore.QueryStore](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.learning.QueryStore.OriginType.SENTENCE](dumbmachine-learning-QueryStore-OriginType-enumdumbmachine-1-1learning-b1c97d3805.md), [dumbmachine.learning.Information.sparseExplorationValue](dumbmachine-learning-Information-classdumbmachine-1-1learning-1-1-info-fd865dc642.md), [dumbmachine.persistence.Sql.string](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.learning.QueryStore.tokenByteSpan](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md), [dumbmachine.learning.EvidenceStoreV2.Judgment.VALID](dumbmachine-learning-EvidenceStoreV2-Judgment-enumdumbmachine-1-1learn-d2a4e416c7.md)
