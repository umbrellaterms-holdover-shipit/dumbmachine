
package dumbmachine.core;

import com.arcadedb.database.Database;
import com.arcadedb.database.DatabaseFactory;
import com.arcadedb.database.RID;
import com.arcadedb.graph.Vertex;
import com.arcadedb.graph.Vertex.DIRECTION;
import com.arcadedb.schema.Type;
import com.arcadedb.schema.Schema;

import java.util.ArrayList;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;

public class RuleGraph {

    private final Database db;

    public record Transformation(
            RID id,
            RID rulesetBeingTransformed,
            RID resultingRuleset,
            RID transformingRuleset,
            int position,
            String replacement
    ) {}

    public RuleGraph() {
        try (DatabaseFactory factory = new DatabaseFactory("data/graph")) {
            db = factory.exists() ? factory.open() : factory.create();
        }

        initializeSchema();
    }

    private void initializeSchema() {
        var schema = db.getSchema();

        if (!schema.existsType("Ruleset")) {
            var type = schema.createVertexType("Ruleset");
            type.createProperty("source", Type.STRING);
            type.createProperty("valid", Type.BOOLEAN);
            type.createTypeIndex(Schema.INDEX_TYPE.LSM_TREE, true, "source");
        }

        if (!schema.existsType("Transformation")) {
            var type = schema.createEdgeType("Transformation");
            type.createProperty("transformingRuleset", Type.LINK);
            type.createProperty("position", Type.INTEGER);
            type.createProperty("replacement", Type.STRING);
        }

        if (!schema.existsType("Applied")) {
            var type = schema.createEdgeType("Applied");
            type.createProperty("status", Type.STRING);
        }
    }

    // Rulesets

    public RID storeRuleset(String source) {
        return transaction(() -> {
            try (var results = db.query("sql",
                    "SELECT FROM Ruleset WHERE source = ?", source)) {
                if (results.hasNext()) {
                    return results.next().getVertex().orElseThrow().getIdentity();
                }
            }

            var vertex = db.newVertex("Ruleset");
            vertex.set("source", source);
            vertex.save();
            return vertex.getIdentity();
        });
    }

    public String getRuleset(RID id) {
        return id.asVertex().getString("source");
    }

    public List<RID> getRulesets() {
        return queryVertices("SELECT FROM Ruleset");
    }

    public List<RID> getValidRulesets() {
        return queryVertices("SELECT FROM Ruleset WHERE valid = true");
    }

    public Boolean getValidity(RID id) {
        return (Boolean) id.asVertex().get("valid");
    }

    public void setValidity(RID id, boolean valid) {
        transaction(() -> {
            var vertex = id.asVertex().modify();
            vertex.set("valid", valid);
            vertex.save();
            return null;
        });
    }

    // Transformations

    public RID connect(
            RID from, RID to, RID transformingRuleset,
            int position, String replacement
    ) {
        return transaction(() -> {
            Vertex source = from.asVertex();

            for (var edge : source.getEdges(DIRECTION.OUT, "Transformation")) {
                if (edge.getIn().equals(to)
                        && transformingRuleset.equals(edge.get("transformingRuleset"))
                        && edge.getInteger("position") == position
                        && replacement.equals(edge.getString("replacement"))) {
                    return edge.getIdentity();
                }
            }

            return source.newEdge(
                    "Transformation", to.asVertex(),
                    "transformingRuleset", transformingRuleset,
                    "position", position,
                    "replacement", replacement
            ).getIdentity();
        });
    }

    public Transformation getIncomingTransformation(RID id) {
        for (var edge : id.asVertex().getEdges(DIRECTION.IN, "Transformation")) {
            return new Transformation(
                    edge.getIdentity(), edge.getOut(), edge.getIn(),
                    (RID) edge.get("transformingRuleset"),
                    edge.getInteger("position"), edge.getString("replacement")
            );
        }
        return null;
    }

    public List<Transformation> getTransformations() {
        List<Transformation> transformations = new ArrayList<>();

        try (var results = db.query("sql", "SELECT FROM Transformation")) {
            while (results.hasNext()) {
                var edge = results.next().getEdge().orElseThrow();

                transformations.add(new Transformation(
                        edge.getIdentity(),
                        edge.getOut(),
                        edge.getIn(),
                        (RID) edge.get("transformingRuleset"),
                        edge.getInteger("position"),
                        edge.getString("replacement")
                ));
            }
        }

        return transformations;
    }

    public List<RID> getNeighbors(RID id) {
        List<RID> neighbors = new ArrayList<>();

        for (Vertex vertex : id.asVertex().getVertices(
                DIRECTION.OUT, "Transformation")) {
            neighbors.add(vertex.getIdentity());
        }

        return neighbors;
    }

    // Applications

    public Set<RID> getAppliedTargets(RID transformingRuleset) {
        Set<RID> targets = new HashSet<>();

        for (Vertex vertex : transformingRuleset.asVertex()
                .getVertices(DIRECTION.OUT, "Applied")) {
            targets.add(vertex.getIdentity());
        }

        return targets;
    }

    public void recordApplication(
            RID transformingRuleset,
            RID rulesetBeingTransformed,
            String status
    ) {
        transaction(() -> {
            if (!getAppliedTargets(transformingRuleset)
                    .contains(rulesetBeingTransformed)) {

                transformingRuleset.asVertex().newEdge(
                        "Applied",
                        rulesetBeingTransformed.asVertex(),
                        "status", status
                );
            }

            return null;
        });
    }

    // Database utilities

    private List<RID> queryVertices(String sql) {
        List<RID> vertices = new ArrayList<>();

        try (var results = db.query("sql", sql)) {
            while (results.hasNext()) {
                vertices.add(results.next().getVertex()
                        .orElseThrow().getIdentity());
            }
        }

        return vertices;
    }

    private <T> T transaction(Supplier<T> operation) {
        db.begin();

        try {
            T result = operation.get();
            db.commit();
            return result;
        } catch (RuntimeException e) {
            db.rollback();
            throw e;
        }
    }

    public void close() {
        db.close();
    }
}

