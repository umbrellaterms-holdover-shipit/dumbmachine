# Implementation status

## Wave 0 — foundation implemented; target verification pending
- Clean Java source layout replaces tracked Python code and tests. Git history retained.
- Offline PowerShell dependency check, compile, launch, test and package scripts.
- Shared IDEA module and launch configurations.
- JavaFX foundation window with asynchronous diagnostics and real statuses.
- SQLite transactional schema bootstrap and in-memory round-trip smoke.
- Actual CLIPSJNI rule firing and result assertion in a disposable JVM, supervised with a wall-clock timeout. Trusted fixture only; not yet a sandbox for arbitrary authored rules.

**Verification:** source written against public CLIPSJNI 6.4 API; no installed Windows JDK/JavaFX/JDBC/JNI binaries accessible in this session. Compilation, launch and native tests are unverified until run locally. No binaries downloaded or committed. Packaging is a folder distribution requiring JDK 27, not a bundled runtime.

## Wave 1 — persistence core implemented; verification pending
- Transactional schema v2, corpus import (one UTF-8 utterance per line), normalized dedup and cross-split rejection. Only training tokens populate the lexicon.
- Structural fragments with stable IDs and ordered children; same surface may have multiple structures.
- Atomic sealed single-parent grammar snapshots with overlapping color properties and rule revisions. Sealing is currently enforced by repository API, not database triggers; merge, derivation writer and native rule validation remain later work.
- Versioned query identity, observed/uncertain/unknown distinction, cached labels, persistent hypotheses/candidates and deterministic random/impact selectors. No live oracle, reservation/dispatch or statistical model yet.
- Persistence integration test added to local test script.
- Target compilation and JDBC execution not yet verified. Exact normalized cross-split duplicate checking is not near-duplicate detection. Author-facing holdout access controls must still be enforced at the author boundary.
- JavaFX corpus import and paged inspectors for training sentences, tokens/colors, fragments, versions/rules, experiments and evidence. No live editing beyond corpus import yet.
Next: Wave 2 native production protocol and bounded generation. Windows build and runtime acceptance remain pending.

## Wave 2 — initial generation vertical slice
- Shared IDEA run configurations moved into .idea/runConfigurations.
- Actual CLIPS worker runs a restricted binary defrule subset over numeric fragment/color handles. Host validates candidate lineage, composes fragments, persists derivations, and checks requested token multiplicity, positions, color and length. Round, input, result, depth and firing caps; worker wall timeout. No arbitrary authored rules accepted; native OS memory/privilege sandbox not yet implemented. JVM heap cap is not a CLIPS native memory cap.
- Interactive generator with fixture installer, version and constraint settings, seed and output derivation viewer. Fixture is manually authored, not learned grammar. Output counts are bounded search results, not total language productivity or oracle-validated sentences.
- Current limitations: binary composition only, bounded seeded heuristic search (not complete goal-directed search); recognition and general rule validation, cancellation UI, wider constraint support, and exhaustive counting remain outstanding. Timeout aborts generation; committed derivations may remain. Seed membership retrieval limited to first 10,000 rows. No runtime LLM.
- Generation integration tests added; target JDK/JNI/JDBC execution not verified here.
Next: extend production protocol and introduce persistent oracle/experiment dispatch (Wave 3).

## Environment alignment
Project SDK is 27, project/module language level and command-line release are 17, matching AnaCat. Keep the existing JavaFX SDK; support DLLs in lib/javafx or lib/javafx/bin. Local native-access flags include JavaFX graphics and unnamed JNI/JDBC modules. Windows verification remains pending.

## Wave 3 — initial persistent oracle vertical slice
- Schema v3: oracle configuration and durable attempt ledger; atomic claim before dispatch, bounded concurrent calls, cache reuse across experiments, pause after batch and resume; unknown/uncertain/failure separated. Unresolved attempts block automatic replay; recovery/reconciliation UI and explicit retry policy still outstanding.
- OpenRouter exact-label client, independent configurable model, credentials environment or transient UI, synthetic fixture oracle, response usage/cost decoding. No live calls tested. Reserve-based spend controls are estimates, not guaranteed provider-side hard limits; unknown costs retain reservations, actual reported costs may exceed them.
- Generator can queue distinct results without sending requests. Experiments screen lists saved experiments and attempt ledger and can run/pause/resume. Initial selector scores for generated outputs are equal; actual disagreement scoring and statistical learning are Wave 4. Holdout protection is exact-string only.
- Test fixtures for budget/caching/pause/resume/error/decoding. Target compilation and tests still pending. No automatic provider retry/backoff or full failure reconciliation yet.

## CLIPSJNI worker teardown compatibility
Target screenshot shows SQLite schema 2 passing and CLIPSJNI Environment.destroy() throwing IllegalArgumentException for a missing BaseRouter6. Both one-shot worker JVMs now rely on process teardown instead of explicit Environment.destroy(); no native environment is reused in a long-lived process. Actual smoke assertions and nonzero failure exits remain intact. Overview no longer appends PASS before a check has returned. Target re-test pending.

