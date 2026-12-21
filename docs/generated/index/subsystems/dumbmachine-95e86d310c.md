<!-- Ratchet generated index; do not edit. -->
# dumbmachine

## Symbols

- [dumbmachine::ActiveLearningTest](../symbols/dumbmachine-ActiveLearningTest-classdumbmachine-1-1-active-learning-te-882ac9fb4c.md) (class, 2 members) — [src/test/java/dumbmachine/ActiveLearningTest.java](../../../../src/test/java/dumbmachine/ActiveLearningTest.java)
  - Members: check, main
- [dumbmachine::ActiveSweepScaleTest](../symbols/dumbmachine-ActiveSweepScaleTest-classdumbmachine-1-1-active-sweep-sca-0433cd6afc.md) (class, 3 members) — [src/test/java/dumbmachine/ActiveSweepScaleTest.java](../../../../src/test/java/dumbmachine/ActiveSweepScaleTest.java)
  - STANDALONE P0 acceptance — computational scale and concurrency of the active sweep (offline, in-memory, scripted oracle, no paid inference). Verifies: Bounded wor
...\[excerpt omitted\]...
batch per cycle is limited to the active+explore counts, and a large-budget run finishes without materializing the whole population).
  - Members: check, middle, main
- [dumbmachine::ActiveSweepTest](../symbols/dumbmachine-ActiveSweepTest-classdumbmachine-1-1-active-sweep-test-ded3bb6a3c.md) (class, 8 members) — [src/test/java/dumbmachine/ActiveSweepTest.java](../../../../src/test/java/dumbmachine/ActiveSweepTest.java)
  - Phase 4 acceptance (offline, in-memory, deterministic fake oracle, no paid inference): the restored bidirectional active-sweep. Verifies budgeted, resumable, dedu
...\[excerpt omitted\]...
-reach model (correction 8), exploration lanes, already-observed pairs never re-bought, and a rendered report with consistent counts.
  - Members: VALID, INVALID, PROVENANCE, check, obs, middle, sweepClassify, main
- [dumbmachine::ArchiveTest](../symbols/dumbmachine-ArchiveTest-classdumbmachine-1-1-archive-test-85cfd87f9a.md) (class, 3 members) — [src/test/java/dumbmachine/ArchiveTest.java](../../../../src/test/java/dumbmachine/ArchiveTest.java)
  - Members: check, zip, main
- [dumbmachine::AttemptGateTest](../symbols/dumbmachine-AttemptGateTest-classdumbmachine-1-1-attempt-gate-test-91e0abc86d.md) (class, 2 members) — [src/test/java/dumbmachine/AttemptGateTest.java](../../../../src/test/java/dumbmachine/AttemptGateTest.java)
  - REAL\_CORPUS\_ACCEPTANCE P0 — per-HTTP-attempt budget accounting at the attempt boundary: a RETRY of an already-reserved logical request consumes an additional DURA
...\[excerpt omitted\]...
ever inflates the in-flight gauge (that stays carried by the logical reservation). Logical reservations remain acquire/release pairs.
  - Members: check, main
- [dumbmachine::AuthorTest](../symbols/dumbmachine-AuthorTest-classdumbmachine-1-1-author-test-b0a076968f.md) (class, 3 members) — [src/test-retired/java/dumbmachine/AuthorTest.java](../../../../src/test-retired/java/dumbmachine/AuthorTest.java)
  - Members: check, independentSampling, main
- [dumbmachine::BenchmarkTest](../symbols/dumbmachine-BenchmarkTest-classdumbmachine-1-1-benchmark-test-f3b724e2af.md) (class, 2 members) — [src/test/java/dumbmachine/BenchmarkTest.java](../../../../src/test/java/dumbmachine/BenchmarkTest.java)
  - Members: check, main
- [dumbmachine::ClassificationTest](../symbols/dumbmachine-ClassificationTest-classdumbmachine-1-1-classification-tes-ad50751929.md) (class, 6 members) — [src/test/java/dumbmachine/ClassificationTest.java](../../../../src/test/java/dumbmachine/ClassificationTest.java)
  - Phase 3 acceptance (offline, in-memory + real native CLIPS worker): executable CLASSIFY rules on the real CLIPS boundary. Parser rejects free-form predicates and 
...\[excerpt omitted\]...
ange; observed INVALID evidence for a derived pair overrides the basis to EVIDENCE\_CONFLICT; classic COMPOSE semantics are unchanged.
  - Members: check, close, rejected, deep, manyAtoms, main
