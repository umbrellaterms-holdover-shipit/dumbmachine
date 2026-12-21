Bounded Incremental Corpus Materialization (CorpusBootstrap)
============================================================

Source: src/main/java/dumbmachine/learning/CorpusBootstrap.java

Claim: The `materialize` method provides bounded incremental materialization — no repeated
full-corpus traversal. Production callers use `materialize`, not the unbounded `bootstrap`.

Key properties (verified from code):

1. **Checkpoint persistence** (line 77-78, 84-89, 98-99, 205-218):
   - Per (context_key, criterion, oracle_version) in dm_v2_bootstrap table
   - `Checkpoint` record holds `lastSentenceId` and `complete` flag
   - On each `materialize` call, if checkpoint is complete, returns with `complete=true` and zero counts
   - Further calls are a no-op — never re-scans the full corpus
   - Checkpoint advances only after durable settlement (one transaction: ALL inserts + checkpoint advance)

2. **Window-based processing** (line 82-98):
   - `readWindow(afterSentenceId)` fetches at most WINDOW_SENTENCES (2000) TRAIN sentences via keyset scan:
     `SELECT id, surface FROM sentences WHERE split='TRAIN' AND id>? ORDER BY id LIMIT ?`
   - Token-leaf fragments joined STRUCTURALLY: `fragments.structural_key = 't:' || st.token_id`
     (correction from old assumption that token_id == fragment_id)
   - One exact one-hole substitution query per token position (byte-exact UTF-8 hole spans)
   - Progress checkpointed after every committed window

3. **Bulk/read efficiency** (line 29-32, 152-221):
   - One keyset sentence query plus one index-backed token-join per window
   - Prepared statements reused across the window
   - ALL of a window's inserts plus its checkpoint advance commit in ONE transaction
   - Never per-token SQL roundtrips or per-item transaction boundaries
   - `Sql.countStatement(spans.size() * 2)` aggregates bulk insert/select attempts

4. **Honesty in accounting** (line 34-36, 174-175, 192-201):
   - New vs already-existing queries counted separately (INSERT OR IGNORE outcome)
   - Sentences with incomplete token registrations counted as skipped (line 174-175)
   - `Stats` reports exactly: scanned, newQueries, existingQueries, provenance, skipped, complete
   - `countTokenFragments()` uses `COUNT(DISTINCT f.id)` with structural join (line 224-230)

5. **Pause support** (line 72-73, 82, 96-97):
   - `BooleanSupplier pause` honored at window boundaries only
   - Paused bootstrap never leaves a half-committed window
   - Progress consumer notified after every committed window (line 96)

6. **Default bounds** (line 48-52):
   - `DEFAULT_WINDOW_SENTENCES = 8_000` (incremental extension budget per coordinator cycle)
   - `DEFAULT_WINDOW_MILLIS = 15_000L` (keeps cycles responsive)
   - `WINDOW_SENTENCES = 2_000` (bounds memory and one transaction's write size)

7. **Unbounded entry point** (line 64-67):
   - `bootstrap(String, String)` calls `materialize(contextKey, oracleVersion, Integer.MAX_VALUE, Long.MAX_VALUE, ...)`
   - Exists for tests, tiny corpora, explicit full passes
   - Production callers MUST use `materialize` with finite bounds

Summary: The old `bootstrap` method provides full-corpus traversal (the "full-corpus prerequisite
issue" identified in REAL_CORPUS_ACCEPTANCE P0). The `materialize` method is the bounded
incremental alternative: resumes from checkpoint, processes at most maxSentences/maxMillis, and
never re-scans completed material.
