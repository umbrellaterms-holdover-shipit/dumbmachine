package dumbmachine.grammar;

import com.arcadedb.database.Database;
import com.arcadedb.database.RID;
import com.arcadedb.graph.Vertex;
import com.arcadedb.query.sql.executor.ResultSet;
import com.arcadedb.schema.Schema;
import com.arcadedb.schema.Type;
import com.arcadedb.schema.VertexType;
import com.arcadedb.exception.EquivalentIndexException;
import com.arcadedb.graph.MutableVertex;

import dumbmachine.clips.CompositionRule;
import dumbmachine.corpus.CorpusStore;

import java.util.ArrayList;
import java.util.List;

/**
 * The authoritative ordered production+color graph on the embedded store (same database as the
 * corpus and evidence — one durable truth). A production is the canonical validated
 * {@link CompositionRule}: an ordered n-ary relation of colored slots and literal material with an
 * output color (COMPOSE), or a bounded classification predicate with an output color (CLASSIFY).
 * The canonical encoded text is the single validated representation — every read re-validates it
 * through {@link CompositionRule#parse}, so an unparsable row can never silently act as a rule.
 *
 * <p>Graph shape: production vertices point at their output color ({@code Out} edge) and at each
 * slot color with an ordered {@code SlotAt} edge (position preserved; repeated slots stay repeated).
 * Literal elements live in the ordered embedded element arrays (fixed material, not graph entities).
 * Lineage is durable and inspectable: rule source, derivation (evidence identities), held-out
 * score and rejected-alternative count.
 */
public final class GrammarStore {
    /** SUPERSEDED marks a rule replaced by a newer revision of itself — it never serves again,
     *  but unlike REJECTED it was not contradicted: the lineage chain stays inspectable. */
    public enum Status { PROPOSED, ACCEPTED, REJECTED, SUPERSEDED }

    /** Durable lineage of one rule: where it came from and how it performed. */
    public record Lineage(String source, String derivation, double heldOutScore, long rejectedAlternatives) {}

    public record ColorRow(long colorId, String name, String origin) {}

    public record ProductionRow(long prodId, String name, CompositionRule.Kind kind, long output,
                                Status status, Lineage lineage, CompositionRule rule) {}

    private static final String T_COLOR = "GrammarColor", T_PROD = "GrammarProduction", T_META = "GrammarMeta";
    private static final String E_OUT = "Out", E_SLOT = "SlotAt";

    private final Database db;

    public GrammarStore(CorpusStore store) {
        this.db = store.database();
        ensureSchema();
    }

    private void ensureSchema() {
        VertexType color = db.getSchema().getOrCreateVertexType(T_COLOR);
        for (String[] p : new String[][]{{"colorId", "LONG"}, {"name", "STRING"}, {"origin", "STRING"}})
            if (!color.getPropertyNames().contains(p[0])) color.createProperty(p[0], Type.valueOf(p[1]));
        tryIndex(T_COLOR, "colorId");
        VertexType prod = db.getSchema().getOrCreateVertexType(T_PROD);
        for (String[] p : new String[][]{{"prodId", "LONG"}, {"name", "STRING"}, {"kind", "STRING"},
            {"encoded", "STRING"}, {"output", "LONG"}, {"status", "STRING"}, {"source", "STRING"},
            {"derivation", "STRING"}, {"heldOutScore", "DOUBLE"}, {"rejectedAlternatives", "LONG"},
            {"elementKinds", "STRING"}, {"slotColors", "STRING"}, {"literals", "STRING"}})
            if (!prod.getPropertyNames().contains(p[0])) prod.createProperty(p[0], Type.valueOf(p[1]));
        tryIndex(T_PROD, "prodId");
        tryIndex(T_PROD, "name");
        if (db.getSchema().getTypeOrNull(E_OUT) == null) db.getSchema().createEdgeType(E_OUT);
        if (db.getSchema().getTypeOrNull(E_SLOT) == null) db.getSchema().createEdgeType(E_SLOT);
        VertexType meta = db.getSchema().getOrCreateVertexType(T_META);
        if (!meta.getPropertyNames().contains("colorCounter")) meta.createProperty("colorCounter", Type.LONG);
        if (!meta.getPropertyNames().contains("productionCounter")) meta.createProperty("productionCounter", Type.LONG);
        if (db.countType(T_META, true) == 0)
            db.transaction(() -> db.newVertex(T_META).set("colorCounter", 0L).set("productionCounter", 0L).save());
    }

