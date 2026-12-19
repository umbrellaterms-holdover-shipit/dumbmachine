package dumbmachine.learning;

import dumbmachine.persistence.Sql;
import java.sql.*;
import java.util.*;

/** The fragment population the learner explores, partitioned per query into valid/invalid/
 *  uncertain/unknown from context-scoped sparse observations (reference
 *  {@code learning/candidate_set.py}). A fragment may be observed across several queries; the
 *  partition for a query groups each population fragment by its judgment for that query, with
 *  unobserved pairs grouped under UNKNOWN (absent row, never a label). */
public final class CandidatePopulation {
    public record Partition(List<Long> valid, List<Long> invalid, List<Long> uncertain, List<Long> unknown) {
        public Partition {
            valid = List.copyOf(valid); invalid = List.copyOf(invalid);
            uncertain = List.copyOf(uncertain); unknown = List.copyOf(unknown);
        }
        public long knownCount() { return valid.size() + invalid.size(); }
    }
    public record QueryScore(long queryId, double utility, int valid, int invalid, int uncertain, int unknown) {}

    private final Connection c;
    private final EvidenceStoreV2 store;
    private final String contextKey;
    private final List<Long> fragmentIds;

    public CandidatePopulation(Connection c, String contextKey, List<Long> fragmentIds) {
        this.c = c; this.store = new EvidenceStoreV2(c);
        this.contextKey = contextKey;
        this.fragmentIds = List.copyOf(fragmentIds);
    }

    public String contextKey(){return contextKey;}
    public List<Long> fragmentIds(){return fragmentIds;}

    /** Partition of the population's fragments by their judgment for this query. */
    public Partition partition(long queryId) throws SQLException {
        var valid = new ArrayList<Long>(); var invalid = new ArrayList<Long>();
        var uncertain = new ArrayList<Long>(); var unknown = new ArrayList<Long>();
        if (fragmentIds.isEmpty()) return new Partition(valid, invalid, uncertain, unknown);
        // Load the query's observed rows once, then classify each population fragment.
        Map<Long, EvidenceStoreV2.Judgment> byFragment = new HashMap<>();
        try (var p = Sql.prepare(c, "SELECT fragment_id,judgment FROM dm_v2_observations WHERE context_key=? AND query_id=?", contextKey, queryId);
             var r = p.executeQuery()) {
            while (r.next()) byFragment.put(r.getLong(1), EvidenceStoreV2.Judgment.valueOf(r.getString(2)));
        }
        for (long fragmentId : fragmentIds) {
            var j = byFragment.get(fragmentId);
            if (j == null) unknown.add(fragmentId);
            else switch (j) {
                case VALID -> valid.add(fragmentId);
                case INVALID -> invalid.add(fragmentId);
                case UNCERTAIN -> uncertain.add(fragmentId);
            }
        }
        return new Partition(valid, invalid, uncertain, unknown);
    }
}
