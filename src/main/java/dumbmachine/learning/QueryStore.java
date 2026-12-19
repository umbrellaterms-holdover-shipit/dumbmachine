package dumbmachine.learning;

import dumbmachine.corpus.Tokenizer;
import dumbmachine.persistence.Sql;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;

/** Durable one-hole substitution queries (plan Section 2.2). A query is rooted in any exact
 *  source structure (sentence, source span, conversation contribution, or composition)
 *  identified by {@code origin_type}/{@code origin_id}, with a designated hole given as exact
 *  UTF-8 byte offsets into the origin's authoritative material and exact fixed material on
 *  either side. {@link #substitute(long, String)} joins bytes exactly: no tokenizer, no
 *  reconstruction primitive. Hole bounds are validated against the origin material at
 *  creation. Queries are machine-extracted from corpus structures; never author-invented. */
public final class QueryStore {
    public enum Kind { CANDIDATE, ANCHOR, EXPLORATORY, RULE_TARGET }
    public enum OriginType { SENTENCE, SOURCE_SPAN, CONVERSATION, COMPOSITION }
    public record Query(long id, String contextKey, Kind kind, OriginType originType, long originId,
                        Integer holeStart, Integer holeEnd, int slotMin, int slotMax,
                        String criterion, String oracleVersion) {}

    private final Connection c;
    public QueryStore(Connection c){this.c=c;}

    /** Authoritative exact material of an origin structure (the byte-exact source of truth for holes). */
    public String originMaterial(OriginType type, long originId) throws SQLException {
        String surface;
        try (var p = Sql.prepare(c, originSql(type), originId); var r = p.executeQuery()) {
            if (!r.next()) throw new IllegalArgumentException("Unknown origin " + type + " " + originId);
            surface = r.getString(1);
        }
        if (surface == null) throw new IllegalArgumentException("Origin " + type + " " + originId + " has no material");
        return surface;
    }
    private static String originSql(OriginType type) {
        return switch (type) {
            case SENTENCE -> "SELECT surface FROM sentences WHERE id=?";
            case SOURCE_SPAN -> "SELECT surface FROM source_spans WHERE id=?";
            case CONVERSATION -> "SELECT text FROM chat_messages WHERE id=?";
            case COMPOSITION -> "SELECT surface FROM fragments WHERE id=?";
        };
    }

    public Query get(long id) throws SQLException {
        try (var p = Sql.prepare(c, "SELECT id,context_key,kind,origin_type,origin_id,hole_start,hole_end,slot_min,slot_max,criterion,oracle_version FROM dm_v2_queries WHERE id=?", id);
             var r = p.executeQuery()) {
            if (!r.next()) throw new IllegalArgumentException("Unknown dm_v2 query " + id);
            return row(r);
        }
    }

    /** Validate a hole against the origin's exact material. Returns the byte length of the material.
     *  Explicit offsets are required: a whole-material hole is {@code (0, len)} (plan §2.2), which
     *  also keeps the UNIQUE dedup exact under SQLite's distinct-NULL semantics. */
    public int validateHole(OriginType type, long originId, Integer holeStart, Integer holeEnd) throws SQLException {
        int length = originMaterial(type, originId).getBytes(StandardCharsets.UTF_8).length;
        if (holeStart == null || holeEnd == null)
            throw new IllegalArgumentException("Explicit hole offsets are required; use (0," + length + ") for a whole-material hole");
        if (holeStart < 0 || holeEnd < holeStart || holeEnd > length)
            throw new IllegalArgumentException("Hole " + holeStart + ".." + holeEnd + " outside origin material of " + length + " bytes");
        if (holeEnd <= holeStart) throw new IllegalArgumentException("Hole must be non-empty");
        return length;
    }

    public long create(String contextKey, Kind kind, OriginType originType, long originId,
                       Integer holeStart, Integer holeEnd, int slotMin, int slotMax,
                       String criterion, String oracleVersion) throws SQLException {
        return Sql.transaction(c, () -> {
            if (contextKey == null || contextKey.isBlank()) throw new IllegalArgumentException("Context key required");
            if (criterion == null || criterion.isBlank()) throw new IllegalArgumentException("Criterion required");
            if (oracleVersion == null || oracleVersion.isBlank()) throw new IllegalArgumentException("Oracle version required");
            if (slotMin < 1 || slotMax < slotMin || slotMax > 64) throw new IllegalArgumentException("Invalid applicable span window");
            validateHole(originType, originId, holeStart, holeEnd);
            Sql.update(c, """
                INSERT OR IGNORE INTO dm_v2_queries(context_key,kind,origin_type,origin_id,hole_start,hole_end,slot_min,slot_max,criterion,oracle_version)
                VALUES(?,?,?,?,?,?,?,?,?,?)
                """, contextKey, kindSql(kind), originType.name(), originId, holeStart, holeEnd, slotMin, slotMax, criterion, oracleVersion);
            return Sql.number(c, """
                SELECT id FROM dm_v2_queries WHERE context_key=? AND origin_type=? AND origin_id=? AND
                hole_start=? AND hole_end=? AND criterion=? AND oracle_version=?
                """, contextKey, originType.name(), originId, holeStart, holeEnd, criterion, oracleVersion);
        });
    }

