# V4 Source and Resource Inventory

Total source files in active tree: 24 java files across main and test roots.

## src/main/java/dumbmachine/clips/ (5 files)

| File | Purpose | Key Symbols |
|---|---|---|
| CompositionRule.java | Composition rule parsing/serialization (COMPOSE and CLASSIFY kinds; protocol v2) | sealed hierarchy COMPOSE/CLASSIFY, predicate language, Rule definitions lowered to CLIPS facts |
| CompositionRunner.java | Bounded native CLIPS execution in quarantined worker JVM; runs one validated rule set against color-membership facts; returns fired candidates with ordered slot bindings | run(Duration), referencesTokens(), structuralHolds(), tokenization via HfTokenizer.shared() lazily |
| CompositionWorker.java | CLIPS worker execution (flat-fact protocol) | Runs only fixed templates and validated rules lowered from CompositionRule; flat-fact protocol R/K/F/M/T/S/Y rows |
| NativeSmoke.java | CLIPS smoke test runner (trusted native integration fixture) | Runs classic binary composition and extended classification case; disposable-process smoke test |
| SmokeWorker.java | Trusted native integration fixture, executed in disposable process | Native integration fixture; exercises composition + suffix/has-color classification |

## src/main/java/dumbmachine/corpus/ (4 files)

| File | Purpose | Key Symbols |
|---|---|---|
| ConversationArchive.java | Read only visible chat text from supported exports (ZIP), never extract entries onto disk | Message, read(Path,Sink) — ZIP stream filtering, recognized name check, sorted entries |
| HfTokenizer.java | DJL-wrapped GPT-2 byte-level BPE tokenizer; load/hash-verify pinned asset; lazy encode/decode for CLASSIFY token predicates | shared(), load(), surfaces(), encode(), decode(), surfacesSet(), SHA-256 hash verification of `openai-community/gpt2@607a30d783dfa663caf39e06633721c8d4cfcd7e` (prefix `8414cab924d8b9b33013f0d221c5862f365ee9be39c5c2bfae8a5a9e970478a6`) |
| Transcripts.java | Stable reversible transcript serialization (spec §3.1) | ESC='\u0001', USER_BOUNDARY="\u0001U\u0001", ASSISTANT_BOUNDARY="\u0001A\u0001", END_BOUNDARY="\u0001E\u0001", Turn(record), serialize, restore |
| Utterances.java | Heuristic English sentence segmentation, preserving case and punctuation | fromMessage(String text) — BreakIterator-based sentence split |

## src/main/java/dumbmachine/oracle/ (2 files)

| File | Purpose | Key Symbols |
|---|---|---|
| Json.java | Dependency-free JSON reader for provider boundary | parse(String s), quote(String s) — custom tokenizer, no external library |
| ProviderDiagnostics.java | Provider failure tracking with usage metrics and failure wrapper | Usage(Integer input, Integer output, Long cost, String requestId), Failure(String, Usage) |

## src/main/java/dumbmachine/settings/ (1 file)

| File | Purpose | Key Symbols |
|---|---|---|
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