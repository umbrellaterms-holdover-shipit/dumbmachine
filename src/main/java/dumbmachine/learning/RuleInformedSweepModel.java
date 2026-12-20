package dumbmachine.learning;

import dumbmachine.persistence.Sql;
import java.sql.*;
import java.util.*;

/** Plan Section 4.1 prediction model for the sweep: a support-weighted blend of the empirical
 *  Beta-smoothed baseline (reference {@link BayesianMembershipEstimator}) and a rule-informed
 *  component — when the classifier derives a color {@code C} for the fragment, the measured
 *  compatibility of {@code C} with the query's observed slot population
 *  ({@code VALID observed in q classified C / observed in q classified C}). The acquisition
 *  score is the expected binary information spread over the query's UNKNOWN mass multiplied by
 *  the {@code color-reach} factor (correction 8): resolving color {@code C}'s compatibility in
 *  {@code q} propagates to every other query bound to {@code C} and every other fragment the
 *  classifier derives it for. A pair with zero color-reach is never bought on individual
 *  uncertainty alone. Color derivation is lazy and prediction-cache-backed (mandate §2: a new
 *  fragment inherits predictive properties immediately when a new rule's predicate applies). */
public final class RuleInformedSweepModel implements SweepModel {
    /** Lazy classifier: the derived color set of a fragment under the active head. Implemented
     *  against {@link PredictionCache} by the sweep (cached per fragment, rules_hash-keyed). */
    @FunctionalInterface
    public interface ColorClassifier {
        Set<Long> colorsOf(long fragmentId) throws SQLException;
    }

    private final Connection c;
    private final String contextKey;
    private final BayesianMembershipEstimator estimator;
    private final ColorClassifier classifier;

    /** Population size of the learner's candidate fragments (TRAIN token leaves ∪ context-observed
     *  fragments). Never materialized as a list at owner scale — counts and sparse evidence only. */
    private final long populationSize;
    /** Optional prediction-cache identity for seeding the color-reach index from persisted
     *  INFERRED facts (nullable in component tests). */
    private final Long predictionVersion;
    private final String predictionHash;

    /** Per-query observed partition (by queryId): fragment -> judgment. Bounded: only the query's
     *  own observed rows, never the population. */
    private final Map<Long, Map<Long, EvidenceStoreV2.Judgment>> partitionCache = new HashMap<>();
    /** Cached per-query VALID/INVALID counts (estimator query-side term). */
    private final Map<Long, long[]> queryCountsCache = new HashMap<>();
    /** Lazy per-fragment derived colors (cached so repeated queries cost one classification). */
    private final Map<Long, Set<Long>> colorCache = new HashMap<>();
    /** Lazy per-(query,color) compatibility [valid, observed]. */
    private final Map<Long, Map<Long, long[]>> compatibilityCache = new HashMap<>();

    // ---- bounded aggregate view of the sparse evidence (REAL_CORPUS_ACCEPTANCE P0) ----
    /** Fragment binary counts GROUP BY over the context's observations (sparse: one row per
     *  fragment with any binary evidence). Refreshed when the observation row count changes. */
    private Map<Long, long[]> fragmentBinary;
    /** Max dm_v2_observations.rowid merged into {@link #fragmentBinary} (delta watermark). */
    private long fragmentBinaryWatermark;
    /** query -> colors seen among its observed fragments (for bounded reach). Built only from
     *  already-known colors (persisted predictions + runtime classifications) — never a mass
     *  classification of the population. */
    private Map<Long, Set<Long>> queryColors;
    /** fragment -> queries whose observed population contains it (reverse index for runtime merges). */
    private Map<Long, List<Long>> queriesObserving;
    /** color -> number of fragments KNOWN (persisted or runtime-classified) to carry it. */
    private Map<Long, Integer> colorFragmentCount;
    /** fragments already reflected in {@code colorFragmentCount}. */
    private Set<Long> colorCountedFragments;

    public RuleInformedSweepModel(Connection c, String contextKey, List<Long> fragmentPool,
                                  List<Long> queryPool, ColorClassifier classifier) {
        this(c, contextKey, fragmentPool.size(), classifier, null, null);
    }

