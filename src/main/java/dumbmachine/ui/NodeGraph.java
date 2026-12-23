
package dumbmachine.ui;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.animation.AnimationTimer;

import java.util.*;
import java.util.function.Consumer;

public class NodeGraph extends Pane {

    public record Node(
            String id,
            String title,
            String subtitle,
            double x,
            double y,
            Color color
    ) {}

    public record Point(double x, double y) {}

    public record Edge(
            String id,
            String from,
            String to,
            String transformingRuleset,
            List<Point> route
    ) {}

    public static final double NODE_WIDTH = 180;
    public static final double NODE_HEIGHT = 76;

    private final Set<String> edgeIds = new HashSet<>();

    private boolean dirty = true;

    private static final double HORIZONTAL_SPACING = 80;
    private static final double VERTICAL_SPACING = 30;

    private final AnimationTimer renderer = new AnimationTimer() {
        @Override
        public void handle(long now) {
            if (dirty) {
                dirty = false;
                draw();
            }
        }
    };

    private final Canvas canvas = new Canvas();

    private final Map<String, Node> nodes =
            new LinkedHashMap<>();

    private final List<Edge> edges = new ArrayList<>();

    private String selected;
    private Consumer<String> onSelect = id -> {};

    private double zoom = 1;
    private double offsetX = 40;
    private double offsetY = 40;

    private double previousX;
    private double previousY;

    private boolean panning;

    private static final Color BACKGROUND =
            Color.web("#171b22");

    private static final Color NODE_BODY =
            Color.web("#252c36");

    private static final Color BORDER =
            Color.web("#475569");

    private static final Color CONNECTION =
            Color.web("#64748b");

    private static final Color SELECTION =
            Color.web("#a78bfa");

    private static final Font TITLE_FONT =
            Font.font("Segoe UI", FontWeight.BOLD, 13);

    private static final Font SUBTITLE_FONT =
            Font.font("Segoe UI", 11);

    public NodeGraph() {
        getChildren().add(canvas);

        canvas.widthProperty().bind(widthProperty());
        canvas.heightProperty().bind(heightProperty());

        widthProperty().addListener(o -> draw());
        heightProperty().addListener(o -> draw());

        configureMouse();
        renderer.start();
    }

    // Graph data

    public void setGraph(
            Collection<Node> newNodes,
            Collection<Edge> newEdges
    ) {
        nodes.clear();
        edges.clear();
        edgeIds.clear();

        for (Node node : newNodes) {
            nodes.put(node.id(), node);
        }

        for (Edge edge : newEdges) {
            if (edgeIds.add(edge.id())) {
                edges.add(edge);
            }
        }

        if (!nodes.containsKey(selected)) {
            selected = null;
        }

        dirty = true;
    }

    public void setOnSelect(Consumer<String> callback) {
        onSelect = callback;
    }

    public String getSelected() {
        return selected;
    }

    public void select(String id) {
        selected = nodes.containsKey(id) ? id : null;
        onSelect.accept(selected);
        dirty = true;
    }

    // Mouse interaction

    private void configureMouse() {

        canvas.setOnMousePressed(event -> {
            previousX = event.getX();
            previousY = event.getY();

            panning =
                    event.getButton() == MouseButton.MIDDLE
                            || event.getButton() == MouseButton.SECONDARY;

            if (event.getButton() == MouseButton.PRIMARY) {
                Node node = findNode(
                        event.getX(),
                        event.getY()
                );

                select(node == null ? null : node.id());
            }
        });

        canvas.setOnMouseDragged(event -> {
            if (!panning) return;

            offsetX += event.getX() - previousX;
            offsetY += event.getY() - previousY;

            previousX = event.getX();
            previousY = event.getY();

            dirty = true;
        });

        canvas.setOnMouseReleased(event -> {
            panning = false;
        });

        canvas.setOnScroll(event -> {
            double oldZoom = zoom;

            zoom = Math.clamp(
                    zoom * Math.exp(event.getDeltaY() * 0.0018),
                    0.005,
                    4.0
            );

            offsetX = event.getX()
                    - (event.getX() - offsetX) * zoom / oldZoom;

            offsetY = event.getY()
                    - (event.getY() - offsetY) * zoom / oldZoom;

            dirty = true;
            event.consume();
        });
    }

