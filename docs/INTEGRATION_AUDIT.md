# Integration completion — call-path audit & implementation checklist

**Historical component/plumbing audit, not standalone acceptance.** Subsequent source inspection and owner GUI testing reopened acceptance; see the controlling [STANDALONE_COMPLETION.md](STANDALONE_COMPLETION.md) and current STATUS. Despite reported offline gates, key requirements remain unverified or incorrect (including fixture grammar in coordinator tests, bounded acquisition, exact rule identity, continuous primary Learn workflow, and learned generation). Preserve the original report below for traceability; its completion assertions are superseded.

Controlling follow-up: [INTEGRATION_COMPLETION.md](INTEGRATION_COMPLETION.md) (2026-12-19), which supersedes
component "Complete" status. This audit ties each confirmed defect and each required production behavior to the
actual production symbols that must be connected/corrected. It is the evidence-linked working checklist; the
ledger of what has actually been done/verified lives in [STATUS.md](STATUS.md). P0–P8 remain component history and
are **not** acceptance.

**Execution status (2026-12-19): checklist executed and acceptance passed offline.** Every row of §1 is
addressed by production symbols shipped this round (`LearningCoordinator`, `CorpusBootstrap`, `RuleTaskService`
holdout-split-before-author + scored-rule identity + CAS promotion, `MachineCompose`, lazy `PredictionCache`
classification in the sweep model and `Generator`, `SweepView` orchestration); §3 acceptance items 1–6 are the
actually-run gates recorded in [STATUS.md](STATUS.md) (CoordinatorWalk 4.7 s, CoordinatorTest 5.1 s, full suite
28/28, five real-FX smokes incl. the Sweep/coordinator gate). Root-cause defect found and fixed while closing the
loop: the active sweep planned already-observed pairs and spun forever at 44/48 (see STATUS root-cause note).
This audit remains the requirement trace for maintenance; it is not a live acceptance log.

## 1. Confirmed defects (INTEGRATION_COMPLETION §1) → production path to fix

| # | Defect | Production symbols | Required correction |
|---|--------|--------------------|---------------------|
| 1 | `SweepView` runs only `ActiveSweep`; never invokes miner / rule-test / task / author / score / promote / COMPOSE | `ui/SweepView.java`, `learning/ActiveSweep.java`, `constraints/{GrammarMiner,RuleTestFactory,RuleTaskService}.java`, `author/OpenRouterAuthor.java` | One continuous machine-owned loop: sweep → mine → task → author → score → promote → COMPOSE → head update → re-acquire. |
| 2 | Cold start: fragment pool from `dm_v2_observations` (empty on fresh context); queries gathered before online materialization; no corpus-backed population | `learning/QueryStore.java`, `learning/EvidenceStoreV2.java`, `corpus/CorpusImporter.java`, `learning/LearningContext.java` | On import/lazy init of an active context, derive exact fragment candidates + one-hole queries from TRAIN material; seed original-hole PROVENANCE evidence (zero oracle). |
| 3 | Classifier captures a connection closed when `contextConfig` returns; no live context/head refresh; first learner silently used | `ui/SweepView.java#contextConfig`, `learning/PredictionCache.java`, `learning/RuleInformedSweepModel.java` | Worker-owned connection with current context/head; refresh derived caches on evidence/head change; select the configured learner. |
| 4 | `RuleTaskService.open` returns all samples; `score` splits afterwards (holdout exposed, not durable); score uses empty facts + labels all non-VALID negative + ignores train | `constraints/RuleTaskService.java`, `constraints/RuleTestFactory.java` | Persist train/holdout split **before** author request; holdout absent from brief/feedback; score with compatible dependencies + measured balanced accuracy over train; refine on dev. |
| 5 | `promote` accepts authoring+scored states, no improvement check, no scored-rule identity / head CAS / ownership | `constraints/RuleTaskService.java#promote`, `population/PopulationStore.java`, `production/GrammarStore.java` | Promotion only from a successful, durably recorded matching scored submission; atomic context/head CAS; exact rule identity; target ownership. |
| 6 | `RuleTestFactory` allocates a color but never mechanically builds the COMPOSE rule from resolved query material | `constraints/RuleTestFactory.java`, `clips/CompositionRule.java`, `generation/SentenceGenerator.java` | Once a supported query resolves to a target color, the machine emits the byte-exact COMPOSE production (left material + colored slot + right material). |
| 7 | `Generator` seeds only from explicit `version_memberships`; doesn't lazily apply learned CLASSIFY predicates to unseen fragments | `generation/Generator.java`, `learning/PredictionCache.java`, `generation/Mechanics.java` | Lazily classify eligible raw fragments/new compositions via PredictionCache; distinguish observed vs inferred basis; never auto-label. |
| 8 | Criterion/rubric/oracle identity defaulted, not query-specific; online material not re-homed meaningfully | `learning/OnlineMaterializer.java`, `learning/ActiveSweep.java`, `learning/EvidenceStoreV2.java` | Query-specific criterion/rubric/oracle; online contributions become real experiments through the coordinator with exact contexts. |

