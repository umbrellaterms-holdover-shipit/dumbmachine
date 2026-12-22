package dumbmachine.evidence;

import com.arcadedb.database.Database;
import com.arcadedb.database.Identifiable;
import com.arcadedb.database.RID;
import com.arcadedb.graph.MutableVertex;
import com.arcadedb.graph.Vertex;
import com.arcadedb.query.sql.executor.ResultSet;
import com.arcadedb.schema.Schema;
import com.arcadedb.schema.Type;
import com.arcadedb.schema.VertexType;

import dumbmachine.corpus.CorpusStore;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Durable evidence identity and judgments on the embedded store.
 *
 * <p>An evidence query is the canonical partial-substitution question: a context-with-hole (exact
 * corpus material around the hole), an actual candidate for the hole, and a direction. Its durable
 * identity is the SHA-256 of direction + left + right + candidate + criterion, so identical
 * eligible queries dedup to one row and a judgment is never silently reused for a different
 * question (any difference — including the criterion — changes the identity).
 *
 * <p>An observation records one judgment of a query: result (VALID/INVALID/UNCERTAIN/UNKNOWN,
 * with UNKNOWN recorded distinctly, never collapsed into a negative), oracle identity, provenance
 * (where the answer came from), token usage and paid cost in micro-units (0 for local exact
 * observations). Local exact corpus observations count as observations of corpus occurrence under
 * the local criterion — never as general grammatical validity, which only oracle criteria express.
 */
public final class EvidenceStore {
    public enum Direction { FORWARD, BACKWARD }

    public enum Judgment { VALID, INVALID, UNCERTAIN, UNKNOWN }

    public static final String LOCAL_CRITERION = "corpus-occurrence-v1";

    /** One canonical evidence question (immutable, hashable identity). */
    public record Query(long identity, Direction direction, String left, String right,
                        String candidate, String criterion, String oracleVersion,
                        long sourceDenseId, long candidateSourceDenseId) {
        public String contextWithHole() {
            return left + " \u2022 " + right;
        }
    }

    /** One recorded judgment. costMicros is the paid budget spent (null = no external call). */
    public record Observation(long identity, Judgment result, String oracleIdentity, String provenance,
                              String providerAnswerId, Integer inputTokens, Integer outputTokens,
                              Long costMicros, long elapsedMs) {
    }

    public record EvidenceRow(String rid, long identity, String direction, String left, String right,
                              String candidate, String criterion, String result, String oracleIdentity,
                              String provenance, Long costMicros) {
        public String contextWithHole() {
            return left + " \u2022 " + right;
        }
    }

    private static final String T_QUERY = "EvidenceQuery", T_OBS = "EvidenceObservation", E_ABOUT = "About";

    private final Database db;

    public EvidenceStore(CorpusStore store) {
        this.db = store.database();
        ensureSchema();
    }

    private void ensureSchema() {
        VertexType query = db.getSchema().getOrCreateVertexType(T_QUERY);
        for (String[] p : new String[][]{{"identity", "LONG"}, {"direction", "STRING"}, {"left", "STRING"},
            {"right", "STRING"}, {"candidate", "STRING"}, {"criterion", "STRING"}, {"oracleVersion", "STRING"},
            {"sourceDenseId", "LONG"}, {"candidateSourceDenseId", "LONG"}}) {
            if (!query.getPropertyNames().contains(p[0])) query.createProperty(p[0], Type.valueOf(p[1]));
        }
        try {
            db.getSchema().createTypeIndex(Schema.INDEX_TYPE.HASH, true, T_QUERY, "identity");
        } catch (com.arcadedb.exception.EquivalentIndexException equivalent) {
            // reopened store: identical index already exists
        }
        VertexType obs = db.getSchema().getOrCreateVertexType(T_OBS);
        for (String[] p : new String[][]{{"identity", "LONG"}, {"result", "STRING"}, {"oracleIdentity", "STRING"},
            {"provenance", "STRING"}, {"providerAnswerId", "STRING"}, {"inputTokens", "INTEGER"},
            {"outputTokens", "INTEGER"}, {"costMicros", "LONG"}, {"elapsedMs", "LONG"}}) {
            if (!obs.getPropertyNames().contains(p[0])) obs.createProperty(p[0], Type.valueOf(p[1]));
        }
        try {
            db.getSchema().createTypeIndex(Schema.INDEX_TYPE.HASH, true, T_OBS, "identity");
        } catch (com.arcadedb.exception.EquivalentIndexException equivalent) {
            // reopened store
        }
        if (db.getSchema().getTypeOrNull(E_ABOUT) == null) db.getSchema().createEdgeType(E_ABOUT);
    }

