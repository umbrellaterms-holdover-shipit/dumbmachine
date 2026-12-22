## Code-level verifications (added via ratchet batch)

- **HfTokenizer.java**: DJL-wrapped GPT-2 byte-level BPE tokenizer loads and hash-verifies pinned asset (`openai-community/gpt2@607a30d783dfa663caf39e06633721c8d4cfcd7e`, SHA-256 `8414cab924d8b9b33013f0d221c5862f365ee9be39c5c2bfae8a5a9e970478a6`). `surfaces()` and `encode()` methods functional; tokenization is lazy — only performed when CLASSIFY rules reference token predicates. Identity (revision + hash prefix) recorded with persisted sequences so sequences are never silently mixed across tokenizer revisions.

- **CompositionRunner.java**: Uses `HfTokenizer.shared()` lazily only when `referencesTokens()` detects token predicates in CLASSIFY rules. Token facts (`T` rows) supplied to CLIPS worker only fo

- **ConversationArchive.java**: Reads supported chat exports from ZIP archives (`.json` conversations and `canonical_corpus/messages.jsonl`). Filters by visible role (user/assistant), skips visually hidden messages, and deserializes via dependency-free `Json.java` parser. Emits `Message` records with entry/conversation/id/role/text; never extracts entries onto disk.

- **CorpusApp.java** (compilation fix, Dec 2026): `java.util.function.Callable` → `java.util.concurrent.Callable` signature mismatch resolved at line 202. Integration with `runImport()` method fixed via `work.call()` instead of `work.get()`.

- **CorpusStore.java** (compilation and runtime fixes, verified Dec 2026): ArcadeDB API and transaction-scope fixes resolved:
  - `getEdgeType(String)` → `getType(String)` in ArcadeDB 26.12.1; `getTypeOrNull` is the default variant. Line 194.
  - `messageId.getRecord()` → `((RID) messageId).getRecord()` — `messageId` is `Object`/`RID`; explicit cast required. Line ~444.
  - `incrementTrainCounter()` returns `long` not `RID` — counter stored in meta record, not a database RID. Line 733.
  - Lambda variables in `db.transaction()` must be effectively final; extract `from`/`to` locals (lines 362-363). Removed redundant `row.save()` from one code path.
  - `ensureMeta()` transaction guard (Dec 2026): ArcadeDB 26.12.1 requires an active transaction for record creation; `ensureMeta()` is called both outside transactions (schema open, summary) and inside batch transactions. Final pattern: query-then-create with `db.isTransactionActive()` check — inline `Database.TransactionScope` execution when active, wrapped in `db.transaction(...)` otherwise. All 5 corpus integration tests pass.
  - `artifactRevision()` and `artifact()`: changed `existing.getRecord().asVertex()` → `existing.getRecord().asDocument()` because ArcadeDB 26.12.1 document records cannot be cast to Vertex. Lines 668, 678, 683. Resolves `ClassCastException` in `artifactsAndBusyStore`.
  - `num()` method signature changed from `Vertex v` to `com.arcadedb.database.Document d` to match the actual record type. Lines 807-810. Resolves compilation incompatibility.
  All fixes verified: `./mvnw -q compile` passes with zero errors; integration test errors eliminated.

- **Transcripts.java**: Stable reversible serialization using U+0001 (control character) as boundary marker. Message text containing U+0001 is doubled (escaped) so single boundary marker can never be forged by message content. `serialize()`/`restore()` are exact inverses. ESC='\u0001', `USER_BOUNDARY="\u0001U\u0001"`, `ASSISTANT_BOUNDARY="\u0001A\u0001"`, `END_BOUNDARY="\u0001E\u0001"`.

- **Utterances.java**: Heuristic English sentence segmentation using `BreakIterator.getSentenceInstance(Locale.ENGLISH)`. Strips Markdown formatting (fences, headings, blockquotes, lists, links), preserves case and punctuation. `fromMessage(String text)` returns `List<String>` one per sentence.

