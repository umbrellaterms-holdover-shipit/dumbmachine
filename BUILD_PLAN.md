# Dumbmachine V3 — implementation roadmap

> **Active architecture correction (2026-12-17):** [Standalone production architecture — corrective implementation mandate](docs/STANDALONE_PRODUCTION_CORRECTION.md) is the controlling implementation specification. Standalone DumbMachine must be independently tested and approved before AnaCat integration resumes. Conflicting prior architecture and integration directions below are historical, not active instructions.

Status: Wave 0 source implemented; target build/native verification pending. See docs/STATUS.md.

## Objective
Build an offline sentence generation and experimental grammar acquisition laboratory. Discover the fragmentation of language and production constraints that maximize useful combinatorial productivity while minimizing invalid outputs, representation size, and acquisition cost. The LLM authors and revises theories offline; CLIPS executes them locally. Active learning determines which evidence to acquire. NPCs and dialogue management are out of scope.

## Non-negotiable architecture
- Clean replacement of the Python implementation on main. No migration or backward compatibility required; do not delete untracked user data.
- Java 27 (Java 17 source level), JavaFX (not Swing), CLIPSJNI as the actual production/inference engine (not a custom competing engine), SQLite JDBC, OpenRouter with independently configurable author and oracle.
- Windows x64 first. Local vendored libraries in lib/; no Maven, Gradle dependency downloads, Python runtime, or separate CLIPS installation. IntelliJ project and run configurations; offline PowerShell build/test/package scripts. Missing dependencies must fail with actionable instructions rather than downloading.
- Java owns scheduling, persistence, experimental sampling, budgets, process boundaries, and UI. No network or inference on the FX thread. Offline generation and inspection must work without credentials.
- User has downloaded CLIPSJNI; verify installed JAR/DLL and actual API before coding native integration. SQLite: https://github.com/xerial/sqlite-jdbc/releases (standard bundled-native JAR). Use the same JavaFX SDK as AnaCat. Pin/checksum dependency versions after inspecting actual files. Never commit secrets or local databases.

## Data contracts
Use stable IDs and immutable/versioned records; SQLite is authoritative (WAL, foreign keys, transactional writes, migrations). Core tables: corpus_sources, sentences, tokens, sentence_tokens, fragments, fragment_children, colors, memberships, productions, grammar_versions, version_productions, version_memberships, derivations, derivation_children, queries, observations, hypotheses, experiments, experiment_candidates, oracle_jobs, benchmarks, benchmark_runs, metrics, author_runs, settings.
- Fragments are ordered variable-length compositions of tokens or other fragments, with length/depth and normalized surface identity; permit overlapping colors. Colors are arbitrary learned affordances, not mandatory POS categories. Preserve distinct derivations for identical surface forms; count surfaces once.
- Productions are versioned CLIPS rule text plus stable identifiers, input/output metadata and provenance. Memberships distinguish observed, inferred, uncertain, and unknown; unknown is not negative.
- Grammar versions are immutable snapshots with parent(s). Proposed changes run in experimental versions and may be accepted, rejected, branched or merged. Track author, evidence and cost.
- Query identity includes candidate/context, judgment criterion and oracle version. Preserve judgment (VALID/INVALID/UNCERTAIN), raw answer, provenance, tokens/cost, timing and request IDs. Cache identical judgments; never silently conflate different criteria. Training, development and held-out splits are isolated.

## CLIPS contract and bounded inference
Provide fixed templates for fragment, has-color, request, composition/candidate, derivation, constraint and result facts; document the allowed rule authoring surface. LLM authors executable CLIPS defrules, not a proprietary grammar language. Rules create composition candidates with parent IDs and production ID; host validates structural invariants, deduplicates and records outputs. Use goals/request facts for directed generation; forward chaining alone is not a goal search algorithm. Recognition must distinguish derivable, exhausted bounded search, and unknown/timeout; absence of derivation is not invalidity.
- Worker processes isolate native failures and untrusted author rules; restrict constructs and callable functions (including indirect invocation, file/system I/O and mutation of host protocol), validate syntax and structural contracts before loading, constrain process privileges, enforce wall-clock timeout and memory limits, terminate worker on timeout. A rule-firing cap alone is insufficient because matching can exhaust memory.
- Bound input fact pools, agenda/work budget, depth, length, result count and sampling seed; avoid materializing full vocabulary Cartesian products. Do not assert all fragments at once. Keep reproducible seeds and record sampling policy. Rules must retain derivation lineage. Generation modes: directed, random/bounded sample, exhaustive small grammar, recognition, hypothesis prediction.
- Requests can specify required words (including repeated occurrences), colors, positions/ranges, length/depth, version and seed. Verify actual returned sentence satisfies constraints. Render token spacing/punctuation. No LLM in the runtime generation path.