    /** Byte-exact substitution: origin[0,holeStart) + fragment material + origin[holeEnd,). */
    public String substitute(long queryId, String fragmentMaterial) throws SQLException {
        return new String(substituteBytes(queryId, fragmentMaterial), StandardCharsets.UTF_8);
    }
    public byte[] substituteBytes(long queryId, String fragmentMaterial) throws SQLException {
        if (fragmentMaterial == null || fragmentMaterial.isEmpty()) throw new IllegalArgumentException("Fragment material required");
        Query q = get(queryId);
        byte[] origin = originMaterial(q.originType(), q.originId()).getBytes(StandardCharsets.UTF_8);
        int start = q.holeStart() == null ? 0 : q.holeStart();
        int end = q.holeEnd() == null ? origin.length : q.holeEnd();
        if (start < 0 || end < start || end > origin.length)
            throw new IllegalArgumentException("Query hole outside its origin material (stale row)");
        byte[] fragment = fragmentMaterial.getBytes(StandardCharsets.UTF_8);
        byte[] out = new byte[start + fragment.length + (origin.length - end)];
        System.arraycopy(origin, 0, out, 0, start);
        System.arraycopy(fragment, 0, out, start, fragment.length);
        System.arraycopy(origin, end, out, start + fragment.length, origin.length - end);
        return out;
    }

    /** Byte offsets (UTF-8) of tokens {@code [from,to)} in the exact material, in tokenize order. */
    public static int[] tokenByteSpan(String material, int from, int to) {
        if (from < 0 || to <= from) throw new IllegalArgumentException("Invalid token range " + from + ".." + to);
        List<int[]> spans = Tokenizer.tokenByteSpans(material);
        if (to > spans.size()) throw new IllegalArgumentException("Token range " + from + ".." + to + " exceeds " + spans.size() + " tokens");
        return new int[]{spans.get(from)[0], spans.get(to - 1)[1]};
    }

    /** Exact material of a fragment (its authoritative surface). */
    public String fragmentMaterial(long fragmentId) throws SQLException {
        try (var p = Sql.prepare(c, "SELECT surface FROM fragments WHERE id=?", fragmentId); var r = p.executeQuery()) {
            if (!r.next()) throw new IllegalArgumentException("Unknown fragment " + fragmentId);
            return r.getString(1);
        }
    }

    /** True when the fragment's exact material is exactly the origin's own material at the hole —
     *  byte-for-byte provenance evidence that substituting it reproduces the origin exactly. */
    public boolean isProvenance(long queryId, long fragmentId) throws SQLException {
        Query q = get(queryId);
        byte[] origin = originMaterial(q.originType(), q.originId()).getBytes(StandardCharsets.UTF_8);
        int start = q.holeStart() == null ? 0 : q.holeStart();
        int end = q.holeEnd() == null ? origin.length : q.holeEnd();
        byte[] hole = Arrays.copyOfRange(origin, start, end);
        return Arrays.equals(hole, fragmentMaterial(fragmentId).getBytes(StandardCharsets.UTF_8));
    }

    /** Whether a fragment is within the query's applicable span size window ([slot_min,slot_max] tokens). */
    public boolean applicable(long queryId, long fragmentId) throws SQLException {
        Query q = get(queryId);
        try (var p = Sql.prepare(c, "SELECT token_count FROM fragments WHERE id=?", fragmentId); var r = p.executeQuery()) {
            if (!r.next()) throw new IllegalArgumentException("Unknown fragment " + fragmentId);
            int count = r.getInt(1);
            return count >= q.slotMin() && count <= q.slotMax();
        }
    }

    private static Query row(ResultSet r) throws SQLException {
        return new Query(r.getLong(1), r.getString(2), kindOf(r.getString(3)),
            OriginType.valueOf(r.getString(4)), r.getLong(5), (Integer) r.getObject(6), (Integer) r.getObject(7),
            r.getInt(8), r.getInt(9), r.getString(10), r.getString(11));
    }

    /** Persisted kind values are the lowercase enum name with hyphens for multi-word kinds
     *  (schema CHECK uses {@code 'rule-target'}, not the enum's {@code rule_target}). */
    private static String kindSql(Kind k){return k==Kind.RULE_TARGET?"rule-target":k.name().toLowerCase(Locale.ROOT);}
    private static Kind kindOf(String s){return s.equals("rule-target")?Kind.RULE_TARGET:Kind.valueOf(s.toUpperCase(Locale.ROOT));}
}
