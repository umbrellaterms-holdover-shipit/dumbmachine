package dumbmachine.learning;

import dumbmachine.persistence.Sql;
import java.sql.*;
import java.util.Optional;

/** Sparse empirical observation store for the V2 learner (plan Section 2.3). UNKNOWN = absent
 *  row (lazily, never materialized as a label). Every observation is context-scoped and carries
 *  the judged byte-exact rendered surface plus its source (ORACLE/PROVENANCE/HOLDOUT) and the
 *  oracle identity. The legacy {@code queries}/{@code observations} tables are historical-only
 *  and never read here. This writer records evidence only; budget reservations happen at
 *  dispatch time (P4) and a cache hit here costs no reservation. */
public final class EvidenceStoreV2 {
    public enum Judgment { VALID, INVALID, UNCERTAIN }
    public enum Source { ORACLE, PROVENANCE, HOLDOUT }
    public record Observation(Judgment judgment, Source source, String oracle, String oracleVersion,
                              String rendered, boolean cached) {
        public Observation {
            if (oracle == null || oracle.isBlank()) throw new IllegalArgumentException("Oracle identity required");
            if (oracleVersion == null || oracleVersion.isBlank()) throw new IllegalArgumentException("Oracle version required");
            if (rendered == null || rendered.isEmpty()) throw new IllegalArgumentException("Rendered surface required");
        }
    }

    private final Connection c;
    public EvidenceStoreV2(Connection c){this.c=c;}

    /** Record an observation. Returns true when a NEW row was inserted, false when the pair was
     *  already observed in this context (cache hit — the second write is idempotent and costs no
     *  reservation). A conflicting cached judgment under the same context is refused, mirroring
     *  the legacy cache discipline. */
    public boolean record(String contextKey, long queryId, long fragmentId, Observation o) throws SQLException {
        return Sql.transaction(c, () -> {
            int inserted = Sql.update(c, """
                INSERT INTO dm_v2_observations(query_id,fragment_id,context_key,judgment,source,oracle,oracle_version,rendered,cached)
                VALUES(?,?,?,?,?,?,?,?,?)
                ON CONFLICT(context_key, query_id, fragment_id) DO NOTHING
                """, queryId, fragmentId, contextKey, o.judgment().name(), o.source().name(), o.oracle(), o.oracleVersion(), o.rendered(), o.cached() ? 1 : 0);
            if (inserted == 0 && !o.judgment().name().equals(Sql.string(c,
                    "SELECT judgment FROM dm_v2_observations WHERE context_key=? AND query_id=? AND fragment_id=?",
                    contextKey, queryId, fragmentId)))
                throw new SQLException("Conflicting cached judgment; use a distinct oracle version, criterion or context");
            return inserted == 1;
        });
    }

    /** The empirical judgment of a pair in this context; empty = UNKNOWN (unobserved). */
    public Optional<Judgment> judgment(String contextKey, long queryId, long fragmentId) throws SQLException {
        try (var p = Sql.prepare(c, "SELECT judgment FROM dm_v2_observations WHERE context_key=? AND query_id=? AND fragment_id=?", contextKey, queryId, fragmentId);
             var r = p.executeQuery()) {
            return r.next() ? Optional.of(Judgment.valueOf(r.getString(1))) : Optional.empty();
        }
    }

    /** True when the pair is already observed in this context (a cache hit; costs no reservation). */
    public boolean observed(String contextKey, long queryId, long fragmentId) throws SQLException {
        return Sql.number(c, "SELECT COUNT(*) FROM dm_v2_observations WHERE context_key=? AND query_id=? AND fragment_id=?",
                contextKey, queryId, fragmentId) != 0;
    }

    /** Binary evidence counts for a query over a given fragment population (context-scoped). */
    public long[] binaryCounts(String contextKey, long queryId) throws SQLException {
        long valid = Sql.number(c, "SELECT COUNT(*) FROM dm_v2_observations WHERE context_key=? AND query_id=? AND judgment='VALID'", contextKey, queryId);
        long invalid = Sql.number(c, "SELECT COUNT(*) FROM dm_v2_observations WHERE context_key=? AND query_id=? AND judgment='INVALID'", contextKey, queryId);
        return new long[]{valid, invalid};
    }

    /** Binary evidence counts for a fragment across all queries (context-scoped; mandate §5 isolation). */
    public long[] fragmentBinaryCounts(String contextKey, long fragmentId) throws SQLException {
        long valid = Sql.number(c, "SELECT COUNT(*) FROM dm_v2_observations WHERE context_key=? AND fragment_id=? AND judgment='VALID'", contextKey, fragmentId);
        long invalid = Sql.number(c, "SELECT COUNT(*) FROM dm_v2_observations WHERE context_key=? AND fragment_id=? AND judgment='INVALID'", contextKey, fragmentId);
        return new long[]{valid, invalid};
    }
}