    /** Scale-safe constructor: population SIZE + sparse evidence, no materialized id lists. */
    public RuleInformedSweepModel(Connection c, String contextKey, long populationSize,
                                  ColorClassifier classifier, Long predictionVersion, String predictionHash) {
        this.c = c;
        this.contextKey = contextKey;
        this.estimator = new BayesianMembershipEstimator(c);
        this.populationSize = Math.max(0, populationSize);
        this.classifier = classifier;
        this.predictionVersion = predictionVersion;
        this.predictionHash = predictionHash;
    }

    @Override
    public Prediction predict(String contextKey, long fragmentId, long queryId) throws SQLException {
        if (!this.contextKey.equals(contextKey)) throw new IllegalArgumentException("Model bound to a different context");
        var obs = partitionOf(queryId);
        if (obs.containsKey(fragmentId))
            return new Prediction(1.0, 0.0, false); // already observed; never re-bought

        double empirical = estimator.probabilityValid(fragmentId, queryId, contextKey);
        Set<Long> colors = derivedColors(fragmentId);
        double reach = colors.isEmpty() ? 0.0 : reach(queryId, colors);
        double probability = blend(empirical, queryId, colors);
        boolean ruleInformed = !colors.isEmpty();

        // score_query: spread probabilities over the UNKNOWN mass -> EBI(valid, invalid, uncertain).
        // Computed EXACTLY as the reference loop but from cached aggregates + the sparse evidence,
        // so an owner-sized population costs arithmetic, not one SQL pair per unknown fragment.
        long[] qc = queryCounts(queryId);
        int obsValid = 0, obsInvalid = 0, obsUncertain = 0;
        for (var j : obs.values()) switch (j) {
            case VALID -> obsValid++;
            case INVALID -> obsInvalid++;
            case UNCERTAIN -> obsUncertain++;
        }
        refreshFragmentBinary();
        int observedSparse = 0;
        for (long f : obs.keySet()) if (fragmentBinary.containsKey(f)) observedSparse++;
        long sparseUnknown = fragmentBinary.size() - observedSparse;
        long zeroUnknown = Math.max(0, populationSize - fragmentBinary.size() - (obs.size() - observedSparse));
        double p0 = (1.0 + qc[0]) / (2.0 + qc[0] + qc[1]); // alpha=beta=1, zero-evidence fragments
        double sumP = 0.0;
        for (var e : fragmentBinary.entrySet()) {
            if (obs.containsKey(e.getKey())) continue;
            double yes = 1.0 + qc[0] + e.getValue()[0];
            double no = 1.0 + qc[1] + e.getValue()[1];
            sumP += yes / (yes + no);
        }
        double validMass = obsValid + zeroUnknown * p0 + sumP;
        double invalidMass = obsInvalid + zeroUnknown * (1.0 - p0) + (sparseUnknown - sumP);
        double utility = Information.expectedBinaryInformation(validMass, invalidMass, obsUncertain);
        double score = utility * reach;
        return new Prediction(probability, score, ruleInformed);
    }

    /** Support-weighted blend of the empirical estimate and the rule-informed compatibility. */
    private double blend(double empirical, long queryId, Set<Long> colors) throws SQLException {
        if (colors.isEmpty()) return empirical;
        double weighted = 0.0, total = 0.0;
        for (long color : colors) {
            long[] compat = compatibility(queryId, color);
            if (compat[1] > 0) { weighted += ((double) compat[0] / compat[1]) * compat[1]; total += compat[1]; }
        }
        double ruleP = total > 0 ? weighted / total : empirical;
        // no compatibility evidence yet: weight shifts to the empirical estimate
        return total > 0 ? 0.5 * empirical + 0.5 * ruleP : empirical;
    }

