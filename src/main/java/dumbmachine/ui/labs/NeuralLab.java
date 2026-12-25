
package dumbmachine.ui.labs;

import dumbmachine.core.Identity;
import dumbmachine.core.IdentityGraph;
import dumbmachine.core.Material;
import dumbmachine.core.ScalarNetwork;
import dumbmachine.core.NetworkRunner;
import dumbmachine.core.SPSA;
import dumbmachine.core.Saturation;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

public final class NeuralLab extends BorderPane implements AutoCloseable {

    private static final int MAX_CHART_POINTS = 500;

    private final IdentityGraph graph;

    private final ScheduledExecutorService scheduler =
            Executors.newScheduledThreadPool(2, r -> {
                Thread thread = new Thread(r, "neural-lab");
                thread.setDaemon(true);
                return thread;
            });

    private final Object lock = new Object();

    private ScalarNetwork network;
    private NetworkRunner<Double> runner;
    private SPSA trainer;

    private final Map<Identity, Association> associations =
            new LinkedHashMap<>();

    private record Association(
            Identity identity,
            String label,
            double target
    ) {}

    private record Observation(
            String label,
            double target,
            double output,
            double loss
    ) {}

    private final TextField architecture = new TextField("16");
    private final TextField interval = new TextField("10");
    private final TextField learningRate = new TextField("0.0001");
    private final TextField perturbation = new TextField("0.01");
    private final TextField observations = new TextField("10");

    private final TextField stimulus = new TextField("Cat");
    private final TextField target = new TextField("1");
    private final TextField manualLoss = new TextField("0");

    private final CheckBox automatic = new CheckBox("Automatic evaluator");
    private final CheckBox cycle = new CheckBox("Cycle associations");

    private final ComboBox<IdentityGraph.Entry> population =
            new ComboBox<>();

    private final TableView<Observation> results = new TableView<>();

    private final Label status = new Label("Create a network.");
    private final Label networkInfo = new Label();
    private final Label outputInfo = new Label();
    private final Label trainingInfo = new Label();
    private final Label stimulusInfo = new Label();

    private final XYChart.Series<Number, Number> lossSeries =
            new XYChart.Series<>();

    private final Timeline monitor;

    private Identity currentStimulus;
    private String currentLabel = "";

    private boolean automaticEnabled;
    private boolean cycleEnabled;

    private int associationCursor;

    private double latestLoss = Double.NaN;
    private double positiveLoss = Double.NaN;
    private double negativeLoss = Double.NaN;

    private long lastChartIteration = -1;

    private long evaluatedFirings;
    private int observationsPerPerturbation = 10;

    private int accumulatedObservations = 0;

    private double accumulatedLoss = 0.0;

    private void resetObservations() {
        accumulatedObservations = 0;
        accumulatedLoss = 0.0;
    }

    public NeuralLab(IdentityGraph graph) {
        this.graph = graph;

        setPadding(new Insets(12));

        Label title = new Label("Neural laboratory — scalar output");
        title.setStyle(
                "-fx-font-size: 23px; -fx-font-weight: bold;"
        );

        status.setWrapText(true);

        var header = new VBox(
                5,
                title,
                status,
                networkInfo,
                outputInfo,
                trainingInfo,
                stimulusInfo
        );

        header.setPadding(new Insets(0, 0, 12, 0));

        setTop(header);

        var split = new SplitPane(
                buildControls(),
                buildObservations()
        );

        split.setDividerPositions(0.38);

        setCenter(split);

        automatic.selectedProperty().addListener(
                (obs, old, enabled) -> {
                    synchronized (lock) {
                        automaticEnabled = enabled;
                        restartPerturbation();
                    }
                }
        );

        cycle.selectedProperty().addListener(
                (obs, old, enabled) -> {
                    synchronized (lock) {
                        cycleEnabled = enabled;
                    }
                }
        );

        refresh();

        monitor = new Timeline(
                new KeyFrame(
                        Duration.millis(250),
                        event -> updateDisplay()
                )
        );

        monitor.setCycleCount(Timeline.INDEFINITE);
        // The application enables monitoring only for the visible lab.
        // Firing/learning continue when its monitor is paused.

        perform(this::createNetwork);
    }

