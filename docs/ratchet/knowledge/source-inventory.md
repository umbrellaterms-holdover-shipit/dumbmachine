# V4 Source and Resource Inventory

Total source files in active tree: 19 main + 12 test java files (7 toolchain proof + 5 corpus integration) as of milestone 1.

## src/main/java/dumbmachine/clips/ (5 files)

| File | Purpose | Key Symbols |
|---|---|---|
| CompositionRule.java | Composition rule parsing/serialization (COMPOSE and CLASSIFY kinds; protocol v2) | sealed hierarchy COMPOSE/CLASSIFY, predicate language, Rule definitions lowered to CLIPS facts |
| CompositionRunner.java | Bounded native CLIPS execution in quarantined worker JVM; runs one validated rule set against color-membership facts; returns fired candidates with ordered slot bindings | run(Duration), referencesTokens(), structuralHolds(), tokenization via HfTokenizer.shared() lazily |
| CompositionWorker.java | CLIPS worker execution (flat-fact protocol) | Runs only fixed templates and validated rules lowered from CompositionRule; flat-fact protocol R/K/F/M/T/S/Y rows |
| NativeSmoke.java | CLIPS smoke test runner (trusted native integration fixture) | Runs classic binary composition and extended classification case; disposable-process smoke test |
| SmokeWorker.java | Trusted native integration fixture, executed in disposable process | Native integration fixture; exercises composition + suffix/has-color classification |

## src/main/java/dumbmachine/corpus/ (7 files)

| File | Purpose | Key Symbols |
|---|---|---|
| ConversationArchive.java | Read only visible chat text from supported exports (ZIP), never extract entries onto disk | Message, read(Path,Sink) — ZIP stream filtering, recognized name check, sorted entries |
| SourceSnapshot.java | Exact bytes/hash/encoding primitives: decode (BOM detect, strict round-trip check), streaming + in-memory SHA-256, reversible lineRanges (byte offsets incl. CRLF runs), isSecret deny-list |
| TokenSeq.java | Compact uint16 LE encoding of token ids + codepoint offset spans per utterance; decodeIds/decodeOffsets; bounds match pinned GPT-2 vocab and MAX_SURFACE |
| TranscriptImport.java | Role-delimited transcript parsing (V3 TranscriptImporter parity): USER:/ASSISTANT: markers, stable ordinals, Message records |
| HfTokenizer.java | DJL-wrapped GPT-2 byte-level BPE tokenizer; load/hash-verify pinned asset; lazy encode/decode for CLASSIFY token predicates | shared(), load(), surfaces(), encode(), decode(), surfacesSet(), SHA-256 hash verification of `openai-community/gpt2@607a30d783dfa663caf39e06633721c8d4cfcd7e` (prefix `8414cab924d8b9b33013f0d221c5862f365ee9be39c5c2bfae8a5a9e970478a6`) |
| Transcripts.java | Stable reversible transcript serialization (spec §3.1) | ESC='\u0001', USER_BOUNDARY="\u0001U\u0001", ASSISTANT_BOUNDARY="\u0001A\u0001", END_BOUNDARY="\u0001E\u0001", Turn(record), serialize, restore |
| Utterances.java | Heuristic English sentence segmentation, preserving case and punctuation | fromMessage(String text) — BreakIterator-based sentence split |
| CorpusStore.java | Embedded ArcadeDB durable corpus store (authoritative). Sources/Occurrences/Utterances/Messages are vertices; Says edges Message→Utterance carry ordered `position`; SourceFile/FileSpan documents hold exact bytes and reversible line spans; Artifact documents hold revisioned payloads; CorpusMeta singleton holds aggregates, TRAIN dense-id counter and tokenizer identity. API: openOrCreate (StoreBusyException on lock), importArchive/importTranscript/importTextFile/importFolder (batched transactions, resumable `messagesDone`, cross-split rejection, ImportCancelled), summary/sources/utterances/occurrencesOfSource/utteranceDetail, putArtifact/artifact/artifactRevision. Package-private `database()` for same-package tests. |

