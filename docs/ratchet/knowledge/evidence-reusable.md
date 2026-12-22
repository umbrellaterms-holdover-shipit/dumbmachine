## EvidenceStore.java — Reusable Questions and Answers from This Batch

### What the coding agent investigated

1. **`ensureQuery(query)` placement in runner dispatch** (ExperimentRunner.java:46)
   - **Question**: Must `ensureQuery` be called before `recordObservation`?
   - **Finding**: Yes. The runner previously only checked `hasObservation` for dedup but did not ensure the query vertex exists. Without `ensureQuery`, recording an observation for a new identity could fail or create an orphan observation without a query row.
   - **Answer**: `evidence.ensureQuery(query)` must be called after dedup check and before oracle dispatch (line 46 of ExperimentRunner.java). This creates/query-dedupes the Query vertex in the HASH index, guaranteeing a durable row exists before observation recording.

2. **Query identity canonical form** (EvidenceStore.java:105, architecture.md:41)
   - **Question**: What fields compose the canonical SHA-256 identity key?
   - **Answer**: `direction.name() + "\\0" + left + "\\0" + right + "\\0" + candidate + "\\0" + criterion` (architecture.md:4-6). Any change in direction/context/candidate/criterion produces a new identity. Identical eligible queries dedup to one row via HASH index on `identity` field.

3. **Observation dedup by identity** (EvidenceStore.java:56-66)
   - **Question**: How does observation dedup work across restarts?
   - **Finding**: `recordObservation(Observation o)` dedupes by identity — if identity already has an observation, it returns `false` and no duplicate judgment is recorded. The `progress` BiConsumer is only fired on dispatched observations (not on deduped or refused identities). Budget charges (`costMicros`) are applied only when a new observation is recorded, not on dedup.

4. **`oracleVersion` field in Query/Observation records** (EvidenceStore.java:47,56)
   - **Question**: What is the `oracleVersion` string and where does it come from?
   - **Finding**: `oracleVersion` is stored in both `Query` and `Observation` records. Policy: the mining pass stamps the intended oracle identity into every queue row; `OpenRouterOracle.judge` refuses any query whose `oracleVersion` differs from its own identity (protocol error, never a silent relabel). `LocalExactOracle` accepts any criterion it supports and stamps `local-exact-v1`.

5. **Cost recording policy** (EvidenceStore.java:55-62)
   - **Question**: When is `costMicros` attributed to an observation?
   - **Finding**: When `oracle.judge()` returns a judgment with `costMicros()` != null, the budget charge is applied. When `costMicros()` is null (budget-refusal UNKNOWN at line 55-56), the charge is skipped. There is no consistent policy documented for which observations receive cost attribution — this is a design gap.

6. **`progress` callback firing** (EvidenceStore.java:66)
   - **Question**: Is the `progress` BiConsumer fired on deduped or refused identities?
   - **Finding**: No. The `progress` callback is only fired on dispatched observations (line 66), not on deduped or refused identities. This is intentional to skip redundant notifications, but whether it should also fire for audit purposes is unspecified.

7. **`observationCount()` vs `queryCount()` after restart** (EvidenceIntegrationTest seq 166-167)
   - **Question**: Do `evidence.queryCount()` and `evidence.observationCount()` equal `queue.size()` after restart?
   - **Finding**: This assertion depends on `EvidenceStore` hydrating correctly from the durable ArcadeDB store. The HASH index and vertex survival across reopens needs verification against `CorpusStoreIntegrationTest` patterns. Currently unverified for the restart code path.

### Questions still unresolved (gaps)

- **`oracleVersion` field provenance**: The `oracleVersion` string is stored in both Query and Observation records but its source/origin policy (per-oracle vs global) is not codified in code comment. (Design gap — verify with OracleBudget and OpenRouterOracle implementations.)
- **Cost recording for UNKNOWN/refused judgments**: When `oracle.judge()` returns a judgment without `costMicros()` != null (line 62), the budget charge is skipped. But for budget-refusal UNKNOWN (line 55-56), costMicros is set to null. Is there a consistent policy for which observations receive cost attribution?
- **`progress` callback on dedup vs dispatch**: The `progress` BiConsumer is only fired on dispatched observations (line 66), not on deduped or refused identities. Is this intentional (skip redundant notifications) or a gap?
- **`observationCount()` vs `queryCount()` after restart**: EvidenceIntegrationTest seq 166-167 asserts `evidence.queryCount()` and `evidence.observationCount()` equal `queue.size()` after restart. This depends on `EvidenceStore` hydrating correctly from the durable ArcadeDB store. Need to verify the HASH index and vertex survival across reopens (see CorpusStoreIntegrationTest patterns).
- **`report.deduped()` on fresh store**: New observation: `assertEquals(0, report.deduped(), "fresh store has no prior observations")` ensures that a store with no prior observations returns zero deduped count. The restart test (`EvidenceIntegrationTest.restartReusesPostingsAndObservationsWithoutDuplicateDispatch`) verifies that a reopened store reuses all prior observations with zero duplicate dispatch.
- **Oracle call deduplication across restarts**: `assertEquals(callsAfterFirstPhase, oracle.calls.get(), "no oracle call may repeat for judged identities")` ensures that after a store restart, no previously-judged identity triggers another oracle call. The `callsAfterFirstPhase` accumulator tracks total calls across phases; equality confirms zero repeat dispatches.
