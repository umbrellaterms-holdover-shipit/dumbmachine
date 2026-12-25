package dumbmachine.ui.labs;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;

import java.util.ArrayDeque;

/** Bounded chart without NumberAxis auto-ranging or tick-generation on runaway values. */
final class ScalarHistoryView extends Region {
    private record Point(double time, double value) {}
    private final ArrayDeque<Point> points = new ArrayDeque<>();
    private final Canvas canvas = new Canvas();

    ScalarHistoryView() {
        setMinHeight(110);
        setPrefHeight(235);
        getChildren().add(canvas);
    }

    void clear() {
        points.clear();
        draw();
    }

    void append(double seconds, double value, boolean drawNow) {
        if (!Double.isFinite(seconds) || !Double.isFinite(value)) return;
        points.addLast(new Point(seconds, value));
        if (points.size() > 300) points.removeFirst();
        if (drawNow) draw();
    }

    void redraw() { draw(); }

    @Override protected void layoutChildren() {
        if (canvas.getWidth() != getWidth() || canvas.getHeight() != getHeight()) {
            canvas.setWidth(Math.max(0, getWidth()));
            canvas.setHeight(Math.max(0, getHeight()));
            draw();
        }
    }

    private void draw() {
        double w = canvas.getWidth(), h = canvas.getHeight();
        if (w < 80 || h < 45) return;
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.setFill(Color.web("#f4f7fa"));
        g.fillRect(0, 0, w, h);
        g.setFill(Color.web("#475569"));
        g.setFont(Font.font(11));
        if (points.isEmpty()) {
            g.fillText("Waiting for a finite scalar publication.", 12, 20);
            return;
        }
        // Divide before taking a difference. Even ±Double.MAX_VALUE can
        // safely coexist on the same chart without overflow or huge ticks.
        double scale = 0;
        for (Point p : points) scale = Math.max(scale, Math.abs(p.value()));
        if (scale == 0) scale = 1;
        double low = Double.POSITIVE_INFINITY, high = Double.NEGATIVE_INFINITY;
        for (Point p : points) {
            double v = p.value() / scale;
            low = Math.min(low, v); high = Math.max(high, v);
        }
        double span = high - low;
        double first = points.getFirst().time(), duration = Math.max(0.000001, points.getLast().time() - first);
        double left = 90, right = w - 10, top = 12, bottom = h - 20;
        if (right <= left || bottom <= top) return;
        g.setStroke(Color.web("#cbd5e1"));
        g.strokeLine(left, top, left, bottom);
        g.strokeLine(left, bottom, right, bottom);
        g.fillText(String.format("%.4g", high * scale), 4, top + 9, left - 6);
        g.fillText(String.format("%.4g", low * scale), 4, bottom, left - 6);
        g.fillText(String.format("%.1fs", first), left, h - 5);
        g.fillText(String.format("%.1fs", points.getLast().time()), Math.max(left, right - 55), h - 5);
        g.setStroke(Color.web("#088775"));
        g.setLineWidth(1.7);
        g.beginPath();
        boolean start = true;
        for (Point p : points) {
            double x = left + (p.time() - first) / duration * (right - left);
            double y = span == 0 ? (top + bottom) / 2
                    : bottom - (p.value() / scale - low) / span * (bottom - top);
            if (start) { g.moveTo(x, y); start = false; }
            else g.lineTo(x, y);
        }
        g.stroke();
    }
}