## Active learning (core subsystem, not a later optional feature)
Implement persistent resumable learning games over word/fragment color membership, slot substitution, composition, hypothesis discrimination, rule refinement, fragmentation, rule interactions and coverage gaps. A candidate experiment records query, evidence, competing predictions, expected information gain, downstream reach, estimated cost, selection rationale, reservation and status.
- Generate candidates inside grammar (potential invalid outputs) and outside grammar (potential missing valid outputs from held-out development corpus, substitutions/mutations and statistical proposals). Do not leak final test data to author.
- Baselines: seeded random and uncertainty sampling. Add weighted committee disagreement, support-discounted partition utility, diversity, endpoint bootstrap, influence-based probing and downstream reach per cost. Keep separate exploration quota and reserve candidates atomically before dispatch.
- Initial hypothesis committee: multiple executable variants predict allowed/forbidden/unknown under bounded execution. Do not equate no derivation with forbidden; define explicit negative predictions where applicable. Use entropy over informative predictions; uncertainty and oracle error must not be treated as deterministic elimination. Retain/reweight theories based on evidence.
- Implement sparse membership prediction cleanly with regularized low-rank logistic factors, bias, endpoint adaptation and uncertainty/support. Use primitive arrays initially; no numerical dependency unless profiling justifies it. Influence probes estimate how one observation changes other predictions; compare against simple acquisition strategies.
- Prioritization experiment: U = expected information gain * estimated downstream impact / expected cost, with bounded reach estimates and exploration; compare against random and uncertainty-only on identical budgets. Measure impact on unique useful surfaces and goal coverage, not raw rule activations.
- Local engine can run many oracle probes between expensive author calls. Author receives aggregate patterns, representative successes/failures, competing explanations and proposed experiments. Trigger author by configurable evidence, plateau or unresolved high-impact issue, not every failure.
- Persist jobs before dispatch, limit concurrency, deduplicate, support cancellation/resume/retry/backoff, track uncertain and failed judgments separately, and preserve completed work across restarts.

## Author and oracle
Configurable OpenRouter model, credentials outside repo, endpoints, concurrency, token/request/spend limits and explicit unlimited option. Reserve budget before dispatch; track provider reported usage and estimated vs actual costs separately. Cache versioned prompts. Provide deterministic fake oracle and scripted author for offline tests.
Author tools: inspect corpus/evidence, list/search colors and fragments, inspect derivation/rules, propose CLIPS productions, define/assign/split/merge colors, extract fragments, add constraints, branch grammar, schedule probes, compare benchmark results, accept/reject/rollback. All edits staged and validated before activation. No arbitrary host code execution. Oracle criteria initially distinguish grammatical/lexically natural from truth, meaning or style; keep these separate if expanded later.

## Measurement and graphs
Primary graph: validity vs log unique generative productivity, with Pareto frontier across grammar versions. Also valid novel surfaces per stored byte under fixed generation budget; acquisition efficiency (capability vs judgments/tokens/dollars); active vs random curves; fragment size vs usefulness; runtime success/sec; goal coverage; marginal rule value via ablation and pairwise interaction.
- Define bounded universe, length/depth, vocabulary, sampler, seed, compute and oracle budgets for comparisons. Exact counts only for fully enumerated small spaces; report samples, unique counts, duplicate rate and uncertainty for large ones. Do not extrapolate total unique surface count from arbitrary biased samples.
- Validity uses independently sampled outputs, not the active learning queue; report uncertain separately. Novelty excludes acquisition corpus; evaluate independent held-out targets and directed requests to prevent memorization or trivial variation gaming. Compare equal budgets and seeds across versions. Persist benchmark manifests and raw results.
- Baselines: flat substitution, word rules, variable-length fragments, recursive composition, recursive with adaptive constraints. Cross with active vs random acquisition; test multiple seeds. Primary success is meaningful improvement on independent evaluation, not guaranteed by architecture.

## JavaFX laboratory
Workspace navigation: Overview, Corpus, Vocabulary/Colors, Fragments, Productions/Versions, Generator, Active Learning, Experiments, Performance, Theory Author, Settings. Use virtualized tables, background workers and batched UI updates. Persistent workspace/settings. Generator is interactive with word/color/position constraints, seed and budgets, clickable outputs with derivation tree. Rule inspector shows evidence, counterexamples, version diff, marginal effect. Learning screen shows queue, reasons, predicted probabilities/disagreement, costs, progress, pause/cancel/resume. Performance shows actual data only, with empty states. No modal startup workflow. Separate author and oracle model settings. Telemetry includes run IDs, timings, memory, rule firings, queue reasons, errors, model calls, usage and budget accounting; redact credentials.

