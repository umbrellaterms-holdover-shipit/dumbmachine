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
import dumbmachine.telemetry.SessionTelemetry;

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
        indexIdentity(T_QUERY);
        VertexType obs = db.getSchema().getOrCreateVertexType(T_OBS);
        for (String[] p : new String[][]{{"identity", "LONG"}, {"result", "STRING"}, {"oracleIdentity", "STRING"},
            {"provenance", "STRING"}, {"providerAnswerId", "STRING"}, {"inputTokens", "INTEGER"},
            {"outputTokens", "INTEGER"}, {"costMicros", "LONG"}, {"elapsedMs", "LONG"},
            {"attempts", "INTEGER"}}) {
            if (!obs.getPropertyNames().contains(p[0])) obs.createProperty(p[0], Type.valueOf(p[1]));
        }
        indexIdentity(T_OBS);
        if (db.getSchema().getTypeOrNull(E_ABOUT) == null) db.getSchema().createEdgeType(E_ABOUT);
    }

    /** Ordered UNIQUE identity index for BOTH point lookups and keyset paging — ArcadeDB 26.12.1
     *  allows ONE index per property set, and an LSM_TREE range index serves equality seeks just
     *  as the denseId probe verified. A store opened before this change carries a HASH identity
     *  index instead: keeping it is non-destructive (point lookups stay indexed, ordered paging
     *  degrades to a bounded scan on those small types) and is recorded, never hidden. */
    private void indexIdentity(String typeName) {
        try {
            db.getSchema().createTypeIndex(Schema.INDEX_TYPE.LSM_TREE, true, typeName, "identity");
        } catch (com.arcadedb.exception.EquivalentIndexException equivalent) {
            // reopened store: the ordered index already exists
        } catch (IllegalArgumentException legacySingleIndexPerProperty) {
            SessionTelemetry.event("schema", java.util.Map.of("index", typeName + "[identity]",
                "orderedPaging", false,
                "reason", String.valueOf(legacySingleIndexPerProperty.getMessage())));
        }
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
    /** Records one judgment as the durable SETTLED state of the identity, with its physical
     *  attempt count. Retryable states (UNKNOWN/UNCERTAIN — budget refusal, dispatch failure,
     *  uncertain answer) may be re-recorded on a later attempt: the row then carries attempts+1
     *  and the latest outcome. A terminal judgment (VALID/INVALID) is never dispatched again, so
     *  a settled row only ever follows retryable ones. The full per-attempt history lives in the
     *  session journal; the durable row keeps the settled answer and the attempt-cap input. */
    public boolean recordObservation(Observation o) {
        db.transaction(() -> {
            RID query = byIdentity(T_QUERY, o.identity());
            if (query == null) throw new IllegalStateException("Observation without a durable query row");
            RID existing = byIdentity(T_OBS, o.identity());
            if (existing == null) {
                MutableVertex row = db.newVertex(T_OBS)
                    .set("identity", o.identity()).set("result", o.result().name())
                    .set("oracleIdentity", o.oracleIdentity()).set("provenance", o.provenance())
                    .set("providerAnswerId", o.providerAnswerId() == null ? "" : o.providerAnswerId())
                    .set("elapsedMs", o.elapsedMs())
                    .set("attempts", 1);
                if (o.inputTokens() != null) row.set("inputTokens", o.inputTokens());
                if (o.outputTokens() != null) row.set("outputTokens", o.outputTokens());
                if (o.costMicros() != null) row.set("costMicros", o.costMicros());
                row.save();
                ((Identifiable) query).getRecord().asVertex().newEdge(E_ABOUT, row, "position", 0);
            } else {
                Vertex v = existing.getRecord().asVertex();
                Object previous = v.get("attempts");
                var update = v.modify()
                    .set("result", o.result().name())
                    .set("oracleIdentity", o.oracleIdentity())
                    .set("provenance", o.provenance())
                    .set("providerAnswerId", o.providerAnswerId() == null ? "" : o.providerAnswerId())
                    .set("elapsedMs", o.elapsedMs())
                    .set("attempts", (previous instanceof Number n ? n.intValue() : 1) + 1);
                if (o.inputTokens() != null) update.set("inputTokens", o.inputTokens());
                if (o.outputTokens() != null) update.set("outputTokens", o.outputTokens());
                if (o.costMicros() != null) update.set("costMicros", o.costMicros());
                update.save();
            }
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
        return prior(identity).attempts() > 0;
    }

    /** Bounded evidence listing for UI: newest observations joined to their queries. KEYSET paging
     *  on the ordered identity index (`identity > :after ORDER BY identity LIMIT` is an index
     *  seek) — the former ORDER BY identity SKIP walked the whole type every call. Identities are
     *  SHA-256 prefixes (any long value), so Long.MIN_VALUE means "from the start". */
    public List<EvidenceRow> rows(int limit) {
        return rowsAfter(Long.MIN_VALUE, limit);
    }

    public List<EvidenceRow> rowsAfter(long afterIdentity, int limit) {
        var out = new ArrayList<EvidenceRow>();
        try (ResultSet rs = db.query("sql",
            "select from " + T_QUERY + " where identity > :after order by identity asc limit :limit",
            Map.of("after", afterIdentity, "limit", limit))) {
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

    /** Prior durable history of one identity: recorded physical attempts and whether a TERMINAL
     *  judgment (VALID/INVALID) exists. UNKNOWN/UNCERTAIN rows (budget refusal, dispatch failure,
     *  uncertain answer) are retryable — they are distinct from terminal judged observations —
     *  bounded by the runner's per-identity attempt cap. */
    public record Prior(int attempts, boolean judged) {}

    public Prior prior(long identity) {
        RID obs = byIdentity(T_OBS, identity);
        if (obs == null) return new Prior(0, false);
        Vertex v = obs.getRecord().asVertex();
        Object attempts = v.get("attempts");
        String result = str(v, "result");
        return new Prior(attempts instanceof Number n ? n.intValue() : 1,
            "VALID".equals(result) || "INVALID".equals(result));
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