    private void tryIndex(String type, String property) {
        try {
            db.getSchema().createTypeIndex(Schema.INDEX_TYPE.HASH, true, type, property);
        } catch (EquivalentIndexException equivalent) {
            // reopened store: identical index already exists
        }
    }

    private long nextId(String counterProperty) {
        // Counter increments serialize through one transaction (ArcadeDB requires an active
        // transaction for mutation); queried records are immutable — .modify() gives the
        // mutable view, matching CorpusStore's artifact-update idiom.
        var out = new long[1];
        db.transaction(() -> {
            try (ResultSet rs = db.query("sql", "select from " + T_META + " limit 1")) {
                Vertex meta = rs.next().getIdentity().orElseThrow().getRecord().asVertex();
                long next = ((Number) meta.get(counterProperty)).longValue() + 1;
                meta.modify().set(counterProperty, next).save();
                out[0] = next;
            }
        });
        return out[0];
    }

    /** Registers (or finds by name) a color; ids are dense, never derived from RIDs. */
    public long addColor(String name, String origin) {
        try (ResultSet rs = db.query("sql", "select from " + T_COLOR + " where name = :n limit 1", name)) {
            if (rs.hasNext())
                return ((Number) rs.next().getIdentity().orElseThrow().getRecord().asVertex().get("colorId")).longValue();
        }
        long id = nextId("colorCounter");
        db.transaction(() -> db.newVertex(T_COLOR)
            .set("colorId", id).set("name", name).set("origin", origin).save());
        return id;
    }

    public ColorRow color(long colorId) {
        try (ResultSet rs = db.query("sql", "select from " + T_COLOR + " where colorId = :c limit 1", colorId)) {
            if (!rs.hasNext()) return null;
            Vertex v = rs.next().getIdentity().orElseThrow().getRecord().asVertex();
            return new ColorRow(((Number) v.get("colorId")).longValue(),
                str(v, "name"), str(v, "origin"));
        }
    }

    /** Persists one validated rule with its lineage; the canonical text is the stored truth. */
    public long addProduction(CompositionRule rule, Status status, Lineage lineage) {
        try (ResultSet rs = db.query("sql", "select from " + T_PROD + " where name = :n limit 1", rule.name())) {
            if (rs.hasNext()) throw new IllegalStateException("Production name already exists: " + rule.name());
        }
        long id = nextId("productionCounter");
        List<String> kinds = new ArrayList<>(), literals = new ArrayList<>();
        List<Long> slots = new ArrayList<>();
        if (rule.kind() == CompositionRule.Kind.COMPOSE)
            for (CompositionRule.Element e : rule.elements()) {
                if (e instanceof CompositionRule.Slot s) {
                    kinds.add("S");
                    slots.add(s.color());
                    literals.add("");
                } else {
                    kinds.add("L");
                    slots.add(0L);
                    literals.add(((CompositionRule.Literal) e).material());
                }
            }
        String encoded = rule.encode();
        // The stored truth must re-validate: parse-back is part of persistence, not a test extra.
        CompositionRule parsed = CompositionRule.parse(id, rule.name(), encoded);
        if (!parsed.encode().equals(encoded)) throw new IllegalStateException("Canonical encoding is not stable");
        db.transaction(() -> {
            MutableVertex prod = db.newVertex(T_PROD)
                .set("prodId", id).set("name", rule.name()).set("kind", rule.kind().name())
                .set("encoded", encoded).set("output", rule.output()).set("status", status.name())
                .set("source", lineage.source()).set("derivation", lineage.derivation())
                .set("heldOutScore", lineage.heldOutScore())
                .set("rejectedAlternatives", lineage.rejectedAlternatives())
                .set("elementKinds", String.join(",", kinds))
                .set("slotColors", slots.stream().map(String::valueOf).reduce((a, b) -> a + "," + b).orElse(""))
                .set("literals", String.join("\u0000", literals));
            prod.save();
            RID prodRid = prod.getIdentity();
            RID out = colorVertex(rule.output());
            if (out != null) prod.newEdge(E_OUT, out);
            int position = 0;
            for (CompositionRule.Element e : rule.elements())
                if (e instanceof CompositionRule.Slot s) {
                    RID slotColor = colorVertex(s.color());
                    if (slotColor != null) prod.newEdge(E_SLOT, slotColor, "position", position);
                    position++;
                }
        });
        return id;
    }

