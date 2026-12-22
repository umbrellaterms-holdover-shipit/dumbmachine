## Code-level verifications (added via ratchet batch)

- **HfTokenizer.java**: DJL-wrapped GPT-2 byte-level BPE tokenizer loads and hash-verifies pinned asset (`openai-community/gpt2@607a30d783dfa663caf39e06633721c8d4cfcd7e`, SHA-256 `8414cab924d8b9b33013f0d221c5862f365ee9be39c5c2bfae8a5a9e970478a6`). `surfaces()` and `encode()` methods functional; tokenization is lazy — only performed when CLASSIFY rules reference token predicates. Identity (revision + hash prefix) recorded with persisted sequences so sequences are never silently mixed across tokenizer revisions.

- **CompositionRunner.java**: Uses `HfTokenizer.shared()` lazily only when `referencesTokens()` detects token predicates in CLASSIFY rules. Token facts (`T` rows) supplied to CLIPS worker only fo

- **ConversationArchive.java**: Reads supported chat exports from ZIP archives (`.json` conversations and `canonical_corpus/messages.jsonl`). Filters by visible role (user/assistant), skips visually hidden messages, and deserializes via dependency-free `Json.java` parser. Emits `Message` records with entry/conversation/id/role/text; never extracts entries onto disk.

- **Transcripts.java**: Stable reversible serialization using U+0001 (control character) as boundary marker. Message text containing U+0001 is doubled (escaped) so single boundary marker can never be forged by message content. `serialize()`/`restore()` are exact inverses. ESC='\u0001', `USER_BOUNDARY="\u0001U\u0001"`, `ASSISTANT_BOUNDARY="\u0001A\u0001"`, `END_BOUNDARY="\u0001E\u0001"`.

- **Utterances.java**: Heuristic English sentence segmentation using `BreakIterator.getSentenceInstance(Locale.ENGLISH)`. Strips Markdown formatting (fences, headings, blockquotes, lists, links), preserves case and punctuation. `fromMessage(String text)` returns `List<String>` one per sentence.

- **ModelSettings.java**: Application-wide local settings modeled on AnaCat; uses Java `record` type (`String key, String authorModel, String oracleModel, int authorTokens, int oracleTokens, String authorEffort, String oracleEffort, int authorTimeoutSeconds, int oracleTimeoutSeconds`). Defaults: AUTHOR_TIMEOUT=600, ORACLE_TIMEOUT=600, DEFAULT_AUTHOR_TOKENS=8192, DEFAULT_ORACLE_TOKENS=1024, MAX_TOKENS=65536. No credentials stored in SQLite or telemetry.

- **SessionTelemetry.java**: AnaCat-style always-detailed append-only JSONL per process. Bounded async disk writer (queue size 512, EVENT_LIMIT 32MB, EXCHANGE_LIMIT 256MB). Secret redaction via `SECRET` pattern and `SECRET_FIELDS` set. `event()`/`exchange()` are `synchronized`. Disk drain thread writes JSONL; `sealForPacking()` creates new part before compression. `sample()` records GC metrics. Never exposes API keys.

- **Z3ProofTest.java**: Demonstrates finite-domain constraint solving with SAT/UNSAT/UNKNOWN distinct outcomes, bounded timeout → UNKNOWN, and push/pop scope isolation. Verified against Z3 4.14.1 API (mkBoolConst, mkIntConst, mkITE, mkAdd, mkEq, Params.checkTimeout). Model.evaluate() extracts assignments. Scope push/pop preserves/restores context correctly.

- **HfTokenizerProofTest.java**: Validates pinned GPT-2 asset through DJL binding: SHA-256 hash enforcement, `surfaces()`/`encode()`/`decode()` round-trip, UTF-16 offset units (emoji at char index 1 spans 2 UTF-16 units / 4 UTF-8 bytes), absence of special tokens, identity revision pinning. Lossless round-trip on emoji, CJK, punctuation, whitespace, CRLF, tabs, control characters.

- **RoaringBitmapProofTest.java**: Verifies portable serialization byte round trip with compression (serialized bytes < raw id/2), deserialization exact recovery, and set algebra (and, andNot, or) on corpus-scale sparse id sets with dense clusters. Iteration order is ascending and sorted.

- **JGraphTProofTest.java**: Verifies Kosaraju strong connectivity inspection: reachability via Dijkstra, SCC detection exposing 2↔3 cycle as one component, and strong connectedness status. Cycle property and component counts verified against explicit edge setup.

- **ArcadeDbProofTest.java**: Verifies embedded ArcadeDB create/reopen/vertex survival with HASH index lookup, ordered slot-edge position preservation, and SQL query over reopened store. HASH index on key survives database reopen; vertex records survive reopen with correct edge ordering.

- **ClipsNativeProofTest.java**: Verifies CLIPSJNI native forward execution in quarantined JVM on Windows. Classic binary composition AND CLASSIFY rule with suffix/has-color plus COMPOSE rule consuming derived color runs without exception. Windows-only gate by design (CLIPSJNI.dll).

- **LiveTelemetry.java**: Shared structured live telemetry (REAL_CORPUS_ACCEPTANCE P0/P1). Thread-safe in-memory snapshot with stage spans (`stageBegin/Progress/End`), monotonic counters keyed by dotted names, stall suspicion flag. Balanced spans: beginning new stage auto-closes previous. Stage age, last-progress age and stall suspicion derived, not asserted. Typed counters: bootstrap scanned/created/skipped, sweep judged/valid/invalid, author opened/promoted/rejected/, etc. Read by both live UI (1s poller on own executor) and JSONL export. Never string-parsed from progress lines, never mock metrics.