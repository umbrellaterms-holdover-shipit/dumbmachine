
package dumbmachine.ui;

import com.arcadedb.database.RID;
import dumbmachine.core.DumbMachine;
import dumbmachine.core.ExpansionWorker;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

public class DashboardApp extends Application {

    private DumbMachine machine;
    private ExpansionWorker worker;
    private Timeline timer;
    private static final double SMOOTHING = 0.25;

    private double smoothValid = Double.NaN;
    private double smoothInvalid = Double.NaN;

    private final Set<RID> known = new HashSet<>();

    private final AtomicLong valid = new AtomicLong();
    private final AtomicLong invalid = new AtomicLong();

    private final Label validLabel = new Label();
    private final Label invalidLabel = new Label();
    private final Label status = new Label();

    private final Button toggle = new Button("Start");

    private final XYChart.Series<Number, Number> validSeries =
            new XYChart.Series<>();

    private final XYChart.Series<Number, Number> invalidSeries =
            new XYChart.Series<>();

    private final XYChart.Series<Number, Number> noveltySeries =
            new XYChart.Series<>();

    private record Sample(
            double time,
            long population,
            long candidates
    ) {}

    private final Deque<Sample> noveltyWindow = new ArrayDeque<>();

    private volatile String workerStatus = "Ready";

    private long started;
    private long lastApplications;
    private long lastCandidates;
    private long lastPopulation;
    private double lastElapsed;

    @Override
    public void start(Stage stage) throws Exception {
        machine = new DumbMachine();

        var graph = machine.getGraph();

        for (RID id : graph.getRulesets()) {
            count(id, machine.validate(id));
        }

        worker = new ExpansionWorker(
                machine,
                discovery -> count(
                        discovery.resultingRuleset(),
                        discovery.valid()
                ),
                message -> workerStatus = message
        );

        updateCounters();

        var counters = createCounters();
        var noveltyChart = createNoveltyChart();
        var populationChart = createChart();

        VBox left = new VBox(10, counters, noveltyChart);

        left.setFillWidth(true);
        left.setMaxWidth(Region.USE_PREF_SIZE);

        noveltyChart.setPrefWidth(0);
        noveltyChart.setMinWidth(0);
        noveltyChart.setMaxWidth(Double.MAX_VALUE);

        VBox.setVgrow(noveltyChart, Priority.ALWAYS);

        BorderPane root = new BorderPane();

        root.setPadding(new Insets(20));
        root.setLeft(left);
        root.setCenter(populationChart);
        root.setBottom(createControls());

        BorderPane.setMargin(
                populationChart, new Insets(0, 0, 0, 15)
        );

        stage.setTitle("DumbMachine V5 - Dashboard");
        stage.setScene(new Scene(root, 1400, 700));
        stage.show();

        started = System.nanoTime();
        lastPopulation = valid.get() + invalid.get();

        update();

        timer = new Timeline(
                new KeyFrame(Duration.seconds(0.1), e -> update())
        );

        timer.setCycleCount(Timeline.INDEFINITE);
        timer.play();
    }

    private void count(RID id, boolean isValid) {
        if (!known.add(id)) return;

        if (isValid) {
            valid.incrementAndGet();
        } else {
            invalid.incrementAndGet();
        }
    }

    private HBox createCounters() {
        validLabel.setStyle(
                "-fx-font-size: 36px; -fx-text-fill: #16a34a;"
        );

        invalidLabel.setStyle(
                "-fx-font-size: 36px; -fx-text-fill: #dc2626;"
        );

        HBox counters = new HBox(25, validLabel, invalidLabel);

        counters.setAlignment(Pos.CENTER);
        counters.setPadding(new Insets(20));
        counters.setMinWidth(380);

        return counters;
    }

    private LineChart<Number, Number> createChart() {
        NumberAxis time = new NumberAxis();
        NumberAxis population = new NumberAxis();

        time.setLabel("Elapsed time (seconds)");
        population.setLabel("Rulesets");

        LineChart<Number, Number> chart =
                new LineChart<>(time, population);

        chart.setAnimated(true);
        time.setAnimated(true);
        chart.setCreateSymbols(false);
        chart.setLegendVisible(false);

        validSeries.setName("Valid");
        invalidSeries.setName("Invalid");

        chart.getData().add(validSeries);
        chart.getData().add(invalidSeries);

        validSeries.getNode().setStyle(
                "-fx-stroke: #16a34a; -fx-stroke-width: 2px;"
        );

        invalidSeries.getNode().setStyle(
                "-fx-stroke: #dc2626; -fx-stroke-width: 2px;"
        );

        return chart;
    }

