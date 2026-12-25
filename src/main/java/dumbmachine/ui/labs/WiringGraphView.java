package dumbmachine.ui.labs;

import dumbmachine.core.Identity;
import javafx.geometry.Point2D;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;

import java.util.*;
import java.util.function.Consumer;

/** A viewport, not a scene graph of thousands of controls. Rewires only redraw edges. */
final class WiringGraphView extends Region {
    enum EdgeKind { DIRECT, SELECTED_SOURCE, SELECTOR }
    record Node(Identity id, String name, String kind, String output,
                String status, boolean constant, boolean identity, boolean published) {}
    record Edge(Identity from, Identity to, String port, int index, int count, EdgeKind kind) {}
    record Graph(List<Node> nodes, List<Edge> edges) {
        static final Graph EMPTY = new Graph(List.of(), List.of());
    }

    private static final double W = 174, H = 65, X_GAP = 47, Y_GAP = 38;
    private static final Color DIRECT = Color.web("#8392a5");
    private static final Color SELECTED = Color.web("#088775");
    private static final Color SELECTOR = Color.web("#a36d23");
    private final Canvas canvas = new Canvas();
    private final Map<Identity, Point2D> positions = new LinkedHashMap<>();
    private final Consumer<Identity> onSelect;
    private Graph graph = Graph.EMPTY;
    private Identity selected;
    private boolean focusOnly;
    private double zoom = 1, panX = 22, panY = 22;
    private boolean fitPending = true;
    private int nextPosition;
    private int columns = 5;
    private Identity dragged;
    private Point2D press;
    private Point2D previous;

    WiringGraphView(Consumer<Identity> onSelect) {
        this.onSelect = Objects.requireNonNull(onSelect);
        setMinHeight(150);
        setPrefHeight(320);
        setMinWidth(0);
        getChildren().add(canvas);

        canvas.setOnMousePressed(event -> {
            if (event.getButton() != MouseButton.PRIMARY && event.getButton() != MouseButton.MIDDLE) return;
            press = previous = new Point2D(event.getX(), event.getY());
            dragged = event.getButton() == MouseButton.PRIMARY ? hit(press) : null;
            if (dragged != null) {
                selected = dragged;
                this.onSelect.accept(dragged);
            }
            draw();
            event.consume();
        });
        canvas.setOnMouseDragged(event -> {
            if (previous == null) return;
            Point2D now = new Point2D(event.getX(), event.getY());
            Point2D delta = now.subtract(previous);
            if (dragged != null) {
                Point2D p = positions.get(dragged);
                if (p != null) positions.put(dragged, p.add(delta.multiply(1 / zoom)));
            } else {
                panX += delta.getX();
                panY += delta.getY();
            }
            previous = now;
            draw();
            event.consume();
        });
        canvas.setOnMouseReleased(event -> {
            if (dragged == null && press != null && press.distance(event.getX(), event.getY()) < 4
                    && event.getButton() == MouseButton.PRIMARY) {
                selected = null;
                this.onSelect.accept(null);
            }
            dragged = null;
            press = previous = null;
            draw();
            event.consume();
        });
        canvas.setOnScroll(event -> {
            if (event.getDeltaY() != 0) {
                double factor = Math.exp(Math.max(-2, Math.min(2, event.getDeltaY() / 500.0)));
                zoomAt(factor, event.getX(), event.getY());
                event.consume();
            }
        });
    }

    /** This receives an immutable, background-sampled view; no model reads here. */
    void setGraph(Graph next) {
        graph = next;
        Set<Identity> membership = new HashSet<>();
        for (Node node : next.nodes()) membership.add(node.id());
        positions.keySet().retainAll(membership);
        if (positions.isEmpty()) {
            nextPosition = 0;
            columns = initialColumns(next.nodes().size());
            fitPending = true;
        }
        for (Node node : next.nodes()) {
            if (!positions.containsKey(node.id())) {
                int i = nextPosition++;
                positions.put(node.id(), new Point2D((i % columns) * (W + X_GAP),
                        (i / columns) * (H + Y_GAP)));
            }
        }
        if (selected != null && !membership.contains(selected)) selected = null;
        if (fitPending) fit();
        else draw();
    }

    void select(Identity id) {
        if (!Objects.equals(selected, id)) {
            selected = id;
            draw();
        }
    }

    void setFocusOnly(boolean value) {
        focusOnly = value;
        draw();
    }

    void resetLayout() {
        positions.clear();
        nextPosition = 0;
        setGraph(graph);
    }