    private RID colorVertex(long colorId) {
        try (ResultSet rs = db.query("sql", "select from " + T_COLOR + " where colorId = :c limit 1", colorId)) {
            return rs.hasNext() ? rs.next().getIdentity().orElse(null) : null;
        }
    }

    /** Re-validates the stored canonical text on every read. */
    public CompositionRule rule(long prodId) {
        try (ResultSet rs = db.query("sql", "select from " + T_PROD + " where prodId = :p limit 1", prodId)) {
            if (!rs.hasNext()) return null;
            Vertex v = rs.next().getIdentity().orElseThrow().getRecord().asVertex();
            return CompositionRule.parse(((Number) v.get("prodId")).longValue(), str(v, "name"), str(v, "encoded"));
        }
    }

    public ProductionRow production(long prodId) {
        try (ResultSet rs = db.query("sql", "select from " + T_PROD + " where prodId = :p limit 1", prodId)) {
            return rs.hasNext() ? row(rs) : null;
        }
    }

    private ProductionRow row(ResultSet rs) {
        Vertex v = rs.next().getIdentity().orElseThrow().getRecord().asVertex();
        long prodId = ((Number) v.get("prodId")).longValue();
        return new ProductionRow(prodId, str(v, "name"),
            CompositionRule.Kind.valueOf(str(v, "kind")), ((Number) v.get("output")).longValue(),
            Status.valueOf(str(v, "status")),
            new Lineage(str(v, "source"), str(v, "derivation"),
                v.get("heldOutScore") instanceof Number n ? n.doubleValue() : 0,
                v.get("rejectedAlternatives") instanceof Number n ? n.longValue() : 0),
            CompositionRule.parse(prodId, str(v, "name"), str(v, "encoded")));
    }

    public List<ProductionRow> productions() {
        var out = new ArrayList<ProductionRow>();
        try (ResultSet rs = db.query("sql", "select from " + T_PROD + " order by prodId")) {
            while (rs.hasNext()) out.add(row(rs));
        }
        return List.copyOf(out);
    }

    public List<ProductionRow> productionsProducing(long colorId) {
        var out = new ArrayList<ProductionRow>();
        try (ResultSet rs = db.query("sql",
            "select from " + T_PROD + " where output = :c and status = 'ACCEPTED' order by prodId", colorId)) {
            while (rs.hasNext()) out.add(row(rs));
        }
        return List.copyOf(out);
    }

    /** Productions with an ordered SlotAt edge to the color (consumers), positions included. */
    public List<long[]> slotPositionsOf(long colorId) {
        RID colorRid = colorVertex(colorId);
        if (colorRid == null) return List.of();
        var out = new ArrayList<long[]>();
        try (ResultSet rs = db.query("sql", "select from " + E_SLOT + " where in = :c", colorRid)) {
            while (rs.hasNext()) {
                var e = rs.next();
                Vertex production = e.getIdentity().orElseThrow().getRecord().asEdge().getOutVertex();
                long prodId = ((Number) production.get("prodId")).longValue();
                Object position = e.getProperty("position");
                out.add(new long[]{prodId, position instanceof Number n ? n.longValue() : -1});
            }
        }
        return List.copyOf(out);
    }

    public long colorCount() {
        return db.countType(T_COLOR, true);
    }

    public long productionCount() {
        return db.countType(T_PROD, true);
    }

    public void setStatus(long prodId, Status status) {
        db.transaction(() -> db.command("sql",
            "update " + T_PROD + " set status = :s where prodId = :p",
            java.util.Map.of("s", status.name(), "p", prodId)));
    }

    private static String str(Vertex v, String property) {
        Object value = v.get(property);
        return value == null ? "" : value.toString();
    }
}
