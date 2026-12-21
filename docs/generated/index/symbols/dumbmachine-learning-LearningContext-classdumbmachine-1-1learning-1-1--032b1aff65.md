<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning::LearningContext

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/learning/LearningContext.java](../../../../src/main/java/dumbmachine/learning/LearningContext.java) (snapshot line 20)

Durable invalidation context (mandate §5 / plan §6). The epoch lives in the settings table under EPOCH\_KEY ; every dm\_v2 table and learner head is scoped by a con
...\[excerpt omitted\]...
d by the fresh context. A writer that captured an older context fails its region check and can never write into fresh learning state.

Doxygen XML: [classdumbmachine\_1\_1learning\_1\_1\_learning\_context.xml](../../doxygen/xml/classdumbmachine_1_1learning_1_1_learning_context.xml)

## Related documentation

- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)
- [Implementation status](../../../STATUS.md)
- [docs/ratchet INDEX](../../../ratchet/INDEX.md)
- [docs/ratchet INDEX](../../../ratchet/README.md)
- [REAL\_CORPUS\_ACCEPTANCE P2: Safe Controls Lifecycle Verification](../../../ratchet/gaps/02-safe-controls-lifecycle.md)
- [Stale / Contradictory Claims from Historical Notes vs Current Code](../../../ratchet/gaps/05-historical-claims-vs-code.md)
- [Context Invalidation / Reset (LearningContext)](../../../ratchet/knowledge/02-context-invalidation.md)

## SQL object mentions in current source

- [settings](../database/settings-cde0fb0dec.md) — source line 10
- [quarantine\_history](../database/quarantine-history-ab1812063d.md) — source line 14
- [learners](../database/learners-dc2ae85746.md) — source line 72
- [grammar\_versions](../database/grammar-versions-d209d25486.md) — source line 88

## Tests mentioning this source symbol

- [src/test/java/dumbmachine/LearningContextTest.java](../../../../src/test/java/dumbmachine/LearningContextTest.java) — line 4
- [src/test/java/dumbmachine/QuerySubstrateTest.java](../../../../src/test/java/dumbmachine/QuerySubstrateTest.java) — line 129
- [src/test/java/dumbmachine/RealCorpusScaleAcceptanceTest.java](../../../../src/test/java/dumbmachine/RealCorpusScaleAcceptanceTest.java) — line 93

## Members

- final String dumbmachine.learning.LearningContext.EPOCH\_KEY — snapshot line 21
  - Referenced by: [dumbmachine.learning.LearningContext.epoch](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md), [dumbmachine.learning.LearningContext.resetInTransaction](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md)
- final String dumbmachine.learning.LearningContext.DEFAULT\_CONTEXT — snapshot line 22
- final Connection dumbmachine.learning.LearningContext.c — snapshot line 23
  - Referenced by: [dumbmachine.learning.LearningContext.epoch](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md), [dumbmachine.learning.LearningContext.LearningContext](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md), [dumbmachine.learning.LearningContext.reset](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md), [dumbmachine.learning.LearningContext.resetInTransaction](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md)
- dumbmachine.learning.LearningContext.LearningContext(Connection c) — snapshot line 24
  - References: [dumbmachine.learning.LearningContext.c](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md)
  - Referenced by: [dumbmachine.ui.SweepView.contextConfig](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md), [dumbmachine.LearningContextTest.main](dumbmachine-LearningContextTest-classdumbmachine-1-1-learning-context--84f9e6e3b9.md), [dumbmachine.QuerySubstrateTest.main](dumbmachine-QuerySubstrateTest-classdumbmachine-1-1-query-substrate-te-03d31ca9f4.md), [dumbmachine.RealCorpusScaleAcceptanceTest.main](dumbmachine-RealCorpusScaleAcceptanceTest-classdumbmachine-1-1-real-co-0e92277802.md), [dumbmachine.ui.SweepView.metadata](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md), [dumbmachine.learning.LearningCoordinator.runCycle](dumbmachine-learning-LearningCoordinator-classdumbmachine-1-1learning--5ad9534eb1.md), [dumbmachine.learning.CoordinatorRuntime.spec](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md)
