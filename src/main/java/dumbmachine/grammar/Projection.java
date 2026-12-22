package dumbmachine.grammar;

import org.jgrapht.Graphs;
import org.jgrapht.alg.connectivity.KosarajuStrongConnectivityInspector;
import org.jgrapht.graph.DefaultDirectedGraph;
import org.jgrapht.graph.DefaultEdge;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Bounded in-process projection of the production+color graph with JGraphT. Two edge kinds make
 * dependency cycles first-class: a production PROVIDES its output color ({@code P → C}) and a slot
 * color REQUIRES the production consuming it ({@code C → P}). Reachability answers "which
 * productions can contribute to this goal color" (reverse BFS over relevant dependencies only —
 * never the whole corpus); Kosaraju SCC finds genuinely cyclic rule groups (production+color
 * regions) so the solve loop can bound them explicitly. Path existence never implies a derivation
 * — the solver still has to satisfy every input, preserve order and pass forward CLIPS validation.
 */
public final class Projection {
    /** Production node: "P" + production id. Color node: "C" + color id. */
    private final DefaultDirectedGraph<String, DefaultEdge> graph =
        new DefaultDirectedGraph<>(DefaultEdge.class);

    public Projection(GrammarStore store) {
        for (GrammarStore.ProductionRow row : store.productions()) {
            if (row.status() != GrammarStore.Status.ACCEPTED) continue; // rejected rules never contribute
            String p = "P" + row.prodId();
            graph.addVertex(p);
            graph.addVertex("C" + row.output());
            graph.addEdge(p, "C" + row.output()); // provides
            for (long slotColor : row.rule().slotColors()) {
                String c = "C" + slotColor;
                graph.addVertex(c);
                graph.addEdge(c, p); // requires (repeated slots collapse to one requirement edge)
            }
        }
    }

    /** Productions that can (transitively) contribute to the goal color — reverse BFS. */
    public Set<Long> contributingProductions(long goalColor) {
        var relevant = new LinkedHashSet<Long>();
        Deque<String> frontier = new ArrayDeque<>();
        String goal = "C" + goalColor;
        if (!graph.containsVertex(goal)) return relevant;
        frontier.push(goal);
        var seen = new HashSet<String>();
        seen.add(goal);
        while (!frontier.isEmpty()) {
            String current = frontier.pop();
            for (String predecessor : Graphs.predecessorListOf(graph, current)) {
                if (!predecessor.startsWith("P")) continue;
                long prodId = Long.parseLong(predecessor.substring(1));
                if (relevant.add(prodId))
                    for (String upstream : Graphs.predecessorListOf(graph, predecessor))
                        if (seen.add(upstream)) frontier.push(upstream);
            }
        }
        return relevant;
    }

    /** Strongly connected regions holding at least one production and more than one node: real
     *  grammar cycles (a self-consuming production forms {production, color}, size 2). */
    public List<Set<Long>> cyclicProductionGroups() {
        var out = new ArrayList<Set<Long>>();
        for (Set<String> scc : new KosarajuStrongConnectivityInspector<>(graph).stronglyConnectedSets()) {
            if (scc.size() < 2) continue;
            var productions = new LinkedHashSet<Long>();
            for (String node : scc) {
                if (!node.startsWith("P")) continue;
                productions.add(Long.parseLong(node.substring(1)));
            }
            if (!productions.isEmpty()) out.add(productions);
        }
        return List.copyOf(out);
    }

    public boolean colorKnown(long colorId) {
        return graph.containsVertex("C" + colorId);
    }
}
