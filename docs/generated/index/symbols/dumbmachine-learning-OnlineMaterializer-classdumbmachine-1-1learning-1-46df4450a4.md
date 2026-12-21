<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning::OnlineMaterializer

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/learning/OnlineMaterializer.java](../../../../src/main/java/dumbmachine/learning/OnlineMaterializer.java) (snapshot line 20)

Online materialization bridge (plan Section 7 / mandate Section 6): re-homes live Chat contributions into the active-learning sweep/rule-task path. Every eligible
...\[excerpt omitted\]...
whole-material hole (0,len) makes the contribution itself the query surface, so the sweep can substitute candidate fragments into it.

Doxygen XML: [classdumbmachine\_1\_1learning\_1\_1\_online\_materializer.xml](../../doxygen/xml/classdumbmachine_1_1learning_1_1_online_materializer.xml)

## Related documentation

- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)
- [Integration completion correction — 2026-12-19](../../../INTEGRATION_COMPLETION.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [fragments](../database/fragments-d1525eb2d2.md) — source line 18
- [queries](../database/queries-07193df400.md) — source line 26
- [chat\_messages](../database/chat-messages-5346bab86a.md) — source line 42
- [conversations](../database/conversations-5c0dc93918.md) — source line 42
- [dm\_v2\_queries](../database/dm-v2-queries-bd0cf395ff.md) — source line 70

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/OnlineLearningTest.java](../../../../src/test/java/dumbmachine/OnlineLearningTest.java) — line 27

## Members

- final Connection dumbmachine.learning.OnlineMaterializer.c — snapshot line 25
  - Referenced by: [dumbmachine.learning.OnlineMaterializer.materialize](dumbmachine-learning-OnlineMaterializer-classdumbmachine-1-1learning-1-46df4450a4.md), [dumbmachine.learning.OnlineMaterializer.materializedQueryIds](dumbmachine-learning-OnlineMaterializer-classdumbmachine-1-1learning-1-46df4450a4.md), [dumbmachine.learning.OnlineMaterializer.OnlineMaterializer](dumbmachine-learning-OnlineMaterializer-classdumbmachine-1-1learning-1-46df4450a4.md)
- final QueryStore dumbmachine.learning.OnlineMaterializer.queries — snapshot line 26
  - Referenced by: [dumbmachine.learning.OnlineMaterializer.materialize](dumbmachine-learning-OnlineMaterializer-classdumbmachine-1-1learning-1-46df4450a4.md)
- record dumbmachine.learning.OnlineMaterializer.Result(int materialized, int deduplicated, int heldoutSkipped, List\< Long \> queryIds) — snapshot line 21
  - References: [dumbmachine.learning.OnlineMaterializer.Result](dumbmachine-learning-OnlineMaterializer-classdumbmachine-1-1learning-1-46df4450a4.md)
  - Referenced by: [dumbmachine.learning.OnlineMaterializer.materialize](dumbmachine-learning-OnlineMaterializer-classdumbmachine-1-1learning-1-46df4450a4.md), [dumbmachine.learning.OnlineMaterializer.Result](dumbmachine-learning-OnlineMaterializer-classdumbmachine-1-1learning-1-46df4450a4.md)
- dumbmachine.learning.OnlineMaterializer.OnlineMaterializer(Connection c) — snapshot line 27
  - References: [dumbmachine.learning.OnlineMaterializer.c](dumbmachine-learning-OnlineMaterializer-classdumbmachine-1-1learning-1-46df4450a4.md), [dumbmachine.learning.QueryStore.QueryStore](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md)
  - Referenced by: [dumbmachine.OnlineLearningTest.main](dumbmachine-OnlineLearningTest-classdumbmachine-1-1-online-learning-te-69419195b1.md), [dumbmachine.learning.LearningCoordinator.runCycle](dumbmachine-learning-LearningCoordinator-classdumbmachine-1-1learning--5ad9534eb1.md)
- Result dumbmachine.learning.OnlineMaterializer.materialize(long learnerId, String contextKey, String criterion, String oracleVersion, int limit, int slotMin, int slotMax) — snapshot line 33
  - Materialize a learner's eligible live contributions as whole-material CONVERSATION queries in contextKey . Newest-first, distinct-by-exact-text, learner-scoped, h
...\[excerpt omitted\]...
QUE key. Returns the query ids created (new or previously materialized) and the counts of deduplicated/heldout-skipped contributions.
  - References: [dumbmachine.learning.OnlineMaterializer.c](dumbmachine-learning-OnlineMaterializer-classdumbmachine-1-1learning-1-46df4450a4.md), [dumbmachine.learning.QueryStore.Kind.CANDIDATE](dumbmachine-learning-QueryStore-Kind-enumdumbmachine-1-1learning-1-1-q-4ba01798a6.md), [dumbmachine.learning.QueryStore.OriginType.CONVERSATION](dumbmachine-learning-QueryStore-OriginType-enumdumbmachine-1-1learning-b1c97d3805.md), [dumbmachine.learning.QueryStore.create](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.evaluation.Benchmark.heldoutMaterial](dumbmachine-evaluation-Benchmark-classdumbmachine-1-1evaluation-1-1-be-c8dedfd410.md), [dumbmachine.learning.QueryStore.originMaterial](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.learning.OnlineMaterializer.queries](dumbmachine-learning-OnlineMaterializer-classdumbmachine-1-1learning-1-46df4450a4.md), [dumbmachine.learning.OnlineMaterializer.Result](dumbmachine-learning-OnlineMaterializer-classdumbmachine-1-1learning-1-46df4450a4.md)
- List\< Long \> dumbmachine.learning.OnlineMaterializer.materializedQueryIds(long learnerId, String contextKey) — snapshot line 67
  - The query ids currently materialized for a learner's live contributions in a context.
  - References: [dumbmachine.learning.OnlineMaterializer.c](dumbmachine-learning-OnlineMaterializer-classdumbmachine-1-1learning-1-46df4450a4.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
