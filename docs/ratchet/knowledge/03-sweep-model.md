Scale-Safe Prediction Model (RuleInformedSweepModel)
=====================================================

Source: src/main/java/dumbmachine/learning/RuleInformedSweepModel.java

Claim: The prediction model uses support-weighted blends of empirical Bayes estimates and
rule-informed compatibility, with color-reach computed over bounded sparse indexes — never
mass-classifying the population. Owner-scale (~74k fragments, millions of queries) costs only
arithmetic per prediction.

Key properties (verified from code):

1. **Population as size, not list** (line 31-33, 65-70, 325-333):
   - Constructor takes `long populationSize` instead of materialized id lists
   - Population size = `SELECT COUNT(DISTINCT id) FROM (...)` aggregate over fragments + observed
   - Owner scale: ~74k fragments from TRAIN sentences UNION observed fragment_ids
   - Never materialized as a list at owner scale — counts and sparse evidence only

2. **Sparse fragment binary counts with watermark delta merge** (line 49-54, 228-276):
   - `fragmentBinary`: Map<Long, long[]> — fragment -> [validCount, invalidCount]
   - One row per fragment with any binary evidence, GROUP BY fragment_id
   - `fragmentBinaryWatermark`: max rowid from `dm_v2_observations` — delta merge watermark
   - `refreshFragmentBinary()`: builds the full aggregate ONLY on first predict
     (`fragmentBinary == null`); concurrently captures the max rowid watermark.
     Subsequent predicts skip the full rebuild — the cached aggregate is reused.
   - `observationsSettled()` (overridden from `SweepModel` default): called by the sweep
     after each judgment is durably settled. Triggers delta merge instead of full rebuild.
     The old `obsRows == fragmentBinaryObsRows` row-count change detector that forced a
     full `GROUP BY` rebuild after every settled judgment has been removed from source
     code (no longer present). Replaced by watermark-based delta merge.
   - `mergeFragmentBinaryDelta()`: queries only new observation rows
     `WHERE rowid > ?` (watermark), merges valid/incremental counts into `fragmentBinary`,
     and advances the watermark. Owner-scale cost: one lightweight index scan per
     settlement, not a full `GROUP BY` over 320k rows per predict.
   - Sparse: one aggregate SQL query on first predict, then incremental delta merges
     per settlement — never a full `GROUP BY` rebuild in the per-predict path.

3. **Color derivation is lazy and cached** (line 44-46, 190-207):
   - `colorCache`: per-fragment cached derived colors (Set<Long>)
   - `derivedColors(fragmentId)`: one classification call, cached thereafter
   - If fragment has colors: `refreshReachIndexes()` triggered once (idempotent)
   - New fragment inherits predictive properties immediately when a new rule's predicate applies
     (mandate §2) — no re-classification of population needed

4. **Bounded color-reach indexes** (line 49-63, 145-189):
   - `queryColors`: query -> Set<colors seen among its observed fragments>
   - `queriesObserving`: fragment -> List<queries whose observed population contains it>
   - `colorFragmentCount`: color -> number of fragments KNOWN to carry it
   - `colorCountedFragments`: Set<fragments already reflected in colorFragmentCount>
   - `refreshReachIndexes()` (line 161-189): builds all three indexes in one pass:
     a) Persisted INFERRED color facts from `dm_v2_predictions` (bounded query with version + rules_hash)
     b) Context's observed (query, fragment) edges from `dm_v2_observations`
     No classification is triggered — only already-known colors (persisted + runtime-derived
     during this model's lifetime) are used.
   - `reach(queryId, colors)` computes: 1 + (other queries carrying any shared color) + (other
     fragments known to carry each color, minus the fragment itself)
   - Color-reach propagates value to every other query bound to the same color and every other
     fragment the classifier derives it for
   - A pair with zero color-reach is never bought on individual uncertainty alone

5. **Prediction blend** (line 126-136):
   - `blend(empirical, queryId, colors)`: support-weighted blend of empirical estimate and
     rule-informed compatibility
   - For each color: compatibility [valid classified C, observed classified C] from
     `compatibility(queryId, color)`
   - weighted += (valid/observed) * observed when observed > 0
   - ruleP = total > 0 ? weighted/total : empirical
   - If no compatibility evidence yet: weight shifts to empirical estimate
   - Final blend: total > 0 ? 0.5 * empirical + 0.5 * ruleP : empirical

6. **Prediction score** (line 83-123):
   - `predict(contextKey, fragmentId, queryId)`:
     a) Already-observed check: if fragment in query's partition, return certainty (prob=1.0,
       score=0.0, ruleInformed=false)
     b) Empirical: `estimator.probabilityValid(fragmentId, queryId, contextKey)` — Bayesian
        membership estimator
     c) Derived colors: `derivedColors(fragmentId)` — lazy classification
     d) Reach: `reach(queryId, colors)` — bounded index lookup
     e) Probability: blend(empirical, queryId, colors)
     f) Score: utility * reach where utility = expected binary information over UNKNOWN mass
       computed from: observedValid, observedInvalid, observedUncertain, zeroUnknown,
       sparseUnknown, and per-fragment yes/no probabilities
     g) Return Prediction(probability, score, ruleInformed)

7. **Zero population classification avoidance** (line 141-156, 91-92, 110-121):
   - `reach()` starts count at 1.0 (the pair itself) and only adds other queries/fragments
     from bounded indexes
   - `queryCounts()` provides [validCount, invalidCount] for the query's own observed partition
   - `zeroUnknown = Math.max(0, populationSize - fragmentBinary.size() - (obs.size() - observedSparse))`
     — this is the truly unknown mass outside both sparse evidence and the query's own observations
   - Information.expectedBinaryInformation(validMass, invalidMass, obsUncertain) computes
     exact EBI as the reference loop would, but from cached aggregates
   - Owner scale cost: arithmetic over `fragmentBinary.entrySet()` (sparse), not one SQL pair per
     unknown fragment

Summary: The model is scale-safe because all per-predict work is bounded by sparse evidence
aggregates and lazily-built color indexes. Population size enters as a single number over one
aggregate query. No materialized id lists. No per-fragment SQL for each prediction. Classification
is lazy and cached. Color-reach indexes are refreshed incrementally when new colors are derived.

Performance verification at owner scale (~74k fragments, 600k sentences):
- Scripted-oracle sweep completes 40-judgment budget in 14.0s (previously 201.5s without the
  delta-merge watermark optimization). The delta-merge replaces full GROUP BY row-count polling
  with incremental index scans keyed by a max-rowid watermark, avoiding a full rebuild after
  every settled judgment. Owner-scale cost per prediction: one lightweight index scan per
  settlement, not a full GROUP BY over 320k rows.