    private ScrollPane buildControls() {
        architecture.setPromptText("e.g. 16,8");

        stimulus.setPromptText("Arbitrary text");

        population.setMaxWidth(Double.MAX_VALUE);

        population.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(
                    IdentityGraph.Entry entry,
                    boolean empty
            ) {
                super.updateItem(entry, empty);

                setText(empty || entry == null
                        ? null
                        : describe(entry));
            }
        });

        population.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(
                    IdentityGraph.Entry entry,
                    boolean empty
            ) {
                super.updateItem(entry, empty);

                setText(empty || entry == null
                        ? null
                        : describe(entry));
            }
        });

        var controls = new VBox(
                10,

                heading("Network construction"),

                field("Hidden layers", architecture),
                field("Firing interval (ms)", interval),

                buttons(
                        action("Create network", this::createNetwork),
                        action("Randomize weights", this::randomize)
                ),

                buttons(
                        action("Start firing", this::startFiring),
                        action("Stop firing", this::stopFiring),
                        action("Apply interval", this::applyInterval)
                ),

                new Separator(),

                heading("Stimulus"),

                field("Text", stimulus),

                action("Stimulate with text", this::stimulateText),

                new Label("Known material"),

                population,

                buttons(
                        action("Stimulate selected", this::stimulateSelected),
                        action("Refresh materials", this::refresh)
                ),

                new Separator(),

                heading("Learning"),

                field("Learning rate", learningRate),
                field("Perturbation", perturbation),
                field("Observations per perturbation", observations),

                buttons(
                        action("Start learning", this::startLearning),
                        action("Stop learning", this::stopLearning)
                ),

                action("Apply learning settings", this::applyLearningSettings),

                automatic,
                cycle,

                new Separator(),

                heading("Teach an association"),

                field("Desired output", target),

                action(
                        "Teach current stimulus",
                        this::teachCurrent
                ),

                buttons(
                        action("Remove association", this::removeAssociation),
                        action("Clear associations", this::clearAssociations)
                ),

                new Separator(),

                heading("Manual loss"),

                field("Loss", manualLoss),

                action("Submit loss event", this::submitManualLoss),

                new Label(
                        "Lower loss is better. "
                                + "Disable the automatic evaluator "
                                + "to supply manual observations."
                )
        );

        controls.setPadding(new Insets(8));

        var scroll = new ScrollPane(controls);

        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        return scroll;
    }

    private VBox buildObservations() {
        results.getColumns().add(
                column("Material", Observation::label, 150)
        );

        results.getColumns().add(
                column("Target", row -> format(row.target()), 90)
        );

        results.getColumns().add(
                column("Output", row -> format(row.output()), 90)
        );

        results.getColumns().add(
                column("Loss", row -> format(row.loss()), 90)
        );

        results.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        results.setPlaceholder(
                new Label("Teach the network some associations.")
        );

        results.setPrefHeight(250);

        NumberAxis x = new NumberAxis();
        NumberAxis y = new NumberAxis();

        x.setLabel("Learning iteration");
        x.setForceZeroInRange(false);

        y.setLabel("Mean observed loss");
        y.setForceZeroInRange(false);

        var chart = new LineChart<Number, Number>(x, y);
        chart.setTitle("Loss history (extreme values in readout)");

        chart.setAnimated(false);
        chart.setCreateSymbols(false);
        chart.setLegendVisible(false);

        chart.getData().add(lossSeries);

        VBox.setVgrow(chart, Priority.ALWAYS);

        var panel = new VBox(
                10,

                heading("Learned associations"),

                results,

                heading("Learning history"),

                chart,

                action("Clear chart", () -> {
                    lossSeries.getData().clear();
                })
        );

        panel.setPadding(new Insets(8));

        return panel;
    }

    private void createNetwork() {
        int[] hidden = parseArchitecture();

        long millis = Long.parseLong(
                interval.getText().strip()
        );

        double rate = Double.parseDouble(
                learningRate.getText().strip()
        );

        double magnitude = Double.parseDouble(
                perturbation.getText().strip()
        );

        // Construct replacements before discarding the old network.
        var replacement = new ScalarNetwork(hidden);

        var replacementTrainer = new SPSA(
                replacement,
                rate,
                magnitude
        );

        var replacementRunner = new NetworkRunner<>(
                replacement,
                scheduler,
                millis
        );

        stopFiring();

        synchronized (lock) {
            resetObservations();
            if (trainer != null) {
                trainer.stop();
            }

            if (runner != null) {
                runner.close();
            }

            network = replacement;
            trainer = replacementTrainer;
            runner = replacementRunner;

            runner.addOutputListener(output -> onOutput(replacement, output));

            if (currentStimulus != null) {
                network.stimulate(currentStimulus);
            }

            evaluatedFirings = -1;

            latestLoss = Double.NaN;
            positiveLoss = Double.NaN;
            negativeLoss = Double.NaN;

            associationCursor = 0;
        }

        lossSeries.getData().clear();
        lastChartIteration = -1;

        status.setText("Created " + network);

        updateDisplay();
    }

    private int[] parseArchitecture() {
        String text = architecture.getText().strip();

        if (text.isEmpty()) {
            return new int[0];
        }

        return Arrays.stream(text.split(","))
                .map(String::strip)
                .mapToInt(Integer::parseInt)
                .toArray();
    }

    private void startFiring() {
        requireNetwork();

        runner.start();

        status.setText("Independent firing started.");
    }

    private void stopFiring() {
        if (runner != null) {
            runner.stop();
        }
    }

    private void applyInterval() {
        requireNetwork();

        runner.setIntervalMillis(
                Long.parseLong(interval.getText().strip())
        );

        status.setText("Firing interval updated.");
    }

    private void randomize() {
        requireNetwork();

        synchronized (lock) {
            resetObservations();
            boolean learning =
                    trainer.getPhase() != SPSA.Phase.IDLE;

            trainer.stop();

            network.randomize();

            if (learning) {
                trainer.start();
            }

            evaluatedFirings = network.getFirings();
        }

        status.setText("Weights randomized.");
    }

    private void stimulateText() throws Exception {
        String text = stimulus.getText();

        var entry = graph.register(
                Material.text(text),
                "text",
                text
        );

        stimulate(entry.id(), entry.label());

        refresh();
    }

    private void stimulateSelected() {
        var entry = population.getValue();

        if (entry == null) {
            throw new IllegalStateException(
                    "Select known material first."
            );
        }

        stimulate(entry.id(), entry.label());
    }

    private void stimulate(Identity identity, String label) {
        requireNetwork();

        synchronized (lock) {
            currentStimulus = identity;
            currentLabel = label;

            network.stimulate(identity);

            restartPerturbation();

            evaluatedFirings = network.getFirings();
        }

        status.setText("Stimulated with " + label);
    }

    private void startLearning() {
        requireNetwork();

        synchronized (lock) {
            resetObservations();
            trainer.start();

            evaluatedFirings = network.getFirings();
        }

        status.setText("Learning started.");
    }

    private void stopLearning() {
        requireNetwork();

        synchronized (lock) {
            resetObservations();
            trainer.stop();
        }

        status.setText("Learning stopped.");
    }

    private void applyLearningSettings() {
        requireNetwork();

        double rate = Double.parseDouble(
                learningRate.getText().strip()
        );

        double magnitude = Double.parseDouble(
                perturbation.getText().strip()
        );

        if (!Double.isFinite(rate) || rate <= 0
                || !Double.isFinite(magnitude) || magnitude <= 0) {
            throw new IllegalArgumentException(
                    "Learning settings must be positive and finite."
            );
        }

        int count = Integer.parseInt(
                observations.getText().strip()
        );

        if (count <= 0) {
            throw new IllegalArgumentException(
                    "Observation count must be positive."
            );
        }

        synchronized (lock) {
            boolean learning =
                    trainer.getPhase() != SPSA.Phase.IDLE;

            trainer.stop();

            observationsPerPerturbation = count;

            resetObservations();

            trainer.setLearningRate(rate);
            trainer.setPerturbation(magnitude);

            if (learning) {
                trainer.start();
            }

            evaluatedFirings = network.getFirings();
        }

        status.setText("Learning settings updated.");
    }

    private void restartPerturbation() {

        resetObservations();

        if (trainer == null) {
            return;
        }

        if (trainer.getPhase() != SPSA.Phase.IDLE) {
            trainer.stop();
            trainer.start();
        }

        evaluatedFirings = network.getFirings();
    }

    private void teachCurrent() {
        requireNetwork();

        double desired = Double.parseDouble(
                target.getText().strip()
        );

        if (!Double.isFinite(desired)) {
            throw new IllegalArgumentException(
                    "Target must be finite."
            );
        }

        synchronized (lock) {
            if (currentStimulus == null) {
                throw new IllegalStateException(
                        "Stimulate the network first."
                );
            }

            associations.put(
                    currentStimulus,
                    new Association(
                            currentStimulus,
                            currentLabel,
                            desired
                    )
            );

            restartPerturbation();
        }

        status.setText("Association added or updated.");

        updateDisplay();
    }

    private void removeAssociation() {
        synchronized (lock) {
            associations.remove(currentStimulus);

            restartPerturbation();
        }

        updateDisplay();
    }

    private void clearAssociations() {
        synchronized (lock) {
            associations.clear();

            associationCursor = 0;

            restartPerturbation();
        }

        updateDisplay();
    }

    private void submitManualLoss() {
        requireNetwork();

        double loss = Double.parseDouble(
                manualLoss.getText().strip()
        );

        synchronized (lock) {
            if (automaticEnabled) {
                throw new IllegalStateException(
                        "Disable the automatic evaluator first."
                );
            }

            if (trainer.getPhase() == SPSA.Phase.IDLE) {
                throw new IllegalStateException(
                        "Start learning first."
                );
            }

            if (network.getFirings() <= evaluatedFirings) {
                throw new IllegalStateException(
                        "Wait for a new firing before submitting loss."
                );
            }

            recordLoss(loss);

            evaluatedFirings = network.getFirings();
        }

        status.setText("Manual loss accepted.");
    }


    private void onOutput(ScalarNetwork source, double output) {

        synchronized (lock) {

            // A stopped runner may still have a callback in flight.
            if (source != network || !automaticEnabled
                    || trainer.getPhase() == SPSA.Phase.IDLE) {
                return;
            }

            Association association =
                    associations.get(currentStimulus);

            if (association == null) {
                return;
            }

            if (network.getFirings() <= evaluatedFirings) {
                return;
            }

            double difference = Saturation.asDouble(output) - association.target();
            double loss = Saturation.asDouble(difference * difference);
            accumulatedLoss = Saturation.mean(accumulatedLoss, accumulatedObservations, loss);

            accumulatedObservations++;

            evaluatedFirings = network.getFirings();

            // Continue observing the current perturbation
            // until we have collected enough evidence.

            if (accumulatedObservations
                    < observationsPerPerturbation) {
                return;
            }

            double meanLoss = accumulatedLoss;

            boolean completedIteration =
                    trainer.getPhase() == SPSA.Phase.NEGATIVE;

            resetObservations();

            // Only now does SPSA receive a loss event
            // and advance to its next perturbation.

            recordLoss(meanLoss);

            if (completedIteration && cycleEnabled) {
                selectNextAssociation();
            }
        }
    }


    private void recordLoss(double loss) {
        SPSA.Phase phase = trainer.getPhase();

        loss = Saturation.asDouble(loss);
        trainer.observeLoss(loss);

        latestLoss = loss;

        if (phase == SPSA.Phase.POSITIVE) {
            positiveLoss = loss;
        } else if (phase == SPSA.Phase.NEGATIVE) {
            negativeLoss = loss;
        }
    }

    private void selectNextAssociation() {
        if (associations.isEmpty()) {
            return;
        }

        List<Association> available =
                new ArrayList<>(associations.values());

        associationCursor = Math.floorMod(
                associationCursor,
                available.size()
        );

        Association next = available.get(associationCursor);

        associationCursor++;

        currentStimulus = next.identity();
        currentLabel = next.label();

        network.stimulate(currentStimulus);
    }

    private void updateDisplay() {
        if (network == null) {
            return;
        }

        // Read runner state before acquiring the experiment lock.
        boolean running = runner.isRunning();
        double frequency = runner.getFiringsPerSecond();
        Throwable error = runner.getLastError();

        synchronized (lock) {
            networkInfo.setText(
                    Arrays.toString(network.getLayers())
                            + " | " + network.getWeightCount()
                            + " parameters"
            );

            outputInfo.setText(
                    "Output: " + format(network.getOutput() == null ? Double.NaN : network.getOutput())
                            + " | " + format(frequency)
                            + " firings/sec"
                            + " | Total: " + network.getFirings()
                            + " | " + (running ? "Running" : "Stopped")
                            + (network.getLastFailure() == null ? "" : " | " + network.getLastFailure())
            );

            trainingInfo.setText(
                    "Learning: " + trainer.getPhase()
                            + " | Iterations: " + trainer.getIterations()
                            + " | Observations: "
                            + accumulatedObservations
                            + "/" + observationsPerPerturbation
                            + " | Latest loss: " + format(latestLoss)
                            + (trainer.getLastUpdateFailure() == null ? "" : " | Update failed: " + trainer.getLastUpdateFailure())
            );
            stimulusInfo.setText(
                    "Current stimulus: "
                            + (currentStimulus == null
                            ? "None"
                            : currentLabel)
            );

            List<Observation> rows = new ArrayList<>();

            for (Association association : associations.values()) {
                double output = network.evaluate(association.identity());

                double difference =
                        Saturation.asDouble(output) - association.target();

                rows.add(new Observation(
                        association.label(),
                        association.target(),
                        output,
                        Saturation.encodeScalar(difference * difference).doubleValue()
                ));
            }

            results.getItems().setAll(rows);

            long iteration = trainer.getIterations();

            if (iteration > 0
                    && iteration != lastChartIteration
                    && Double.isFinite(positiveLoss)
                    && Double.isFinite(negativeLoss)) {

                double mean =
                        positiveLoss / 2.0 + negativeLoss / 2.0;

                // JavaFX NumberAxis cannot safely auto-range near MAX.
                // The loss readout still reports the exact decoded observation.
                if (Math.abs(mean) < 1e100) {
                    lossSeries.getData().add(new XYChart.Data<>(iteration, mean));
                }

                while (lossSeries.getData().size()
                        > MAX_CHART_POINTS) {
                    lossSeries.getData().remove(0);
                }

                lastChartIteration = iteration;
            }
        }

        if (error != null) {
            status.setText("Runner error: " + error.getMessage());
        }
    }

    public void setMonitoring(boolean visible) {
        if (visible) monitor.play();
        else monitor.pause();
    }

    public void refresh() {
        var previous = population.getValue();

        population.getItems().setAll(
                graph.entries().stream()
                        .filter(IdentityGraph.Entry::active)
                        .toList()
        );

        if (previous != null) {
            population.getItems().stream()
                    .filter(entry -> entry.id().equals(previous.id()))
                    .findFirst()
                    .ifPresent(population::setValue);
        }
    }

    private void requireNetwork() {
        if (network == null) {
            throw new IllegalStateException(
                    "Create a network first."
            );
        }
    }

    private static String describe(IdentityGraph.Entry entry) {
        return entry.kind() + ": " + entry.label()
                + " [" + entry.id().hex().substring(0, 12) + "]";
    }

    private static String format(double value) {
        if (Saturation.isCanonicalScalar(value) || value == Saturation.MAX) return "SATURATION";
        return Double.isFinite(value)
                ? String.format("%.5g", value)
                : Double.toString(value);
    }

    private static Label heading(String text) {
        var label = new Label(text);

        label.setStyle(
                "-fx-font-size: 15px; -fx-font-weight: bold;"
        );

        return label;
    }

    private static VBox field(String label, Control control) {
        return new VBox(3, new Label(label), control);
    }

    private static FlowPane buttons(Button... buttons) {
        return new FlowPane(8, 8, buttons);
    }

    private static TableColumn<Observation, String> column(
            String name,
            java.util.function.Function<Observation, String> value,
            double width
    ) {
        var column = new TableColumn<Observation, String>(name);

        column.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(
                        value.apply(cell.getValue())
                )
        );

        column.setPrefWidth(width);

        return column;
    }

    @FunctionalInterface
    private interface Operation {
        void run() throws Exception;
    }

    private Button action(String label, Operation operation) {
        var button = new Button(label);

        button.setOnAction(event -> perform(operation));

        return button;
    }

    private void perform(Operation operation) {
        try {
            operation.run();
        } catch (Exception error) {
            status.setText("Error: " + error.getMessage());
        }
    }

    @Override
    public void close() {
        monitor.stop();

        stopFiring();

        synchronized (lock) {
            if (trainer != null) {
                trainer.stop();
            }

            if (runner != null) {
                runner.close();
            }
        }

        scheduler.shutdownNow();
    }
}