## Wave 4 — first adaptive acquisition vertical slice
- Weighted noisy hypothesis committee with explicit ALLOW/FORBID/UNKNOWN predictions, recomputed posterior from cached evidence; uncertain oracle answers do not count as binary labels. Persisted hypothesis priors and candidate predictions.
- Sparse regularized logistic matrix factorization (word/whole-sentence slot contexts) trained from up to 5,000 same-oracle binary observations and 50,000 distinct cells. Contradictory cells excluded. Support shrinkage is a heuristic, not calibrated uncertainty or endpoint adaptation.
- IMPACT selector refits before each paid batch, blends committee information with model uncertainty, exploration support and bounded pool-neighborhood reach; every fifth attempt uses seeded exploration. No claimed optimality or total generative reach. Attempt ledger records selection reason and score (schema v4).
- Optional negative-space probe generation from adjacent swaps; neither mutations nor missing derivations are assumed invalid. Initial permissive versus order-sensitive mutation hypotheses are deliberately simple heuristics, not CLIPS grammar-version recognition. Author-generated committees and richer fragmentation/interaction games remain outstanding.
- Synthetic benchmark and offline tests added; target JDBC/JavaFX and native runtime remain unverified. No live calls made.

## Conversation archive ingestion (Wave 1 extension)
- Schema v5 adds content-addressed visible user/assistant messages, archive occurrence provenance, and ordered sentence links. Both ChatGPT export conversations[-NNN].json and indexed canonical_corpus/messages.jsonl are accepted directly from ZIP. No extraction of arbitrary archive entries; ignore all derived indexes and non-chat content. Stream export one conversation at a time; bounded entry/record sizes. Exact role + text digest dedup across message IDs, plus existing normalized sentence dedup; preserve source occurrences. Reject cross-split overlaps transactionally. Both roles are included, visible string parts only; raw export hidden messages, thoughts, reasoning and tool recipients excluded. Heuristic line/sentence segmentation, fenced code and Markdown table lines excluded; not a comprehensive prose classifier. Whole-file transaction per ZIP, cached token IDs and batched sentence-token inserts. UI multi-file import with progress and archive-role counts.
- Both supplied archive structures inspected; synthetic regression test covers their formats, overlap, ignored content, reimport and holdout isolation. No real archive content or credentials committed. Actual target Java/SQLite ingestion and runtime remain unverified here.

## Wave 5 — initial theory author vertical slice
- Schema v6 records author requests/replies/usage and parent/trial comparisons. Local bounded TRAIN sample and evidence context; preview before explicit one-call OpenRouter submission; offline pasted proposal support. No automatic paid author calls.
- Strict JSON proposal contains new colors, existing or extracted TRAIN spans, overlapping conjectural memberships, binary CLIPS defrules and rule removals. Atomic stage, preserve parent, validate rule subset, reject failed or unwanted proposals. New rule versions remain explicit trial versions; no automatic promotion.
- Local matched-budget parent/trial generation prepares a persistent union experiment, with ALLOW for generated and UNKNOWN for absent predictions. No proof of rejection from failed search. Compare shared, trial-only and parent-only evidence; active sample not an unbiased validity estimate.
- JavaFX Theory Author screen, saved run inspection and comparison. Tests for offline stage, unsafe rule rollback, holdout and evidence. Author still has a bounded context, no iterative tool loop, broader rule forms, calibrated evaluation or autonomous budget yet. Live provider and target compilation not verified.
- Generator dialog variable collision fixed (3316a6c).

## Wave 6 — initial combinatorial measurement
- Schema v7 persists generation settings, timing, counts, representation payload proxy, exact TEST intersection, and a fixed random sample from distinct eligible composed outputs. TEST strings are excluded from oracle acquisition and author context; exact-string isolation only.
- Performance screen shows matched-run productivity/validity, seed fragmentation efficiency, and sample acquisition cost. Validity and estimated valid-novel productivity are withheld until all sampled judgments are binary. Approximate Wilson intervals; estimate refers only to observed bounded eligible output pool, not all possible sentences. Seed/membership payload approximation is not actual stored disk bytes.
- Single-rule ablation excludes a rule from the actual CLIPS run without changing the sealed version. Comparison with full run uses matched settings; results are bounded and may reflect search artifacts. Generator composed-only mode avoids counting existing seed fragments as new compositions.
- Offline metric tests; target compilation and runtime remain unverified. Exact exhaustive enumeration, pairwise rule interactions, directed goal benchmarks, learning curves across controlled acquisition budgets, and confidence calibration remain outstanding.

