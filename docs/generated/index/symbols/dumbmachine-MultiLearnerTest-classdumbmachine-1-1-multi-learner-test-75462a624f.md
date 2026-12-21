<!-- Ratchet generated index; do not edit. -->
# dumbmachine::MultiLearnerTest

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/test-retired/java/dumbmachine/MultiLearnerTest.java](../../../../src/test-retired/java/dumbmachine/MultiLearnerTest.java) (snapshot line 17)

Wave B: population coordinator isolation, overlap and global concurrency limits.

Doxygen XML: [classdumbmachine\_1\_1\_multi\_learner\_test.xml](../../doxygen/xml/classdumbmachine_1_1_multi_learner_test.xml)

## Related documentation

- [OpenCode work order — Crimson Panda multi-learner repair](../../../CRIMSON_PANDA_REPAIR_PLAN.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [colors](../database/colors-5f40adcebb.md) — source line 22
- [learners](../database/learners-dc2ae85746.md) — source line 31
- [improvement\_sessions](../database/improvement-sessions-75d1338e12.md) — source line 60
- [author\_runs](../database/author-runs-bc9ec52355.md) — source line 73
- [sentences](../database/sentences-523411ab0c.md) — source line 86
- [improvement\_cycles](../database/improvement-cycles-d5e931a50c.md) — source line 147
- [hypotheses](../database/hypotheses-3eb74861c9.md) — source line 148
- [grammar\_versions](../database/grammar-versions-d209d25486.md) — source line 286

## Tests mentioning this source symbol

(none found)

## Members

- final FakeOracle dumbmachine.MultiLearnerTest.FAKE — snapshot line 19
  - Referenced by: [dumbmachine.MultiLearnerTest.budgetExhaustionPausesNotBlocks](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.concurrentNamespaces](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.config](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.configBudget](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md)
- static void dumbmachine.MultiLearnerTest.check(boolean value, String message) — snapshot line 18
- static String dumbmachine.MultiLearnerTest.proposal(long a, long b) — snapshot line 20
  - Referenced by: [dumbmachine.MultiLearnerTest.budgetExhaustionPausesNotBlocks](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.fourLearners](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.latchesAndLimits](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.pauseOneWhileOthersProgress](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md)
- static Improvement.Config dumbmachine.MultiLearnerTest.config(PopulationStore.Learner l) — snapshot line 28
  - References: [dumbmachine.MultiLearnerTest.FAKE](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.oracle.FakeOracle.version](dumbmachine-oracle-FakeOracle-classdumbmachine-1-1oracle-1-1-fake-orac-6b90ab7bb0.md)
  - Referenced by: [dumbmachine.MultiLearnerTest.concurrentNamespaces](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md)
- static void dumbmachine.MultiLearnerTest.budgetExhaustionPausesNotBlocks(Path dir) — snapshot line 34
  - P0 regression: normal budget exhaustion pauses learners in a clearly identified, resumable budget-limited state (never BLOCKED); raising the shared budget continues the same checkpoints without repeating paid work.
  - References: [dumbmachine.MultiLearnerTest.configBudget](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.corpus](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.FAKE](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.ids](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.MultiLearnerTest.proposal](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.setLearnerCycles](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md)
  - Referenced by: [dumbmachine.MultiLearnerTest.main](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md)
- static Improvement.Config dumbmachine.MultiLearnerTest.configBudget(PopulationStore.Learner l) — snapshot line 76
  - References: [dumbmachine.MultiLearnerTest.FAKE](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md)
  - Referenced by: [dumbmachine.MultiLearnerTest.budgetExhaustionPausesNotBlocks](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md)
- static Path dumbmachine.MultiLearnerTest.corpus(Path dir, Connection c) — snapshot line 80
  - References: [dumbmachine.corpus.CorpusImporter.importFile](dumbmachine-corpus-CorpusImporter-classdumbmachine-1-1corpus-1-1-corpu-9c0b04e255.md), [dumbmachine.corpus.CorpusImporter.Split.TRAIN](dumbmachine-corpus-CorpusImporter-Split-enumdumbmachine-1-1corpus-1-1--be5896eca3.md)
  - Referenced by: [dumbmachine.MultiLearnerTest.budgetExhaustionPausesNotBlocks](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.concurrentNamespaces](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.fourLearners](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.latchesAndLimits](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.pauseOneWhileOthersProgress](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md)
- static long\[\] dumbmachine.MultiLearnerTest.ids(Connection c) — snapshot line 85
  - References: [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.MultiLearnerTest.budgetExhaustionPausesNotBlocks](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.concurrentNamespaces](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.fourLearners](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.latchesAndLimits](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.pauseOneWhileOthersProgress](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md)
- static void dumbmachine.MultiLearnerTest.setLearnerCycles(Connection c, int limit) — snapshot line 90
  - Learners default to unlimited cycles; tests need finite per-learner limits so sessions terminate.
  - References: [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.MultiLearnerTest.budgetExhaustionPausesNotBlocks](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.concurrentNamespaces](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.fourLearners](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.latchesAndLimits](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.pauseOneWhileOthersProgress](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md)
- static boolean dumbmachine.MultiLearnerTest.waitUntil(long millis, java.util.function.BooleanSupplier condition) — snapshot line 94
- static void dumbmachine.MultiLearnerTest.concurrentNamespaces(Path dir) — snapshot line 117
  - P0 regression: concurrent author contexts must never share a proposal namespace (exp-r\<runId\>-), so identical local aliases with different definitions stage independently under real SQLite + native CLIPS.
  - References: [dumbmachine.MultiLearnerTest.config](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.corpus](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.FAKE](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.ids](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.namespaceOf](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.namespaceProposal](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.author.OpenRouterAuthor.Reply](dumbmachine-author-OpenRouterAuthor-classdumbmachine-1-1author-1-1-ope-03d33e26d9.md), [dumbmachine.MultiLearnerTest.setLearnerCycles](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md)
  - Referenced by: [dumbmachine.MultiLearnerTest.main](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md)
- static String dumbmachine.MultiLearnerTest.namespaceOf(String prompt) — snapshot line 152
  - Referenced by: [dumbmachine.MultiLearnerTest.concurrentNamespaces](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md)
- static String dumbmachine.MultiLearnerTest.namespaceProposal(String ns, String description, long a, long b) — snapshot line 156
  - Referenced by: [dumbmachine.MultiLearnerTest.concurrentNamespaces](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md)
- static void dumbmachine.MultiLearnerTest.fourLearners(Path dir) — snapshot line 169
  - References: [dumbmachine.MultiLearnerTest.corpus](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.ids](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.MultiLearnerTest.proposal](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.author.OpenRouterAuthor.Reply](dumbmachine-author-OpenRouterAuthor-classdumbmachine-1-1author-1-1-ope-03d33e26d9.md), [dumbmachine.MultiLearnerTest.setLearnerCycles](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md)
  - Referenced by: [dumbmachine.MultiLearnerTest.main](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md)
- static void dumbmachine.MultiLearnerTest.latchesAndLimits(Path dir) — snapshot line 222
  - References: [dumbmachine.MultiLearnerTest.corpus](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.ids](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.MultiLearnerTest.proposal](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.author.OpenRouterAuthor.Reply](dumbmachine-author-OpenRouterAuthor-classdumbmachine-1-1author-1-1-ope-03d33e26d9.md), [dumbmachine.MultiLearnerTest.setLearnerCycles](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md)
  - Referenced by: [dumbmachine.MultiLearnerTest.main](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md)
- static void dumbmachine.MultiLearnerTest.pauseOneWhileOthersProgress(Path dir) — snapshot line 254
  - References: [dumbmachine.MultiLearnerTest.corpus](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.ids](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.MultiLearnerTest.proposal](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.author.OpenRouterAuthor.Reply](dumbmachine-author-OpenRouterAuthor-classdumbmachine-1-1author-1-1-ope-03d33e26d9.md), [dumbmachine.MultiLearnerTest.setLearnerCycles](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md)
  - Referenced by: [dumbmachine.MultiLearnerTest.main](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md)
- static void dumbmachine.MultiLearnerTest.main(String\[\] args) — snapshot line 103
  - References: [dumbmachine.MultiLearnerTest.budgetExhaustionPausesNotBlocks](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.concurrentNamespaces](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.fourLearners](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.latchesAndLimits](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md), [dumbmachine.MultiLearnerTest.pauseOneWhileOthersProgress](dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md)
