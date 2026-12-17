# OpenCode work order — Crimson Panda multi-learner repair

**Priority:** repair the experimental machinery before additional paid learning runs.
**Evidence:** first four-learner live run, 2026-12-16 10:37 PM Pacific, Crimson Panda telemetry, session `f28bc4c0-62c0-4ab5-9479-6375b11ebfd5`.
**Scope:** DumbMachine; preserve the existing multi-learner architecture, shared budget, immutable version history, evidence cache, and paired/matched comparison protocol. Read MULTI_LEARNER_SPEC.md and STATUS.md first. This is an implementation work order; mark requirements complete only when verified.

## What happened

Four authors finished a cycle. L1 promoted version 10 (12/12 valid, +115 points), L3 promoted version 11 (16/16 valid, +115 points). L2 and L4 retained their root head after staging failed with "Color name already has another definition; create a new color." Those failures are infrastructure errors, not evidence against their hypotheses. Total recorded spend was $0.007145: four author requests ($0.006122) and 28 oracle requests ($0.001023). Three SQLite busy errors at author-run creation recovered. All four prompts began from version 1 despite legacy adoption telemetry identifying quick session 10, head 9. All four authors received 4404 input tokens and substantially overlapping corpus examples; all pursued subject/predicate structures. This run demonstrates working parallel inference and generation but not a reliable scientific comparison of independent heads.

## P0 — isolate proposal identity under concurrency

Known source: `author/AuthorContext.java` computes a namespace from MAX(author_runs.id)+1 before the actual author-run ID is allocated. Concurrent contexts can therefore advertise the same prefix. The run produced repeated exp-r16- prefixes for three authors; staging rejected two proposals.

- Allocate a durable, unique proposal identity before constructing its prompt, or use an equivalently collision-free identity tied to a durable learner/session/cycle/attempt. Avoid speculative next-ID queries. Persist the identity with the attempt; retries and process restarts must preserve the intended namespace and avoid duplicate allocations.
- Enforce isolation at staging, not just by asking the model to follow naming conventions. Two independent hypotheses using the same local alias but different definitions must coexist; unambiguous references to existing immutable definitions must remain intact. Canonicalize new aliases and all references consistently, or enforce and retry a valid namespace before staging; do not mutate the parent grammar or silently reinterpret ambiguous references.
- Preserve compatibility with existing stored proposals, replays, resume and accepted grammar versions. Do not change the semantic identity rules for shared immutable evidence as a workaround.
- Distinguish infrastructure/staging failures from evaluated hypotheses in persisted status, scores, telemetry and UI. Failed staging must not become negative linguistic evidence or a scientific rejection. Preserve actual accounted spend and expose actionable diagnostics.
- Investigate the recovered SQLITE_BUSY errors in `AuthorStore.begin`. Keep write transactions short; ensure bounded retry and idempotent author-run creation; avoid serializing network inference or generation unnecessarily. Ensure retries cannot lose or duplicate reservations, author runs or accounting.

Acceptance: run concurrent author contexts against real SQLite (synchronize them deliberately at the former race). Stub inference to return identical local color names with different definitions, stage all four, compile/generate using the native CLIPS path, and verify each proposal and parent is independent. Verify exact references to existing definitions, interruption/restart, repeated retry, and old stored proposal compatibility. No paid API calls.

## P0 — fix legacy head adoption and safely recover affected installations

Known source: `population/PopulationStore.java` adopts the legacy quick-session head, but ensureLearnerCount may fork from the default root before adoption. `improvement/QuickLearning.java` startPopulationSession adopts inside its transaction but uses an already supplied learner snapshot (currentVersion, seed, offset) afterward. `LearnView.startPopulation` ensures the learner count and then starts sessions. Adoption telemetry is not sufficient if actual session parents are stale.