- long dumbmachine.learning.LearningContext.epoch() — snapshot line 29
  - Current monotonic epoch (0 when the settings row is absent).
  - References: [dumbmachine.learning.LearningContext.c](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md), [dumbmachine.learning.LearningContext.EPOCH\_KEY](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.learning.LearningContext.context](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md), [dumbmachine.learning.LearningContext.current](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md), [dumbmachine.learning.LearningContext.Reset](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md), [dumbmachine.learning.LearningContext.resetInTransaction](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md)
- String dumbmachine.learning.LearningContext.current() — snapshot line 35
  - Current context key of this database.
  - References: [dumbmachine.learning.LearningContext.context](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md), [dumbmachine.learning.LearningContext.epoch](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md)
  - Referenced by: [dumbmachine.population.PopulationStore.addLearner](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.learning.LearningContext.capture](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md), [dumbmachine.population.PopulationStore.ensureLearnerCount](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.learning.LearningContext.fence](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md), [dumbmachine.population.PopulationStore.requireCurrentContext](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md)
- String dumbmachine.learning.LearningContext.capture() — snapshot line 38
  - Capture the current context so a later fence(String) can detect invalidation.
  - References: [dumbmachine.learning.LearningContext.current](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md)
- void dumbmachine.learning.LearningContext.fence(String captured) — snapshot line 44
  - Region check for writers: throws when the writer's captured context is not the context now current (the learning context was invalidated after capture). A stale writer therefore records results as history only and can never write into fresh learning state. Call before every durable write in a worker session.
  - References: [dumbmachine.learning.LearningContext.current](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md)
- record dumbmachine.learning.LearningContext.Reset(long epoch, String contextKey, long previousEpoch, List\< Long \> freshHeads, int archivedRows) — snapshot line 52
  - References: [dumbmachine.learning.LearningContext.epoch](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md)
  - Referenced by: [dumbmachine.learning.LearningContext.reset](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md), [dumbmachine.learning.LearningContext.resetInTransaction](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md)
- Reset dumbmachine.learning.LearningContext.reset(String reason) — snapshot line 58
  - Invalidate learning and start fresh. Archives current learned state (learner heads, in-flight learner states, unsealed authored work) to quarantine\_history under 
...\[excerpt omitted\]...
aled head for every learner from the preserved root under the new context. No rows are deleted; corpus and provenance stay untouched.
  - References: [dumbmachine.learning.LearningContext.c](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md), [dumbmachine.learning.LearningContext.Reset](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md), [dumbmachine.learning.LearningContext.resetInTransaction](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md), [dumbmachine.persistence.Sql.transaction](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- Reset dumbmachine.learning.LearningContext.resetInTransaction(String reason) — snapshot line 61
  - References: [dumbmachine.learning.LearningContext.c](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md), [dumbmachine.learning.LearningContext.context](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md), [dumbmachine.learning.LearningContext.epoch](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md), [dumbmachine.learning.LearningContext.EPOCH\_KEY](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md), [dumbmachine.telemetry.SessionTelemetry.event](dumbmachine-telemetry-SessionTelemetry-classdumbmachine-1-1telemetry-1-8e5ca0db38.md), [dumbmachine.production.GrammarStore.GrammarStore](dumbmachine-production-GrammarStore-classdumbmachine-1-1production-1-1-d5cc096939.md), [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.learning.LearningContext.Reset](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md), [dumbmachine.persistence.Sql.update](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.learning.LearningContext.reset](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md)
- static String dumbmachine.learning.LearningContext.context(long epoch) — snapshot line 26
  - References: [dumbmachine.learning.LearningContext.epoch](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md)
  - Referenced by: [dumbmachine.learning.LearningContext.current](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md), [dumbmachine.learning.LearningContext.resetInTransaction](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md)
