package dumbmachine.core;

import com.arcadedb.database.Database;
import com.arcadedb.database.DatabaseFactory;
import com.arcadedb.graph.Vertex;
import com.arcadedb.schema.Schema;
import com.arcadedb.schema.Type;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Durable identity graph; immutable material is stored alongside it by content ID. */
public final class IdentityGraph implements AutoCloseable {
    public record Entry(Identity id, String kind, String label, long size, boolean active) {}
    private final Database db;
    private final Path objects;
    private boolean closed;

    public IdentityGraph(Path directory) throws IOException {
        Files.createDirectories(directory);
        objects = Files.createDirectories(directory.resolve("objects"));
        try (var factory = new DatabaseFactory(directory.resolve("graph").toString())) {
            db = factory.exists() ? factory.open() : factory.create();
        }
        try {
            var schema = db.getSchema();
            if (!schema.existsType("Material")) {
                var type = schema.createVertexType("Material");
                type.createProperty("id", Type.STRING);
                type.createProperty("kind", Type.STRING);
                type.createProperty("label", Type.STRING);
                type.createProperty("size", Type.LONG);
                type.createProperty("active", Type.BOOLEAN);
                type.createProperty("composed", Type.BOOLEAN);
                type.createTypeIndex(Schema.INDEX_TYPE.LSM_TREE, true, "id");
            }
            if (!schema.existsType("Member")) {
                var type = schema.createEdgeType("Member");
                type.createProperty("position", Type.INTEGER);
            }
            if (!schema.existsType("InstanceOf")) {
                schema.createEdgeType("InstanceOf");
            }
        } catch (RuntimeException e) {
            db.close();
            throw e;
        }
    }

    public synchronized Entry register(byte[] material, String kind, String label) throws IOException {
        Identity id = Identity.hash(material);
        if (!Files.exists(path(id))) {
            Path temp = Files.createTempFile(objects, "incoming-", ".tmp");
            try {
                Files.write(temp, material);
                install(temp, id);
            } finally {
                Files.deleteIfExists(temp);
            }
        }
        return remember(id, kind, label, material.length, null);
    }

    /** Register only immutable instance identity/provenance, never its live outputs. */
    public synchronized Entry registerInstance(byte[] seed, Identity definition, String label)
            throws IOException {
        if (find(definition) == null) throw new IllegalArgumentException("Unknown definition");
        Entry instance = register(seed, "instance", label);
        db.begin();
        try {
            Vertex vertex = find(instance.id());
            Identity existing = instanceDefinition(instance.id());
            if (existing == null) {
                vertex.newEdge("InstanceOf", find(definition));
            } else if (!existing.equals(definition)) {
                throw new IllegalArgumentException("Instance identity belongs to a different definition");
            }
            db.commit();
            return instance;
        } catch (RuntimeException error) {
            db.rollback();
            throw error;
        }
    }

    public synchronized Identity instanceDefinition(Identity instance) {
        Vertex vertex = find(instance);
        if (vertex == null) throw new IllegalArgumentException("Unknown instance");
        for (var edge : vertex.getEdges(Vertex.DIRECTION.OUT, "InstanceOf")) {
            return Identity.fromHex(edge.getIn().asVertex().getString("id"));
        }
        return null;
    }

