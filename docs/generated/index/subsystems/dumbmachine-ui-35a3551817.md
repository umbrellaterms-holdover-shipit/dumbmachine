<!-- Ratchet generated index; do not edit. -->
# dumbmachine::ui

## Symbols

- [dumbmachine::ui::ChatView](../symbols/dumbmachine-ui-ChatView-classdumbmachine-1-1ui-1-1-chat-view-11ed212e12.md) (class, 6 members) — [src/main/java/dumbmachine/ui/ChatView.java](../../../../src/main/java/dumbmachine/ui/ChatView.java)
  - Gate F2 — the REAL integrated Chat (spec §3, §5-F2): a persistent JavaFX conversation view over the SAME common completion operation and telemetry as generation/r
...\[excerpt omitted\]...
ght request, and no provider call ever occurs on the reply path. A clearly-labeled laboratory fixture remains only for demonstration.
  - Members: BOUNDS, MAX\_SUFFIX\_TURNS, ChatView, Reply, completeOnce, open
- [dumbmachine::ui::GenerateView](../symbols/dumbmachine-ui-GenerateView-classdumbmachine-1-1ui-1-1-generate-view-11b063348e.md) (class, 3 members) — [src/main/java/dumbmachine/ui/GenerateView.java](../../../../src/main/java/dumbmachine/ui/GenerateView.java)
  - Simple Generate screen in the primary navigation: pick a learner (follow-latest head version), choose how many sentences, press Generate, and read the machine's o
...\[excerpt omitted\]...
istinct sentences, the shortfall is reported honestly — no canned text is ever substituted. The advanced Generator view is unchanged.
  - Members: MAX\_COUNT, GenerateView, open
- [dumbmachine::ui::GeneratorView](../symbols/dumbmachine-ui-GeneratorView-classdumbmachine-1-1ui-1-1-generator-view-b04a320e5e.md) (class, 2 members) — [src/main/java/dumbmachine/ui/GeneratorView.java](../../../../src/main/java/dumbmachine/ui/GeneratorView.java)
  - Members: GeneratorView, open
- [dumbmachine::ui::LearnView](../symbols/dumbmachine-ui-LearnView-classdumbmachine-1-1ui-1-1-learn-view-eab5b755fe.md) (class, 10 members) — [src/main/java/dumbmachine/ui/LearnView.java](../../../../src/main/java/dumbmachine/ui/LearnView.java)
  - Primary workflow: one machine, durable learning contexts, fresh heads on invalidation. The author-driven AAC cycle was retired (owner mandate 2026-12-19); the mac
...\[excerpt omitted\]...
t fresh control and shows the learner population as durable history under the current context. Database work stays off the FX thread.
  - Members: LearnView, Row, Snapshot, USD, queueStats, attribution, comparisonLines, injectScriptedProviders, clearScriptedProviders, open
- [dumbmachine::ui::LibraryViews](../symbols/dumbmachine-ui-LibraryViews-classdumbmachine-1-1ui-1-1-library-views-ec2c6016e0.md) (class, 15 members) — [src/main/java/dumbmachine/ui/LibraryViews.java](../../../../src/main/java/dumbmachine/ui/LibraryViews.java)
  - Bounded read-only inspectors and corpus import. All database work runs off the FX thread.
  - Members: executor, owner, db, PAGE\_SIZE, VIEWS, COLORS, SENTENCES, ARCHIVES, RULES, FILES, TRANSCRIPTS, View, LibraryViews, supports, open
- [dumbmachine::ui::ModelPicker](../symbols/dumbmachine-ui-ModelPicker-classdumbmachine-1-1ui-1-1-model-picker-592caac28b.md) (class, 8 members) — [src/main/java/dumbmachine/ui/ModelPicker.java](../../../../src/main/java/dumbmachine/ui/ModelPicker.java)
  - AnaCat-style editable model selector. Public catalog requests are explicit, never inference.
  - Members: choices, load, status, synthetic, ModelPicker, value, select, loadCatalog
