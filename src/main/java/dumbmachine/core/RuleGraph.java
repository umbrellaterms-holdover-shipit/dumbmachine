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

        try (DatabaseFactory factory =
                     new DatabaseFactory("data/graph")) {

            db = factory.exists()
                    ? factory.open()
                    : factory.create();
        }

        initializeSchema();
    }

    private void initializeSchema() {

        var schema = db.getSchema();

        if (!schema.existsType("Ruleset")) {

            var type = schema.createVertexType("Ruleset");

            type.createProperty("source", Type.STRING);
            type.createProperty("valid", Type.BOOLEAN);

            type.createTypeIndex(
                    Schema.INDEX_TYPE.LSM_TREE,
                    true,
                    "source"
            );
        }

        if (!schema.existsType("Transformation")) {

            var type = schema.createEdgeType("Transformation");

            type.createProperty("transformingRuleset", Type.LINK);
            type.createProperty("position", Type.INTEGER);
            type.createProperty("replacement", Type.STRING);
        }
    }

    public RID storeRuleset(String source) {

        db.begin();

        try {

            try (var results = db.query(
                    "sql",
                    "SELECT FROM Ruleset WHERE source = ?",
                    source
            )) {

                if (results.hasNext()) {

                    RID id = results.next()
                            .getVertex()
                            .orElseThrow()
                            .getIdentity();

                    db.commit();

                    return id;
                }
            }

            var vertex = db.newVertex("Ruleset");

            vertex.set("source", source);
            vertex.save();

            RID id = vertex.getIdentity();

            db.commit();

            return id;

        } catch (RuntimeException e) {

            db.rollback();
            throw e;
        }
    }

    public String getRuleset(RID id) {

        return id.asVertex().getString("source");
    }

    public void setValidity(RID id, boolean valid) {

        db.begin();

        try {

            var vertex = id.asVertex().modify();

            vertex.set("valid", valid);
            vertex.save();

            db.commit();

        } catch (RuntimeException e) {

            db.rollback();
            throw e;
        }
    }

    public Boolean getValidity(RID id) {

        return (Boolean) id.asVertex().get("valid");
    }

    public RID connect(
            RID from,
            RID to,
            RID transformingRuleset,
            int position,
            String replacement
    ) {

        db.begin();

        try {

            Vertex source = from.asVertex();
            Vertex destination = to.asVertex();

            var edge = source.newEdge(
                    "Transformation",
                    destination,
                    "transformingRuleset", transformingRuleset,
                    "position", position,
                    "replacement", replacement
            );

            RID id = edge.getIdentity();

            db.commit();

            return id;

        } catch (RuntimeException e) {

            db.rollback();
            throw e;
        }
    }

    public List<RID> getNeighbors(RID id) {

        List<RID> neighbors = new ArrayList<>();

        for (Vertex vertex : id.asVertex().getVertices(
                DIRECTION.OUT,
                "Transformation"
        )) {

            neighbors.add(vertex.getIdentity());
        }

        return neighbors;
    }

    public List<RID> getRulesets() {

        List<RID> rulesets = new ArrayList<>();

        try (var results = db.query(
                "sql",
                "SELECT FROM Ruleset"
        )) {

            while (results.hasNext()) {

                rulesets.add(
                        results.next()
                                .getVertex()
                                .orElseThrow()
                                .getIdentity()
                );
            }
        }

        return rulesets;
    }

    public List<Transformation> getTransformations() {
        List<Transformation> transformations = new ArrayList<>();

        try (var results = db.query(
                "sql",
                "SELECT FROM Transformation"
        )) {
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

    public void close() {

        db.close();
    }
}