- Complete legacy adoption before creating additional learners, selecting their fork parents, or constructing sessions. Read authoritative learner state inside the same transaction that constructs a new session; don't trust a stale UI snapshot.
- A migration from a legacy progressed single head must preserve that head and its actual lineage/parameters; additional initial learners should fork from the adopted head. A genuinely new database should still start at its legitimate root.
- Make adoption atomic and idempotent with durable provenance (legacy session, adopted version, learner, applicable seed/offset). Preserve histories and scores; do not fabricate attribution for historical records.
- Existing affected installs may already have genuine descendants of the wrong root (e.g. v10 and v11) and a populated adoption marker. Do not automatically reset such heads, delete learned versions, alter existing session parents, or rerun destructive migrations. Provide a simple explicit, non-destructive recovery operation in the learner UI to fork a learner from an existing chosen version (including the prior legacy head), if equivalent functionality does not already exist. Surface the adopted version when it is known; do not guess provenance when it cannot be recovered. Confirm recovery before changing any selected live learner; preserve inspectability of every prior head. Disallow changing the parent of an active session; handle pause/resume correctly.
- Emit actionable migration/fork/start telemetry with learner ID, session, parent version, and origin. Report unexpected stale state rather than quietly falling back to the root.

Acceptance: create a populated legacy single-learner fixture whose head is not the root (analogous to v9), launch a four-learner population, and assert that the first new sessions have the adopted version as parent, including when a stale learner snapshot is supplied. Restart twice; verify idempotence. Test fresh DB, partial migration with descendants already present, explicit recovery, paused/active sessions and preserved history. Never operate on the user's real database in tests.

## P1 — independent sampling and learning trajectories

Known source: `AuthorContext.sample(c, offset)` chooses four deterministic corpus neighborhoods (32 examples) from offset alone. Population forks have distinct seeds but initially share offset zero, and QuickLearning advances offsets similarly. Distinct RNG seed fields are not useful if author context selection ignores them.

- Give each learner a deterministic, independently varied TRAIN-corpus sample stream (seed-aware selection and/or stratified offset allocation); successive cycles should explore new data. For realistic corpora, avoid the same four neighborhoods for all heads by default; handle tiny corpora where overlap is unavoidable. Preserve reproducibility across pause/resume, restart and replay, and retain exact sample provenance.
- Keep author exploration separate from matched benchmark evaluation. Do not vary held-out evaluation cases, comparison settings, or shared oracle semantics between learners; do not introduce TRAIN/test leakage. Keep the shared evidence cache and correct reuse accounting.
- Inspect context construction: clearly distinguish learner-local history from other learners' shared evidence; preserve valuable common knowledge, rather than cloning the same trajectory or hiding useful evidence. Do not impose artificial grammar differences or force author personas merely to create diversity.
- Add compact telemetry for sample selection (corpus fingerprint, seed/offset or selection algorithm version, sampled corpus coordinates/IDs) and proposal identity; avoid logging duplicate full-text prompts solely for diagnostics.

Acceptance: on a realistically sized corpus, four same-parent learners with different seeds select materially different training sets (e.g. each pair shares fewer than half of the 32 examples on the test fixture); repeating identical persisted state reproduces exact selections. Later cycles advance deterministically; tiny/empty corpus behavior remains defined, and no non-TRAIN sample enters author context. Matched comparisons continue testing identical evaluation cases. Demonstrate distinct sample inputs, not guaranteed distinct learned grammars.

## Test and delivery sequence

1. Reproduce the P0 failures with regression tests before fixes where practicable.
2. Implement and test P0 namespace/staging and adoption separately, then P1 sampling; keep commits reviewable.
3. Extend existing PopulationTest, MultiLearnerTest, PopulationLedgerTest, QuickLearningTest, AuthorTest and PopulationCompareTest or add appropriately named focused tests. Exercise actual SQLite and native CLIPS, not only mocks. Run the existing offline suite (see tools/test.ps1 and repository docs) with the repository's supported JDK/native dependencies. Report any blocked verification honestly; no dependency downloads unless needed and authorized, no paid inference.
4. Verify JavaFX learner recovery controls and ensure existing start/pause/budget controls still behave correctly. If GUI cannot be exercised locally, record that limitation; include a manual checklist.
5. Update docs/STATUS.md with fixes, actual test results, any limitations, and migration/recovery instructions for the existing install. Commit implementation and tests. Leave this work order as durable provenance and mark completed items in it.

## Next live-run gate (owner runs, not OpenCode)

After offline acceptance, the owner can explicitly initiate a four-learner run with their chosen shared cash ceiling and one cycle each. Inspect telemetry for correct parent heads, unique proposal namespaces, varied TRAIN samples, no infrastructure-induced hypothesis rejection, no unaccounted reservations or duplicate requests, and valid matched evaluation. An author may legitimately propose a bad grammar or no promotion; do not require all heads to improve. Do not spend inference budget to satisfy this work order without owner's permission.