## src/main/java/dumbmachine/evidence/ (4 files)

| File | Purpose | Key Symbols |
|---|---|---|
| PostingsIndex.java | TRAIN-domain token postings: RoaringBitmap per HF token id from durable sequences; artifact partitions (`postings/train/v1/p*`) with 24-byte revision row (token total, revision, tokenizer-identity hash); hydration requires both to match; intersections only, never cross-products | load, rebuild, utterancesOf, utterancesOfAll, artifactHits, rebuilds, revision |
| EvidenceStore.java | Durable evidence identity and judgments: EvidenceQuery/EvidenceObservation vertices (HASH on identity), About edges; local criterion corpus-occurrence-v1; UNKNOWN distinct; bounded rows listing; paidCostMicros aggregate | identity, ensureQuery, recordObservation, resultOf, rows, queryCount, observationCount, paidCostMicros |
| Experiments.java | Deterministic bounded queue miner: BACKWARD enumerates hole fillers, FORWARD cross-context via CARRY_CAP carry map; bounded() + middles() shared adjacency truth over durable offsets | build, bounded, middles, DEFAULT_LIMIT, CARRY_CAP |
| ExperimentRunner.java | Identity-order dispatcher: dedup by durable observation, ensureQuery before recording, budget gate before dispatch, refusals/failures recorded UNKNOWN with provenance, interruption stops cleanly | run, Report |

## src/main/java/dumbmachine/grammar/ (4 files)

| File | Purpose | Key Symbols |
|---|---|---|
| GrammarStore.java | Authoritative production+color graph on the SAME embedded DB: GrammarColor/GrammarProduction vertices (HASH on dense ids from durable counters), Out + ordered SlotAt edges (repeats repeated); stored canonical text re-validated by parse on every read; durable lineage + status | addColor, addProduction, rule, productions, productionsProducing, slotPositionsOf, setStatus, Lineage, Status |
| Projection.java | JGraphT projection: provides edges (P→C) + requirement edges (C→P) make dependency cycles real SCCs; reverse BFS contributing productions over ACCEPTED rules; Kosaraju SCC cyclic groups | contributingProductions, cyclicProductionGroups, colorKnown |
| Binder.java | Z3 finite-domain slot assignment: per-slot candidate domains, distinctness pairs, exclusions; Params timeout; SAT/UNSAT/UNKNOWN distinct | bind, SlotDomain, Binding, Outcome |
| Induction.java | Machine-owned color induction from real evidence: atoms from real positive material, RoaringBitmap coverage pruning, ONE minimized Z3 objective (complexity + negatives×weight), two competing regimes, measured selection, disagreement counterexamples; OR-of-atoms CLASSIFY winner re-validated by parse | learnColor, holds, Hypothesis, MAX_ATOMS |

## src/main/java/dumbmachine/loop/ (3 files)

| File | Purpose | Key Symbols |
|---|---|---|
| LearningLoop.java | Continuous learning: start/pause/resume/stop worker; rounds = real mined queue + re-learn from durable evidence; revisions looped-r<N> (prior SUPERSEDED), revision counter derived from grammar; fingerprint-keyed induction cache (judged rows only); native CLIPS validation gate on adoption; adjacency-measured COMPOSE pair adoption | runOnce, start, pause, resume, stop, State, RoundReport, Recognizer, STATE_ARTIFACT, INDUCTION_ARTIFACT |
| Chat.java | Chat/generation surface over the shared Machine: HF-tokenizer segmentation (exact spans), native recognition, learned-COMPOSE generation over evidence-validated pools, bounded paragraphs, durable provenance, explicit failures | turn, Turn, Provenance, MAX_PARAGRAPH |
| SessionExport.java | Session export: truthful JSON summary (corpus, productions+lineage, evidence counts incl. paid cost, loop state) + sealed telemetry JSONL copy; telemetry failure recorded, never dropped | export |