- [dumbmachine::ui::OracleView](../symbols/dumbmachine-ui-OracleView-classdumbmachine-1-1ui-1-1-oracle-view-b0380462b5.md) (class, 3 members) — [src/main/java/dumbmachine/ui/OracleView.java](../../../../src/main/java/dumbmachine/ui/OracleView.java)
  - Persistent experiment control; reads application-wide credentials at dispatch.
  - Members: OracleView, open, format
- [dumbmachine::ui::PageShell](../symbols/dumbmachine-ui-PageShell-classdumbmachine-1-1ui-1-1-page-shell-9519a12935.md) (class, 3 members) — [src/main/java/dumbmachine/ui/PageShell.java](../../../../src/main/java/dumbmachine/ui/PageShell.java)
  - REAL\_CORPUS\_ACCEPTANCE P4 (responsive GUI): one shared page shell for application screens. A page fills the window WIDTH (fit-to-width) and scrolls VERTICALLY as 
...\[excerpt omitted\]...
cle Start/Pause/Resume/Stop bar) is hosted OUTSIDE the scrolled region so the primary controls stay reachable while the page scrolls.
  - Members: PageShell, wrap, stickyTop
- [dumbmachine::ui::PerformanceView](../symbols/dumbmachine-ui-PerformanceView-classdumbmachine-1-1ui-1-1-performance--71974106ea.md) (class, 5 members) — [src/main/java/dumbmachine/ui/PerformanceView.java](../../../../src/main/java/dumbmachine/ui/PerformanceView.java)
  - Members: PerformanceView, open, column, decimal, percent
- [dumbmachine::ui::SettingsView](../symbols/dumbmachine-ui-SettingsView-classdumbmachine-1-1ui-1-1-settings-view-48f8a68554.md) (class, 3 members) — [src/main/java/dumbmachine/ui/SettingsView.java](../../../../src/main/java/dumbmachine/ui/SettingsView.java)
  - Members: SettingsView, open
- [dumbmachine::ui::SweepView](../symbols/dumbmachine-ui-SweepView-classdumbmachine-1-1ui-1-1-sweep-view-0709f4e0f1.md) (class, 17 members) — [src/main/java/dumbmachine/ui/SweepView.java](../../../../src/main/java/dumbmachine/ui/SweepView.java)
  - Machine-owned active sweep (Phase 4): pick a budget and the sweep selects the experiments, judges them through the configured oracle, grows the frontier and recor
...\[excerpt omitted\]...
 selected (not silently the first), and an existing incomplete run in the context is resumed rather than always starting a fresh one.
  - Members: SweepView, Metadata, ContextConfig, injectScriptedProviders, clearScriptedProviders, open, refreshSessionBudgetLabel, renderCounts, openRun, resumed, metadata, contextConfig, configuredLearner, configuredHead, confidences, fragmentIds, queryIds
- [dumbmachine::ui::TelemetryControls](../symbols/dumbmachine-ui-TelemetryControls-classdumbmachine-1-1ui-1-1-telemetry--462778bf79.md) (class, 3 members) — [src/main/java/dumbmachine/ui/TelemetryControls.java](../../../../src/main/java/dumbmachine/ui/TelemetryControls.java)
  - Members: TelemetryControls, create, openFolder

## Related documentation

