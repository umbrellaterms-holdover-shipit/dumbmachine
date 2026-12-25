package dumbmachine.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class IdentityGraphTest {
    @TempDir Path directory;

    @Test void persistedPopulationCompositesAndRawMaterial() throws Exception {
        Identity a, b, combined;
        Path store = directory.resolve("v6");
        Path source = directory.resolve("example.txt");
        Files.writeString(source, "a");
        try (var graph = new IdentityGraph(store)) {
            a = graph.register(Material.text("a"), "text", "a").id();
            b = graph.register(Material.text("b"), "token", "b").id();
            assertEquals(a, graph.registerFile(source).id());
            assertEquals(2, graph.entries().size());
            combined = graph.combine(List.of(b, a, a)).id();
            assertEquals(combined, graph.combine(List.of(a, a, b)).id());
            assertEquals(List.of(a, a, b).stream().sorted().toList(), graph.members(combined));
            assertEquals(3, graph.entries().size());
            graph.setActive(List.of(a), false);
            assertEquals(2, graph.entries().stream().filter(IdentityGraph.Entry::active).count());
            assertArrayEquals(Identity.compositeMaterial(List.of(a, b, a)), Files.readAllBytes(graph.materialPath(combined)));
        }
        Files.writeString(source, "changed");
        try (var graph = new IdentityGraph(store)) {
            assertEquals(List.of(a, a, b).stream().sorted().toList(), graph.members(combined));
            assertEquals(List.of(a, b, combined).stream().sorted().toList(),
                    graph.entries().stream().map(IdentityGraph.Entry::id).toList());
            assertEquals("a", Files.readString(graph.materialPath(a)));
            graph.setActive(List.of(a), true);
            assertEquals(3, graph.entries().stream().filter(IdentityGraph.Entry::active).count());
        }
    }

    @Test void liveIndexChangesAndNewFileIsSnapshotted() throws Exception {
        Path source = directory.resolve("material.bin");
        byte[] original = {12, -42, 91, 0};
        Files.write(source, original);
        try (var graph = new IdentityGraph(directory.resolve("v6"))) {
            var file = graph.registerFile(source).id();
            var another = graph.register(Material.text("another"), "text", "another").id();
            var sorted = List.of(file, another).stream().sorted().toList();
            assertEquals(sorted.get(0), graph.entries().stream()
                    .filter(IdentityGraph.Entry::active).toList().get(0).id());
            graph.setActive(List.of(sorted.get(0)), false);
            assertEquals(sorted.get(1), graph.entries().stream()
                    .filter(IdentityGraph.Entry::active).toList().get(0).id());
            Files.write(source, new byte[]{99});
            assertArrayEquals(original, Files.readAllBytes(graph.materialPath(file)));
            assertEquals(Identity.hash(original), file);
        }
    }

    @Test void rawCompositePayloadMayAlreadyExist() throws Exception {
        try (var graph = new IdentityGraph(directory.resolve("v6"))) {
            var a = graph.register(Material.text("a"), "text", "a").id();
            var b = graph.register(Material.text("b"), "text", "b").id();
            var raw = graph.register(Identity.compositeMaterial(List.of(a, b)), "file", "raw").id();
            assertEquals(raw, graph.combine(List.of(b, a)).id());
            assertEquals(List.of(a, b).stream().sorted().toList(), graph.members(raw));
            assertEquals(3, graph.entries().size());
        }
    }
}
