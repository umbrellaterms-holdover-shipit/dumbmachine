package dumbmachine.toolchain;

import com.arcadedb.database.Database;
import com.arcadedb.database.DatabaseFactory;

import com.arcadedb.graph.MutableVertex;
import com.arcadedb.graph.Vertex;
import com.arcadedb.query.sql.executor.ResultSet;
import com.arcadedb.schema.Schema;
import com.arcadedb.schema.Type;
import com.arcadedb.schema.VertexType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Milestone 0 toolchain proof: embedded ArcadeDB creates, reopens and serves indexed queries,
 *  ordered edges and SQL. Uses a temporary database directory only. */
class ArcadeDbProofTest {
    @Test
    void embeddedDatabaseReopensWithVertexOrderedEdgeAndIndex(@TempDir Path temp) throws Exception {
        Path location = temp.resolve("probe");
        try (DatabaseFactory factory = new DatabaseFactory(location.toString())) {
            Database db = factory.create();
            try {
                VertexType probes = db.getSchema().buildVertexType().withName("Probe").create();
                probes.createProperty("key", Type.INTEGER);
                probes.createProperty("name", Type.STRING);
                db.getSchema().createTypeIndex(Schema.INDEX_TYPE.HASH, true, "Probe", "key");
                var slots = db.getSchema().createEdgeType("SlotOf");
                slots.createProperty("position", Type.INTEGER);
                db.transaction(() -> {
                    MutableVertex alpha = db.newVertex("Probe").set("key", 42).set("name", "alpha").save();
                    MutableVertex beta = db.newVertex("Probe").set("key", 7).set("name", "beta").save();
                    MutableVertex gamma = db.newVertex("Probe").set("key", 8).set("name", "gamma").save();
                    alpha.newEdge("SlotOf", beta, "position", 0);
                    alpha.newEdge("SlotOf", gamma, "position", 1);
                });
                assertEquals(3, db.countType("Probe", true));
            } finally {
                db.close();
            }
        }

        try (DatabaseFactory factory = new DatabaseFactory(location.toString())) {
            Database reopened = factory.open();
            try {
                assertEquals(3, reopened.countType("Probe", true), "vertex records survive reopen");
                // Indexed lookup (HASH index on key).
                var cursor = reopened.lookupByKey("Probe", "key", 42);
                assertTrue(cursor.hasNext(), "indexed lookup finds the vertex");
                Vertex found = cursor.next().getRecord().asVertex();
                assertEquals("alpha", found.get("name"));
                // Ordered slot edges: positions preserved; slot order is the position order.
                record SlotEdge(long position, long key) {}
                List<SlotEdge> slots = new ArrayList<>();
                for (var edge : found.getEdges(Vertex.DIRECTION.OUT, "SlotOf")) {
                    slots.add(new SlotEdge(((Number) edge.get("position")).longValue(),
                        ((Number) edge.getIn().asVertex().get("key")).longValue()));
                }
                slots.sort(Comparator.comparingLong(SlotEdge::position));
                assertEquals(List.of(0L, 1L), slots.stream().map(SlotEdge::position).toList(),
                    "ordered slot positions preserved");
                assertEquals(List.of(7L, 8L), slots.stream().map(SlotEdge::key).toList(),
                    "slot order maps to the authored slot sequence");
                // SQL over the reopened store.
                try (ResultSet rs = reopened.query("sql", "select from Probe where key > :k order by key", 5)) {
                    List<Long> keys = new ArrayList<>();
                    while (rs.hasNext()) keys.add(((Number) rs.next().getProperty("key")).longValue());
                    assertEquals(List.of(7L, 8L, 42L), keys);
                }
            } finally {
                reopened.close();
            }
        }
    }
}