    /** Color-reach of (fragment,query) over BOUNDED indexes: 1 + the number of OTHER queries whose
     *  observed population carries a shared color + the number of OTHER fragments KNOWN to carry a
     *  shared color. "Known" = persisted prediction-cache rows plus colors derived during this
     *  model's lifetime — the machine never mass-classifies the population to score one pair
     *  (REAL_CORPUS_ACCEPTANCE P0: hidden all-population work removed; semantics preserved in the
     *  sparse-evidence limit the reference operated on). The fragment's own colors were just
     *  classified (non-empty), so its own contribution per shared color is subtracted. */
    private double reach(long queryId, Set<Long> colors) throws SQLException {
        refreshReachIndexes();
        double count = 1.0; // the pair itself propagates value to its own query/fragment
        for (var e : queryColors.entrySet()) {
            if (e.getKey() == queryId) continue;
            for (long color : colors) if (e.getValue().contains(color)) { count += 1.0; break; }
        }
        for (long color : colors) {
            Integer n = colorFragmentCount.get(color);
            if (n != null) count += Math.max(0, n - 1); // minus the fragment itself
        }
        return count;
    }

    /** Build the bounded reach indexes once: persisted INFERRED color facts (one bounded query)
     *  plus the context's observed (query, fragment) edges; no classification is triggered. */
    private void refreshReachIndexes() throws SQLException {
        if (colorFragmentCount != null) return;
        colorFragmentCount = new HashMap<>();
        colorCountedFragments = new HashSet<>();
        queryColors = new HashMap<>();
        queriesObserving = new HashMap<>();
        var persisted = new HashMap<Long, Set<Long>>();
        if (predictionVersion != null && predictionHash != null) {
            try (var p = Sql.prepare(c, """
                    SELECT fragment_id, color_id FROM dm_v2_predictions
                    WHERE context_key=? AND version_id=? AND rules_hash=?
                    """, contextKey, predictionVersion, predictionHash); var r = p.executeQuery()) {
                while (r.next()) persisted.computeIfAbsent(r.getLong(1), k -> new HashSet<>()).add(r.getLong(2));
            }
        }
        for (var e : persisted.entrySet()) {
            colorCountedFragments.add(e.getKey());
            for (long color : e.getValue()) colorFragmentCount.merge(color, 1, Integer::sum);
        }
        try (var p = Sql.prepare(c, "SELECT query_id, fragment_id FROM dm_v2_observations WHERE context_key=?", contextKey);
             var r = p.executeQuery()) {
            while (r.next()) {
                long q = r.getLong(1), f = r.getLong(2);
                queriesObserving.computeIfAbsent(f, k -> new ArrayList<>()).add(q);
                var colors = persisted.get(f);
                if (colors != null) queryColors.computeIfAbsent(q, k -> new HashSet<>()).addAll(colors);
            }
        }
    }
    private Set<Long> derivedColors(long fragmentId) throws SQLException {
        Set<Long> cached = colorCache.get(fragmentId);
        if (cached != null) return cached;
        Set<Long> colors;
        try { colors = classifier.colorsOf(fragmentId); }
        catch (SQLException e) { colors = Set.of(); }
        colorCache.put(fragmentId, colors);
        if (!colors.isEmpty()) {
            refreshReachIndexes();
            if (colorCountedFragments.add(fragmentId)) {
                for (long color : colors) colorFragmentCount.merge(color, 1, Integer::sum);
                var observing = queriesObserving.get(fragmentId);
                if (observing != null)
                    for (long q : observing) queryColors.computeIfAbsent(q, k -> new HashSet<>()).addAll(colors);
            }
        }
        return colors;
    }

