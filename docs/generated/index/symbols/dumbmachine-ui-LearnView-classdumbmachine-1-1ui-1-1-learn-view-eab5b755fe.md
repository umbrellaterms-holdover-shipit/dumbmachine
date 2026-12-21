<!-- Ratchet generated index; do not edit. -->
# dumbmachine::ui::LearnView

Doxygen snapshot: external snapshot — freshness unverified. Source is authoritative.

Source: [src/main/java/dumbmachine/ui/LearnView.java](../../../../src/main/java/dumbmachine/ui/LearnView.java) (snapshot line 32)

Primary workflow: one machine, durable learning contexts, fresh heads on invalidation. The author-driven AAC cycle was retired (owner mandate 2026-12-19); the mac
...\[excerpt omitted\]...
t fresh control and shows the learner population as durable history under the current context. Database work stays off the FX thread.

Doxygen XML: [classdumbmachine\_1\_1ui\_1\_1\_learn\_view.xml](../../doxygen/xml/classdumbmachine_1_1ui_1_1_learn_view.xml)

## Related documentation

- [DumbMachine — restore bidirectional learning with executable colors](../../../BIDIRECTIONAL_RULE_LEARNING.md)
- [OpenCode work order — Crimson Panda multi-learner repair](../../../CRIMSON_PANDA_REPAIR_PLAN.md)
- [DumbMachine domain generalization — architecture plan](../../../DOMAIN_GENERALIZATION_PLAN.md)
- [Asynchronous learner population — implementation specification](../../../MULTI_LEARNER_SPEC.md)
- [Real-corpus operational acceptance: scale, observability, responsive UI](../../../REAL_CORPUS_ACCEPTANCE.md)
- [Implementation status](../../../STATUS.md)
- [Stale / Contradictory Claims from Historical Notes vs Current Code](../../../ratchet/gaps/05-historical-claims-vs-code.md)
- [Responsive JavaFX UI Assertions and Thresholds](../../../ratchet/knowledge/04-responsive-ui.md)

## SQL object mentions in current source

- [settings](../database/settings-cde0fb0dec.md) — source line 8
- [experiments](../database/experiments-8b2df81cc3.md) — source line 52
- [colors](../database/colors-5f40adcebb.md) — source line 52
- [queries](../database/queries-07193df400.md) — source line 74
- [learners](../database/learners-dc2ae85746.md) — source line 127
- [quarantine\_history](../database/quarantine-history-ab1812063d.md) — source line 197
- [budget\_renewals](../database/budget-renewals-8db69cc85a.md) — source line 301
- [sentences](../database/sentences-523411ab0c.md) — source line 476
- [tokens](../database/tokens-c51e455b41.md) — source line 477
- [improvement\_sessions](../database/improvement-sessions-75d1338e12.md) — source line 484
- [improvement\_cycles](../database/improvement-cycles-d5e931a50c.md) — source line 546
- [benchmark\_runs](../database/benchmark-runs-9c79e5d276.md) — source line 547
- [oracle\_attempts](../database/oracle-attempts-a78e69d2a1.md) — source line 549
- [observations](../database/observations-bfc5a6b45b.md) — source line 549
- [experiment\_candidates](../database/experiment-candidates-26af1d5b59.md) — source line 552
- [reservation\_ledger](../database/reservation-ledger-4ac9612416.md) — source line 560

## Tests mentioning this source symbol

- [src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java) — line 10
- [src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java) — line 10
- [src/testfx/java/dumbmachine/GateLearnUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnUiSmoke.java) — line 7
- [src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java) — line 13

## Members

- dumbmachine.ui.LearnView.LearnView() — snapshot line 33
- record dumbmachine.ui.LearnView.Row(long learner, String name, String state, long head, String contextKey, String detail, String spend) — snapshot line 34
  - Referenced by: [dumbmachine.ui.LearnView.open](dumbmachine-ui-LearnView-classdumbmachine-1-1ui-1-1-learn-view-eab5b755fe.md)
- record dumbmachine.ui.LearnView.Snapshot(String context, long epoch, List\< Row \> rows, String ledger, String evidence, String corpus, String models, String status, List\< String \> comparison, int archived, int persistedSessionLimit) — snapshot line 35
- static String dumbmachine.ui.LearnView.USD(long micros) — snapshot line 37
- static long\[\] dumbmachine.ui.LearnView.queueStats(Connection c, long learner) — snapshot line 545
  - References: [dumbmachine.persistence.Sql.prepare](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- static long dumbmachine.ui.LearnView.attribution(Connection c, long learner) — snapshot line 557
  - References: [dumbmachine.persistence.Sql.number](dumbmachine-persistence-Sql-classdumbmachine-1-1persistence-1-1-sql-76a27c8e80.md)
- static List\< String \> dumbmachine.ui.LearnView.comparisonLines(Connection c) — snapshot line 562
  - References: [dumbmachine.population.PopulationCompare.PopulationCompare](dumbmachine-population-PopulationCompare-classdumbmachine-1-1populatio-9101c2148f.md)
- static void dumbmachine.ui.LearnView.injectScriptedProviders(ActiveSweep.Oracle oracle, LearningCoordinator.Author author, String oracleVersion) — snapshot line 43
  - Offline acceptance seam: shared with the Sweep workflow via CoordinatorRuntime . The primary Learn workflow runs the same production coordinator/spec path; inject
...\[excerpt omitted\]...
ace ONLY the external inference boundary and are consumed (cleared) by the next continuous run. Never a metric/mock on the live path.
  - References: [dumbmachine.learning.CoordinatorRuntime.injectScriptedProviders](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md)
  - Referenced by: [dumbmachine.GateResponsiveUiSmoke.main](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md)
- static void dumbmachine.ui.LearnView.clearScriptedProviders() — snapshot line 46
  - References: [dumbmachine.learning.CoordinatorRuntime.clearScriptedProviders](dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md)
  - Referenced by: [dumbmachine.GateResponsiveUiSmoke.main](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md)
- static javafx.scene.Parent dumbmachine.ui.LearnView.open(Executor worker, Path db, Consumer\< String \> navigate) — snapshot line 50
  - References: [dumbmachine.learning.SessionBudget.DEFAULT\_LIMIT](dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md), [dumbmachine.persistence.Database.open](dumbmachine-persistence-Database-classdumbmachine-1-1persistence-1-1-d-81bf6896e0.md), [dumbmachine.population.PopulationStore.PopulationStore](dumbmachine-population-PopulationStore-classdumbmachine-1-1population--a1f0ddaba7.md), [dumbmachine.ui.LearnView.Row](dumbmachine-ui-LearnView-classdumbmachine-1-1ui-1-1-learn-view-eab5b755fe.md), [dumbmachine.ui.PageShell.stickyTop](dumbmachine-ui-PageShell-classdumbmachine-1-1ui-1-1-page-shell-9519a12935.md)
  - Referenced by: [dumbmachine.GateResponsiveUiSmoke.main](dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md), [dumbmachine.app.DumbmachineApp.start](dumbmachine-app-DumbmachineApp-classdumbmachine-1-1app-1-1-dumbmachine-5e421cb7f5.md)
