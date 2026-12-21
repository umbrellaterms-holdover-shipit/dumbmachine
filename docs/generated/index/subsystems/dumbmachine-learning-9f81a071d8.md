<!-- Ratchet generated index; do not edit. -->
# dumbmachine::learning

## Symbols

- [dumbmachine::learning::AcquisitionSelector](../symbols/dumbmachine-learning-AcquisitionSelector-interfacedumbmachine-1-1learn-9e8c4f618f.md) (interface, 4 members) — [src/main/java/dumbmachine/learning/AcquisitionSelector.java](../../../../src/main/java/dumbmachine/learning/AcquisitionSelector.java)
  - Pure, deterministic selection against a supplied candidate pool. No oracle calls.
  - Members: select, random, impact, diverseImpact
- [dumbmachine::learning::ActiveScoring](../symbols/dumbmachine-learning-ActiveScoring-classdumbmachine-1-1learning-1-1-ac-7587f37147.md) (class, 6 members) — [src/main/java/dumbmachine/learning/ActiveScoring.java](../../../../src/main/java/dumbmachine/learning/ActiveScoring.java)
  - Refit between batches; select diverse probes without requiring more oracle calls.
  - Members: c, Item, Slot, ActiveScoring, refresh, slots
- [dumbmachine::learning::ActiveSweep](../symbols/dumbmachine-learning-ActiveSweep-classdumbmachine-1-1learning-1-1-acti-8b4395de16.md) (class, 44 members) — [src/main/java/dumbmachine/learning/ActiveSweep.java](../../../../src/main/java/dumbmachine/learning/ActiveSweep.java)
  - Restored bidirectional active-sweep (plan Section 4 / reference active\_sweep.py ): resumable, budgeted acquisition over the sparse fragment/query graph, context-i
...\[excerpt omitted\]...
caller; the sweep records observations and runs the loop. Deterministic under a reproducible seed; no author call, no paid inference.
  - Members: FRONTIER\_LIMIT, FRONTIER\_DELTA, DEFAULT\_POOL\_SIZE, SUPPORT\_THRESHOLD, MAX\_OUTSTANDING\_CAP, c, model, contextKey, sessionBudget, PairKey, Candidate, Counts, Report