    private Map<Long, EvidenceStoreV2.Judgment> partitionOf(long queryId) throws SQLException {
        return partitionCache.computeIfAbsent(queryId, id -> {
            try {
                var map = new HashMap<Long, EvidenceStoreV2.Judgment>();
                try (var p = Sql.prepare(c, "SELECT fragment_id,judgment FROM dm_v2_observations WHERE context_key=? AND query_id=?", contextKey, id);
                     var r = p.executeQuery()) {
                    while (r.next()) map.put(r.getLong(1), EvidenceStoreV2.Judgment.valueOf(r.getString(2)));
                }
                return map;
            } catch (SQLException e) { throw new UncheckedSQL(e); }
        });
    }
    private long[] queryCounts(long queryId) throws SQLException {
        return queryCountsCache.computeIfAbsent(queryId, id -> {
            try { return new EvidenceStoreV2(c).binaryCounts(contextKey, id); }
            catch (SQLException e) { throw new UncheckedSQL(e); }
        });
    }
    /** Sparse fragment binary counts (GROUP BY, one row per fragment with binary evidence). Built
     *  ONCE, then kept current ONLY by {@link #observationsSettled()} delta merges — the per-predict
     *  path never re-scans the observation table (REAL_CORPUS_ACCEPTANCE P0: no hidden all-population
     *  work per acquisition decision; polling a row COUNT per predict forced a full GROUP BY rebuild
     *  after every settled judgment, which is the real-corpus pathology this replaces). */
    private void refreshFragmentBinary() throws SQLException {
        if (fragmentBinary != null) return;
        var map = new HashMap<Long, long[]>();
        try (var p = Sql.prepare(c, """
                SELECT fragment_id, SUM(judgment='VALID'), SUM(judgment='INVALID')
                FROM dm_v2_observations WHERE context_key=? AND judgment IN ('VALID','INVALID')
                GROUP BY fragment_id
                """, contextKey); var r = p.executeQuery()) {
            while (r.next()) map.put(r.getLong(1), new long[]{r.getLong(2), r.getLong(3)});
        }
        try (var p = Sql.prepare(c, "SELECT COALESCE(MAX(rowid),0) FROM dm_v2_observations WHERE context_key=?",
                contextKey); var r = p.executeQuery()) {
            fragmentBinaryWatermark = r.next() ? r.getLong(1) : 0L;
        }
        fragmentBinary = map;
    }

    @Override public void observationsSettled() {
        try { mergeFragmentBinaryDelta(); } catch (SQLException e) { throw new UncheckedSQL(e); }
    }

    /** Merge only observation rows newer than the watermark into the cached aggregates. */
    private void mergeFragmentBinaryDelta() throws SQLException {
        if (fragmentBinary == null) return; // never built; first predict does the full pass
        long next = fragmentBinaryWatermark;
        var delta = new HashMap<Long, long[]>();
        try (var p = Sql.prepare(c, """
                SELECT rowid, fragment_id, judgment FROM dm_v2_observations
                WHERE context_key=? AND rowid>? AND judgment IN ('VALID','INVALID')
                """, contextKey, fragmentBinaryWatermark); var r = p.executeQuery()) {
            while (r.next()) {
                next = Math.max(next, r.getLong(1));
                long[] counts = delta.computeIfAbsent(r.getLong(2), k -> new long[]{0, 0});
                if ("VALID".equals(r.getString(3))) counts[0]++; else counts[1]++;
            }
        }
        if (delta.isEmpty()) return;
        for (var e : delta.entrySet()) {
            long[] merged = fragmentBinary.computeIfAbsent(e.getKey(), k -> new long[]{0, 0});
            merged[0] += e.getValue()[0];
            merged[1] += e.getValue()[1];
        }
        fragmentBinaryWatermark = next;
    }

    /** Compatibility of a color within a query's observed population: [valid classified C, observed classified C]. */
    private long[] compatibility(long queryId, long color) throws SQLException {
        return compatibilityCache.computeIfAbsent(queryId, q -> new HashMap<>()).computeIfAbsent(color, col -> {
            try {
                long valid = 0, observed = 0;
                for (var e : partitionOf(queryId).entrySet()) {
                    if (!derivedColors(e.getKey()).contains(col)) continue;
                    observed++;
                    if (e.getValue() == EvidenceStoreV2.Judgment.VALID) valid++;
                }
                return new long[]{valid, observed};
            } catch (SQLException e) { throw new UncheckedSQL(e); }
        });
    }

    private static final class UncheckedSQL extends RuntimeException {
        UncheckedSQL(SQLException cause){ super(cause); }
    }
}
