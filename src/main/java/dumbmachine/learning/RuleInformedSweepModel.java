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
 *  classifier derives {@code C} for. A pair with zero reach is never bought on individual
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
    private final CandidatePopulation population;
    private final List<Long> queryPool;
    private final ColorClassifier classifier;
    /** Lazy per-query observed partition (by queryId): fragment -> judgment. */
    private final Map<Long, Map<Long, EvidenceStoreV2.Judgment>> partitionCache = new HashMap<>();
    /** Lazy per-fragment derived colors (cached so repeated queries cost one classification). */
    private final Map<Long, Set<Long>> colorCache = new HashMap<>();
    /** Lazy per-(query,color) compatibility [valid, observed]. */
    private final Map<Long, Map<Long, long[]>> compatibilityCache = new HashMap<>();

    public RuleInformedSweepModel(Connection c, String contextKey, List<Long> fragmentPool,
                                  List<Long> queryPool, ColorClassifier classifier) {
        this.c = c;
        this.contextKey = contextKey;
        this.estimator = new BayesianMembershipEstimator(c);
        this.population = new CandidatePopulation(c, contextKey, fragmentPool);
        this.queryPool = List.copyOf(queryPool);
        this.classifier = classifier;
    }

    @Override
    public Prediction predict(String contextKey, long fragmentId, long queryId) throws SQLException {
        if (!this.contextKey.equals(contextKey)) throw new IllegalArgumentException("Model bound to a different context");
        var partition = population.partition(queryId);
        if (partition.valid().contains(fragmentId) || partition.invalid().contains(fragmentId))
            return new Prediction(1.0, 0.0, false); // already observed; never re-bought

        double empirical = estimator.probabilityValid(fragmentId, queryId, contextKey);
        Set<Long> colors = derivedColors(fragmentId);
        double reach = colors.isEmpty() ? 0.0 : reach(fragmentId, queryId, colors);
        double probability = blend(empirical, fragmentId, queryId, colors);
        boolean ruleInformed = !colors.isEmpty();

        // score_query: spread probabilities over the UNKNOWN mass -> EBI(valid, invalid, uncertain)
        double validMass = partition.valid().size();
        double invalidMass = partition.invalid().size();
        for (long unknown : partition.unknown()) {
            double p = estimator.probabilityValid(unknown, queryId, contextKey);
            validMass += p;
            invalidMass += 1.0 - p;
        }
        double utility = Information.expectedBinaryInformation(validMass, invalidMass, partition.uncertain().size());
        double score = utility * reach;
        return new Prediction(probability, score, ruleInformed);
    }

    /** Support-weighted blend of the empirical estimate and the rule-informed compatibility. */
    private double blend(double empirical, long fragmentId, long queryId, Set<Long> colors) throws SQLException {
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

    /** Color-reach of (fragment,query): this query + other queries bound to a shared color +
     *  other fragments classified to a shared color (correction 8). */
    private double reach(long fragmentId, long queryId, Set<Long> colors) throws SQLException {
        double count = 1.0; // the pair itself propagates value to its own query/fragment
        for (long other : queryPool) {
            if (other == queryId) continue;
            for (long color : colors) {
                if (compatibility(other, color)[1] > 0) { count += 1.0; break; }
            }
        }
        for (long frag : population.fragmentIds()) {
            if (frag == fragmentId) continue;
            for (long color : colors) {
                if (derivedColors(frag).contains(color)) { count += 1.0; break; }
            }
        }
        return count;
    }

    private Set<Long> derivedColors(long fragmentId) throws SQLException {
        return colorCache.computeIfAbsent(fragmentId, id -> {
            try { return classifier.colorsOf(id); }
            catch (SQLException e) { throw new UncheckedSQL(e); }
        });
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