...\[excerpt omitted\]...
lreadyObserved, predicted, support, fragmentPool, queryPool, counts, payload, trim, exploration, seed, poolSize, oracleVersion, judge
- [dumbmachine::learning::BayesianMembershipEstimator](../symbols/dumbmachine-learning-BayesianMembershipEstimator-classdumbmachine-1-1l-7f1c2562a0.md) (class, 7 members) — [src/main/java/dumbmachine/learning/BayesianMembershipEstimator.java](../../../../src/main/java/dumbmachine/learning/BayesianMembershipEstimator.java)
  - Beta-smoothed blend of query-local and fragment-side observed frequencies, ported at equation parity from the reference learning/membership.py ( BayesianMembershi
...\[excerpt omitted\]...
§5 evidence isolation (no cross-context evidence). UNKNOWN and UNCERTAIN contribute nothing; the estimator never manufactures labels.
  - Members: NAME, store, alpha, beta, BayesianMembershipEstimator, probabilityValid
- [dumbmachine::learning::CandidatePopulation](../symbols/dumbmachine-learning-CandidatePopulation-classdumbmachine-1-1learning--aa488c5a9e.md) (class, 10 members) — [src/main/java/dumbmachine/learning/CandidatePopulation.java](../../../../src/main/java/dumbmachine/learning/CandidatePopulation.java)
  - The fragment population the learner explores, partitioned per query into valid/invalid/ uncertain/unknown from context-scoped sparse observations (reference learn
...\[excerpt omitted\]...
ups each population fragment by its judgment for that query, with unobserved pairs grouped under UNKNOWN (absent row, never a label).
  - Members: c, store, contextKey, fragmentIds, Partition, QueryScore, CandidatePopulation, partition
- [dumbmachine::learning::Committee](../symbols/dumbmachine-learning-Committee-classdumbmachine-1-1learning-1-1-commit-5a3bb0587b.md) (class, 9 members) — [src/main/java/dumbmachine/learning/Committee.java](../../../../src/main/java/dumbmachine/learning/Committee.java)
  - Noisy binary hypotheses, with abstention. Recompute from evidence to avoid double-counting on resume.
  - Members: posterior, error, Hypothesis, Posterior, Score, Committee, score, entropy
- [dumbmachine::learning::CommitteeStore](../symbols/dumbmachine-learning-CommitteeStore-classdumbmachine-1-1learning-1-1-c-642dbfdab1.md) (class, 4 members) — [src/main/java/dumbmachine/learning/CommitteeStore.java](../../../../src/main/java/dumbmachine/learning/CommitteeStore.java)
  - Committee priors and predictions are persistent; posterior is derived from the observation cache.
  - Members: c, CommitteeStore, load, add
- [dumbmachine::learning::CoordinatorRuntime](../symbols/dumbmachine-learning-CoordinatorRuntime-classdumbmachine-1-1learning-1-03aa6bdc0b.md) (class, 11 members) — [src/main/java/dumbmachine/learning/CoordinatorRuntime.java](../../../../src/main/java/dumbmachine/learning/CoordinatorRuntime.java)
  - Shared production runtime hooks for the LearningCoordinator , used by BOTH the primary Learn workflow and the diagnostic Sweep screen (STANDALONE P1): they drive 
...\[excerpt omitted\]...
fier/oracle/author are built on the caller's live, worker-owned connection (never a connection that is closed when metadata is read).
  - Members: scriptedOracle, scriptedAuthor, scriptedOracleVersion, CoordinatorRuntime, injectScriptedProviders, clearScriptedProviders, configuredLearner, spec, hasScriptedOracle, model, confidences
- [dumbmachine::learning::CorpusBootstrap](../symbols/dumbmachine-learning-CorpusBootstrap-classdumbmachine-1-1learning-1-1--15deb5e247.md) (class, 16 members) — [src/main/java/dumbmachine/learning/CorpusBootstrap.java](../../../../src/main/java/dumbmachine/learning/CorpusBootstrap.java)
  - Cold-start bootstrap for a fresh (invalidated) active learning context (INTEGRATION\_COMPLETION §2.A), rebuilt for real-corpus scale (REAL\_CORPUS\_ACCEPTANCE P0). A
...\[excerpt omitted\]...
tokens.token\_id ) instead of assuming the token id equals the fragment id — the old accidental fresh-database id-lockstep assumption.
  - Members: CRITERION, DEFAULT\_WINDOW\_SENTENCES, DEFAULT\_WINDOW\_MILLIS, WINDOW\_SENTENCES, c, Stats, Result, CorpusBootstrap, bootstrap, materialize, Checkpoint, checkpoint, Window, readWindow, commitWindow, countTokenFragments
- [dumbmachine::learning::EvidenceStore](../symbols/dumbmachine-learning-EvidenceStore-classdumbmachine-1-1learning-1-1-ev-6776d4aa76.md) (class, 7 members) — [src/main/java/dumbmachine/learning/EvidenceStore.java](../../../../src/main/java/dumbmachine/learning/EvidenceStore.java)
  - Observation cache: UNKNOWN is absent, UNCERTAIN is an actual acquired answer.
  - Members: c, Query, Observation, EvidenceStore, query, record, judgment
- [dumbmachine::learning::EvidenceStoreV2](../symbols/dumbmachine-learning-EvidenceStoreV2-classdumbmachine-1-1learning-1-1--32640f5ddc.md) (class, 8 members) — [src/main/java/dumbmachine/learning/EvidenceStoreV2.java](../../../../src/main/java/dumbmachine/learning/EvidenceStoreV2.java)
  - Sparse empirical observation store for the V2 learner (plan Section 2.3). UNKNOWN = absent row (lazily, never materialized as a label). Every observation is conte
...\[excerpt omitted\]...
 here. This writer records evidence only; budget reservations happen at dispatch time (P4) and a cache hit here costs no reservation.
  - Members: c, Observation, EvidenceStoreV2, record, judgment, observed, binaryCounts, fragmentBinaryCounts
- [dumbmachine::learning::ExperimentStore](../symbols/dumbmachine-learning-ExperimentStore-classdumbmachine-1-1learning-1-1--0618012117.md) (class, 8 members) — [src/main/java/dumbmachine/learning/ExperimentStore.java](../../../../src/main/java/dumbmachine/learning/ExperimentStore.java)
  - Durable candidate pool; dispatch and reservation lifecycle belong to Wave 3.
  - Members: c, Candidate, ExperimentStore, create, propose, hypothesis, predict, pending
- [dumbmachine::learning::Frontier](../symbols/dumbmachine-learning-Frontier-classdumbmachine-1-1learning-1-1-frontie-21db744ffa.md) (class, 2 members) — [src/main/java/dumbmachine/learning/Frontier.java](../../../../src/main/java/dumbmachine/learning/Frontier.java)
  - Negative-space probes: bounded mutations of generated surfaces, not assumed invalid labels.
  - Members: Frontier, mutations
- [dumbmachine::learning::Information](../symbols/dumbmachine-learning-Information-classdumbmachine-1-1learning-1-1-info-fd865dc642.md) (class, 5 members) — [src/main/java/dumbmachine/learning/Information.java](../../../../src/main/java/dumbmachine/learning/Information.java)
  - Information-theoretic utilities ported at equation parity from the reference V2 learner ( learning/information.py and learning/game.py ). No massaging: these functions reproduce the reference numbers exactly on the same inputs.
  - Members: Information, entropy, expectedBinaryInformation, knownPartitionUtility, sparseExplorationValue
- [dumbmachine::learning::LearningContext](../symbols/dumbmachine-learning-LearningContext-classdumbmachine-1-1learning-1-1--032b1aff65.md) (class, 12 members) — [src/main/java/dumbmachine/learning/LearningContext.java](../../../../src/main/java/dumbmachine/learning/LearningContext.java)
  - Durable invalidation context (mandate §5 / plan §6). The epoch lives in the settings table under EPOCH\_KEY ; every dm\_v2 table and learner head is scoped by a con
...\[excerpt omitted\]...
d by the fresh context. A writer that captured an older context fails its region check and can never write into fresh learning state.
  - Members: EPOCH\_KEY, DEFAULT\_CONTEXT, c, LearningContext, epoch, current, capture, fence, Reset, reset, resetInTransaction, context
- [dumbmachine::learning::LearningCoordinator](../symbols/dumbmachine-learning-LearningCoordinator-classdumbmachine-1-1learning--5ad9534eb1.md) (class, 12 members) — [src/main/java/dumbmachine/learning/LearningCoordinator.java](../../../../src/main/java/dumbmachine/learning/LearningCoordinator.java)
  - One machine-owned integration cycle (INTEGRATION\_COMPLETION §2.B critical path): the machine owns every experiment, source span, membership, grammar, objective an
...\[excerpt omitted\]...
-allocated target color, evidence and capability surface — never spans, memberships, grammars, objectives, expected labels or scores.
  - Members: NOOP, c, Spec, Cycle, LearningCoordinator, runCycle, Continuous, runContinuous, buildModel, confidences
- [dumbmachine::learning::LearningLock](../symbols/dumbmachine-learning-LearningLock-classdumbmachine-1-1learning-1-1-lea-727c9ea167.md) (class, 5 members) — [src/main/java/dumbmachine/learning/LearningLock.java](../../../../src/main/java/dumbmachine/learning/LearningLock.java)
  - Process-wide gate preventing two LearningCoordinator runs from being active at once, including across the Learn and Sweep views. External inference is budgeted an
...\[excerpt omitted\]...
so a second concurrent coordinator must not be able to launch. The holder MUST call release() when the run ends (success or failure).
  - Members: HELD, LearningLock, tryAcquire, release, isHeld
- [dumbmachine::learning::MembershipSource](../symbols/dumbmachine-learning-MembershipSource-enumdumbmachine-1-1learning-1-1--ee67138497.md) (enum, 4 members) — [src/main/java/dumbmachine/learning/MembershipSource.java](../../../../src/main/java/dumbmachine/learning/MembershipSource.java)
  - Basis of a membership/probability answer (reference representation/membership.py ). UNKNOWN is a first-class source: absent evidence is never a label. Predictions derived from executable rules are INFERRED and are experimentation candidates, never evidence.
  - Members: OBSERVED, PROVENANCE, INFERRED, UNKNOWN
- [dumbmachine::learning::OnlineMaterializer](../symbols/dumbmachine-learning-OnlineMaterializer-classdumbmachine-1-1learning-1-46df4450a4.md) (class, 6 members) — [src/main/java/dumbmachine/learning/OnlineMaterializer.java](../../../../src/main/java/dumbmachine/learning/OnlineMaterializer.java)
  - Online materialization bridge (plan Section 7 / mandate Section 6): re-homes live Chat contributions into the active-learning sweep/rule-task path. Every eligible
...\[excerpt omitted\]...
whole-material hole (0,len) makes the contribution itself the query surface, so the sweep can substitute candidate fragments into it.
  - Members: c, queries, Result, OnlineMaterializer, materialize, materializedQueryIds
- [dumbmachine::learning::PredictionCache](../symbols/dumbmachine-learning-PredictionCache-classdumbmachine-1-1learning-1-1--15ee4ed374.md) (class, 13 members) — [src/main/java/dumbmachine/learning/PredictionCache.java](../../../../src/main/java/dumbmachine/learning/PredictionCache.java)
  - Lazy cache of derived color facts from executable CLASSIFY rules (plan Section 2.4). Predictions are INFERRED, never evidence: absent rows are UNKNOWN (never a la
...\[excerpt omitted\]...
lidate purges stale-hash rows explicitly. No eager classification: facts are derived only for the fragment candidates requested here.
  - Members: c, Derived, Prediction, PredictionCache, classify, predictions, invalidate, invalidateAll, rulesHash, statusOf, store, observedFacts, isObservedInvalid
- [dumbmachine::learning::QuerySelector](../symbols/dumbmachine-learning-QuerySelector-classdumbmachine-1-1learning-1-1-qu-c2996d54f6.md) (class, 3 members) — [src/main/java/dumbmachine/learning/QuerySelector.java](../../../../src/main/java/dumbmachine/learning/QuerySelector.java)
  - Query scoring ported at equation parity from the reference queries/selector.py (score\_query): the expected binary information of a query's partition spread over t
...\[excerpt omitted\]...
s = \|valid\| + sum p; invalid\_mass = \|invalid\| + sum (1-p); uncertain = \|uncertain\| utility = EBI(valid\_mass, invalid\_mass, uncertain)
  - Members: c, QuerySelector, scoreQuery
- [dumbmachine::learning::QueryStore](../symbols/dumbmachine-learning-QueryStore-classdumbmachine-1-1learning-1-1-query-50df3f813f.md) (class, 17 members) — [src/main/java/dumbmachine/learning/QueryStore.java](../../../../src/main/java/dumbmachine/learning/QueryStore.java)
  - Durable one-hole substitution queries (plan Section 2.2). A query is rooted in any exact source structure (sentence, source span, conversation contribution, or co
...\[excerpt omitted\]...
s are validated against the origin material at creation. Queries are machine-extracted from corpus structures; never author-invented.
  - Members: c, Query, QueryStore, originMaterial, get, validateHole, create, substitute, substituteBytes, fragmentMaterial, isProvenance, applicable, originSql, row, kindSql, kindOf, tokenByteSpan
- [dumbmachine::learning::RuleInformedSweepModel](../symbols/dumbmachine-learning-RuleInformedSweepModel-classdumbmachine-1-1learni-fba4aecc7b.md) (class, 30 members) — [src/main/java/dumbmachine/learning/RuleInformedSweepModel.java](../../../../src/main/java/dumbmachine/learning/RuleInformedSweepModel.java)
  - Plan Section 4.1 prediction model for the sweep: a support-weighted blend of the empirical Beta-smoothed baseline (reference BayesianMembershipEstimator ) and a r
...\[excerpt omitted\]...
 prediction-cache-backed (mandate §2: a new fragment inherits predictive properties immediately when a new rule's predicate applies).
  - Members: c, contextKey, estimator, classifier, populationSize, predictionVersion, predictionHash, partitionCache, queryCountsCache, colorCache, compatibilityCache, fragmen
...\[excerpt omitted\]...
, reach, refreshReachIndexes, derivedColors, partitionOf, queryCounts, refreshFragmentBinary, mergeFragmentBinaryDelta, compatibility
- [dumbmachine::learning::SessionBudget](../symbols/dumbmachine-learning-SessionBudget-classdumbmachine-1-1learning-1-1-se-1df8865bb5.md) (class, 13 members) — [src/main/java/dumbmachine/learning/SessionBudget.java](../../../../src/main/java/dumbmachine/learning/SessionBudget.java)
  - Cumulative session request budget covering ALL external inference (oracle judgments, theory-authoring, and provider-bound retries), enforced centrally and durably
...\[excerpt omitted\]...
 active at a time (coordinator lock), so the static in-flight counter is unambiguous; it is reset when a fresh continuous run begins.
  - Members: DEFAULT\_LIMIT, IN\_FLIGHT, c, SessionBudget, Snapshot, setLimit, renew, limit, tryAcquire, tryAcquireAttempt, release, snapshot, resetInflight
- [dumbmachine::learning::SparseMembership](../symbols/dumbmachine-learning-SparseMembership-classdumbmachine-1-1learning-1-1-49cdd068b2.md) (class, 15 members) — [src/main/java/dumbmachine/learning/SparseMembership.java](../../../../src/main/java/dumbmachine/learning/SparseMembership.java)
  - Bounded regularized logistic matrix factorization. Unknown cells are not negative examples. Only binary observations enter training.
  - Members: words, contexts, a, b, ab, bb, ac, bc, rank, intercept, Cell, Estimate, SparseMembership, estimate, prob
- [dumbmachine::learning::SweepModel](../symbols/dumbmachine-learning-SweepModel-interfacedumbmachine-1-1learning-1-1-s-2988d55a36.md) (interface, 3 members) — [src/main/java/dumbmachine/learning/SweepModel.java](../../../../src/main/java/dumbmachine/learning/SweepModel.java)
  - Prediction model consumed by the bidirectional active-sweep (plan Section 4.1). For a candidate (query q, fragment f) it produces a predicted probability of VALID
...\[excerpt omitted\]...
color and every fragment the classifier derives it for. A pair with zero color-reach is never bought on individual uncertainty alone.
  - Members: predict, observationsSettled, Prediction

## Related documentation

- [DumbMachine — restore bidirectional learning with executable colors](../../../BIDIRECTIONAL_RULE_LEARNING.md)
- [DumbMachine domain generalization — architecture plan](../../../DOMAIN_GENERALIZATION_PLAN.md)
- [Integration completion — call-path audit & implementation checklist](../../../INTEGRATION_AUDIT.md)
- [Integration completion correction — 2026-12-19](../../../INTEGRATION_COMPLETION.md)
- [Real-corpus operational acceptance: scale, observability, responsive UI](../../../REAL_CORPUS_ACCEPTANCE.md)
- [Standalone learning: operational and correctness repair — 2026-12-19](../../../STANDALONE_COMPLETION.md)
- [Implementation status](../../../STATUS.md)
- [docs/ratchet INDEX](../../../ratchet/INDEX.md)
- [docs/ratchet INDEX](../../../ratchet/README.md)
- [REAL\_CORPUS\_ACCEPTANCE P0: Bounded Incremental Materialization Verified at Owner Scale](../../../ratchet/gaps/01-real-corpus-p0-materialization.md)
- [REAL\_CORPUS\_ACCEPTANCE P2: Safe Controls Lifecycle Verification](../../../ratchet/gaps/02-safe-controls-lifecycle.md)
- [REAL\_CORPUS\_ACCEPTANCE P3: Structured Telemetry Stream Verification](../../../ratchet/gaps/03-telemetry-structured-stream.md)
- [Stale / Contradictory Claims from Historical Notes vs Current Code](../../../ratchet/gaps/05-historical-claims-vs-code.md)
- [Bounded Incremental Corpus Materialization (CorpusBootstrap)](../../../ratchet/knowledge/01-bootstrap-incremental.md)
- [Context Invalidation / Reset (LearningContext)](../../../ratchet/knowledge/02-context-invalidation.md)
- [Scale-Safe Prediction Model (RuleInformedSweepModel)](../../../ratchet/knowledge/03-sweep-model.md)
- [Responsive JavaFX UI Assertions and Thresholds](../../../ratchet/knowledge/04-responsive-ui.md)

## SQL object mentions

- [budget\_renewals](../database/budget-renewals-8db69cc85a.md)
- [candidate\_predictions](../database/candidate-predictions-3c53351222.md)
- [chat\_messages](../database/chat-messages-5346bab86a.md)
- [colors](../database/colors-5f40adcebb.md)
- [conversations](../database/conversations-5c0dc93918.md)
- [dm\_v2\_bootstrap](../database/dm-v2-bootstrap-63531ed120.md)
- [dm\_v2\_observations](../database/dm-v2-observations-73ed7ba95f.md)
- [dm\_v2\_pairs](../database/dm-v2-pairs-7c4d0b70e5.md)
- [dm\_v2\_predictions](../database/dm-v2-predictions-989c72db61.md)
- [dm\_v2\_queries](../database/dm-v2-queries-bd0cf395ff.md)
- [dm\_v2\_rule\_task\_authors](../database/dm-v2-rule-task-authors-991886fb38.md)
- [dm\_v2\_rule\_tests](../database/dm-v2-rule-tests-ac799442c6.md)
- [dm\_v2\_runs](../database/dm-v2-runs-c84d34cdff.md)
- [experiment\_candidates](../database/experiment-candidates-26af1d5b59.md)
- [experiments](../database/experiments-8b2df81cc3.md)
- [fragments](../database/fragments-d1525eb2d2.md)
- [grammar\_versions](../database/grammar-versions-d209d25486.md)
- [hypotheses](../database/hypotheses-3eb74861c9.md)
- [learners](../database/learners-dc2ae85746.md)
- [observations](../database/observations-bfc5a6b45b.md)
- [oracle\_configs](../database/oracle-configs-20a24b747f.md)
- [quarantine\_history](../database/quarantine-history-ab1812063d.md)
- [queries](../database/queries-07193df400.md)
- [sentence\_tokens](../database/sentence-tokens-8b7076447d.md)
- [sentences](../database/sentences-523411ab0c.md)
- [session\_budget](../database/session-budget-a4b7c4ea61.md)
- [settings](../database/settings-cde0fb0dec.md)
- [source\_spans](../database/source-spans-15ecec5dbc.md)
- [tokens](../database/tokens-c51e455b41.md)
- [version\_memberships](../database/version-memberships-50583d2c85.md)

## Tests mentioning source symbols

- [src/test-retired/java/dumbmachine/GateD2ScopeTest.java](../../../../src/test-retired/java/dumbmachine/GateD2ScopeTest.java)
- [src/test-retired/java/dumbmachine/GateDLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateDLearningTest.java)
- [src/test-retired/java/dumbmachine/GateESourceTest.java](../../../../src/test-retired/java/dumbmachine/GateESourceTest.java)
- [src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java](../../../../src/test-retired/java/dumbmachine/GateHOnlineLearningTest.java)
- [src/test-retired/java/dumbmachine/PopulationLedgerTest.java](../../../../src/test-retired/java/dumbmachine/PopulationLedgerTest.java)
- [src/test/java/dumbmachine/ActiveLearningTest.java](../../../../src/test/java/dumbmachine/ActiveLearningTest.java)
- [src/test/java/dumbmachine/ActiveSweepScaleTest.java](../../../../src/test/java/dumbmachine/ActiveSweepScaleTest.java)
- [src/test/java/dumbmachine/ActiveSweepTest.java](../../../../src/test/java/dumbmachine/ActiveSweepTest.java)
- [src/test/java/dumbmachine/AttemptGateTest.java](../../../../src/test/java/dumbmachine/AttemptGateTest.java)
- [src/test/java/dumbmachine/BenchmarkTest.java](../../../../src/test/java/dumbmachine/BenchmarkTest.java)
- [src/test/java/dumbmachine/ClassificationTest.java](../../../../src/test/java/dumbmachine/ClassificationTest.java)
- [src/test/java/dumbmachine/ColdStartAcceptanceTest.java](../../../../src/test/java/dumbmachine/ColdStartAcceptanceTest.java)
- [src/test/java/dumbmachine/CoordinatorContinuousTest.java](../../../../src/test/java/dumbmachine/CoordinatorContinuousTest.java)
- [src/test/java/dumbmachine/CoordinatorTest.java](../../../../src/test/java/dumbmachine/CoordinatorTest.java)
- [src/test/java/dumbmachine/CoordinatorWalk.java](../../../../src/test/java/dumbmachine/CoordinatorWalk.java)
- [src/test/java/dumbmachine/CorpusBootstrapTest.java](../../../../src/test/java/dumbmachine/CorpusBootstrapTest.java)
- [src/test/java/dumbmachine/LearningContextTest.java](../../../../src/test/java/dumbmachine/LearningContextTest.java)
- [src/test/java/dumbmachine/OnlineLearningTest.java](../../../../src/test/java/dumbmachine/OnlineLearningTest.java)
- [src/test/java/dumbmachine/OracleTest.java](../../../../src/test/java/dumbmachine/OracleTest.java)
- [src/test/java/dumbmachine/PersistenceTest.java](../../../../src/test/java/dumbmachine/PersistenceTest.java)
- [src/test/java/dumbmachine/QuerySubstrateTest.java](../../../../src/test/java/dumbmachine/QuerySubstrateTest.java)
- [src/test/java/dumbmachine/RealCorpusScaleAcceptanceTest.java](../../../../src/test/java/dumbmachine/RealCorpusScaleAcceptanceTest.java)
- [src/test/java/dumbmachine/RuleTaskCorrectnessTest.java](../../../../src/test/java/dumbmachine/RuleTaskCorrectnessTest.java)
- [src/test/java/dumbmachine/RuleTaskTest.java](../../../../src/test/java/dumbmachine/RuleTaskTest.java)
- [src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnContinuousUiSmoke.java)
- [src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateLearnLifecycleUiSmoke.java)
- [src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateResponsiveUiSmoke.java)
- [src/testfx/java/dumbmachine/GateSweepUiSmoke.java](../../../../src/testfx/java/dumbmachine/GateSweepUiSmoke.java)