## Implementation waves (acceptance gates)
0. Foundation: replace old tracked Python source/tests/config with clean Java layout, README, AGENTS.md and local scripts; preserve git history. Vendor/locate dependencies, IDEA run config, FX shell, SQLite smoke test and CLIPSJNI smoke test (real rule firing). Fail clearly if libraries unavailable. Gate: Windows local build and launch, no downloads; native test verified on target, or explicitly marked unverified.
1. Persistence/corpus: schema/migrations, corpus import, tokenization, stable fragments/colors, versioning, observations, settings. Gate: import and reopen fixture, transactional integrity, dedup and no holdout leakage.
2. Production/generation: fact protocol, rule validation, isolated CLIPS workers, bounded execution, derivation tracking, request constraints and recognition. Gate: manual fixture produces known cross-combinations, repeated required words work, invalid constraints rejected, timeout/native failure isolated, reproducible runs.
3. Oracle/experiments: fake and OpenRouter clients, queue, cache, concurrency, budgets, telemetry, cancellation/resume. Gate: deterministic fixture resumes exactly once per judgment, duplicate work suppressed, cost cap honored.
4. Active learning: candidate games, random/uncertainty/disagreement, coverage/negative-space exploration, committee and sparse model, influence/support/diversity, metrics. Gate: controlled synthetic hypotheses demonstrate information gain and compare learning curves against random (report failures honestly). Begin selector interface and random baseline in waves 1–3 so active acquisition is integrated, not bolted on.
5. Theory author: tools, staged version edits, evidence summaries and automatic proposal/test/revise cycle. Gate: scripted author and optional live author improve or reject candidate rules; bad rules cannot activate; no test-set exposure.
6. Evaluation: exact bounded enumeration, sampling, dedup, novelty/validity/coverage, ablation and interaction, graphs and reproducible manifests. Gate: known tiny grammar counts match exhaustive reference; independent benchmark compares versions under matched budgets.
7. Autonomous loop: configurable author triggers, active experiment scheduling, acceptance/rollback policy, bounded spending and persistent progress. Gate: end-to-end run from corpus to locally generated novel sentences and measured independent results.
8. Performance/package: profile on modest laptop, batch DB writes, cap worker resources, responsive FX UI, Windows distributable with JNI and JDBC libraries, offline startup. Gate: packaged app runs on target without Python/Maven/CLIPS install; document any platform limitations.

## Parallelization and build discipline
Foundation and contracts first. Then independent workstreams: CLIPS/generation, persistence/corpus, oracle/jobs, learning/statistics, evaluation, JavaFX. Define fixture schemas and interface tests before delegating. Integrate vertical slices rather than giant speculative scaffolds. Every task includes observable acceptance tests; use local test scripts rather than depending on CI. Commit small coherent changes to main; don't claim a build passed without executing it. Record blockers in roadmap status. No implementation size commitments until native spike and vertical slice.

## MVP definition
Offline JavaFX app launches; actual CLIPS executes rules; corpus and evidence persist; variable-length overlapping-color fragments compose; directed local generation works; author can propose/revise executable rules; active learner chooses informative experiments and compares with random; versions can branch and roll back; measured productivity/validity/coverage and acquisition cost appear in graphs; jobs are cancellable, resumable and budget controlled. All metrics derive from real experiments, never mock values.

## Current status
- [x] Architecture chosen: clean JavaFX + CLIPSJNI + SQLite, active learning central.
- [x] Standalone repository identified.
- [x] Roadmap written.
- [x] Wave 0: tracked project replacement and integration source/scripts.
- [ ] Wave 0: local build and actual native smoke verification.
- [x] Wave 1: persistence core, corpus, fragments, snapshots, evidence and acquisition contracts.
- [x] Wave 1: basic laboratory views.
- [ ] Wave 1: target verification.
- [x] Wave 2: initial restricted CLIPS generation vertical slice, persistent derivations, generator UI.
- [ ] Wave 2: full protocol, recognition, native resource controls and target verification.
- [x] Wave 3: initial oracle client, persistent attempts, cache, bounded parallel execution and UI.
- [ ] Wave 3: explicit reconciliation/retry, full budget policy and target verification.
- [x] Wave 4: initial adaptive committee, sparse membership, mutation probes and batch selection.
- [ ] Wave 4: full executable grammar committee, endpoint adaptation, richer learning games and target verification.
- [x] Wave 5: bounded theory author context, proposal/staging, OpenRouter and parent/trial experiment UI.
- [ ] Wave 5: iterative tool-driven author, promotion policy and target verification.
- [x] Wave 6: fixed-budget measurements, frozen validation sampling, novelty, single-rule ablation and graphs.
- [ ] Wave 6: exhaustive counting, directed coverage, controlled acquisition curves, interaction ablations and target verification.
- [x] Wave 7: initial persistent author/acquisition/benchmark/promotion loop and JavaFX controls.
- [ ] Wave 7: crash recovery, richer author tools and target verification.
- [ ] Wave 8: performance and packaging.
Wave 0 replaces tracked Python files with Java source. See docs/STATUS.md for verification and blockers.

### Corpus archive extension
Directly ingest raw ChatGPT conversation export ZIPs and indexed canonical message ZIPs, with message-content and sentence dedup, provenance, heuristic sentence splitting, holdout isolation and UI progress. Implementation committed; target ingestion verification pending.
