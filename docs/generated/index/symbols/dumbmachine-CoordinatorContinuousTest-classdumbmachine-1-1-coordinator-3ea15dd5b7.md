<!-- Ratchet generated index; do not edit. -->
# dumbmachine::CoordinatorContinuousTest

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/test/java/dumbmachine/CoordinatorContinuousTest.java](../../../../src/test/java/dumbmachine/CoordinatorContinuousTest.java) (snapshot line 23)

STANDALONE P1 acceptance — continuous autonomous learning through the production coordinator (offline, in-memory, real native CLIPS, scripted oracle/author at the
...\[excerpt omitted\]...
he loop at a safe boundary and a follow-up call resumes from the durable head/context without re-authoring an already-resolved query.

Doxygen XML: [classdumbmachine\_1\_1\_coordinator\_continuous\_test.xml](../../doxygen/xml/classdumbmachine_1_1_coordinator_continuous_test.xml)

## Related documentation

- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [version\_productions](../database/version-productions-dc40c785fe.md) — source line 76
- [productions](../database/productions-1754e706ee.md) — source line 76
- [queries](../database/queries-07193df400.md) — source line 79
- [dm\_v2\_rule\_task\_authors](../database/dm-v2-rule-task-authors-991886fb38.md) — source line 80
- [dm\_v2\_rule\_tests](../database/dm-v2-rule-tests-ac799442c6.md) — source line 87

## Tests mentioning this source symbol

(none found)

## Members

- final Set\<String\> dumbmachine.CoordinatorContinuousTest.animals — snapshot line 25
  - Referenced by: [dumbmachine.CoordinatorContinuousTest.main](dumbmachine-CoordinatorContinuousTest-classdumbmachine-1-1-coordinator-3ea15dd5b7.md)
- static void dumbmachine.CoordinatorContinuousTest.check(boolean ok, String message) — snapshot line 24
  - Referenced by: [dumbmachine.CoordinatorContinuousTest.main](dumbmachine-CoordinatorContinuousTest-classdumbmachine-1-1-coordinator-3ea15dd5b7.md)
- static void dumbmachine.CoordinatorContinuousTest.main(String\[\] args) — snapshot line 27
  - References: [dumbmachine.CoordinatorContinuousTest.animals](dumbmachine-CoordinatorContinuousTest-classdumbmachine-1-1-coordinator-3ea15dd5b7.md), [dumbmachine.CoordinatorContinuousTest.check](dumbmachine-CoordinatorContinuousTest-classdumbmachine-1-1-coordinator-3ea15dd5b7.md), [dumbmachine.learning.LearningCoordinator.Continuous](dumbmachine-learning-LearningCoordinator-classdumbmachine-1-1learning--5ad9534eb1.md), [dumbmachine.corpus.CorpusImporter.CorpusImporter](dumbmachine-corpus-CorpusImporter-classdumbmachine-1-1corpus-1-1-corpu-9c0b04e255.md), [dumbmachine.generation.DemoGrammar.install](dumbmachine-generation-DemoGrammar-classdumbmachine-1-1generation-1-1--4e36fb3685.md), [dumbmachine.learning.EvidenceStoreV2.Judgment.INVALID](dumbmachine-learning-EvidenceStoreV2-Judgment-enumdumbmachine-1-1learn-d2a4e416c7.md), [dumbmachine.learning.LearningCoordinator.LearningCoordinator](dumbmachine-learning-LearningCoordinator-classdumbmachine-1-1learning--5ad9534eb1.md), [dumbmachine.persistence.Database.memory](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.learning.SessionBudget.setLimit](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md), [dumbmachine.learning.LearningCoordinator.Spec](dumbmachine-learning-LearningCoordinator-classdumbmachine-1-1learning--5ad9534eb1.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md), [dumbmachine.learning.EvidenceStoreV2.Judgment.VALID](dumbmachine-learning-EvidenceStoreV2-Judgment-enumdumbmachine-1-1learn-d2a4e416c7.md)
