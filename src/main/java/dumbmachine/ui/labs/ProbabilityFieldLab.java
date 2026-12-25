
package dumbmachine.ui.labs;

import dumbmachine.core.Identity;
import dumbmachine.core.IdentityGraph;
import dumbmachine.core.ProbabilityField;
import dumbmachine.core.Saturation;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Duration;
import javafx.util.StringConverter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class ProbabilityFieldLab
        extends BorderPane implements AutoCloseable {

    private static final int MAX_CHART_POINTS = 500;
    private static final int MAX_HISTORY_ENTRIES = 1000;

    private final IdentityGraph graph;

    private final ProbabilityField field =
            new ProbabilityField();

    private final Timeline monitor;

    private boolean refreshing;

    // ---------------------------------------------------------
    // Participant controls
    // ---------------------------------------------------------

    private final TextField participantName =
            new TextField("A");

    private final TextField architecture =
            new TextField("336,336,336");

    private final ListView<String> participants =
            new ListView<>();

    private final TextField interval =
            new TextField("10");

    private final Label participantInfo = new Label();

    // ---------------------------------------------------------
    // Identity and population controls
    // ---------------------------------------------------------

    private final ComboBox<IdentityGraph.Entry> identities =
            new ComboBox<>();

    private final ListView<Identity> population =
            new ListView<>();

    private final ListView<Identity> externalInputs =
            new ListView<>();

    private final Map<Identity, String> identityLabels =
            new LinkedHashMap<>();

    // ---------------------------------------------------------
    // Connections
    // ---------------------------------------------------------

    private final ComboBox<String> sourceParticipant =
            new ComboBox<>();

    private final ListView<String> connections =
            new ListView<>();

    // ---------------------------------------------------------
    // Learning controls
    // ---------------------------------------------------------

    private final TextField learningRate =
            new TextField("0.0001");

    private final TextField perturbation =
            new TextField("0.01");

    private final TextField observations =
            new TextField("10");

    private final TextField manualLoss =
            new TextField("0");

    private final CheckBox automatic =
            new CheckBox("Automatic identity evaluator");

    private final Label targetInfo = new Label("None");

    private final Label learningInfo = new Label();

    // ---------------------------------------------------------
    // Inspection
    // ---------------------------------------------------------

    private final Label status =
            new Label("Create a participant to begin.");

    private final Label inputInfo = new Label();
    private final Label rawOutputInfo = new Label();
    private final Label selectedOutputInfo = new Label();
    private final Label distanceInfo = new Label();
    private final Label firingInfo = new Label();

    private final TableView<ProbabilityField.Snapshot> overview =
            new TableView<>();

    private final ListView<String> history =
            new ListView<>();

    private final Map<String, Identity> previousSelections =
            new LinkedHashMap<>();

    private final Map<String, Long> previousSelectionCounts =
            new LinkedHashMap<>();

    private final Map<String, XYChart.Series<Number, Number>>
            lossSeries = new LinkedHashMap<>();

    private final Map<String, Long> lastChartIterations =
            new LinkedHashMap<>();

    private final LineChart<Number, Number> lossChart;

    // ---------------------------------------------------------
    // Construction
    // ---------------------------------------------------------

    public ProbabilityFieldLab(IdentityGraph graph) {

        this.graph = Objects.requireNonNull(graph);

        NumberAxis xAxis = new NumberAxis();
        xAxis.setLabel("SPSA iterations");
        xAxis.setForceZeroInRange(false);

        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Loss");
        yAxis.setForceZeroInRange(false);

        lossChart = new LineChart<>(xAxis, yAxis);
        lossChart.setAnimated(false);
        lossChart.setCreateSymbols(false);
        lossChart.setLegendVisible(true);
        lossChart.setTitle("Learning (extreme losses in readout)");

        configureIdentityControls();
        configureOverview();

        participants.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {

                    if (!refreshing) {
                        perform(this::loadSelectedParticipant);
                    }
                });

        automatic.selectedProperty()
                .addListener((observable, oldValue, newValue) -> {

                    if (!refreshing &&
                            selectedParticipant() != null) {

                        perform(() -> field.setAutomatic(
                                requireSelectedParticipant(),
                                newValue));
                    }
                });

        setPadding(new Insets(10));

        SplitPane main = new SplitPane(
                buildLeftPanel(),
                buildRightPanel());

        main.setOrientation(Orientation.HORIZONTAL);
        main.setDividerPositions(0.36);

        setCenter(main);

        status.setWrapText(true);
        status.setPadding(new Insets(8, 0, 0, 0));

        setBottom(status);

        refresh();

        monitor = new Timeline(
                new KeyFrame(
                        Duration.millis(250),
                        event -> updateDisplay()));

        monitor.setCycleCount(Timeline.INDEFINITE);
        // The application enables monitoring only for the visible lab.
        // Firing/learning continue when its monitor is paused.
    }

    // ---------------------------------------------------------
    // Layout
    // ---------------------------------------------------------

    private Node buildLeftPanel() {

        VBox content = new VBox(12);
        content.setPadding(new Insets(8));

        content.getChildren().addAll(

                section(
                        "Participants",

                        fieldRow("Name", participantName),

                        fieldRow(
                                "Hidden layers",
                                architecture),

                        buttons(
                                action("Create", this::createParticipant),
                                action("Remove", this::removeParticipant)),

                        participants,

                        buttons(
                                action("Start", () ->
                                        field.start(
                                                requireSelectedParticipant())),

                                action("Stop", () ->
                                        field.stop(
                                                requireSelectedParticipant()))),

                        buttons(
                                action("Start all", field::startAll),
                                action("Stop all", field::stopAll)),

                        fieldRow("Interval (ms)", interval),

                        buttons(
                                action("Apply interval", () ->
                                        field.setIntervalMillis(
                                                requireSelectedParticipant(),
                                                Long.parseLong(
                                                        interval.getText()
                                                                .strip()))),

                                action("Randomize", this::randomize)),

                        participantInfo
                ),

                section(
                        "Identity source",

                        identities,

                        action("Refresh identities", this::refresh),

                        new Label(
                                "Select an identity above to use "
                                        + "in the following controls.")
                ),

                section(
                        "Possibility space",

                        population,

                        buttons(
                                action("Add", this::addCandidate),
                                action("Remove", this::removeCandidate),
                                action("Clear", this::clearPopulation))
                ),

                section(
                        "External stimulus",

                        externalInputs,

                        buttons(
                                action("Add", this::addExternalInput),
                                action("Replace", this::replaceExternalInput)),

                        buttons(
                                action("Remove", this::removeExternalInput),
                                action("Clear", this::clearExternalInputs))
                ),

                section(
                        "Input connections",

                        sourceParticipant,

                        buttons(
                                action("Connect", this::connect),
                                action("Disconnect", this::disconnect)),

                        connections
                ),

                section(
                        "Learning",

                        fieldRow("Learning rate", learningRate),

                        fieldRow("Perturbation", perturbation),

                        fieldRow(
                                "Observations per perturbation",
                                observations),

                        action(
                                "Apply learning settings",
                                this::applyLearningSettings),

                        automatic,

                        new Label("Target identity"),

                        targetInfo,

                        buttons(
                                action("Set target", this::setTarget),
                                action("Clear target", this::clearTarget)),

                        buttons(
                                action("Start learning", this::startLearning),
                                action("Stop learning", this::stopLearning)),

                        fieldRow("Manual loss", manualLoss),

                        action("Submit loss", this::submitManualLoss),

                        learningInfo
                )
        );

        participants.setPrefHeight(130);
        population.setPrefHeight(150);
        externalInputs.setPrefHeight(110);
        connections.setPrefHeight(110);

        identities.setMaxWidth(Double.MAX_VALUE);
        sourceParticipant.setMaxWidth(Double.MAX_VALUE);

        participantInfo.setWrapText(true);
        targetInfo.setWrapText(true);
        learningInfo.setWrapText(true);

        ScrollPane scroll = new ScrollPane(content);

        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(
                ScrollPane.ScrollBarPolicy.NEVER);

        return scroll;
    }

    private Node buildRightPanel() {

        VBox inspection = section(
                "Selected participant",

                new Label("Conditioning identity"),
                inputInfo,

                new Label("Raw output"),
                rawOutputInfo,

                new Label("Selected output"),
                selectedOutputInfo,

                distanceInfo,
                firingInfo
        );

        for (Label label : List.of(
                inputInfo,
                rawOutputInfo,
                selectedOutputInfo,
                distanceInfo,
                firingInfo)) {

            label.setWrapText(true);
            label.setMaxWidth(Double.MAX_VALUE);
        }

        overview.setPrefHeight(240);

        VBox overviewPanel = new VBox(
                6,
                heading("Field overview"),
                overview);

        VBox.setVgrow(overview, Priority.ALWAYS);

        VBox chartPanel = new VBox(
                6,
                lossChart,

                buttons(
                        action("Clear chart", this::clearChart)));

        VBox.setVgrow(lossChart, Priority.ALWAYS);

        VBox historyPanel = new VBox(
                6,
                heading("Selection history"),

                history,

                buttons(
                        action("Clear history", () ->
                                history.getItems().clear())));

        VBox.setVgrow(history, Priority.ALWAYS);

        SplitPane lower = new SplitPane(
                chartPanel,
                historyPanel);

        lower.setOrientation(Orientation.VERTICAL);
        lower.setDividerPositions(0.60);

        SplitPane upper = new SplitPane(
                overviewPanel,
                lower);

        upper.setOrientation(Orientation.VERTICAL);
        upper.setDividerPositions(0.32);

        VBox right = new VBox(
                10,
                inspection,
                upper);

        right.setPadding(new Insets(8));

        VBox.setVgrow(upper, Priority.ALWAYS);

        return right;
    }

    // ---------------------------------------------------------
    // Layout helpers
    // ---------------------------------------------------------

    private VBox section(String title, Node... nodes) {

        VBox box = new VBox(7);

        box.setPadding(new Insets(10));

        box.setStyle(
                "-fx-border-color: -fx-box-border;"
                        + "-fx-border-radius: 5;"
                        + "-fx-background-radius: 5;");

        box.getChildren().add(heading(title));
        box.getChildren().addAll(nodes);

        return box;
    }

    private Label heading(String text) {

        Label label = new Label(text);

        label.setStyle("-fx-font-weight: bold;");

        return label;
    }

    private VBox fieldRow(String label, Control control) {

        Label caption = new Label(label);
        caption.setWrapText(true);

        control.setMaxWidth(Double.MAX_VALUE);

        return new VBox(3, caption, control);
    }

    private FlowPane buttons(Button... buttons) {

        FlowPane pane = new FlowPane();

        pane.setHgap(6);
        pane.setVgap(6);
        pane.setAlignment(Pos.CENTER_LEFT);

        pane.getChildren().addAll(buttons);

        return pane;
    }

    private Button action(String text, Runnable runnable) {

        Button button = new Button(text);

        button.setOnAction(event -> perform(runnable));

        return button;
    }

    private void perform(Runnable runnable) {

        try {

            runnable.run();

            updateDisplay();

        } catch (Exception exception) {

            status.setText(
                    exception.getClass().getSimpleName()
                            + ": "
                            + exception.getMessage());
        }
    }

    // ---------------------------------------------------------
    // Identity controls
    // ---------------------------------------------------------

    private void configureIdentityControls() {

        identities.setConverter(
                new StringConverter<>() {

                    @Override
                    public String toString(
                            IdentityGraph.Entry entry
                    ) {

                        if (entry == null) {
                            return "";
                        }

                        return entry.label()
                                + " ["
                                + shortIdentity(entry.id())
                                + "]";
                    }

                    @Override
                    public IdentityGraph.Entry fromString(
                            String value
                    ) {
                        return null;
                    }
                });

        configureIdentityList(population);
        configureIdentityList(externalInputs);
    }

    private void configureIdentityList(
            ListView<Identity> list
    ) {

        list.setCellFactory(view -> new ListCell<>() {

            @Override
            protected void updateItem(
                    Identity identity,
                    boolean empty
            ) {

                super.updateItem(identity, empty);

                setText(empty || identity == null
                        ? null
                        : describe(identity));
            }
        });
    }

    public void setMonitoring(boolean visible) {
        if (visible) monitor.play();
        else monitor.pause();
    }

    public void refresh() {

        try {

            Identity previous =
                    identities.getValue() == null
                            ? null
                            : identities.getValue().id();

            List<IdentityGraph.Entry> entries =
                    new ArrayList<>(graph.entries());

            identityLabels.clear();

            for (IdentityGraph.Entry entry : entries) {

                identityLabels.put(
                        entry.id(),
                        entry.label());
            }

            identities.setItems(
                    FXCollections.observableArrayList(entries));

            if (previous != null) {

                for (IdentityGraph.Entry entry : entries) {

                    if (entry.id().equals(previous)) {

                        identities.setValue(entry);
                        break;
                    }
                }
            }

            population.refresh();
            externalInputs.refresh();

            refreshParticipantNames();

        } catch (Exception exception) {

            status.setText(
                    "Identity refresh failed: "
                            + exception.getMessage());
        }
    }

    private Identity requireSelectedIdentity() {

        IdentityGraph.Entry entry = identities.getValue();

        if (entry == null) {

            throw new IllegalStateException(
                    "Select an identity first.");
        }

        return entry.id();
    }

    private String shortIdentity(Identity identity) {

        if (identity == null) {
            return "None";
        }

        String hex = identity.hex();

        return hex.substring(
                0, Math.min(12, hex.length()));
    }

    private String describe(Identity identity) {

        if (identity == null) {
            return "None";
        }

        if (Saturation.is(identity)) return "SATURATION";
        String label = identityLabels.get(identity);

        if (label == null || label.isBlank()) {
            return shortIdentity(identity);
        }

        return label
                + " ["
                + shortIdentity(identity)
                + "]";
    }

    private String describeFull(Identity identity) {

        if (identity == null) {
            return "None";
        }

        if (Saturation.is(identity)) return "SATURATION\n" + identity.hex();
        String label = identityLabels.get(identity);

        if (label == null || label.isBlank()) {
            return identity.hex();
        }

        return label + "\n" + identity.hex();
    }

    // ---------------------------------------------------------
    // Participant management
    // ---------------------------------------------------------

    private String selectedParticipant() {

        return participants
                .getSelectionModel()
                .getSelectedItem();
    }

    private String requireSelectedParticipant() {

        String name = selectedParticipant();

        if (name == null) {

            throw new IllegalStateException(
                    "Select a participant first.");
        }

        return name;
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

    private void createParticipant() {

        String name = participantName.getText().strip();

        field.addParticipant(
                name,
                parseArchitecture(),
                Long.parseLong(interval.getText().strip()),
                Double.parseDouble(
                        learningRate.getText().strip()),
                Double.parseDouble(
                        perturbation.getText().strip()));

        field.setLearningSettings(
                name,
                Double.parseDouble(
                        learningRate.getText().strip()),
                Double.parseDouble(
                        perturbation.getText().strip()),
                Integer.parseInt(
                        observations.getText().strip()));

        refreshParticipantNames();

        participants.getSelectionModel().select(name);

        participantName.setText(nextParticipantName());

        status.setText("Created participant " + name + ".");
    }

    private String nextParticipantName() {

        List<String> names = field.getParticipantNames();

        for (char letter = 'A'; letter <= 'Z'; letter++) {

            String candidate = String.valueOf(letter);

            if (!names.contains(candidate)) {
                return candidate;
            }
        }

        int number = 1;

        while (names.contains("Network " + number)) {
            number++;
        }

        return "Network " + number;
    }

    private void removeParticipant() {

        String name = requireSelectedParticipant();

        field.removeParticipant(name);

        XYChart.Series<Number, Number> series =
                lossSeries.remove(name);

        if (series != null) {
            lossChart.getData().remove(series);
        }

        lastChartIterations.remove(name);
        previousSelections.remove(name);
        previousSelectionCounts.remove(name);

        refreshParticipantNames();

        loadSelectedParticipant();

        status.setText("Removed participant " + name + ".");
    }

    private void refreshParticipantNames() {

        String selected = selectedParticipant();

        String source = sourceParticipant.getValue();

        List<String> names = field.getParticipantNames();

        refreshing = true;

        try {

            participants.getItems().setAll(names);

            sourceParticipant.getItems().setAll(names);

            if (selected != null && names.contains(selected)) {

                participants.getSelectionModel().select(selected);

            } else if (!names.isEmpty()) {

                participants.getSelectionModel().selectFirst();
            }

            if (source != null && names.contains(source)) {

                sourceParticipant.setValue(source);

            } else if (!names.isEmpty()) {

                sourceParticipant.setValue(names.get(0));
            }

        } finally {

            refreshing = false;
        }

        loadSelectedParticipant();
    }

    private void loadSelectedParticipant() {

        String name = selectedParticipant();

        refreshing = true;

        try {

            if (name == null) {

                population.getItems().clear();
                externalInputs.getItems().clear();
                connections.getItems().clear();

                targetInfo.setText("None");
                participantInfo.setText("");
                learningInfo.setText("");

                inputInfo.setText("None");
                rawOutputInfo.setText("None");
                selectedOutputInfo.setText("None");
                distanceInfo.setText("");
                firingInfo.setText("");

                return;
            }

            ProbabilityField.Snapshot snapshot =
                    field.getSnapshot(name);

            interval.setText(
                    Long.toString(snapshot.intervalMillis()));

            learningRate.setText(
                    Double.toString(snapshot.learningRate()));

            perturbation.setText(
                    Double.toString(snapshot.perturbation()));

            observations.setText(
                    Integer.toString(
                            snapshot.observationsPerPerturbation()));

            automatic.setSelected(snapshot.automatic());

            List<Integer> layers = snapshot.layers();

            StringBuilder hidden = new StringBuilder();

            for (int i = 1; i < layers.size() - 1; i++) {

                if (hidden.length() > 0) {
                    hidden.append(",");
                }

                hidden.append(layers.get(i));
            }

            architecture.setText(hidden.toString());

            updateSelectedParticipant(snapshot);

        } finally {

            refreshing = false;
        }
    }

    private void randomize() {

        String name = requireSelectedParticipant();

        field.randomize(name);

        status.setText("Randomized " + name + ".");
    }

    // ---------------------------------------------------------
    // Possibility space
    // ---------------------------------------------------------

    private void addCandidate() {

        field.addCandidate(
                requireSelectedParticipant(),
                requireSelectedIdentity());
    }

    private void removeCandidate() {

        Identity identity = population
                .getSelectionModel()
                .getSelectedItem();

        if (identity == null) {

            throw new IllegalStateException(
                    "Select a population member.");
        }

        field.removeCandidate(
                requireSelectedParticipant(),
                identity);
    }

    private void clearPopulation() {

        field.setPopulation(
                requireSelectedParticipant(),
                List.of());
    }

    // ---------------------------------------------------------
    // External stimuli
    // ---------------------------------------------------------

    private void addExternalInput() {

        String name = requireSelectedParticipant();

        List<Identity> inputs = new ArrayList<>(
                field.getSnapshot(name).externalInputs());

        inputs.add(requireSelectedIdentity());

        field.setExternalInputs(name, inputs);
    }

    private void replaceExternalInput() {

        field.stimulate(
                requireSelectedParticipant(),
                requireSelectedIdentity());
    }

    private void removeExternalInput() {

        String name = requireSelectedParticipant();

        int index = externalInputs
                .getSelectionModel()
                .getSelectedIndex();

        if (index < 0) {

            throw new IllegalStateException(
                    "Select an external input.");
        }

        List<Identity> inputs = new ArrayList<>(
                field.getSnapshot(name).externalInputs());

        inputs.remove(index);

        field.setExternalInputs(name, inputs);
    }

    private void clearExternalInputs() {

        field.clearExternalInputs(
                requireSelectedParticipant());
    }

    // ---------------------------------------------------------
    // Connections
    // ---------------------------------------------------------

    private void connect() {

        String source = sourceParticipant.getValue();

        if (source == null) {

            throw new IllegalStateException(
                    "Select a source participant.");
        }

        String destination = requireSelectedParticipant();

        field.connect(source, destination);

        status.setText(
                "Connected "
                        + source
                        + " -> "
                        + destination);
    }

    private void disconnect() {

        String source = connections
                .getSelectionModel()
                .getSelectedItem();

        if (source == null) {

            throw new IllegalStateException(
                    "Select an existing connection.");
        }

        field.disconnect(
                source,
                requireSelectedParticipant());
    }

    // ---------------------------------------------------------
    // Learning
    // ---------------------------------------------------------

    private void applyLearningSettings() {

        String name = requireSelectedParticipant();

        field.setLearningSettings(
                name,
                Double.parseDouble(
                        learningRate.getText().strip()),
                Double.parseDouble(
                        perturbation.getText().strip()),
                Integer.parseInt(
                        observations.getText().strip()));

        status.setText(
                "Applied learning settings to " + name + ".");
    }

    private void setTarget() {

        field.setTarget(
                requireSelectedParticipant(),
                requireSelectedIdentity());
    }

    private void clearTarget() {

        field.setTarget(
                requireSelectedParticipant(),
                null);
    }

    private void startLearning() {

        applyLearningSettings();

        field.startLearning(
                requireSelectedParticipant());
    }

    private void stopLearning() {

        field.stopLearning(
                requireSelectedParticipant());
    }

    private void submitManualLoss() {

        field.submitManualLoss(
                requireSelectedParticipant(),
                Double.parseDouble(
                        manualLoss.getText().strip()));
    }

    // ---------------------------------------------------------
    // Field overview
    // ---------------------------------------------------------

    private void configureOverview() {

        overview.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY);

        overview.getColumns().addAll(

                column(
                        "Network",
                        ProbabilityField.Snapshot::name),

                column(
                        "State",
                        snapshot -> snapshot.running()
                                ? "Firing"
                                : snapshot.enabled()
                                ? "Waiting"
                                : "Stopped"),

                column(
                        "Selected",
                        snapshot -> describe(
                                snapshot.selectedOutput())),

                column(
                        "Distance",
                        snapshot -> snapshot.selectionDistance() < 0
                                ? "-"
                                : Integer.toString(
                                snapshot.selectionDistance())),

                column(
                        "Hz",
                        snapshot -> String.format(
                                "%.1f",
                                snapshot.firingsPerSecond())),

                column(
                        "Loss",
                        snapshot -> format(
                                snapshot.latestLoss())),

                column(
                        "Iterations",
                        snapshot -> Long.toString(
                                snapshot.iterations()))
        );

        overview.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldValue, newValue) -> {

                    if (!refreshing && newValue != null) {

                        participants.getSelectionModel()
                                .select(newValue.name());
                    }
                });
    }

    private TableColumn<ProbabilityField.Snapshot, String>
    column(
            String name,
            java.util.function.Function<
                    ProbabilityField.Snapshot, String> formatter
    ) {

        TableColumn<ProbabilityField.Snapshot, String> column =
                new TableColumn<>(name);

        column.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(
                        formatter.apply(data.getValue())));

        return column;
    }

    // ---------------------------------------------------------
    // Display refresh
    // ---------------------------------------------------------

    private void updateDisplay() {

        try {

            List<ProbabilityField.Snapshot> snapshots =
                    field.getSnapshots();

            String selected = selectedParticipant();

            refreshing = true;

            try {

                overview.getItems().setAll(snapshots);

                for (ProbabilityField.Snapshot snapshot
                        : snapshots) {

                    if (snapshot.name().equals(selected)) {

                        overview.getSelectionModel()
                                .select(snapshot);

                        updateSelectedParticipant(snapshot);
                    }

                    updateHistory(snapshot);
                    updateChart(snapshot);
                }

            } finally {

                refreshing = false;
            }

        } catch (Exception exception) {

            status.setText(
                    "Display update failed: "
                            + exception.getMessage());
        }
    }

    private void updateSelectedParticipant(
            ProbabilityField.Snapshot snapshot
    ) {

        updateList(
                population,
                snapshot.population());

        updateList(
                externalInputs,
                snapshot.externalInputs());

        updateList(
                connections,
                snapshot.sources());

        participantInfo.setText(

                "Layers: " + snapshot.layers()
                        + "\nParameters: "
                        + String.format(
                        "%,d", snapshot.weightCount())
        );

        inputInfo.setText(
                describeFull(snapshot.input()));

        rawOutputInfo.setText(
                describeFull(snapshot.rawOutput()));

        selectedOutputInfo.setText(
                describeFull(snapshot.selectedOutput()));

        targetInfo.setText(
                describeFull(snapshot.target()));

        distanceInfo.setText(

                "Selection distance: "
                        + (snapshot.selectionDistance() < 0
                        ? "-"
                        : snapshot.selectionDistance() + "/336")

                        + " | Selection changes: "
                        + snapshot.selectionChanges()
        );

        firingInfo.setText(

                "Firings: "
                        + snapshot.firings()

                        + " | "
                        + String.format(
                        "%.1f Hz",
                        snapshot.firingsPerSecond())

                        + " | "
                        + (snapshot.running()
                        ? "Firing"
                        : snapshot.enabled()
                        ? "Waiting for input"
                        : "Stopped")
        );

        learningInfo.setText(

                "Phase: "
                        + snapshot.phase()

                        + "\nIterations: "
                        + snapshot.iterations()

                        + "\nObservations: "
                        + snapshot.accumulatedObservations()
                        + "/"
                        + snapshot.observationsPerPerturbation()

                        + "\nLatest loss: "
                        + format(snapshot.latestLoss())

                        + "\nPositive loss: "
                        + format(snapshot.positiveLoss())

                        + "\nNegative loss: "
                        + format(snapshot.negativeLoss())
        );

        if (snapshot.error() != null) {

            status.setText(
                    snapshot.name()
                            + ": "
                            + snapshot.error());
        }
    }

    private <T> void updateList(
            ListView<T> list,
            List<T> replacement
    ) {

        if (list.getItems().equals(replacement)) {
            return;
        }

        int previousIndex = list
                .getSelectionModel()
                .getSelectedIndex();

        T previous = list
                .getSelectionModel()
                .getSelectedItem();

        list.getItems().setAll(replacement);

        if (previousIndex >= 0 &&
                previousIndex < replacement.size() &&
                Objects.equals(
                        replacement.get(previousIndex),
                        previous)) {

            list.getSelectionModel().select(previousIndex);

        } else if (previous != null &&
                replacement.contains(previous)) {

            list.getSelectionModel().select(previous);
        }
    }

    // ---------------------------------------------------------
    // Selection history
    // ---------------------------------------------------------

    private void updateHistory(
            ProbabilityField.Snapshot snapshot
    ) {

        String name = snapshot.name();

        Identity previous = previousSelections.get(name);

        Identity current = snapshot.selectedOutput();

        long previousCount =
                previousSelectionCounts.getOrDefault(
                        name, 0L);

        long changes =
                snapshot.selectionChanges() - previousCount;

        if (changes > 0) {

            String entry =

                    name
                            + ": "
                            + describe(previous)
                            + " -> "
                            + describe(current)

                            + " | distance "
                            + snapshot.selectionDistance()

                            + (changes > 1
                            ? " | " + changes
                            + " transitions since refresh"
                            : "");

            history.getItems().add(0, entry);

            while (history.getItems().size()
                    > MAX_HISTORY_ENTRIES) {

                history.getItems().remove(
                        history.getItems().size() - 1);
            }
        }

        previousSelections.put(name, current);

        previousSelectionCounts.put(
                name,
                snapshot.selectionChanges());
    }

    // ---------------------------------------------------------
    // Loss chart
    // ---------------------------------------------------------

    private void updateChart(
            ProbabilityField.Snapshot snapshot
    ) {

        long iteration = snapshot.iterations();

        long previous = lastChartIterations.getOrDefault(
                snapshot.name(), -1L);

        if (iteration <= 0 || iteration == previous) {
            return;
        }

        if (!Double.isFinite(snapshot.positiveLoss()) ||
                !Double.isFinite(snapshot.negativeLoss())) {

            return;
        }

        XYChart.Series<Number, Number> series =
                lossSeries.get(snapshot.name());

        if (series == null) {

            series = new XYChart.Series<>();

            series.setName(snapshot.name());

            lossSeries.put(snapshot.name(), series);

            lossChart.getData().add(series);
        }

        if (iteration < previous) {
            series.getData().clear();
        }

        double mean =

                snapshot.positiveLoss() / 2.0 + snapshot.negativeLoss() / 2.0;

        if (Math.abs(mean) < 1e100) {
            series.getData().add(new XYChart.Data<>(iteration, mean));
        }

        while (series.getData().size() > MAX_CHART_POINTS) {

            series.getData().remove(0);
        }

        lastChartIterations.put(
                snapshot.name(),
                iteration);
    }

    private void clearChart() {

        lossChart.getData().clear();

        lossSeries.clear();
        lastChartIterations.clear();
    }

    private String format(double value) {

        if (Saturation.isCanonicalScalar(value) || value == Saturation.MAX) return "SATURATION";
        return Double.isFinite(value)
                ? String.format("%.6g", value)
                : "-";
    }

    // ---------------------------------------------------------
    // Lifecycle
    // ---------------------------------------------------------

    @Override
    public void close() {

        monitor.stop();

        field.close();
    }
}
