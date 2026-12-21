<!-- Ratchet generated index; do not edit. -->
# dumbmachine::ui::SweepView

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/ui/SweepView.java](../../../../src/main/java/dumbmachine/ui/SweepView.java) (snapshot line 31)

Machine-owned active sweep (Phase 4): pick a budget and the sweep selects the experiments, judges them through the configured oracle, grows the frontier and recor
...\[excerpt omitted\]...
 selected (not silently the first), and an existing incomplete run in the context is resumed rather than always starting a fresh one.

Doxygen XML: [classdumbmachine\_1\_1ui\_1\_1\_sweep\_view.xml](../../doxygen/xml/classdumbmachine_1_1ui_1_1_sweep_view.xml)

## Related documentation

- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)
- [Integration completion correction — 2026-12-19](../../../INTEGRATION_COMPLETION.md)
- [Implementation status](../../../STATUS.md)

## SQL object mentions in current source

- [settings](../database/settings-cde0fb0dec.md) — source line 9
- [experiments](../database/experiments-8b2df81cc3.md) — source line 21
- [sentences](../database/sentences-523411ab0c.md) — source line 99
- [queries](../database/queries-07193df400.md) — source line 99
- [fragments](../database/fragments-d1525eb2d2.md) — source line 100
- [dm\_v2\_runs](../database/dm-v2-runs-c84d34cdff.md) — source line 217
- [dm\_v2\_pairs](../database/dm-v2-pairs-7c4d0b70e5.md) — source line 222
- [learners](../database/learners-dc2ae85746.md) — source line 232
- [colors](../database/colors-5f40adcebb.md) — source line 274
- [dm\_v2\_observations](../database/dm-v2-observations-73ed7ba95f.md) — source line 311
- [sentence\_tokens](../database/sentence-tokens-8b7076447d.md) — source line 313
- [dm\_v2\_queries](../database/dm-v2-queries-bd0cf395ff.md) — source line 319

## Tests mentioning this source symbol

- [src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java) — line 11
- [src/testfx/java/dumbmachine/GateSweepUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateSweepUiSmoke.java) — line 10

## Members

- dumbmachine.ui.SweepView.SweepView() — snapshot line 32
- record dumbmachine.ui.SweepView.Metadata(String contextKey, long epoch, long version, String oracleVersion) — snapshot line 322
  - Referenced by: [dumbmachine.ui.SweepView.metadata](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md)
- record dumbmachine.ui.SweepView.ContextConfig(String contextKey, long epoch, long version, long learnerId, int materializeLimit, List\< Long \> fragments, List\< Long \> queries, RuleInformedSweepModel.ColorClassifier classifier, ActiveSweep.Oracle oracle, String oracleVersion) — snapshot line 323
  - Referenced by: [dumbmachine.ui.SweepView.contextConfig](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md), [dumbmachine.ui.SweepView.openRun](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md)
- static void dumbmachine.ui.SweepView.injectScriptedProviders(ActiveSweep.Oracle oracle, LearningCoordinator.Author author, String oracleVersion) — snapshot line 36
  - Offline acceptance seam: shared with the primary Learn workflow via CoordinatorRuntime . Never a metric/mock on the live path.
  - References: [dumbmachine.learning.CoordinatorRuntime.injectScriptedProviders](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md)
- static void dumbmachine.ui.SweepView.clearScriptedProviders() — snapshot line 39
  - References: [dumbmachine.learning.CoordinatorRuntime.clearScriptedProviders](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md)
- static VBox dumbmachine.ui.SweepView.open(Executor worker, Path db) — snapshot line 43
  - References: [dumbmachine.ui.SweepView.metadata](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md)
  - Referenced by: [dumbmachine.app.DumbmachineApp.start](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md)
- static void dumbmachine.ui.SweepView.refreshSessionBudgetLabel(Path db, Label label, Executor worker) — snapshot line 198
  - References: [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.learning.SessionBudget.SessionBudget](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md)
- static String dumbmachine.ui.SweepView.renderCounts(ActiveSweep.Counts c) — snapshot line 209
- static long dumbmachine.ui.SweepView.openRun(Connection c, ActiveSweep sweep, ContextConfig cfg, int budget, int workers, int pool, double exploration, String oracleVersion) — snapshot line 215
  - Resume the newest incomplete run in the context, else create a fresh one.
  - References: [dumbmachine.ui.SweepView.ContextConfig](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md), [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- static boolean dumbmachine.ui.SweepView.resumed(Connection c, long runId) — snapshot line 221
  - References: [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- static Metadata dumbmachine.ui.SweepView.metadata(Path db) — snapshot line 226
  - FX-thread metadata only (no connection-bound classifier/oracle).
  - References: [dumbmachine.ui.SweepView.configuredHead](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md), [dumbmachine.learning.LearningContext.LearningContext](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md), [dumbmachine.ui.SweepView.Metadata](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.oracle.OpenRouterOracle.versionFor](dumbmachine-oracle-OpenRouterOracle-classdumbmachine-1-1oracle-1-1-ope-b7f3c8e77d.md)
  - Referenced by: [dumbmachine.ui.SweepView.open](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md)
- static ContextConfig dumbmachine.ui.SweepView.contextConfig(Connection c) — snapshot line 241
  - Build the full worker config on a live connection that stays open for the run.
  - References: [dumbmachine.ui.SweepView.confidences](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md), [dumbmachine.ui.SweepView.configuredLearner](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md), [dumbmachine.ui.SweepView.ContextConfig](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md), [dumbmachine.ui.SweepView.fragmentIds](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md), [dumbmachine.learning.LearningContext.LearningContext](dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md), [dumbmachine.generation.RuleBank.load](dumbmachine-generation-RuleBank-classdumbmachine-1-1generation-1-1-rul-143ee604ee.md), [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.learning.PredictionCache.Prediction](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.learning.PredictionCache.PredictionCache](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.ui.SweepView.queryIds](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md), [dumbmachine.learning.PredictionCache.rulesHash](dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md), [dumbmachine.persistence.Sql.string](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md), [dumbmachine.oracle.OpenRouterOracle.versionFor](dumbmachine-oracle-OpenRouterOracle-classdumbmachine-1-1oracle-1-1-ope-b7f3c8e77d.md)
- static PopulationStore.Learner dumbmachine.ui.SweepView.configuredLearner(List\< PopulationStore.Learner \> learners) — snapshot line 290
  - References: [dumbmachine.population.PopulationStore.Learner](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md)
  - Referenced by: [dumbmachine.ui.SweepView.configuredHead](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md), [dumbmachine.ui.SweepView.contextConfig](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md)
- static long dumbmachine.ui.SweepView.configuredHead(List\< PopulationStore.Learner \> learners) — snapshot line 299
  - References: [dumbmachine.ui.SweepView.configuredLearner](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md)
  - Referenced by: [dumbmachine.ui.SweepView.metadata](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md)
- static Map\< Long, Double \> dumbmachine.ui.SweepView.confidences(RuleBank.Bank bank) — snapshot line 302
  - Referenced by: [dumbmachine.ui.SweepView.contextConfig](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md)
- static List\< Long \> dumbmachine.ui.SweepView.fragmentIds(Connection c, String contextKey) — snapshot line 307
  - References: [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.ui.SweepView.contextConfig](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md)
- static List\< Long \> dumbmachine.ui.SweepView.queryIds(Connection c, String contextKey) — snapshot line 317
  - References: [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
  - Referenced by: [dumbmachine.ui.SweepView.contextConfig](dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md)