## Wave 7 — initial autonomous improvement
- Schema v8 stores improvement session configuration, cycle checkpoints, current parent, linked author runs/active experiments/fixed benchmarks and promotion decisions. Explicitly started, one author proposal per cycle, stage/validate, active acquisition, matched fixed samples, then conservative promotion. No TEST-hit feedback in promotion. Only bounded development pools are compared. Minimum validity 80%, no more than five percentage-point decline, sufficient binary sample and trial valid-novel lower bound above parent upper bound. These are policy defaults, not proven optimal.
- Session cap and per-stage budgets use reservations and reported costs, not hard provider caps. Unknown/failed author charges retain reservation. Ambiguous oracle or author attempts block automatic replay. Pause at checkpoints; a batch may finish. A process crash can leave RUNNING state requiring manual database-level recovery; no automatic stale lease recovery. Local generation interrupted between register and link may leave an unused experiment or benchmark, never automatically dispatched by the session. No arbitrary rule execution.
- JavaFX Improvement screen retains session controls across navigation; explicit remote-data confirmation and model IDs. One scripted native fixture test covers local bootstrap, cached active judgments, fixed evaluation, promotion, pause and persistence. Target execution not verified; no paid calls performed. Richer author tools, wider productions, automatic reconciliation, full resource controls and final benchmark work remain outstanding.

## Shared OpenRouter settings (AnaCat port)
Settings provides one locally persisted API key and separate author/oracle model defaults. Before the first local save, read the existing AnaCat settings as a read-only fallback; explicit local key takes precedence over environment, then AnaCat fallback. Clearing and saving a key disables AnaCat fallback but does not override an environment key. Local settings are unencrypted in Documents/Dumbmachine/Settings/model.properties, never in the repository or database. All new run setup screens use editable shared model pickers with the AnaCat default route, router aliases and an on-demand public catalog. Catalog is cached in memory; no startup network traffic or inference. Existing experiment/session model identities remain unchanged. Regression fixtures added; JavaFX/native target verification pending.

## Normal learning workflow
Learn is the default screen. Import a TRAIN corpus, configure OpenRouter once (AnaCat fallback works), choose 1, 3 or 10 cycles, then Start learning and confirm the estimated cost and remote-data disclosure. Defaults reserve $0.06 per cycle ($0.01 author, $0.01 active acquisition, $0.02 per benchmark); actual provider charges can exceed reservations. The first quick session starts from Root, subsequent sessions continue their last retained/promoted version and advance the training offset. Ready/paused sessions resume with saved settings, blocked/stale running sessions are not replayed. Live status, measured trial examples and judgment counts appear in Learn; the view survives navigation. Laboratory tools reveals all original specialist views. No new schema/dependencies. Quick-learning session fixtures added, target UI/runtime verification pending.

## Session telemetry
Like AnaCat, Dumbmachine automatically writes one timestamp/color/animal JSONL per application process in Documents/Dumbmachine/Telemetry, with a background disk writer, runtime samples, full chunked redacted model requests and responses, activity, errors, acquisition decisions, generated outputs and evaluation decisions. No export dialog or detail toggle. Pack session telemetry creates a 7z snapshot of only that process journal when 7-Zip is available; otherwise the original JSONL is ready to send. The raw journal remains on disk, including after a crash. No database dump or earlier sessions in the bundle. Includes private model-visible text; review before sharing. Known credentials are redacted. Bounded queues and recording caps count dropped events. End blocked session preserves accounting. Explicit retry preserves each earlier failure and charge, and spends from the remaining experiment budget. Authorized retries are dispatched before new candidates. OpenRouter connect timeouts now follow the configured timeout; connection-only timeouts get up to two automatic retries before the session asks for review. A proposal fixture covers numeric fragment/color IDs returned by the model. Offline oracle, author, recovery, and settings regression tests pass on the local Java 21 test harness. The target Java 27 / JavaFX / SQLite JDBC / CLIPSJNI build and native smoke tests remain unverified.

## Multi-learner population (docs/MULTI_LEARNER_SPEC.md)
Implements docs/MULTI_LEARNER_SPEC.md in the specified delivery sequence. Each wave is an independent commit with acceptance tests and this status note.

### Wave A � persistent population schema and ownership
- Next migration (v11): populations, learners, improvement_sessions.learner_id FK, partial unique indexes enforcing one active session per learner and one active cycle per session. All legacy tables and rows remain readable.
- dumbmachine.population.PopulationStore provides the default population, learner 1, learner scaling (configured count, default four, forking the population head with distinct seeds), atomic head updates and a population-scoped RUNNING guard that still counts unowned legacy sessions.
- Legacy quick-learning lineage adoption: the latest lineage session becomes learner 1's head, seed and offset, exactly once, without changing session IDs or charges; historical rows keep learner_id = NULL because ownership of older rows cannot be inferred safely. No destructive reset.
- QuickLearning.startOrResume adopts the lineage inside its transaction, owns new sessions by learner 1 and uses the population-scoped running guard. Improvement.create gains an owning-learner overload; Session exposes the owner.
- tools/test.ps1 now runs PopulationTest; the full suite (foundation, SQLite, real CLIPS native smoke, generation, oracle, active learning, archive, author, benchmark, improvement, settings, quick learning, population, telemetry) passes locally on JDK 27 with the vendored libraries.
- No paid inference performed. Target packaging and JavaFX runtime verification remain pending, as for earlier waves.