    private LineChart<Number, Number> createNoveltyChart() {
        NumberAxis time = new NumberAxis();
        NumberAxis percentage = new NumberAxis(0, 100, 25);

        time.setLabel("Elapsed time (seconds)");
        percentage.setLabel("Novelty %");

        LineChart<Number, Number> chart =
                new LineChart<>(time, percentage);

        chart.setAnimated(true);
        time.setAnimated(true);
        chart.setCreateSymbols(false);
        chart.setLegendVisible(false);

        noveltySeries.setName("Novelty");
        chart.getData().add(noveltySeries);

        noveltySeries.getNode().setStyle(
                "-fx-stroke: #3b82f6; -fx-stroke-width: 2px;"
        );

        return chart;
    }

    private HBox createControls() {
        toggle.setOnAction(e -> {
            if (worker.isRunning()) {
                worker.pause();
            } else {
                worker.start();
            }
        });

        HBox controls = new HBox(20, toggle, status);

        controls.setAlignment(Pos.CENTER_LEFT);
        controls.setPadding(new Insets(15, 0, 0, 0));

        return controls;
    }

    private void updateCounters() {
        validLabel.setText(
                "Valid: " + String.format("%,d", valid.get())
        );

        invalidLabel.setText(
                "Invalid: " + String.format("%,d", invalid.get())
        );
    }

    private void updateNovelty(
            double elapsed,
            long population,
            long candidates
    ) {
        Sample current = new Sample(
                elapsed, population, candidates
        );

        noveltyWindow.addLast(current);

        while (noveltyWindow.size() > 1
                && elapsed - noveltyWindow.peekFirst().time() > 30) {
            noveltyWindow.removeFirst();
        }

        Sample oldest = noveltyWindow.peekFirst();

        long newRulesets = population - oldest.population();
        long generated = candidates - oldest.candidates();

        if (generated > 0) {
            double novelty = 100.0 * newRulesets / generated;

            novelty = Math.max(0, Math.min(100, novelty));

            noveltySeries.getData().add(
                    new XYChart.Data<>(elapsed, novelty)
            );
        }

        trimSeries(noveltySeries, elapsed);
    }

    private void trimSeries(
            XYChart.Series<Number, Number> series,
            double elapsed
    ) {
        var data = series.getData();

        while (!data.isEmpty()
                && data.get(0).getXValue().doubleValue()
                < elapsed - 3600) {
            data.remove(0);
        }
    }

    private void update() {
        long a = worker.getApplications();
        long c = worker.getCandidates();

        long v = valid.get();
        long i = invalid.get();
        long population = v + i;

        updateCounters();

        double elapsed =
                (System.nanoTime() - started) / 1_000_000_000.0;

        smoothValid = smooth(smoothValid, v);
        smoothInvalid = smooth(smoothInvalid, i);

        validSeries.getData().add(
                new XYChart.Data<>(elapsed, smoothValid)
        );

        invalidSeries.getData().add(
                new XYChart.Data<>(elapsed, smoothInvalid)
        );

        trimSeries(validSeries, elapsed);
        trimSeries(invalidSeries, elapsed);

        updateNovelty(elapsed, population, c);

        double interval = Math.max(0.001, elapsed - lastElapsed);

        status.setText(String.format(
                "Applications/s: %.1f"
                        + " | Candidates/s: %.1f"
                        + " | New rulesets/s: %.1f"
                        + " | %s",
                (a - lastApplications) / interval,
                (c - lastCandidates) / interval,
                (population - lastPopulation) / interval,
                workerStatus
        ));

        lastApplications = a;
        lastCandidates = c;
        lastPopulation = population;
        lastElapsed = elapsed;

        toggle.setText(
                worker.isRunning() ? "Pause" : "Start"
        );
    }

    @Override
    public void stop() throws Exception {
        if (timer != null) timer.stop();

        if (worker != null) {
            worker.pause();
            worker.awaitStopped();
        }

        if (machine != null) machine.close();
    }

    private double smooth(double previous, double current) {
        if (Double.isNaN(previous)) return current;

        return previous + SMOOTHING * (current - previous);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