    private Node findNode(double screenX, double screenY) {

        double x = (screenX - offsetX) / zoom;
        double y = (screenY - offsetY) / zoom;

        for (Node node : nodes.values()) {
            if (x >= node.x()
                    && x <= node.x() + NODE_WIDTH
                    && y >= node.y()
                    && y <= node.y() + NODE_HEIGHT) {

                return node;
            }
        }

        return null;
    }

    // Viewport

    public void fit() {
        if (nodes.isEmpty()) return;

        double left = Double.POSITIVE_INFINITY;
        double top = Double.POSITIVE_INFINITY;
        double right = Double.NEGATIVE_INFINITY;
        double bottom = Double.NEGATIVE_INFINITY;

        for (Node node : nodes.values()) {
            left = Math.min(left, node.x());
            top = Math.min(top, node.y());

            right = Math.max(
                    right,
                    node.x() + NODE_WIDTH
            );

            bottom = Math.max(
                    bottom,
                    node.y() + NODE_HEIGHT
            );
        }

        double width = right - left;
        double height = bottom - top;

        double availableWidth = canvas.getWidth() - 80;
        double availableHeight = canvas.getHeight() - 80;

        if (availableWidth <= 0 || availableHeight <= 0) {
            return;
        }

        zoom = Math.clamp(
                Math.min(
                        availableWidth / width,
                        availableHeight / height
                ),
                0.005,
                1.5
        );

        offsetX = (canvas.getWidth() - width * zoom) / 2
                - left * zoom;

        offsetY = (canvas.getHeight() - height * zoom) / 2
                - top * zoom;

        dirty = true;
    }

    private boolean visible(
            double left,
            double top,
            double right,
            double bottom
    ) {
        return right * zoom + offsetX >= 0
                && bottom * zoom + offsetY >= 0
                && left * zoom + offsetX <= canvas.getWidth()
                && top * zoom + offsetY <= canvas.getHeight();
    }

    // Rendering

    private void draw() {
        GraphicsContext g = canvas.getGraphicsContext2D();

        g.setTransform(1, 0, 0, 1, 0, 0);

        g.setFill(BACKGROUND);
        g.fillRect(
                0, 0,
                canvas.getWidth(),
                canvas.getHeight()
        );

        drawGrid(g);

        g.setTransform(
                zoom, 0,
                0, zoom,
                offsetX, offsetY
        );

        for (Edge edge : edges) {
            drawEdge(g, edge);
        }

        for (Node node : nodes.values()) {
            drawNode(g, node);
        }
    }

    private void drawGrid(GraphicsContext g) {
        double spacing = 24 * zoom;

        if (spacing < 12) return;

        g.setFill(Color.web("#303844"));

        double startX = ((offsetX % spacing) + spacing) % spacing;
        double startY = ((offsetY % spacing) + spacing) % spacing;

        for (double x = startX; x < canvas.getWidth(); x += spacing) {
            for (double y = startY; y < canvas.getHeight(); y += spacing) {
                g.fillOval(x, y, 1.5, 1.5);
            }
        }
    }

    private void drawNode(GraphicsContext g, Node node) {

        double x = node.x();
        double y = node.y();

        if (!visible(
                x, y,
                x + NODE_WIDTH,
                y + NODE_HEIGHT
        )) return;

        boolean active = node.id().equals(selected);

        g.setFill(NODE_BODY);

        g.fillRoundRect(
                x, y,
                NODE_WIDTH, NODE_HEIGHT,
                10, 10
        );

        g.setFill(node.color());

        g.fillRoundRect(
                x, y,
                NODE_WIDTH, 28,
                10, 10
        );

        g.fillRect(
                x, y + 14,
                NODE_WIDTH, 14
        );

        g.setStroke(active ? SELECTION : BORDER);
        g.setLineWidth((active ? 2 : 1) / zoom);

        g.strokeRoundRect(
                x, y,
                NODE_WIDTH, NODE_HEIGHT,
                10, 10
        );

        if (zoom < 0.28) return;

        g.setFont(TITLE_FONT);
        g.setFill(Color.WHITE);

        g.fillText(
                node.title(),
                x + 10,
                y + 19,
                NODE_WIDTH - 20
        );

        if (zoom < 0.42) return;

        g.setFont(SUBTITLE_FONT);
        g.setFill(Color.web("#b0bac8"));

        g.fillText(
                node.subtitle(),
                x + 10,
                y + 49,
                NODE_WIDTH - 20
        );
    }

