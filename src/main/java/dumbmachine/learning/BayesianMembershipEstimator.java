package dumbmachine.learning;

import java.sql.Connection;
import java.sql.SQLException;

/** Beta-smoothed blend of query-local and fragment-side observed frequencies, ported at equation
 *  parity from the reference {@code learning/membership.py} (BayesianMembershipEstimator):
 *  <pre>yes = alpha + queryYes + fragmentYes; no = beta + queryNo + fragmentNo; p = yes/(yes+no)</pre>
 *  The reference blends a query-local partition count (restricted to the candidate population)
 *  with the fragment's own global binary evidence. Here the fragment-side count is restricted to
 *  the same learning context, as required by mandate §5 evidence isolation (no cross-context
 *  evidence). UNKNOWN and UNCERTAIN contribute nothing; the estimator never manufactures labels. */
public final class BayesianMembershipEstimator {
    public static final String NAME = "bayesian-frequency-v1";
    private final EvidenceStoreV2 store;
    private final double alpha, beta;

    public BayesianMembershipEstimator(Connection c){this(new EvidenceStoreV2(c), 1.0, 1.0);}
    public BayesianMembershipEstimator(EvidenceStoreV2 store, double alpha, double beta){
        if (alpha <= 0 || beta <= 0) throw new IllegalArgumentException("Priors must be positive");
        this.store = store; this.alpha = alpha; this.beta = beta;
    }

    /** Probability that fragment fills this query's hole as VALID, blended over the query's
     *  observed partition and the fragment's own context-scoped binary evidence. */
    public double probabilityValid(long fragmentId, long queryId, String contextKey) throws SQLException {
        long[] queryCounts = store.binaryCounts(contextKey, queryId);
        long[] fragmentCounts = store.fragmentBinaryCounts(contextKey, fragmentId);
        double yes = alpha + queryCounts[0] + fragmentCounts[0];
        double no = beta + queryCounts[1] + fragmentCounts[1];
        return yes / (yes + no);
    }
}