    /** Canonical durable identity: any change in direction/context/candidate/criterion changes it. */
    public static long identity(Direction direction, String left, String right, String candidate, String criterion) {
        try {
            var md = MessageDigest.getInstance("SHA-256");
            md.update(direction.name().getBytes(StandardCharsets.UTF_8));
            md.update((byte) 0);
            md.update(left.getBytes(StandardCharsets.UTF_8));
            md.update((byte) 0);
            md.update(right.getBytes(StandardCharsets.UTF_8));
            md.update((byte) 0);
            md.update(candidate.getBytes(StandardCharsets.UTF_8));
            md.update((byte) 0);
            md.update(criterion.getBytes(StandardCharsets.UTF_8));
            return readLong(md.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static long readLong(byte[] digest) {
        long value = 0;
        for (int i = 0; i < 8; i++) value = (value << 8) | (digest[i] & 0xFF);
        return value;
    }

    /** Returns the durable query row RID, creating it only when the identity is new. */
    public RID ensureQuery(Query q) {
        long identity = q.identity();
        RID existing = byIdentity(T_QUERY, identity);
        if (existing != null) return existing;
        db.transaction(() -> {
            if (byIdentity(T_QUERY, identity) != null) return;
            db.newVertex(T_QUERY)
                .set("identity", identity).set("direction", q.direction().name())
                .set("left", q.left()).set("right", q.right()).set("candidate", q.candidate())
                .set("criterion", q.criterion()).set("oracleVersion", q.oracleVersion())
                .set("sourceDenseId", q.sourceDenseId())
                .set("candidateSourceDenseId", q.candidateSourceDenseId())
                .save();
        });
        return byIdentity(T_QUERY, identity);
    }

    /** Records one observation if this identity has none yet (dedup: no duplicate judgments). */
    public boolean recordObservation(Observation o) {
        if (byIdentity(T_OBS, o.identity()) != null) return false;
        db.transaction(() -> {
            RID query = byIdentity(T_QUERY, o.identity());
            if (query == null) throw new IllegalStateException("Observation without a durable query row");
            if (byIdentity(T_OBS, o.identity()) != null) return;
            MutableVertex row = db.newVertex(T_OBS)
                .set("identity", o.identity()).set("result", o.result().name())
                .set("oracleIdentity", o.oracleIdentity()).set("provenance", o.provenance())
                .set("providerAnswerId", o.providerAnswerId() == null ? "" : o.providerAnswerId())
                .set("elapsedMs", o.elapsedMs());
            if (o.inputTokens() != null) row.set("inputTokens", o.inputTokens());
            if (o.outputTokens() != null) row.set("outputTokens", o.outputTokens());
            if (o.costMicros() != null) row.set("costMicros", o.costMicros());
            row.save();
            ((Identifiable) query).getRecord().asVertex().newEdge(E_ABOUT, row, "position", 0);
        });
        return true;
    }

    /** The latest recorded result for an identity, or null when still unanswered (absent ≠ negative). */
    public Judgment resultOf(long identity) {
        RID obs = byIdentity(T_OBS, identity);
        if (obs == null) return null;
        String result = obs.getRecord().asVertex().get("result").toString();
        return Judgment.valueOf(result);
    }

    public boolean hasObservation(long identity) {
        return byIdentity(T_OBS, identity) != null;
    }

    /** Bounded evidence listing for UI: newest observations joined to their queries. */
    public List<EvidenceRow> rows(int limit, int offset) {
        var out = new ArrayList<EvidenceRow>();
        try (ResultSet rs = db.query("sql",
            "select from " + T_QUERY + " order by identity skip :skip limit :limit", offset, limit)) {
            while (rs.hasNext()) {
                Vertex q = rs.next().getIdentity().orElseThrow().getRecord().asVertex();
                long identity = num(q, "identity");
                RID obs = byIdentity(T_OBS, identity);
                String result = obs == null ? "PENDING" : str(obs.getRecord().asVertex(), "result");
                String oracle = obs == null ? "" : str(obs.getRecord().asVertex(), "oracleIdentity");
                String provenance = obs == null ? "" : str(obs.getRecord().asVertex(), "provenance");
                Long cost = obs == null ? null : boxNum(obs.getRecord().asVertex(), "costMicros");
                out.add(new EvidenceRow(q.getIdentity().toString(), identity, str(q, "direction"),
                    str(q, "left"), str(q, "right"), str(q, "candidate"), str(q, "criterion"),
                    result, oracle, provenance, cost));
            }
        }
        return List.copyOf(out);
    }

    public long queryCount() {
        return db.countType(T_QUERY, true);
    }

    public long observationCount() {
        return db.countType(T_OBS, true);
    }

    public long paidCostMicros() {
        long total = 0;
        try (ResultSet rs = db.query("sql", "select sum(costMicros) as total from " + T_OBS)) {
            if (rs.hasNext()) {
                Object total0 = rs.next().getProperty("total");
                if (total0 instanceof Number n) total = n.longValue();
            }
        }
        return total;
    }

    private RID byIdentity(String type, long identity) {
        try (ResultSet rs = db.query("sql", "select from " + type + " where identity = :i limit 1", identity)) {
            return rs.hasNext() ? rs.next().getIdentity().orElse(null) : null;
        }
    }

    private static String str(Vertex v, String property) {
        Object value = v.get(property);
        return value == null ? "" : value.toString();
    }

    private static long num(Vertex v, String property) {
        Object value = v.get(property);
        return value instanceof Number n ? n.longValue() : 0;
    }

    private static Long boxNum(Vertex v, String property) {
        Object value = v.get(property);
        return value instanceof Number n ? n.longValue() : null;
    }
}
