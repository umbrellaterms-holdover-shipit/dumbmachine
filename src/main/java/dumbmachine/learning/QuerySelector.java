package dumbmachine.learning;

import java.sql.*;

/** Query scoring ported at equation parity from the reference {@code queries/selector.py}
 *  (score_query): the expected binary information of a query's partition spread over the
 *  UNKNOWN mass via the estimator's probabilities for each unknown fragment.
 *  <pre>valid_mass = |valid| + sum p; invalid_mass = |invalid| + sum (1-p); uncertain = |uncertain|
 *       utility = EBI(valid_mass, invalid_mass, uncertain)</pre> */
public final class QuerySelector {
    private final Connection c;
    public QuerySelector(Connection c){this.c=c;}

    public CandidatePopulation.QueryScore scoreQuery(long queryId, CandidatePopulation population,
                                                     BayesianMembershipEstimator estimator) throws SQLException {
        var partition = population.partition(queryId);
        double validMass = partition.valid().size();
        double invalidMass = partition.invalid().size();
        for (long fragmentId : partition.unknown()) {
            double p = estimator.probabilityValid(fragmentId, queryId, population.contextKey());
            validMass += p;
            invalidMass += 1.0 - p;
        }
        double utility = Information.expectedBinaryInformation(validMass, invalidMass, partition.uncertain().size());
        return new CandidatePopulation.QueryScore(queryId, utility,
            partition.valid().size(), partition.invalid().size(), partition.uncertain().size(), partition.unknown().size());
    }
}