- [Audit and removal plan — unified fragment/color/production machine](../../../AUDIT_REMOVAL_PLAN.md)
- [DumbMachine — restore bidirectional learning with executable colors](../../../BIDIRECTIONAL_RULE_LEARNING.md)
- [OpenCode work order — Crimson Panda multi-learner repair](../../../CRIMSON_PANDA_REPAIR_PLAN.md)
- [DumbMachine domain generalization — architecture plan](../../../DOMAIN_GENERALIZATION_PLAN.md)
- [Gate G2 — corrected owner handoff (§7)](../../../GATE_G2_OWNER_HANDOFF.md)
- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)
- [Integration completion correction — 2026-12-19](../../../INTEGRATION_COMPLETION.md)
- [Asynchronous learner population — implementation specification](../../../MULTI_LEARNER_SPEC.md)
- [Real-corpus operational acceptance: scale, observability, responsive UI](../../../REAL_CORPUS_ACCEPTANCE.md)
- [Standalone completion: playable online learning and outstanding defects](../../../STANDALONE_ONLINE_LEARNING_COMPLETION.md)
- [Implementation status](../../../STATUS.md)
- [Stale / Contradictory Claims from Historical Notes vs Current Code](../../../ratchet/gaps/05-historical-claims-vs-code.md)
- [Responsive JavaFX UI Assertions and Thresholds](../../../ratchet/knowledge/04-responsive-ui.md)

## SQL object mentions

- [archive\_message\_occurrences](../database/archive-message-occurrences-1164425447.md)
- [archive\_messages](../database/archive-messages-f697724781.md)
- [benchmark\_runs](../database/benchmark-runs-9c79e5d276.md)
- [budget\_renewals](../database/budget-renewals-8db69cc85a.md)
- [chat\_messages](../database/chat-messages-5346bab86a.md)
- [colors](../database/colors-5f40adcebb.md)
- [conversations](../database/conversations-5c0dc93918.md)
- [corpus\_sources](../database/corpus-sources-8e1383afa8.md)
- [derivations](../database/derivations-4008117351.md)
- [dm\_v2\_observations](../database/dm-v2-observations-73ed7ba95f.md)
- [dm\_v2\_pairs](../database/dm-v2-pairs-7c4d0b70e5.md)
- [dm\_v2\_queries](../database/dm-v2-queries-bd0cf395ff.md)
- [dm\_v2\_runs](../database/dm-v2-runs-c84d34cdff.md)
- [experiment\_candidates](../database/experiment-candidates-26af1d5b59.md)
- [experiments](../database/experiments-8b2df81cc3.md)
- [fragments](../database/fragments-d1525eb2d2.md)
- [grammar\_versions](../database/grammar-versions-d209d25486.md)
- [hypotheses](../database/hypotheses-3eb74861c9.md)
- [improvement\_cycles](../database/improvement-cycles-d5e931a50c.md)
- [improvement\_sessions](../database/improvement-sessions-75d1338e12.md)
- [learners](../database/learners-dc2ae85746.md)
- [observations](../database/observations-bfc5a6b45b.md)
- [oracle\_attempts](../database/oracle-attempts-a78e69d2a1.md)
- [oracle\_configs](../database/oracle-configs-20a24b747f.md)
- [productions](../database/productions-1754e706ee.md)
- [quarantine\_history](../database/quarantine-history-ab1812063d.md)
- [queries](../database/queries-07193df400.md)
- [reservation\_ledger](../database/reservation-ledger-4ac9612416.md)
- [sentence\_tokens](../database/sentence-tokens-8b7076447d.md)
- [sentences](../database/sentences-523411ab0c.md)
- [settings](../database/settings-cde0fb0dec.md)
- [source\_files](../database/source-files-b2983be8c3.md)
- [source\_sentences](../database/source-sentences-2575a68cc2.md)
- [tokens](../database/tokens-c51e455b41.md)
- [version\_memberships](../database/version-memberships-50583d2c85.md)
- [version\_productions](../database/version-productions-dc40c785fe.md)

## Tests mentioning source symbols

- [src/testfx/java/dumbmachine/GateEUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateEUiSmoke.java)
- [src/testfx/java/dumbmachine/GateFUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateFUiSmoke.java)
- [src/testfx/java/dumbmachine/GateGenerateUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateGenerateUiSmoke.java)
- [src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java)
- [src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java)
- [src/testfx/java/dumbmachine/GateLearnUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnUiSmoke.java)
- [src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java)
- [src/testfx/java/dumbmachine/GateSweepUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateSweepUiSmoke.java)
