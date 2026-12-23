
package dumbmachine.ui;

import org.eclipse.elk.core.RecursiveGraphLayoutEngine;
import org.eclipse.elk.core.options.CoreOptions;
import org.eclipse.elk.core.options.Direction;
import org.eclipse.elk.core.options.EdgeRouting;
import org.eclipse.elk.core.util.BasicProgressMonitor;
import org.eclipse.elk.graph.ElkNode;
import org.eclipse.elk.graph.ElkEdge;
import org.eclipse.elk.graph.util.ElkGraphUtil;

import java.util.*;

public class GraphLayout {

    public record Layout(
            List<NodeGraph.Node> nodes,
            List<NodeGraph.Edge> edges
    ) {}

    public Layout calculate(
            Collection<NodeGraph.Node> nodes,
            Collection<NodeGraph.Edge> edges
    ) {
        ElkNode root = ElkGraphUtil.createGraph();

        root.setProperty(
                CoreOptions.ALGORITHM,
                "org.eclipse.elk.layered"
        );

        root.setProperty(CoreOptions.DIRECTION, Direction.RIGHT);
        root.setProperty(CoreOptions.EDGE_ROUTING, EdgeRouting.ORTHOGONAL);
        root.setProperty(CoreOptions.SPACING_NODE_NODE, 40.0);

        Map<String, ElkNode> elkNodes = new HashMap<>();

        for (var node : nodes) {
            ElkNode elkNode = ElkGraphUtil.createNode(root);

            elkNode.setIdentifier(node.id());
            elkNode.setWidth(NodeGraph.NODE_WIDTH);
            elkNode.setHeight(NodeGraph.NODE_HEIGHT);

            elkNodes.put(node.id(), elkNode);
        }

        Map<ElkEdge, NodeGraph.Edge> elkEdges =
                new LinkedHashMap<>();

        for (var edge : edges) {
            ElkNode from = elkNodes.get(edge.from());
            ElkNode to = elkNodes.get(edge.to());

            if (from == null || to == null) continue;

            ElkEdge elkEdge =
                    ElkGraphUtil.createSimpleEdge(from, to);

            elkEdges.put(elkEdge, edge);
        }

        new RecursiveGraphLayoutEngine().layout(
                root,
                new BasicProgressMonitor()
        );

        List<NodeGraph.Node> positionedNodes = new ArrayList<>();

        for (var node : nodes) {
            ElkNode elkNode = elkNodes.get(node.id());

            positionedNodes.add(new NodeGraph.Node(
                    node.id(),
                    node.title(),
                    node.subtitle(),
                    elkNode.getX(),
                    elkNode.getY(),
                    node.color()
            ));
        }

        List<NodeGraph.Edge> routedEdges = new ArrayList<>();

        for (var entry : elkEdges.entrySet()) {
            ElkEdge elkEdge = entry.getKey();
            NodeGraph.Edge edge = entry.getValue();

            List<NodeGraph.Point> route = new ArrayList<>();

            for (var section : elkEdge.getSections()) {
                route.add(new NodeGraph.Point(
                        section.getStartX(),
                        section.getStartY()
                ));

                for (var bend : section.getBendPoints()) {
                    route.add(new NodeGraph.Point(
                            bend.getX(),
                            bend.getY()
                    ));
                }

                route.add(new NodeGraph.Point(
                        section.getEndX(),
                        section.getEndY()
                ));
            }

            routedEdges.add(new NodeGraph.Edge(
                    edge.id(),
                    edge.from(),
                    edge.to(),
                    edge.transformingRuleset(),
                    route
            ));
        }

        return new Layout(positionedNodes, routedEdges);
    }
}