    void fit() {
        if (canvas.getWidth() < 40 || canvas.getHeight() < 40) {
            fitPending = true;
            return;
        }
        fitPending = false;
        if (positions.isEmpty()) {
            zoom = 1;
            panX = panY = 22;
        } else {
            double minX = Double.POSITIVE_INFINITY, minY = Double.POSITIVE_INFINITY;
            double maxX = Double.NEGATIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY;
            for (var p : positions.values()) {
                minX = Math.min(minX, p.getX()); minY = Math.min(minY, p.getY());
                maxX = Math.max(maxX, p.getX() + W); maxY = Math.max(maxY, p.getY() + H);
            }
            zoom = Math.max(0.015, Math.min(1.1, Math.min(
                    (canvas.getWidth() - 42) / (maxX - minX),
                    (canvas.getHeight() - 42) / (maxY - minY))));
            panX = (canvas.getWidth() - (maxX - minX) * zoom) / 2 - minX * zoom;
            panY = (canvas.getHeight() - (maxY - minY) * zoom) / 2 - minY * zoom;
        }
        draw();
    }

    void zoom(double factor) {
        zoomAt(factor, canvas.getWidth() / 2, canvas.getHeight() / 2);
    }

    private void zoomAt(double factor, double x, double y) {
        double old = zoom;
        zoom = Math.max(0.015, Math.min(4, zoom * factor));
        panX = x - (x - panX) * zoom / old;
        panY = y - (y - panY) * zoom / old;
        fitPending = false;
        draw();
    }

    @Override protected void layoutChildren() {
        double width = getWidth(), height = getHeight();
        if (canvas.getWidth() != width || canvas.getHeight() != height) {
            canvas.setWidth(Math.max(0, width));
            canvas.setHeight(Math.max(0, height));
            if (fitPending) fit();
            else draw();
        }
    }

    private static int initialColumns(int n) {
        return Math.max(1, Math.min(12, (int) Math.ceil(Math.sqrt(n * 1.25))));
    }

    private Identity hit(Point2D screen) {
        double x = (screen.getX() - panX) / zoom;
        double y = (screen.getY() - panY) / zoom;
        // Last-drawn (topmost) node wins when dragged cards overlap.
        Identity result = null;
        for (var entry : positions.entrySet()) {
            var p = entry.getValue();
            if (x >= p.getX() && x <= p.getX() + W && y >= p.getY() && y <= p.getY() + H) {
                result = entry.getKey();
            }
        }
        return result;
    }

    private boolean visible(double x1, double y1, double x2, double y2) {
        return Math.max(x1, x2) * zoom + panX >= -40
                && Math.min(x1, x2) * zoom + panX <= canvas.getWidth() + 40
                && Math.max(y1, y2) * zoom + panY >= -40
                && Math.min(y1, y2) * zoom + panY <= canvas.getHeight() + 40;
    }