    private void drawEdge(GraphicsContext g, Edge edge) {

        Node from = nodes.get(edge.from());
        Node to = nodes.get(edge.to());

        if (from == null || to == null) return;

        boolean active =
                edge.from().equals(selected)
                        || edge.to().equals(selected)
                        || Objects.equals(
                        edge.transformingRuleset(),
                        selected
                );

        Color color = active ? SELECTION : CONNECTION;

        g.setStroke(color);
        g.setFill(color);
        g.setLineWidth((active ? 2 : 1) / zoom);

        List<Point> route = edge.route();

        if (route != null && route.size() >= 2) {

            g.beginPath();
            g.moveTo(route.getFirst().x(), route.getFirst().y());

            for (int i = 1; i < route.size(); i++) {
                Point point = route.get(i);
                g.lineTo(point.x(), point.y());
            }

            g.stroke();

            drawArrow(
                    g,
                    route.get(route.size() - 2),
                    route.getLast()
            );

        } else {

            double sx = from.x() + NODE_WIDTH / 2;
            double sy = from.y() + NODE_HEIGHT;

            double tx = to.x() + NODE_WIDTH / 2;
            double ty = to.y();

            double middle = (sy + ty) / 2;

            g.beginPath();
            g.moveTo(sx, sy);
            g.bezierCurveTo(
                    sx, middle,
                    tx, middle,
                    tx, ty
            );
            g.stroke();

            drawArrow(
                    g,
                    new Point(tx, middle),
                    new Point(tx, ty)
            );
        }
    }

    private void drawArrow(
            GraphicsContext g,
            Point from,
            Point to
    ) {
        if (zoom < 0.28) return;

        double angle = Math.atan2(
                to.y() - from.y(),
                to.x() - from.x()
        );

        double size = 7;

        double[] x = {
                to.x(),
                to.x() - size * Math.cos(angle - 0.5),
                to.x() - size * Math.cos(angle + 0.5)
        };

        double[] y = {
                to.y(),
                to.y() - size * Math.sin(angle - 0.5),
                to.y() - size * Math.sin(angle + 0.5)
        };

        g.fillPolygon(x, y, 3);
    }

    public void addNode(
            String id,
            String title,
            String subtitle,
            String parentId,
            Color color
    ) {
        if (nodes.containsKey(id)) return;

        Node parent = nodes.get(parentId);

        double x = parent == null
                ? 0
                : parent.x() + NODE_WIDTH + HORIZONTAL_SPACING;

        double y = parent == null ? 0 : parent.y();

        while (occupied(x, y)) {
            y += NODE_HEIGHT + VERTICAL_SPACING;
        }

        nodes.put(id, new Node(
                id, title, subtitle, x, y, color
        ));

        dirty = true;
    }

    private boolean occupied(double x, double y) {
        for (Node node : nodes.values()) {
            if (Math.abs(node.x() - x) < NODE_WIDTH
                    && Math.abs(node.y() - y) < NODE_HEIGHT) {
                return true;
            }
        }

        return false;
    }

    public void addEdge(
            String id,
            String from,
            String to,
            String transformingRuleset
    ) {
        if (!nodes.containsKey(from) || !nodes.containsKey(to)) return;
        if (!edgeIds.add(id)) return;

        edges.add(new Edge(
                id, from, to, transformingRuleset, List.of()
        ));

        dirty = true;
    }
}
