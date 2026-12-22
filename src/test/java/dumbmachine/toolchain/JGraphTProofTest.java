package dumbmachine.toolchain;

import org.jgrapht.Graph;
import org.jgrapht.alg.connectivity.KosarajuStrongConnectivityInspector;
import org.jgrapht.alg.shortestpath.DijkstraShortestPath;
import org.jgrapht.graph.DefaultDirectedGraph;
import org.jgrapht.graph.DefaultEdge;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/** Milestone 0 toolchain proof: JGraphT computes reachability and strongly connected components
 *  over a directed production-dependency style projection, including a cycle. */
class JGraphTProofTest {
    @Test
    void reachabilityAndStronglyConnectedComponents() {
        // Colors 1..6; edges are production input->output dependencies. 2<->3 form a cycle.
        Graph<Long, DefaultEdge> dependencies = new DefaultDirectedGraph<>(DefaultEdge.class);
        for (long color = 1; color <= 6; color++) dependencies.addVertex(color);
        int[][] edges = {{1, 2}, {2, 3}, {3, 2}, {3, 4}, {5, 4}};
        for (int[] e : edges) dependencies.addEdge((long) e[0], (long) e[1]);

        // Reachability (bounded projection, path existence only).
        assertNotNull(DijkstraShortestPath.findPathBetween(dependencies, 1L, 4L), "1 reaches 4 through the cycle");
        assertNotNull(DijkstraShortestPath.findPathBetween(dependencies, 2L, 3L));
        assertNull(DijkstraShortestPath.findPathBetween(dependencies, 4L, 1L), "dependency edges do not flow backwards");
        assertNull(DijkstraShortestPath.findPathBetween(dependencies, 5L, 6L), "unreachable pair");

        // SCC detection exposes the 2<->3 cycle as one component.
        var components = new KosarajuStrongConnectivityInspector<>(dependencies).stronglyConnectedSets();
        var asSets = components.stream().map(s -> s.stream().map(Long::valueOf).collect(Collectors.toSet()))
            .collect(Collectors.toSet());
        assertEquals(5, components.size(), "one cyclic component plus four singletons");
        Set<Long> cyclic = asSets.stream().filter(s -> s.size() > 1).findFirst().orElseThrow();
        assertEquals(Set.of(2L, 3L), cyclic, "the cycle is exactly one SCC");
        assertFalse(new KosarajuStrongConnectivityInspector<>(dependencies).isStronglyConnected());
    }
}