## 2. Production critical path to build (INTEGRATION_COMPLETION §2)

- **Cold start / corpus & lifecycle (§2.A):** derive fragment candidates + one-hole query frames from TRAIN corpus
  (incl. multi-token spans); seed original-hole VALID PROVENANCE evidence; pools independent of observations;
  bootstrap/exploration lane; one shared coordinator service (headless-callable + JavaFX UI); worker-owned
  connections; budget/lock/telemetry; distinct states (no key / no eligible work / paused / exhausted / complete /
  failed).
- **Close the loop (§2.B):** acquisition → mine → evidence-derived tasks → narrow code-only author requests →
  validate/execute/score with real CLIPS → promote/refine/reject by machine policy → update head → new predictions
  feed acquisition. Persist the holdout split before the author request; scoring uses dependencies + train; CAS
  promotion; machine emits COMPOSE rules.
- **Colors operational everywhere (§2.C):** lazy executable color predicates over bounded eligible fragments;
  feed inferred colors to CLIPS composition; basis bookkeeping; Generate/recognize/completion/Chat all resolve the
  learned head; no paid calls on generation.

## 3. Acceptance (INTEGRATION_COMPLETION §3) — one end-to-end run through the production coordinator

1. Import ordinary TRAIN corpus via normal importer (retain after invalidate); fresh empty head; verify raw
   fragments, exact one-hole queries, provenance, eligible bootstrap probes; both axes + subsequent batches.
2. Machine selects/dispatches novel substitutions; scripted oracle judges actual rendered substitutions; budget/
   settlement, pause/resume/restart, dedupe, context isolation, stale-worker fencing.
3. Same run: mine evidence, allocate color, durably split task, invoke author adapter, execute real rule code,
   decide promotion from measured evidence (include a non-improving submission + a useful one), hidden holdout,
   no arbitrary promotion, no wrong-head/context mutation, rule generalizes; machine creates a query-backed COMPOSE
   rule without author grammar input.
4. Under new head: an unseen eligible fragment derives a useful color by the learned predicate without a new
   author/oracle call, and works in a subsequent query/slot; observe new rule-informed acquisition.
5. Ordinary Generate uses the learned head → a real complete sentence composition with traceable slot basis and
   learned punctuation; new material relative to the original query; recognition/completion/Chat reflect the
   learned head; online material reaches real acquisition. No hand-seeded sentence rule or DemoGrammar.
6. Real JavaFX Learn/Sweep controls (scripted provider boundaries) invoke the coordinator; run full build/retained
   tests/real-FX/CLIPSJNI/headless scripts.

## 4. Delivery sequence

Implement in coherent increments, each built locally and pushed (no force): (A) cold-start corpus bootstrap +
query/fragment population; (B) coordinator service tying sweep→mine→task→author→score→promote→COMPOSE→head;
(C) fix holdout/split/score/promote CAS; (D) mechanical COMPOSE construction; (E) lazy color application in
Generator/Mechanics; (F) UI wiring + one end-to-end regression through the coordinator; (G) STATUS ledger + honest
verification. No paid inference; AnaCat/Ganglion untouched.