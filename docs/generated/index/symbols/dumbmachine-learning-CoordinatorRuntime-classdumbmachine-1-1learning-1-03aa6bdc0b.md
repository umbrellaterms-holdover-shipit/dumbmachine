<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning::CoordinatorRuntime

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/learning/CoordinatorRuntime.java](../../../../src/main/java/dumbmachine/learning/CoordinatorRuntime.java) (snapshot line 22)

Shared production runtime hooks for the LearningCoordinator , used by BOTH the primary Learn workflow and the diagnostic Sweep screen (STANDALONE P1): they drive 
...\[excerpt omitted\]...
fier/oracle/author are built on the caller's live, worker-owned connection (never a connection that is closed when metadata is read).

Doxygen XML: [classdumbmachine\_1\_1learning\_1\_1\_coordinator\_runtime.xml](../../doxygen/xml/classdumbmachine_1_1learning_1_1_coordinator_runtime.xml)

## Related documentation

- [Real-corpus operational acceptance: scale, observability, responsive UI](../../../REAL_CORPUS_ACCEPTANCE.md)
- [Implementation status](../../../STATUS.md)
- [Stale / Contradictory Claims from Historical Notes vs Current Code](../../../ratchet/gaps/05-historical-claims-vs-code.md)
- [Responsive JavaFX UI Assertions and Thresholds](../../../ratchet/knowledge/04-responsive-ui.md)

## SQL object mentions in current source

- [settings](../database/settings-cde0fb0dec.md) — source line 9
- [learners](../database/learners-dc2ae85746.md) — source line 43
- [fragments](../database/fragments-d1525eb2d2.md) — source line 98
- [colors](../database/colors-5f40adcebb.md) — source line 107
- [sentence\_tokens](../database/sentence-tokens-8b7076447d.md) — source line 113
- [sentences](../database/sentences-523411ab0c.md) — source line 115
- [dm\_v2\_observations](../database/dm-v2-observations-73ed7ba95f.md) — source line 117

## Tests mentioning this source symbol

- [src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java) — line 7

## Members

- volatile ActiveSweep.Oracle dumbmachine.learning.CoordinatorRuntime.scriptedOracle — snapshot line 29
  - Optional offline-acceptance seam (consumed once per spec build): inject scripted providers at the external inference boundary so the production coordinator is driven through the real UI without any provider call. When empty, the configured adapters are used. Never a metric/mock on the live path.
  - Referenced by: [dumbmachine.learning.CoordinatorRuntime.clearScriptedProviders](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md), [dumbmachine.learning.CoordinatorRuntime.hasScriptedOracle](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md), [dumbmachine.learning.CoordinatorRuntime.injectScriptedProviders](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md), [dumbmachine.learning.CoordinatorRuntime.spec](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md)
- volatile LearningCoordinator.Author dumbmachine.learning.CoordinatorRuntime.scriptedAuthor — snapshot line 30
  - Referenced by: [dumbmachine.learning.CoordinatorRuntime.clearScriptedProviders](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md), [dumbmachine.learning.CoordinatorRuntime.injectScriptedProviders](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md)
- volatile String dumbmachine.learning.CoordinatorRuntime.scriptedOracleVersion — snapshot line 31
  - Referenced by: [dumbmachine.learning.CoordinatorRuntime.clearScriptedProviders](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md), [dumbmachine.learning.CoordinatorRuntime.injectScriptedProviders](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md), [dumbmachine.learning.CoordinatorRuntime.spec](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md)
- dumbmachine.learning.CoordinatorRuntime.CoordinatorRuntime() — snapshot line 23
- static void dumbmachine.learning.CoordinatorRuntime.injectScriptedProviders(ActiveSweep.Oracle oracle, LearningCoordinator.Author author, String oracleVersion) — snapshot line 32
  - References: [dumbmachine.learning.CoordinatorRuntime.scriptedAuthor](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md), [dumbmachine.learning.CoordinatorRuntime.scriptedOracle](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md), [dumbmachine.learning.CoordinatorRuntime.scriptedOracleVersion](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md)
  - Referenced by: [dumbmachine.ui.LearnView.injectScriptedProviders](dumbmachine-ui-LearnView-classdumbmachine-1-1ui-1-1-learn-view-eab5b755fe.md), [dumbmachine.ui.SweepView.injectScriptedProviders](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md)
