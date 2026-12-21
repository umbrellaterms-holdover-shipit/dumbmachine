<!-- Ratchet generated index; do not edit. -->
# dumbmachine::OnlineLearningTest

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/test/java/dumbmachine/OnlineLearningTest.java](../../../../src/test/java/dumbmachine/OnlineLearningTest.java) (snapshot line 32)

Phase 7 acceptance (offline, in-memory, real native worker, temp DB, no paid inference): the online learning / recognition / completion / Chat integration. Recogn
...\[excerpt omitted\]...
nt (no duplicate query rows) and no observation/membership row is created — the oracle decides on an experiment, never automatically.

Doxygen XML: [classdumbmachine\_1\_1\_online\_learning\_test.xml](../../doxygen/xml/classdumbmachine_1_1_online_learning_test.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [hypotheses](../database/hypotheses-3eb74861c9.md) — source line 20
- [version\_memberships](../database/version-memberships-50583d2c85.md) — source line 21
- [queries](../database/queries-07193df400.md) — source line 28
- [learners](../database/learners-dc2ae85746.md) — source line 44
- [fragments](../database/fragments-d1525eb2d2.md) — source line 55
- [colors](../database/colors-5f40adcebb.md) — source line 70
- [dm\_v2\_observations](../database/dm-v2-observations-73ed7ba95f.md) — source line 97
- [dm\_v2\_queries](../database/dm-v2-queries-bd0cf395ff.md) — source line 98

## Tests mentioning this source symbol

(none found)

## Members

- final Mechanics.Bounds dumbmachine.OnlineLearningTest.BOUNDS — snapshot line 34
  - Referenced by: [dumbmachine.OnlineLearningTest.main](dumbmachine-OnlineLearningTest-classdumbmachine-1-1-online-learning-te-69419195b1.md)
- static void dumbmachine.OnlineLearningTest.check(boolean ok, String message) — snapshot line 33
  - Referenced by: [dumbmachine.OnlineLearningTest.main](dumbmachine-OnlineLearningTest-classdumbmachine-1-1-online-learning-te-69419195b1.md)
- static void dumbmachine.OnlineLearningTest.main(String\[\] args) — snapshot line 36
  - References: [dumbmachine.generation.ChatStore.appendUser](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.OnlineLearningTest.BOUNDS](dumbmachine-OnlineLearningTest-classdumbmachine-1-1-online-learning-te-69419195b1.md), [dumbmachine.OnlineLearningTest.check](dumbmachine-OnlineLearningTest-classdumbmachine-1-1-online-learning-te-69419195b1.md), [dumbmachine.generation.Mechanics.CompleteRequest](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.learning.QueryStore.OriginType.CONVERSATION](dumbmachine-learning-QueryStore-OriginType-enumdumbmachine-1-1learning-b1c97d3805.md), [dumbmachine.generation.ChatStore.createConversation](dumbmachine-generation-ChatStore-classdumbmachine-1-1generation-1-1-ch-995da0f2b2.md), [dumbmachine.production.GrammarStore.GrammarStore](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md), [dumbmachine.generation.ChatFixture.install](dumbmachine-generation-ChatFixture-classdumbmachine-1-1generation-1-1--64e73ec0d0.md), [dumbmachine.generation.Mechanics.Mechanics](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.learning.OnlineMaterializer.OnlineMaterializer](dumbmachine-learning-OnlineMaterializer-classdumbmachine-1-1learning-1-46df4450a4.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.learning.QueryStore.QueryStore](dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md), [dumbmachine.generation.Mechanics.RecognizeRequest](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.production.GrammarStore.Rule](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md), [dumbmachine.generation.Mechanics.STATUS\_HYPOTHESIS](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.Mechanics.STATUS\_IMPOSSIBLE](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.Mechanics.STATUS\_SUPPORTED](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md), [dumbmachine.generation.Mechanics.STATUS\_VERIFIED](dumbmachine-generation-Mechanics-classdumbmachine-1-1generation-1-1-me-94d26ab8ae.md)