- **ModelSettings.java**: Application-wide local settings modeled on AnaCat; uses Java `record` type (`String key, String authorModel, String oracleModel, int authorTokens, int oracleTokens, String authorEffort, String oracleEffort, int authorTimeoutSeconds, int oracleTimeoutSeconds`). Defaults: AUTHOR_TIMEOUT=600, ORACLE_TIMEOUT=600, DEFAULT_AUTHOR_TOKENS=8192, DEFAULT_ORACLE_TOKENS=1024, MAX_TOKENS=65536. No credentials stored in SQLite or telemetry.

- **SessionTelemetry.java**: AnaCat-style always-detailed append-only JSONL per process. Bounded async disk writer (queue size 512, EVENT_LIMIT 32MB, EXCHANGE_LIMIT 256MB). Secret redaction via `SECRET` pattern and `SECRET_FIELDS` set. `event()`/`exchange()` are `synchronized`. Disk drain thread writes JSONL; `sealForPacking()` creates new part before compression. `sample()` records GC metrics. Never exposes API keys.

- **Z3ProofTest.java**: Demonstrates finite-domain constraint solving with SAT/UNSAT/UNKNOWN distinct outcomes, bounded timeout → UNKNOWN, and push/pop scope isolation. Verified against Z3 4.14.1 API (mkBoolConst, mkIntConst, mkITE, mkAdd, mkEq, Params.checkTimeout). Model.evaluate() extracts assignments. Scope push/pop preserves/restores context correctly.

- **HfTokenizerProofTest.java**: Validates pinned GPT-2 asset through DJL binding: SHA-256 hash enforcement, `surfaces()`/`encode()`/`decode()` round-trip, offset units are Unicode codepoint indices (not UTF-16 units, not bytes) — several byte-level tokens of one supplementary character share its span; token surfaces of such characters are byte glyphs, not substrings. Absence of special tokens verified; identity revision pinning recorded with persisted sequences. Lossless round-trip on emoji, CJK, punctuation, whitespace, CRLF, tabs, control characters, and supplementary codepoint pairs. Space surface verified as glyph U+0120 (Ġ) by codepoint probe and by the passing assertion `surface == slice.replace(' ', 'Ġ')`. Earlier notes claiming U+003F misread GBK console mojibake: compare codepoints, never console rendering.

- **RoaringBitmapProofTest.java**: Verifies portable serialization byte round trip with compression (serialized bytes < raw id/2 after runOptimize()), deserialization exact recovery, and set algebra (and, andNot, or) on corpus-scale sparse id sets with dense clusters. Iteration order is ascending and sorted. Test data uses consecutive runs (`add(base, base+65536)`) which compress below the 10% threshold: serialized 213938 bytes for 4194305 members ≈ 5.1% of member count after runOptimize(). Caveat: compression benefit depends on run density; sparse gaps may not meet the <10% threshold.

- **JGraphTProofTest.java**: Verifies Kosaraju strong connectivity inspection: reachability via Dijkstra, SCC detection exposing 2↔3 cycle as one component, and strong connectedness status. Cycle property and component counts verified against explicit edge setup.

- **ArcadeDbProofTest.java**: Verifies embedded ArcadeDB create/reopen/vertex survival with HASH index lookup, ordered slot-edge position preservation, and SQL query over reopened store. HASH index on key survives database reopen; vertex records survive reopen with correct edge ordering. Index cursor exposes rows via `cursor.next().getRecord().asVertex()`; no null-handling issue in the committed test.

- **ClipsNativeProofTest.java**: Verifies CLIPSJNI native forward execution in quarantined JVM on Windows. Classic binary composition AND CLASSIFY rule with suffix/has-color plus COMPOSE rule consuming derived color runs without exception. Windows-only gate by design (CLIPSJNI.dll).

- **LiveTelemetry.java**: Shared structured live telemetry (REAL_CORPUS_ACCEPTANCE P0/P1). Thread-safe in-memory snapshot with stage spans (`stageBegin/Progress/End`), monotonic counters keyed by dotted names, stall suspicion flag. Balanced spans: beginning new stage auto-closes previous. Stage age, last-progress age and stall suspicion derived, not asserted. Typed counters: bootstrap scanned/created/skipped, sweep judged/valid/invalid, author opened/promoted/rejected/, etc. Read by both live UI (1s poller on own executor) and JSONL export. Never string-parsed from progress lines, never mock metrics.