## src/main/java/dumbmachine/ui/ (1 file)

| File | Purpose | Key Symbols |
|---|---|---|
| CorpusApp.java | Minimal JavaFX corpus browser (milestone 1): explicit OPENING/READY_EMPTY/READY/BUSY/FAILED/IMPORTING states, worker-thread imports with per-batch progress, bounded utterance paging, Retry on busy store; store at data/v4/corpus (-Ddumbmachine.corpus.dir); launch `./mvnw javafx:run` | start, openStoreInBackground, runImport, refreshInBackground, moveUtterancePage, main |

## src/main/java/dumbmachine/oracle/ (5 files)

| File | Purpose | Key Symbols |
|---|---|---|
| Json.java | Dependency-free JSON reader for provider boundary | parse(String s), quote(String s) — custom tokenizer, no external library |
| ProviderDiagnostics.java | Provider failure tracking with usage metrics and failure wrapper | Usage(Integer input, Integer output, Long cost, String requestId), Failure(String, Usage) |

## src/main/java/dumbmachine/settings/ (1 file)

| File | Purpose | Key Symbols |
|---|---|---|
| Oracle.java | Judgment-source interface; implementations own criterion compatibility; judge never returns UNKNOWN from a real call (unknown is recorded by the runner for refusals) | version, judge, supports |
| Criteria.java | Registered rubrics: corpus-occurrence-v1 (local exact, never prompted) and natural-fragment-v2 (paid prompt); unknown criterion = protocol error | known, prompt, LOCAL, NATURAL_FRAGMENT |
| LocalExactOracle.java | Local exact judge: tokenize surfaces with pinned HF tokenizer, intersect postings, adjacency check via Experiments.middles; VALID = corpus occurrence only; context-unobserved/multi-token → UNKNOWN; free | judge, singleToken, VERSION |
| OpenRouterOracle.java | Paid OpenRouter chat-completions judge (ported from retained reference): identity = openrouter/<model>/fragment-v2; budget gate at every connect incl. retries; telemetry tickets; decode preserves raw label, usage, provider id, cost micros | judge, decode, versionFor, supportsIdentity |
| OracleBudget.java | Durable paid budget: spent/attempts persisted as artifact BEFORE each network attempt; charge(actual cost) after; exhaustion refuses, never overspends | load, tryAcquire, charge, exhausted, gate |
| ModelSettings.java | Application-wide local settings, modeled on AnaCat | Record(key, authorModel, oracleModel, authorTokens, oracleTokens, authorEffort, oracleEffort, authorTimeoutSeconds, oracleTimeoutSeconds) — defaults: AUTHOR_TIMEOUT=600, ORACLE_TIMEOUT=600, DEFAULT_AUTHOR_TOKENS=8192, DEFAULT_ORACLE_TOKENS=1024, MAX_TOKENS=65536 |

## src/main/java/dumbmachine/telemetry/ (2 files)

| File | Purpose | Key Symbols |
|---|---|---|
| LiveTelemetry.java | Shared structured live telemetry (REAL_CORPUS_ACCEPTANCE P0/P1) | stageBegin/Progress/End, monotonic counters keyed by dotted names, stall suspicion flag, thread-safe in-memory snapshot |
| SessionTelemetry.java | AnaCat-style always-detailed append-only JSONL for one process | EVENT_LIMIT, EXCHANGE_LIMIT, CHUNK, SECRET pattern, SECRET_FIELDS set, append, chunkWrite, event counter |

## tools/ (1 file)

| File | Purpose |
|---|---|
| setup-tokenizer.ps1 | PowerShell script for Hugging Face tokenizer asset setup |

---

*Inventory compiled from direct source reads. See also pom.xml for dependency pinning (ArcadeDB 26.12.1, JGraphT 1.5.3, Z3 4.14.1, RoaringBitmap 1.7.2, DJL tokenizer 0.41.0, JavaFX 21.0.9, CLIPSJNI 6.4.2).*