- static void dumbmachine.learning.CoordinatorRuntime.clearScriptedProviders() — snapshot line 35
  - References: [dumbmachine.learning.CoordinatorRuntime.scriptedAuthor](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md), [dumbmachine.learning.CoordinatorRuntime.scriptedOracle](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md), [dumbmachine.learning.CoordinatorRuntime.scriptedOracleVersion](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md)
  - Referenced by: [dumbmachine.ui.LearnView.clearScriptedProviders](dumbmachine-ui-LearnView-classdumbmachine-1-1ui-1-1-learn-view-eab5b755fe.md), [dumbmachine.ui.SweepView.clearScriptedProviders](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md)
- static PopulationStore.Learner dumbmachine.learning.CoordinatorRuntime.configuredLearner(Connection c) — snapshot line 41
  - Resolve the active learner deterministically (not silently the first row).
  - References: [dumbmachine.population.PopulationStore.Learner](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md)
  - Referenced by: [dumbmachine.learning.CoordinatorRuntime.spec](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md)
- static LearningCoordinator.Spec dumbmachine.learning.CoordinatorRuntime.spec(Connection c, int budget, int workers, double exploration, int pool, int maxTasks, String oracleVersion) — snapshot line 54
  - Build the full coordinator spec on a live, worker-owned connection (stays open for the whole run). Returns null when no active learner/context is available.
  - References: [dumbmachine.learning.CoordinatorRuntime.configuredLearner](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md), [dumbmachine.oracle.OpenRouterOracle.criterionFor](dumbmachine-oracle-OpenRouterOracle-classdumbmachine-1-1oracle-1-1-ope-b7f3c8e77d.md), [dumbmachine.oracle.OpenRouterOracle.forVersion](dumbmachine-oracle-OpenRouterOracle-classdumbmachine-1-1oracle-1-1-ope-b7f3c8e77d.md), [dumbmachine.learning.EvidenceStoreV2.Judgment.INVALID](dumbmachine-learning-EvidenceStoreV2-Judgment-enumdumbmachine-1-1learn-d2a4e416c7.md), [dumbmachine.learning.LearningContext.LearningContext](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md), [dumbmachine.learning.CoordinatorRuntime.model](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md), [dumbmachine.learning.EvidenceStore.Query](dumbmachine-learning-EvidenceStore-classdumbmachine-1-1learning-1-1-ev-6776d4aa76.md), [dumbmachine.learning.CoordinatorRuntime.scriptedOracle](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md), [dumbmachine.learning.CoordinatorRuntime.scriptedOracleVersion](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md), [dumbmachine.learning.SessionBudget.SessionBudget](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md), [dumbmachine.oracle.OpenRouterOracle.setAttemptGate](dumbmachine-oracle-OpenRouterOracle-classdumbmachine-1-1oracle-1-1-ope-b7f3c8e77d.md), [dumbmachine.learning.LearningCoordinator.Spec](dumbmachine-learning-LearningCoordinator-classdumbmachine-1-1learning--5ad9534eb1.md), [dumbmachine.learning.EvidenceStoreV2.Judgment.UNCERTAIN](dumbmachine-learning-EvidenceStoreV2-Judgment-enumdumbmachine-1-1learn-d2a4e416c7.md), [dumbmachine.learning.EvidenceStoreV2.Judgment.VALID](dumbmachine-learning-EvidenceStoreV2-Judgment-enumdumbmachine-1-1learn-d2a4e416c7.md), [dumbmachine.oracle.OpenRouterOracle.versionFor](dumbmachine-oracle-OpenRouterOracle-classdumbmachine-1-1oracle-1-1-ope-b7f3c8e77d.md)
- static boolean dumbmachine.learning.CoordinatorRuntime.hasScriptedOracle() — snapshot line 38
  - References: [dumbmachine.learning.CoordinatorRuntime.scriptedOracle](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md)
- static RuleInformedSweepModel dumbmachine.learning.CoordinatorRuntime.model(Connection c, String contextKey, long version, String oracleVersion) — snapshot line 88
  - References: [dumbmachine.learning.CoordinatorRuntime.confidences](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md), [dumbmachine.generation.RuleBank.load](dumbmachine-generation-RuleBank-classdumbmachine-1-1generation-1-1-rul-143ee604ee.md), [dumbmachine.learning.PredictionCache.Prediction](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.learning.PredictionCache.PredictionCache](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.learning.PredictionCache.rulesHash](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.persistence.Sql.string](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.learning.CoordinatorRuntime.spec](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md)
- static Map\< Long, Double \> dumbmachine.learning.CoordinatorRuntime.confidences(RuleBank.Bank bank) — snapshot line 121
  - Referenced by: [dumbmachine.learning.CoordinatorRuntime.model](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md)