    /** Snapshot and hash the same bytes; no file-size-dependent heap allocation. */
    public Entry registerFile(Path source) throws IOException {
        Path temp = Files.createTempFile(objects, "incoming-", ".tmp");
        try {
            Files.copy(source, temp, StandardCopyOption.REPLACE_EXISTING);
            Identity id;
            try (var input = Files.newInputStream(temp)) { id = Identity.hash(input); }
            long size = Files.size(temp);
            synchronized (this) {
                if (closed) throw new IOException("Identity graph is closed");
                install(temp, id);
                return remember(id, "file", source.getFileName().toString(), size, null);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private Path path(Identity id) { return objects.resolve(id.hex()); }

    private void install(Path temp, Identity id) throws IOException {
        if (!Files.exists(path(id))) Files.move(temp, path(id));
    }

    public synchronized Entry combine(Collection<Identity> members) throws IOException {
        var sorted = members.stream().sorted().toList();
        if (sorted.isEmpty()) throw new IllegalArgumentException("Select at least one identity");
        for (Identity member : sorted) {
            if (find(member) == null) throw new IllegalArgumentException("Unknown member " + member);
        }
        byte[] payload = Identity.compositeMaterial(sorted);
        Identity id = Identity.hash(payload);
        if (!Files.exists(path(id))) {
            Path temp = Files.createTempFile(objects, "incoming-", ".tmp");
            try {
                Files.write(temp, payload);
                install(temp, id);
            } finally { Files.deleteIfExists(temp); }
        }
        return remember(id, "composite", sorted.size() + " member(s)", payload.length, sorted);
    }

    private Entry remember(Identity id, String kind, String label, long size, List<Identity> members) {
        db.begin();
        try {
            Vertex existing = find(id);
            if (existing == null) {
                var vertex = db.newVertex("Material");
                vertex.set("id", id.hex());
                vertex.set("kind", kind);
                vertex.set("label", label);
                vertex.set("size", size);
                vertex.set("active", true);
                vertex.set("composed", false);
                vertex.save();
                existing = vertex;
            } else if (!existing.getBoolean("active")) {
                var edit = existing.modify();
                edit.set("active", true);
                edit.save();
                existing = edit;
            }
            if (members != null && !existing.getBoolean("composed")) {
                for (int i = 0; i < members.size(); i++) {
                    existing.newEdge("Member", find(members.get(i)), "position", i);
                }
                var edit = existing.modify();
                edit.set("composed", true);
                edit.save();
                existing = edit;
            }
            Entry result = entry(existing);
            db.commit();
            return result;
        } catch (RuntimeException e) {
            db.rollback();
            throw e;
        }
    }

    private Vertex find(Identity id) {
        try (var results = db.query("sql", "SELECT FROM Material WHERE id = ?", id.hex())) {
            return results.hasNext() ? results.next().getVertex().orElseThrow() : null;
        }
    }

    private static Entry entry(Vertex vertex) {
        return new Entry(Identity.fromHex(vertex.getString("id")), vertex.getString("kind"),
                vertex.getString("label"), vertex.getLong("size"), vertex.getBoolean("active"));
    }

    public synchronized List<Entry> entries() {
        var entries = new ArrayList<Entry>();
        try (var results = db.query("sql", "SELECT FROM Material")) {
            while (results.hasNext()) entries.add(entry(results.next().getVertex().orElseThrow()));
        }
        entries.sort(java.util.Comparator.comparing(Entry::id));
        return List.copyOf(entries);
    }

    public synchronized List<Identity> members(Identity id) {
        Vertex vertex = find(id);
        if (vertex == null) throw new IllegalArgumentException("Unknown identity");
        var edges = new ArrayList<com.arcadedb.graph.Edge>();
        vertex.getEdges(Vertex.DIRECTION.OUT, "Member").forEach(edges::add);
        edges.sort(java.util.Comparator.comparingInt(edge -> edge.getInteger("position")));
        return edges.stream().map(edge -> Identity.fromHex(edge.getIn().asVertex().getString("id"))).toList();
    }

    public synchronized void setActive(Collection<Identity> ids, boolean active) {
        db.begin();
        try {
            for (Identity id : ids) {
                Vertex found = find(id);
                if (found == null) throw new IllegalArgumentException("Unknown identity " + id);
                var edit = found.modify();
                edit.set("active", active);
                edit.save();
            }
            db.commit();
        } catch (RuntimeException e) {
            db.rollback();
            throw e;
        }
    }

    public synchronized Path materialPath(Identity id) {
        if (find(id) == null) throw new IllegalArgumentException("Unknown identity");
        return path(id);
    }

    @Override public synchronized void close() {
        if (!closed) {
            closed = true;
            db.close();
        }
    }
}