- [dumbmachine::ColdStartAcceptanceTest](../symbols/dumbmachine-ColdStartAcceptanceTest-classdumbmachine-1-1-cold-start-ac-ab800fcb9e.md) (class, 3 members) — [src/test/java/dumbmachine/ColdStartAcceptanceTest.java](../../../../src/test/java/dumbmachine/ColdStartAcceptanceTest.java)
  - STANDALONE acceptance §3 — genuinely cold-start production learning (offline, in-memory, real native CLIPS, scripted oracle/author ONLY at the external inference 
...\[excerpt omitted\]...
the final learned head yields NOVEL grammatical sentences (not copied corpus, no preinstalled grammar). No fixture rule installation.
  - Members: animals, check, main
- [dumbmachine::ContractTest](../symbols/dumbmachine-ContractTest-classdumbmachine-1-1-contract-test-f16be62b46.md) (class, 6 members) — [src/test/java/dumbmachine/ContractTest.java](../../../../src/test/java/dumbmachine/ContractTest.java)
  - Contract production/1.0: canonical boundaries, idempotent operations, event-based evidence, system create/fork/recombine, legacy execute, and expected-head promote over real SQLite + CLIPS. The external modify/proposal-patch operation was retired with the author-driven AAC learning path.
  - Members: check, resource, read, ref, EventFromFixture, main
- [dumbmachine::CoordinatorContinuousTest](../symbols/dumbmachine-CoordinatorContinuousTest-classdumbmachine-1-1-coordinator-3ea15dd5b7.md) (class, 3 members) — [src/test/java/dumbmachine/CoordinatorContinuousTest.java](../../../../src/test/java/dumbmachine/CoordinatorContinuousTest.java)
  - STANDALONE P1 acceptance — continuous autonomous learning through the production coordinator (offline, in-memory, real native CLIPS, scripted oracle/author at the
...\[excerpt omitted\]...
he loop at a safe boundary and a follow-up call resumes from the durable head/context without re-authoring an already-resolved query.
  - Members: animals, check, main
- [dumbmachine::CoordinatorTest](../symbols/dumbmachine-CoordinatorTest-classdumbmachine-1-1-coordinator-test-7204f2ac25.md) (class, 2 members) — [src/test/java/dumbmachine/CoordinatorTest.java](../../../../src/test/java/dumbmachine/CoordinatorTest.java)
  - INTEGRATION\_COMPLETION §3 acceptance — ONE end-to-end run through the production coordinator (offline, in-memory, real native CLIPS worker, scripted oracle/author
...\[excerpt omitted\]...
ine COMPOSE into a new sealed head. No hand-seeded sentence rule, no DemoGrammar productions added by the loop, no installed grammar.
  - Members: check, main
- [dumbmachine::CoordinatorWalk](../symbols/dumbmachine-CoordinatorWalk-classdumbmachine-1-1-coordinator-walk-c9181282e4.md) (class, 8 members) — [src/test/java/dumbmachine/CoordinatorWalk.java](../../../../src/test/java/dumbmachine/CoordinatorWalk.java)
  - Stage-timed walkthrough of the production coordinator (INTEGRATION\_COMPLETION §2.B). Unlike CoordinatorTest — which runs the monolithic runCycle and hides WHERE w
...\[excerpt omitted\]...
acle/author injected ONLY at the external inference boundary. No provider call, no payment. Usage: java dumbmachine.CoordinatorWalk .
  - Members: HARD\_LIMIT\_SECONDS, animals, check, main2, coldStart, dumpStall, deleteBestEffort, main
- [dumbmachine::CorpusBootstrapTest](../symbols/dumbmachine-CorpusBootstrapTest-classdumbmachine-1-1-corpus-bootstrap--faf208ef28.md) (class, 3 members) — [src/test/java/dumbmachine/CorpusBootstrapTest.java](../../../../src/test/java/dumbmachine/CorpusBootstrapTest.java)
  - INTEGRATION\_COMPLETION §2.A cold start (offline, in-memory, zero oracle): from ordinary imported TRAIN corpus material after invalidation — no installed grammar, 
...\[excerpt omitted\]...
e. Verifies the bootstrap is corpus-backed, correct and idempotent, and that the sweep then has non-empty pools from a fresh context.
  - Members: check, qsIds, main
- [dumbmachine::DiscoveryTest](../symbols/dumbmachine-DiscoveryTest-classdumbmachine-1-1-discovery-test-24eb931207.md) (class, 13 members) — [src/test/java/dumbmachine/DiscoveryTest.java](../../../../src/test/java/dumbmachine/DiscoveryTest.java)
  - Gate H bridge (DumbMachine side): the additive externally-guidable discovery interface over the ONE fragment/color/rule machinery. Real imported English corpus, r
...\[excerpt omitted\]...
nce, genuine membership promotion, and the headless JSON-lines protocol. Pure Java + native CLIPS worker; no mock, no provider calls.
  - Members: TIMEOUT, BOUNDS, check, first, corpusAndRecognition, parseOf, generationAndRecursion, memoCorpus, promotion, protocol, longIn, Memo, main
- [dumbmachine::FoundationTest](../symbols/dumbmachine-FoundationTest-classdumbmachine-1-1-foundation-test-533f2bc622.md) (class, 1 members) — [src/test/java/dumbmachine/FoundationTest.java](../../../../src/test/java/dumbmachine/FoundationTest.java)
  - Members: main
- [dumbmachine::GateCMechanicsTest](../symbols/dumbmachine-GateCMechanicsTest-classdumbmachine-1-1-gate-c-mechanics-t-58cf04003e.md) (class, 28 members) — [src/test/java/dumbmachine/GateCMechanicsTest.java](../../../../src/test/java/dumbmachine/GateCMechanicsTest.java)
  - Gate C — bidirectional mechanics over the ONE fragment/color/rule machine (spec §4): the same canonical ordered-sequence CompositionRule elements, versioned membe
...\[excerpt omitted\]...
celled accurately distinct; deterministic matched seeds/limits; nested completion with prefix crossing a child boundary; worker caps.
  - Members: TIMEOUT, check, member, seq, slot, lit, prodId, colors, install, installConstant, bounds, produce, reconstruct, fragmentSurface, recognizeCompeting, recognizeRepe
...\[excerpt omitted\]...
ognizeCancelled, completeNested, deterministic, completeNone, constantRule, workerBoundsAndProtocol, canonicalRoundTrip, Colors, main
- [dumbmachine::GateD2ScopeTest](../symbols/dumbmachine-GateD2ScopeTest-classdumbmachine-1-1-gate-d2-scope-test-c07a3280a0.md) (class, 3 members) — [src/test-retired/java/dumbmachine/GateD2ScopeTest.java](../../../../src/test-retired/java/dumbmachine/GateD2ScopeTest.java)
  - Gate D2 — real corpus scope + criterion selection (spec §8/D2). Source-only and conversation-only learning must be usable even with NO legacy English TRAIN senten
...\[excerpt omitted\]...
e incompatible judgments, and TEST material must not be acquired. Deterministic offline injected author/evaluator; no paid inference.
  - Members: check, runSourceSession, main
- [dumbmachine::GateDLearningTest](../symbols/dumbmachine-GateDLearningTest-classdumbmachine-1-1-gate-d-learning-tes-247b36fd70.md) (class, 2 members) — [src/test-retired/java/dumbmachine/GateDLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateDLearningTest.java)
  - Gate D: learner proposals carry exact corpus spans (source-file byte ranges and conversation contributions) resolved to exact-material literal fragments, composed by the one canonical production machine, with heldout-safe matched experiments and no failed-hypothesis replay.
  - Members: check, main
- [dumbmachine::GateESourceTest](../symbols/dumbmachine-GateESourceTest-classdumbmachine-1-1-gate-e-source-test-08e5b69551.md) (class, 3 members) — [src/test-retired/java/dumbmachine/GateESourceTest.java](../../../../src/test-retired/java/dumbmachine/GateESourceTest.java)
  - Gate E — source output (spec §7): a tiny REAL Java corpus (two class files sharing a skeleton, differing only in class-name and numeric-literal spans), scripted a
...\[excerpt omitted\]...
 known safe fixture with the locally available JDK. No domain-specific engine, no hard-coded results, no generated-program execution.
  - Members: check, compile, main
- [dumbmachine::GateEUiSmoke](../symbols/dumbmachine-GateEUiSmoke-classdumbmachine-1-1-gate-e-ui-smoke-0dd5bc5558.md) (class, 13 members) — [src/testfx/java/dumbmachine/GateEUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateEUiSmoke.java)
  - Gate E UX exercise on a REAL JavaFX toolkit: build an exact-spans Java grammar fixture, open the actual Generator view in a real (off-screen) Stage, run real boun
...\[excerpt omitted\]...
 compared byte-for-byte against the expected novel source. Real glass/event-loop/layout/skins throughout; no mocks; no domain engine.
  - Members: check, main2, buildFixture, onFx, onFxQuietly, fxBool, waitUntil, field, button, list, outputs, deleteBestEffort, main
- [dumbmachine::GateF2ChatTest](../symbols/dumbmachine-GateF2ChatTest-classdumbmachine-1-1-gate-f2-chat-test-8343ee66c8.md) (class, 5 members) — [src/test/java/dumbmachine/GateF2ChatTest.java](../../../../src/test/java/dumbmachine/GateF2ChatTest.java)
  - Gate F2 — the REAL persistent Chat (spec §3, §5-F2): no fixture in the normal workflow, every user contribution is durable even when a reply is unavailable/fails/
...\[excerpt omitted\]...
venance, the transcript round-trips from stored contributions, and chat queries never write fragments/derivations or call a provider.
  - Members: BOUNDS, check, complete, assistantText, main
- [dumbmachine::GateFChatTest](../symbols/dumbmachine-GateFChatTest-classdumbmachine-1-1-gate-f-chat-test-aff704946d.md) (class, 5 members) — [src/test/java/dumbmachine/GateFChatTest.java](../../../../src/test/java/dumbmachine/GateFChatTest.java)
  - Gate F — integrated Chat (spec §7): the hand-authored chat fixture grammar loaded through the common fragment/color/rule machine, two recognized inputs under the 
...\[excerpt omitted\]...
ply from its production derivation, truthful unknown-input diagnostics, and no provider requests and no writes from the chat queries.
  - Members: BOUNDS, check, parse, childColor, main
- [dumbmachine::GateFUiSmoke](../symbols/dumbmachine-GateFUiSmoke-classdumbmachine-1-1-gate-f-ui-smoke-022e7e39e7.md) (class, 19 members) — [src/testfx/java/dumbmachine/GateFUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateFUiSmoke.java)
  - Gate F2 UX exercise on a REAL JavaFX toolkit: the actual ChatView in a real off-screen Stage. The normal workflow requires no fixture install — the user pins a se
...\[excerpt omitted\]...
i-turn transcript is reconstructed from the durable conversation. Real glass/event-loop/layout/skins; no mocks; no provider requests.
  - Members: FOLLOW, check, main2, buildFixture, onFx, onFxQuietly, fxBool, waitUntil, nodes, collect, pinField, checkbox, input, transcript, button, status, feedbackStatus, deleteBestEffort, main
- [dumbmachine::GateGenerateUiSmoke](../symbols/dumbmachine-GateGenerateUiSmoke-classdumbmachine-1-1-gate-generate-ui--25eb2254f7.md) (class, 16 members) — [src/testfx/java/dumbmachine/GateGenerateUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateGenerateUiSmoke.java)
  - Generate screen exercise on a REAL JavaFX toolkit: the actual GenerateView in a real off-screen Stage. Opens with a real (demo) grammar and a real learner, reques
...\[excerpt omitted\]...
raph-formatted prose in the selectable text area. Real glass/event-loop/layout/skins; no mocks; no provider requests; no canned text.
  - Members: check, main2, buildFixture, onFx, onFxQuietly, fxBool, waitUntil, nodes, collect, learnerBox, countSpinner, output, button, status, deleteBestEffort, main
- [dumbmachine::GateHOnlineLearningTest](../symbols/dumbmachine-GateHOnlineLearningTest-classdumbmachine-1-1-gate-h-online-e9b2c3cdb4.md) (class, 3 members) — [src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java)
  - Gate H — close the online learning loop (spec §4). While the user interacts, the ordinary learner must be able to acquire live Chat contributions as scoped, dedup
...\[excerpt omitted\]...
rner draws on it and promotes, and Chat's follow-latest reads the learner's advanced head. Deterministic, offline, no paid inference.
  - Members: BOUNDS, check, main
- [dumbmachine::GateLearnContinuousUiSmoke](../symbols/dumbmachine-GateLearnContinuousUiSmoke-classdumbmachine-1-1-gate-learn-d0f8db73b8.md) (class, 18 members) — [src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java)
  - STANDALONE P1 acceptance on a REAL JavaFX toolkit: open the actual primary LearnView on an off-screen Stage, inject scripted providers ONLY at the external infere
...\[excerpt omitted\]...
achine COMPOSE. Real glass/event-loop/layout/skins; no mocks of the coordinator; no provider call, no payment; offline database only.
  - Members: animals, check, dialogShowing, main2, buildFixture, onFx, onFxQuietly, fxBool, waitUntil, nodes, collect, hasButton, button, spinners, status, labels, deleteBestEffort, main
- [dumbmachine::GateLearnLifecycleUiSmoke](../symbols/dumbmachine-GateLearnLifecycleUiSmoke-classdumbmachine-1-1-gate-learn--35f9aac79f.md) (class, 20 members) — [src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java)
  - STANDALONE P1 regression on a REAL JavaFX toolkit — the Learn control lifecycle and operational safety gates. Exercises the actual primary LearnView controls: Sta
...\[excerpt omitted\]...
d run is left behind. Scripted providers ONLY at the external inference boundary; real coordinator, real controls, no paid inference.
  - Members: animals, check, anyDialogShowing, fireStartAndConfirm, main2, buildFixture, close, onFx, onFxQuietly, fxBool, waitUntil, nodes, collect, hasButton, button, spinners, status, sweepStatus, deleteBestEffort, main
- [dumbmachine::GateLearnUiSmoke](../symbols/dumbmachine-GateLearnUiSmoke-classdumbmachine-1-1-gate-learn-ui-smoke-e53c1e6b29.md) (class, 15 members) — [src/testfx/java/dumbmachine/GateLearnUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnUiSmoke.java)
  - Learn screen exercise on a REAL JavaFX toolkit (Phase 1): open the actual LearnView on a real off-screen Stage, wait for the async reload, verify the learning-con
...\[excerpt omitted\]...
the corpus row count stays byte-identical. Real glass/event-loop/layout/skins; no mocks; no provider requests; offline database only.
  - Members: check, main2, buildFixture, onFx, onFxQuietly, fxBool, waitUntil, nodes, collect, learnerTable, button, contextLabel, clickConfirm, deleteBestEffort, main
- [dumbmachine::GateResponsiveUiSmoke](../symbols/dumbmachine-GateResponsiveUiSmoke-classdumbmachine-1-1-gate-responsive-01eb27a61b.md) (class, 11 members) — [src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java)
  - REAL\_CORPUS\_ACCEPTANCE P4 verification: the real JavaFX Learn and Generate screens rendered at the owner-relevant window sizes (1024x768, 1366x768, 1920x1080). As
...\[excerpt omitted\]...
ontrol stays sticky (visible) even with the page scrolled to the bottom. Screenshots are written to out/ui-shots/ as render evidence.
  - Members: WIDTHS, HEIGHTS, check, buildFixture, findShell, button, snap, onFx, deleteBestEffort, main
- [dumbmachine::GateSweepUiSmoke](../symbols/dumbmachine-GateSweepUiSmoke-classdumbmachine-1-1-gate-sweep-ui-smoke-48613c2f8d.md) (class, 16 members) — [src/testfx/java/dumbmachine/GateSweepUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateSweepUiSmoke.java)
  - INTEGRATION\_COMPLETION §3.6 acceptance on a REAL JavaFX toolkit: open the actual SweepView on an off-screen Stage, inject scripted providers ONLY at the external 
...\[excerpt omitted\]...
ew sealed head. Real glass/event-loop/layout/skins; no mocks of the coordinator; no provider call, no payment; offline database only.
  - Members: animals, check, main2, buildFixture, onFx, onFxQuietly, fxBool, waitUntil, nodes, collect, spinners, button, status, cycleReport, deleteBestEffort, main
- [dumbmachine::GenerateProseTest](../symbols/dumbmachine-GenerateProseTest-classdumbmachine-1-1-generate-prose-test-b748559fe2.md) (class, 2 members) — [src/test/java/dumbmachine/GenerateProseTest.java](../../../../src/test/java/dumbmachine/GenerateProseTest.java)
  - Headless tests for the simple Generate screen's paragraph-division helper ( Prose ).
  - Members: check, main
- [dumbmachine::GenerationTest](../symbols/dumbmachine-GenerationTest-classdumbmachine-1-1-generation-test-aadc9a5282.md) (class, 2 members) — [src/test/java/dumbmachine/GenerationTest.java](../../../../src/test/java/dumbmachine/GenerationTest.java)
  - Members: check, main
- [dumbmachine::HeadlessSmoke](../symbols/dumbmachine-HeadlessSmoke-classdumbmachine-1-1-headless-smoke-a2042173bf.md) (class, 1 members) — [src/main/java/dumbmachine/HeadlessSmoke.java](../../../../src/main/java/dumbmachine/HeadlessSmoke.java)
  - Headless contract smoke: opens a database, advertises capabilities, executes a legacy-domain generation through the public contract, ingests external evidence, and promotes with a conclusion. Runs with no JavaFX and no UI classes on the classpath - this is the headless library surface.
  - Members: main
- [dumbmachine::ImprovementTest](../symbols/dumbmachine-ImprovementTest-classdumbmachine-1-1-improvement-test-cbdff56b6e.md) (class, 2 members) — [src/test-retired/java/dumbmachine/ImprovementTest.java](../../../../src/test-retired/java/dumbmachine/ImprovementTest.java)
  - Members: check, main
- [dumbmachine::LearningContextTest](../symbols/dumbmachine-LearningContextTest-classdumbmachine-1-1-learning-context--84f9e6e3b9.md) (class, 2 members) — [src/test/java/dumbmachine/LearningContextTest.java](../../../../src/test/java/dumbmachine/LearningContextTest.java)
  - Phase 1 acceptance (offline, in-memory): invalidation context, quarantine archive, fresh heads, corpus preservation and stale-worker fencing.
  - Members: check, main
- [dumbmachine::ModelSettingsTest](../symbols/dumbmachine-ModelSettingsTest-classdumbmachine-1-1-model-settings-test-8f999270b2.md) (class, 2 members) — [src/test/java/dumbmachine/ModelSettingsTest.java](../../../../src/test/java/dumbmachine/ModelSettingsTest.java)
  - Members: check, main
- [dumbmachine::MultiLearnerTest](../symbols/dumbmachine-MultiLearnerTest-classdumbmachine-1-1-multi-learner-test-75462a624f.md) (class, 17 members) — [src/test-retired/java/dumbmachine/MultiLearnerTest.java](../../../../src/test-retired/java/dumbmachine/MultiLearnerTest.java)
  - Wave B: population coordinator isolation, overlap and global concurrency limits.
  - Members: FAKE, check, proposal, config, budgetExhaustionPausesNotBlocks, configBudget, corpus, ids, setLearnerCycles, waitUntil, concurrentNamespaces, namespaceOf, namespaceProposal, fourLearners, latchesAndLimits, pauseOneWhileOthersProgress, main
- [dumbmachine::OnlineLearningTest](../symbols/dumbmachine-OnlineLearningTest-classdumbmachine-1-1-online-learning-te-69419195b1.md) (class, 3 members) — [src/test/java/dumbmachine/OnlineLearningTest.java](../../../../src/test/java/dumbmachine/OnlineLearningTest.java)
  - Phase 7 acceptance (offline, in-memory, real native worker, temp DB, no paid inference): the online learning / recognition / completion / Chat integration. Recogn
...\[excerpt omitted\]...
nt (no duplicate query rows) and no observation/membership row is created — the oracle decides on an experiment, never automatically.
  - Members: BOUNDS, check, main
- [dumbmachine::OracleTest](../symbols/dumbmachine-OracleTest-classdumbmachine-1-1-oracle-test-b2244068e0.md) (class, 2 members) — [src/test/java/dumbmachine/OracleTest.java](../../../../src/test/java/dumbmachine/OracleTest.java)
  - Members: check, main
- [dumbmachine::PersistenceTest](../symbols/dumbmachine-PersistenceTest-classdumbmachine-1-1-persistence-test-f5efdca6b2.md) (class, 2 members) — [src/test/java/dumbmachine/PersistenceTest.java](../../../../src/test/java/dumbmachine/PersistenceTest.java)
  - Members: check, main
- [dumbmachine::PopulationCompareTest](../symbols/dumbmachine-PopulationCompareTest-classdumbmachine-1-1-population-comp-61eb06bde7.md) (class, 2 members) — [src/test/java/dumbmachine/PopulationCompareTest.java](../../../../src/test/java/dumbmachine/PopulationCompareTest.java)
  - Wave D: matched population head comparisons persist and report uncertainty/boundedness/productivity.
  - Members: check, main
- [dumbmachine::PopulationLedgerTest](../symbols/dumbmachine-PopulationLedgerTest-classdumbmachine-1-1-population-ledge-5b698687b6.md) (class, 16 members) — [src/test-retired/java/dumbmachine/PopulationLedgerTest.java](../../../../src/test-retired/java/dumbmachine/PopulationLedgerTest.java)
  - Wave C: global reservations, shared-query wait/recovery and concurrency guarantees.
  - Members: check, config, runPair, sharedQueryOneDispatchTwoConsumers, distinctIdentitiesDispatchedSeparately, ambiguousOwnerDoesNotDuplicate, finalReservationRaceAndOverrun
...\[excerpt omitted\]...
onsSettle, settledAccountingSemantics, exhaustedAuthorSettlesLedger, train, ids, boundedAuthorRecoveryRecordsAttempts, proposal, main
- [dumbmachine::PopulationTest](../symbols/dumbmachine-PopulationTest-classdumbmachine-1-1-population-test-6e90748f3f.md) (class, 5 members) — [src/test-retired/java/dumbmachine/PopulationTest.java](../../../../src/test-retired/java/dumbmachine/PopulationTest.java)
  - Wave A: persistent population schema, learner ownership and legacy lineage adoption.
  - Members: check, adoptionOrderingRecoveryAndSampling, staleAdoptionComparesOwningLineage, telemetryHas, main
- [dumbmachine::QuerySubstrateTest](../symbols/dumbmachine-QuerySubstrateTest-classdumbmachine-1-1-query-substrate-te-03d31ca9f4.md) (class, 3 members) — [src/test/java/dumbmachine/QuerySubstrateTest.java](../../../../src/test/java/dumbmachine/QuerySubstrateTest.java)
  - Phase 2 acceptance (offline, in-memory): fragment/query substrate + sparse observation store. Byte-exact offset substitution (never tokenizer render), provenance 
...\[excerpt omitted\]...
nd-held partitions, the Beta-smoothed membership estimator, and context-scoped isolation (same pair reacquirable in a fresh context).
  - Members: check, close, main
- [dumbmachine::QuickLearningTest](../symbols/dumbmachine-QuickLearningTest-classdumbmachine-1-1-quick-learning-test-ed3f5a805f.md) (class, 2 members) — [src/test-retired/java/dumbmachine/QuickLearningTest.java](../../../../src/test-retired/java/dumbmachine/QuickLearningTest.java)
  - Members: check, main
- [dumbmachine::RealCorpusScaleAcceptanceTest](../symbols/dumbmachine-RealCorpusScaleAcceptanceTest-classdumbmachine-1-1-real-co-0e92277802.md) (class, 8 members) — [src/test/java/dumbmachine/RealCorpusScaleAcceptanceTest.java](../../../../src/test/java/dumbmachine/RealCorpusScaleAcceptanceTest.java)
  - REAL\_CORPUS\_ACCEPTANCE P5 — representative REAL-SCALE offline verification (owner scale: ~600k sentences, ~74k vocabulary), zero paid inference, scripted oracle, 
...\[excerpt omitted\]...
monotonicity, judgment counts) are hard. Set DM\_SCALE\_SENTENCES to shrink the corpus for quick local runs; the default is full scale.
  - Members: SENTENCES, VOCAB, TOKENS\_PER\_SENTENCE, WINDOW, check, progressCounter, generateCorpus, main
- [dumbmachine::RecombinationTest](../symbols/dumbmachine-RecombinationTest-classdumbmachine-1-1-recombination-test-8c2a7f305f.md) (class, 2 members) — [src/test/java/dumbmachine/RecombinationTest.java](../../../../src/test/java/dumbmachine/RecombinationTest.java)
  - Wave E: explicit cross-lineage recombination with two-parent provenance and explicit conflict resolution.
  - Members: check, main
- [dumbmachine::RuleTaskCorrectnessTest](../symbols/dumbmachine-RuleTaskCorrectnessTest-classdumbmachine-1-1-rule-task-cor-ad0a259c13.md) (class, 2 members) — [src/test/java/dumbmachine/RuleTaskCorrectnessTest.java](../../../../src/test/java/dumbmachine/RuleTaskCorrectnessTest.java)
  - STANDALONE P2 correctness of the machine rule-task pipeline (offline, in-memory, scripted author, zero oracle calls). Verifies: Score metrics are computed over TR
...\[excerpt omitted\]...
not automatic success — if a rule generalizes on train but cannot be checked on a non-empty holdout, promotion is refused (deferred).
  - Members: check, main
- [dumbmachine::RuleTaskTest](../symbols/dumbmachine-RuleTaskTest-classdumbmachine-1-1-rule-task-test-ed02d23983.md) (class, 3 members) — [src/test/java/dumbmachine/RuleTaskTest.java](../../../../src/test/java/dumbmachine/RuleTaskTest.java)
  - Phase 5 acceptance (offline, in-memory, scripted author, real native worker, no paid inference): the machine-owned rule-task pipeline. GrammarMiner marks a suppor
...\[excerpt omitted\]...
 components and zero oracle calls, and promotes on measured improvement by forking a sealed version and reparenting the learner head.
  - Members: check, close, main
- [dumbmachine::SentenceGenerationTest](../symbols/dumbmachine-SentenceGenerationTest-classdumbmachine-1-1-sentence-gener-d0e034f5a2.md) (class, 2 members) — [src/test/java/dumbmachine/SentenceGenerationTest.java](../../../../src/test/java/dumbmachine/SentenceGenerationTest.java)
  - Phase 6 acceptance (offline, in-memory, fixture grammar with learned punctuation, real native worker, no paid inference): the sentence path admits ONLY complete c
...\[excerpt omitted\]...
cted slot basis honestly; reports honest shortfall; and the versioned V2 sentence / fragment rubrics are distinct and cache-isolated.
  - Members: check, main
- [dumbmachine::SourceCorpusTest](../symbols/dumbmachine-SourceCorpusTest-classdumbmachine-1-1-source-corpus-test-63d22d81af.md) (class, 13 members) — [src/test/java/dumbmachine/SourceCorpusTest.java](../../../../src/test/java/dumbmachine/SourceCorpusTest.java)
  - Gate B — lossless corpus snapshots, exact arbitrary spans, reversible segmentation, ordered transcript ingestion and encoding/secret handling. Pure Java; no CLIPS or provider.
  - Members: check, textOf, folderLosslessAndSpans, verifySegments, byPath, transcriptOrderingAndRoles, contributions, englishLinesAndSplits, tokenizerRoundTrip, concat, indexOf, deleteTree, main
- [dumbmachine::TelemetryTest](../symbols/dumbmachine-TelemetryTest-classdumbmachine-1-1-telemetry-test-3972f294cb.md) (class, 2 members) — [src/test/java/dumbmachine/TelemetryTest.java](../../../../src/test/java/dumbmachine/TelemetryTest.java)
  - Members: check, main
- [dumbmachine::Ui](../symbols/dumbmachine-Ui-classdumbmachine-1-1-ui-ee2b8a53f3.md) (class, 2 members) — [src/testfx/java/dumbmachine/Ui.java](../../../../src/testfx/java/dumbmachine/Ui.java)
  - Test-fx helper for the deliberate session-budget renewal confirmation (REAL\_CORPUS\_ACCEPTANCE P0): changing the persisted session limit at Start opens a modal con
...\[excerpt omitted\]...
alog's nested event loop pumps runLater callbacks, so the dismissal can be driven from the test thread while the Start handler waits.
  - Members: Ui, confirmRenewalIfShowing
- [dumbmachine::UnifiedEngineTest](../symbols/dumbmachine-UnifiedEngineTest-classdumbmachine-1-1-unified-engine-test-acba482989.md) (class, 16 members) — [src/test/java/dumbmachine/UnifiedEngineTest.java](../../../../src/test/java/dumbmachine/UnifiedEngineTest.java)
  - Gate A — the ONE fragment/color/rule machine over real CLIPS (CompositionRunner/CompositionWorker). The retired typed engine is gone; there is no kind field, no t
...\[excerpt omitted\]...
xact round-trip derivation reconstruction; deterministic repeat with no duplicate derivations; journal replay of the unified execute.
  - Members: check, token, member, rule, colors, unify, repeat, recursion, legacyIdentityAndReplay, overlappingAndLearnedColor, repetitionInDistinctPositions, recursionAndReuse, collectLeaves, derivationDepth, Colors, main
- [dumbmachine::api](../symbols/dumbmachine-api-namespacedumbmachine-1-1api-19f9db4848.md) (namespace, 4 members) — [src/main/java/dumbmachine/api/Artifact.java](../../../../src/main/java/dumbmachine/api/Artifact.java)
  - Members: Artifact, Port, ProductionSystem, Ref
- [dumbmachine::app](../symbols/dumbmachine-app-namespacedumbmachine-1-1app-ac29955ea4.md) (namespace, 0 members) — [src/main/java/dumbmachine/app/DumbmachineApp.java](../../../../src/main/java/dumbmachine/app/DumbmachineApp.java)
- [dumbmachine::author](../symbols/dumbmachine-author-namespacedumbmachine-1-1author-06f103bed3.md) (namespace, 0 members) — [src/main/java/dumbmachine/author/AuthorStore.java](../../../../src/main/java/dumbmachine/author/AuthorStore.java)
- [dumbmachine::clips](../symbols/dumbmachine-clips-namespacedumbmachine-1-1clips-7dd31c5ca9.md) (namespace, 1 members) — [src/main/java/dumbmachine/clips/CompositionRule.java](../../../../src/main/java/dumbmachine/clips/CompositionRule.java)
  - Members: CompositionRule
- [dumbmachine::constraints](../symbols/dumbmachine-constraints-namespacedumbmachine-1-1constraints-0fe274d455.md) (namespace, 0 members) — [src/main/java/dumbmachine/constraints/GrammarMiner.java](../../../../src/main/java/dumbmachine/constraints/GrammarMiner.java)
- [dumbmachine::corpus](../symbols/dumbmachine-corpus-namespacedumbmachine-1-1corpus-6b9a3b865c.md) (namespace, 0 members) — [src/main/java/dumbmachine/corpus/ArchiveImporter.java](../../../../src/main/java/dumbmachine/corpus/ArchiveImporter.java)
- [dumbmachine::discovery](../symbols/dumbmachine-discovery-namespacedumbmachine-1-1discovery-79fdd7bf18.md) (namespace, 0 members) — [src/main/java/dumbmachine/discovery/Discovery.java](../../../../src/main/java/dumbmachine/discovery/Discovery.java)
- [dumbmachine::evaluation](../symbols/dumbmachine-evaluation-namespacedumbmachine-1-1evaluation-96ca8840f2.md) (namespace, 0 members) — [src/main/java/dumbmachine/evaluation/Benchmark.java](../../../../src/main/java/dumbmachine/evaluation/Benchmark.java)
- [dumbmachine::fragments](../symbols/dumbmachine-fragments-namespacedumbmachine-1-1fragments-5196801a6a.md) (namespace, 0 members) — [src/main/java/dumbmachine/fragments/Fragments.java](../../../../src/main/java/dumbmachine/fragments/Fragments.java)
- [dumbmachine::generation](../symbols/dumbmachine-generation-namespacedumbmachine-1-1generation-abc8b1ee17.md) (namespace, 0 members) — [src/main/java/dumbmachine/generation/ChatFixture.java](../../../../src/main/java/dumbmachine/generation/ChatFixture.java)
- [dumbmachine::improvement](../symbols/dumbmachine-improvement-namespacedumbmachine-1-1improvement-6ac92f6e1e.md) (namespace, 0 members) — [src/main/java/dumbmachine/improvement/Promotion.java](../../../../src/main/java/dumbmachine/improvement/Promotion.java)
- [dumbmachine::learning](../symbols/dumbmachine-learning-namespacedumbmachine-1-1learning-154a608921.md) (namespace, 0 members) — [src/main/java/dumbmachine/learning/AcquisitionSelector.java](../../../../src/main/java/dumbmachine/learning/AcquisitionSelector.java)
- [dumbmachine::oracle](../symbols/dumbmachine-oracle-namespacedumbmachine-1-1oracle-6d3e752da4.md) (namespace, 0 members) — [src/main/java/dumbmachine/oracle/Criteria.java](../../../../src/main/java/dumbmachine/oracle/Criteria.java)
- [dumbmachine::persistence](../symbols/dumbmachine-persistence-namespacedumbmachine-1-1persistence-a42c625cbd.md) (namespace, 0 members) — [src/main/java/dumbmachine/persistence/Database.java](../../../../src/main/java/dumbmachine/persistence/Database.java)
- [dumbmachine::population](../symbols/dumbmachine-population-namespacedumbmachine-1-1population-25d096224b.md) (namespace, 0 members) — [src/main/java/dumbmachine/population/PopulationCompare.java](../../../../src/main/java/dumbmachine/population/PopulationCompare.java)
- [dumbmachine::production](../symbols/dumbmachine-production-namespacedumbmachine-1-1production-7ae72a1109.md) (namespace, 0 members) — [src/main/java/dumbmachine/production/GrammarStore.java](../../../../src/main/java/dumbmachine/production/GrammarStore.java)
- [dumbmachine::settings](../symbols/dumbmachine-settings-namespacedumbmachine-1-1settings-9112efbe5d.md) (namespace, 1 members) — [src/main/java/dumbmachine/settings/ModelCatalog.java](../../../../src/main/java/dumbmachine/settings/ModelCatalog.java)
  - Members: ModelSettings
- [dumbmachine::telemetry](../symbols/dumbmachine-telemetry-namespacedumbmachine-1-1telemetry-5af6e5cfda.md) (namespace, 0 members) — [src/main/java/dumbmachine/telemetry/LiveTelemetry.java](../../../../src/main/java/dumbmachine/telemetry/LiveTelemetry.java)
- [dumbmachine::ui](../symbols/dumbmachine-ui-namespacedumbmachine-1-1ui-bb71cc1075.md) (namespace, 0 members) — [src/main/java/dumbmachine/ui/ChatView.java](../../../../src/main/java/dumbmachine/ui/ChatView.java)

## Related documentation

- [Engineering rules](../../../../AGENTS.md)
- [Dumbmachine V3 — implementation roadmap](../../../../BUILD_PLAN.md)
- [Dumbmachine V3](../../../../README.md)
- [Audit and removal plan — unified fragment/color/production machine](../../../AUDIT_REMOVAL_PLAN.md)
- [DumbMachine — restore bidirectional learning with executable colors](../../../BIDIRECTIONAL_RULE_LEARNING.md)
- [OpenCode work order — Crimson Panda multi-learner repair](../../../CRIMSON_PANDA_REPAIR_PLAN.md)
- [DumbMachine domain generalization — architecture plan](../../../DOMAIN_GENERALIZATION_PLAN.md)
- [Gate G2 — corrected owner handoff (§7)](../../../GATE_G2_OWNER_HANDOFF.md)
- [Gate G — owner independent testing (historical handoff)](../../../GATE_G_OWNER_TESTING.md)
- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)
- [Integration completion correction — 2026-12-19](../../../INTEGRATION_COMPLETION.md)
- [Asynchronous learner population — implementation specification](../../../MULTI_LEARNER_SPEC.md)
- [Operational limits — production/1.0 implementation](../../../OPERATIONAL_LIMITS.md)
- [AnaCat–DumbMachine shared production contract](../../../PRODUCTION_INTEGRATION_CONTRACT.md)
- [Real-corpus operational acceptance: scale, observability, responsive UI](../../../REAL_CORPUS_ACCEPTANCE.md)
- [Standalone learning: operational and correctness repair — 2026-12-19](../../../STANDALONE_COMPLETION.md)
- [Standalone completion: playable online learning and outstanding defects](../../../STANDALONE_ONLINE_LEARNING_COMPLETION.md)
- [Standalone production architecture — corrective implementation mandate](../../../STANDALONE_PRODUCTION_CORRECTION.md)
- [Implementation status](../../../STATUS.md)
- [docs/ratchet INDEX](../../../ratchet/INDEX.md)
- [RATCHET\_DONE.md](../../../ratchet/RATCHET_DONE.md)
- [docs/ratchet INDEX](../../../ratchet/README.md)
- [Responsive UI Smoke Test Documentation](../../../ratchet/RESPONSIVE_UI_SMOKE.md)
- [REAL\_CORPUS\_ACCEPTANCE P0: Bounded Incremental Materialization Verified at Owner Scale](../../../ratchet/gaps/01-real-corpus-p0-materialization.md)
- [REAL\_CORPUS\_ACCEPTANCE P2: Safe Controls Lifecycle Verification](../../../ratchet/gaps/02-safe-controls-lifecycle.md)
- [REAL\_CORPUS\_ACCEPTANCE P3: Structured Telemetry Stream Verification](../../../ratchet/gaps/03-telemetry-structured-stream.md)
- [REAL\_CORPUS\_ACCEPTANCE P1: Responsive UI Verification at Additional Viewport Sizes/DPI](../../../ratchet/gaps/04-responsive-ui-additional-sizes.md)
- [Stale / Contradictory Claims from Historical Notes vs Current Code](../../../ratchet/gaps/05-historical-claims-vs-code.md)
- [Bounded Incremental Corpus Materialization (CorpusBootstrap)](../../../ratchet/knowledge/01-bootstrap-incremental.md)
- [Context Invalidation / Reset (LearningContext)](../../../ratchet/knowledge/02-context-invalidation.md)
- [Scale-Safe Prediction Model (RuleInformedSweepModel)](../../../ratchet/knowledge/03-sweep-model.md)
- [Responsive JavaFX UI Assertions and Thresholds](../../../ratchet/knowledge/04-responsive-ui.md)
- [05-real-scale-acceptance.md](../../../ratchet/knowledge/05-real-scale-acceptance.md)
- [Contract fixtures — production/1.0](../../../../src/test/resources/contract/README.md)
- [Dumbmachine headless core library](../../../../tools/README-headless.md)

## SQL object mentions

- [archive\_message\_occurrences](../database/archive-message-occurrences-1164425447.md)
- [archive\_message\_sentences](../database/archive-message-sentences-9b2a4d95cc.md)
- [archive\_messages](../database/archive-messages-f697724781.md)
- [artifacts](../database/artifacts-0f50505ce2.md)
- [author\_runs](../database/author-runs-bc9ec52355.md)
- [benchmark\_runs](../database/benchmark-runs-9c79e5d276.md)
- [benchmark\_surfaces](../database/benchmark-surfaces-ac68346103.md)
- [chat\_feedback](../database/chat-feedback-c761f26eb6.md)
- [chat\_messages](../database/chat-messages-5346bab86a.md)
- [colors](../database/colors-5f40adcebb.md)
- [conversations](../database/conversations-5c0dc93918.md)
- [corpus\_sources](../database/corpus-sources-8e1383afa8.md)
- [criteria](../database/criteria-262d517bff.md)
- [derivation\_children](../database/derivation-children-955f43fdd8.md)
- [derivations](../database/derivations-4008117351.md)
- [discovery\_decisions](../database/discovery-decisions-3bde1c2d1f.md)
- [dm\_v2\_bootstrap](../database/dm-v2-bootstrap-63531ed120.md)
- [dm\_v2\_constraints](../database/dm-v2-constraints-133e198e9a.md)
- [dm\_v2\_observations](../database/dm-v2-observations-73ed7ba95f.md)
- [dm\_v2\_pairs](../database/dm-v2-pairs-7c4d0b70e5.md)
- [dm\_v2\_predictions](../database/dm-v2-predictions-989c72db61.md)
- [dm\_v2\_queries](../database/dm-v2-queries-bd0cf395ff.md)
- [dm\_v2\_rule\_task\_authors](../database/dm-v2-rule-task-authors-991886fb38.md)
- [dm\_v2\_rule\_tests](../database/dm-v2-rule-tests-ac799442c6.md)
- [dm\_v2\_runs](../database/dm-v2-runs-c84d34cdff.md)
- [evidence\_conclusions](../database/evidence-conclusions-acf2c96df2.md)
- [experiment\_candidates](../database/experiment-candidates-26af1d5b59.md)
- [experiments](../database/experiments-8b2df81cc3.md)
- [fragment\_children](../database/fragment-children-fa9fdd6875.md)
- [fragments](../database/fragments-d1525eb2d2.md)
- [grammar\_versions](../database/grammar-versions-d209d25486.md)
- [hypotheses](../database/hypotheses-3eb74861c9.md)
- [improvement\_cycles](../database/improvement-cycles-d5e931a50c.md)
- [improvement\_sessions](../database/improvement-sessions-75d1338e12.md)
- [learners](../database/learners-dc2ae85746.md)
- [observations](../database/observations-bfc5a6b45b.md)
- [oracle\_attempts](../database/oracle-attempts-a78e69d2a1.md)
- [population\_comparison\_heads](../database/population-comparison-heads-36b850dc91.md)
- [population\_comparisons](../database/population-comparisons-2016b2d1e9.md)
- [populations](../database/populations-9293a7e0b9.md)
- [productions](../database/productions-1754e706ee.md)
- [quarantine\_history](../database/quarantine-history-ab1812063d.md)
- [queries](../database/queries-07193df400.md)
- [recombinations](../database/recombinations-39d6248262.md)
- [reservation\_ledger](../database/reservation-ledger-4ac9612416.md)
- [sentence\_tokens](../database/sentence-tokens-8b7076447d.md)
- [sentences](../database/sentences-523411ab0c.md)
- [session\_budget](../database/session-budget-a4b7c4ea61.md)
- [settings](../database/settings-cde0fb0dec.md)
- [source\_files](../database/source-files-b2983be8c3.md)
- [source\_sentences](../database/source-sentences-2575a68cc2.md)
- [source\_spans](../database/source-spans-15ecec5dbc.md)
- [tokens](../database/tokens-c51e455b41.md)
- [version\_memberships](../database/version-memberships-50583d2c85.md)
- [version\_parents](../database/version-parents-b750bece9f.md)
- [version\_productions](../database/version-productions-dc40c785fe.md)

## Tests mentioning source symbols

- [src/main/java/dumbmachine/HeadlessSmoke.java](../../../../src/main/java/dumbmachine/HeadlessSmoke.java)
- [src/test-retired/java/dumbmachine/AuthorTest.java](../../../../src/test-retired/java/dumbmachine/AuthorTest.java)
- [src/test-retired/java/dumbmachine/GateD2ScopeTest.java](../../../../src/test-retired/java/dumbmachine/GateD2ScopeTest.java)
- [src/test-retired/java/dumbmachine/GateDLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateDLearningTest.java)
- [src/test-retired/java/dumbmachine/GateESourceTest.java](../../../../src/test-retired/java/dumbmachine/GateESourceTest.java)
- [src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java)
- [src/test-retired/java/dumbmachine/ImprovementTest.java](../../../../src/test-retired/java/dumbmachine/ImprovementTest.java)
- [src/test-retired/java/dumbmachine/MultiLearnerTest.java](../../../../src/test-retired/java/dumbmachine/MultiLearnerTest.java)
- [src/test-retired/java/dumbmachine/PopulationLedgerTest.java](../../../../src/test-retired/java/dumbmachine/PopulationLedgerTest.java)
- [src/test-retired/java/dumbmachine/PopulationTest.java](../../../../src/test-retired/java/dumbmachine/PopulationTest.java)
- [src/test-retired/java/dumbmachine/QuickLearningTest.java](../../../../src/test-retired/java/dumbmachine/QuickLearningTest.java)
- [src/test/java/dumbmachine/ActiveLearningTest.java](../../../../src/test/java/dumbmachine/ActiveLearningTest.java)
- [src/test/java/dumbmachine/ActiveSweepScaleTest.java](../../../../src/test/java/dumbmachine/ActiveSweepScaleTest.java)
- [src/test/java/dumbmachine/ActiveSweepTest.java](../../../../src/test/java/dumbmachine/ActiveSweepTest.java)
- [src/test/java/dumbmachine/ArchiveTest.java](../../../../src/test/java/dumbmachine/ArchiveTest.java)
- [src/test/java/dumbmachine/AttemptGateTest.java](../../../../src/test/java/dumbmachine/AttemptGateTest.java)
- [src/test/java/dumbmachine/BenchmarkTest.java](../../../../src/test/java/dumbmachine/BenchmarkTest.java)
- [src/test/java/dumbmachine/ClassificationTest.java](../../../../src/test/java/dumbmachine/ClassificationTest.java)
- [src/test/java/dumbmachine/ColdStartAcceptanceTest.java](../../../../src/test/java/dumbmachine/ColdStartAcceptanceTest.java)
- [src/test/java/dumbmachine/ContractTest.java](../../../../src/test/java/dumbmachine/ContractTest.java)
- [src/test/java/dumbmachine/CoordinatorContinuousTest.java](../../../../src/test/java/dumbmachine/CoordinatorContinuousTest.java)
- [src/test/java/dumbmachine/CoordinatorTest.java](../../../../src/test/java/dumbmachine/CoordinatorTest.java)
- [src/test/java/dumbmachine/CoordinatorWalk.java](../../../../src/test/java/dumbmachine/CoordinatorWalk.java)
- [src/test/java/dumbmachine/CorpusBootstrapTest.java](../../../../src/test/java/dumbmachine/CorpusBootstrapTest.java)
- [src/test/java/dumbmachine/DiscoveryTest.java](../../../../src/test/java/dumbmachine/DiscoveryTest.java)
- [src/test/java/dumbmachine/FoundationTest.java](../../../../src/test/java/dumbmachine/FoundationTest.java)
- [src/test/java/dumbmachine/GateCMechanicsTest.java](../../../../src/test/java/dumbmachine/GateCMechanicsTest.java)
- [src/test/java/dumbmachine/GateF2ChatTest.java](../../../../src/test/java/dumbmachine/GateF2ChatTest.java)
- [src/test/java/dumbmachine/GateFChatTest.java](../../../../src/test/java/dumbmachine/GateFChatTest.java)
- [src/test/java/dumbmachine/GenerationTest.java](../../../../src/test/java/dumbmachine/GenerationTest.java)
- [src/test/java/dumbmachine/LearningContextTest.java](../../../../src/test/java/dumbmachine/LearningContextTest.java)
- [src/test/java/dumbmachine/ModelSettingsTest.java](../../../../src/test/java/dumbmachine/ModelSettingsTest.java)
- [src/test/java/dumbmachine/OnlineLearningTest.java](../../../../src/test/java/dumbmachine/OnlineLearningTest.java)
- [src/test/java/dumbmachine/OracleTest.java](../../../../src/test/java/dumbmachine/OracleTest.java)
- [src/test/java/dumbmachine/PersistenceTest.java](../../../../src/test/java/dumbmachine/PersistenceTest.java)
- [src/test/java/dumbmachine/PopulationCompareTest.java](../../../../src/test/java/dumbmachine/PopulationCompareTest.java)
- [src/test/java/dumbmachine/QuerySubstrateTest.java](../../../../src/test/java/dumbmachine/QuerySubstrateTest.java)
- [src/test/java/dumbmachine/RealCorpusScaleAcceptanceTest.java](../../../../src/test/java/dumbmachine/RealCorpusScaleAcceptanceTest.java)
- [src/test/java/dumbmachine/RecombinationTest.java](../../../../src/test/java/dumbmachine/RecombinationTest.java)
- [src/test/java/dumbmachine/RuleTaskCorrectnessTest.java](../../../../src/test/java/dumbmachine/RuleTaskCorrectnessTest.java)
- [src/test/java/dumbmachine/RuleTaskTest.java](../../../../src/test/java/dumbmachine/RuleTaskTest.java)
- [src/test/java/dumbmachine/SentenceGenerationTest.java](../../../../src/test/java/dumbmachine/SentenceGenerationTest.java)
- [src/test/java/dumbmachine/SourceCorpusTest.java](../../../../src/test/java/dumbmachine/SourceCorpusTest.java)
- [src/test/java/dumbmachine/UnifiedEngineTest.java](../../../../src/test/java/dumbmachine/UnifiedEngineTest.java)
- [src/testfx/java/dumbmachine/GateEUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateEUiSmoke.java)
- [src/testfx/java/dumbmachine/GateFUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateFUiSmoke.java)
- [src/testfx/java/dumbmachine/GateGenerateUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateGenerateUiSmoke.java)
- [src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java)
- [src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java)
- [src/testfx/java/dumbmachine/GateLearnUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnUiSmoke.java)
- [src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java)
- [src/testfx/java/dumbmachine/GateSweepUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateSweepUiSmoke.java)