    private void draw() {
        if (canvas.getWidth() <= 0 || canvas.getHeight() <= 0) return;
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.setTransform(1, 0, 0, 1, 0, 0);
        g.setFill(Color.web("#f4f7fa"));
        g.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());
        if (graph.nodes().isEmpty()) {
            g.setFill(Color.web("#64748b"));
            g.setFont(Font.font(14));
            g.fillText("Load the subtraction experiment or create a computation.", 18, 32,
                    Math.max(1, canvas.getWidth() - 36));
            return;
        }
        g.setTransform(zoom, 0, 0, zoom, panX, panY);
        // At a very dense overview, show incident edges only. The population
        // and computation are not filtered. Zooming in restores ordinary edges.
        boolean dense = zoom < 0.16 || graph.edges().size() > 5000;
        for (Edge edge : graph.edges()) {
            boolean incident = Objects.equals(edge.from(), selected) || Objects.equals(edge.to(), selected);
            if ((focusOnly || dense) && !incident) continue;
            drawEdge(g, edge, incident);
        }
        for (Node node : graph.nodes()) drawNode(g, node);
        g.setTransform(1, 0, 0, 1, 0, 0);
        if (dense) {
            g.setFill(Color.web("#475569"));
            g.setFont(Font.font(11));
            g.fillText("Dense overview: showing selected node's edges. Zoom in to inspect.", 10, 15);
        }
    }

    private void drawEdge(GraphicsContext g, Edge edge, boolean incident) {
        Point2D a = positions.get(edge.from()), b = positions.get(edge.to());
        if (a == null || b == null) return;
        double ay = a.getY() + H / 2;
        double by = b.getY() + 9 + (H - 18) * (edge.index() + 1.0) / (edge.count() + 1.0);
        if (edge.kind() == EdgeKind.SELECTOR) by -= 3;
        if (!visible(a.getX() - W, ay - H, b.getX() + W, by + H)) return;
        Color color = switch (edge.kind()) {
            case DIRECT -> DIRECT;
            case SELECTED_SOURCE -> SELECTED;
            case SELECTOR -> SELECTOR;
        };
        g.setStroke(color);
        g.setFill(color);
        g.setGlobalAlpha(incident ? 0.98 : 0.62);
        g.setLineWidth((incident ? 2.0 : 1.15) / Math.max(zoom, 0.25));
        if (edge.kind() == EdgeKind.SELECTOR) g.setLineDashes(5, 5);
        else g.setLineDashes();

        if (edge.from().equals(edge.to())) {
            double x = a.getX() + W;
            g.beginPath();
            g.moveTo(x, ay);
            g.bezierCurveTo(x + 48, ay - 36, x + 48, by + 40, x, by);
            g.stroke();
            arrow(g, x, by, -1, 0);
        } else {
            boolean forward = a.getX() <= b.getX();
            double ax = forward ? a.getX() + W : a.getX();
            double bx = forward ? b.getX() : b.getX() + W;
            double bend = Math.max(24, Math.abs(bx - ax) / 2);
            double direction = forward ? 1 : -1;
            // Same-column nodes still have a visible arc.
            if (Math.abs(a.getX() - b.getX()) < W / 2) {
                ax = a.getX() + W;
                bx = b.getX() + W;
                g.beginPath();
                g.moveTo(ax, ay);
                g.bezierCurveTo(ax + 45, ay, bx + 45, by, bx, by);
                g.stroke();
                arrow(g, bx, by, -1, 0);
            } else {
                g.beginPath();
                g.moveTo(ax, ay);
                g.bezierCurveTo(ax + bend * direction, ay, bx - bend * direction, by, bx, by);
                g.stroke();
                arrow(g, bx, by, direction, 0);
            }
            if (incident && zoom >= 0.62 && edge.kind() != EdgeKind.SELECTOR) {
                g.setFont(Font.font(10));
                String label = edge.port();
                double x = forward ? bx - Math.min(105, label.length() * 5.5 + 10) : bx + 9;
                g.fillText(label, x, by - 4, 100);
            }
        }
        g.setLineDashes();
        g.setGlobalAlpha(1);
    }

    private void arrow(GraphicsContext g, double x, double y, double dx, double dy) {
        double size = 6 / Math.max(zoom, 0.4);
        double bx = x - dx * size, by = y - dy * size;
        g.fillPolygon(new double[]{x, bx - dy * size * .65, bx + dy * size * .65},
                new double[]{y, by + dx * size * .65, by - dx * size * .65}, 3);
    }

    private void drawNode(GraphicsContext g, Node node) {
        Point2D p = positions.get(node.id());
        if (p == null || !visible(p.getX(), p.getY(), p.getX() + W, p.getY() + H)) return;
        double x = p.getX(), y = p.getY();
        boolean active = Objects.equals(node.id(), selected);
        boolean saturated = node.output().equals("SATURATION");
        Color accent = saturated ? Color.web("#b45309") : node.constant() ? Color.web("#64748b")
                : node.identity() ? Color.web("#6657ab") : Color.web("#177c83");
        g.setFill(saturated ? Color.web("#fff7ed") : Color.WHITE);
        g.fillRoundRect(x, y, W, H, 9, 9);
        g.setStroke(active ? Color.web("#2563eb") : accent);
        g.setLineWidth((active ? 2.7 : 1.1) / Math.max(zoom, .35));
        g.strokeRoundRect(x, y, W, H, 9, 9);
        g.setFill(accent);
        g.fillRoundRect(x + 4, y + 5, 4, H - 10, 4, 4);
        if (zoom < .22) return;

        g.setFill(Color.web("#172033"));
        g.setFont(Font.font("System", javafx.scene.text.FontWeight.BOLD, 13));
        g.fillText(shorten(node.name(), 25), x + 13, y + 17, W - 26);
        g.setFont(Font.font(10.5));
        g.setFill(Color.web("#607086"));
        g.fillText(node.kind(), x + 13, y + 30, W - 24);
        g.setFill(saturated ? accent : node.published() ? Color.web("#15364b") : Color.web("#a46720"));
        g.setFont(Font.font(12));
        g.fillText(shorten(node.output(), 24), x + 13, y + 46, W - 24);
        g.setFill(Color.web("#64748b"));
        g.setFont(Font.font(9.5));
        g.fillText(shorten(node.status(), 27), x + 13, y + 59, W - 24);
    }

    private static String shorten(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }
}
