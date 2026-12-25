package dumbmachine.ui.labs;

import dumbmachine.core.*;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.*;
import javafx.util.Duration;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static dumbmachine.core.ComputationalInstance.*;
import static dumbmachine.core.GrammarToken.*;

/** Lab 5: construct an actual computational population, not a simulated graph. */
public final class SelfWiringLab extends BorderPane implements AutoCloseable {
    private final IdentityGraph graph;
    private final ComputationalRuntime runtime;

    private final Label status = new Label("Load the subtraction experiment, or create a source.");
    private final Label populationInfo = new Label();
    private final TableView<ComputationalInstance> populationTable = new TableView<>();
    private final TableView<Port> portsTable = new TableView<>();
    private final Map<Port, Port.Reading> readings = new LinkedHashMap<>();

    private final ComboBox<Kind> kind = new ComboBox<>();
    private final TextField name = new TextField("Source");
    private final TextField creationValue = new TextField("1");
    private final Label creationLabel = new Label("Value");
    private final ComboBox<IdentityGraph.Entry> material = new ComboBox<>();
    private final ComboBox<IdentityGraph.Entry> registeredGrammar = new ComboBox<>();
    private final TextArea grammarTokens = new TextArea("""
            BEGIN_BLOCK
            DECLARE_INTEGER
            DECLARE_INTEGER
            RETURN
            SUBTRACT
            READ_SLOT(0)
            READ_SLOT(1)
            END_BLOCK
            """);
    private final VBox materialControls = new VBox(3);
    private final VBox grammarControls = new VBox(5);
    private final VBox valueControls = new VBox(3, creationLabel, creationValue);

    private final Label instanceDetails = new Label("Select a computational instance.");
    private final TextField instanceId = readonlyField();
    private final TextField definitionId = readonlyField();
    private final TextField publishedOutput = readonlyField();
    private final TextField constantValue = new TextField();
    private final TextField sampleCount = new TextField("10");
    private final TextField operationLimit = new TextField("100000");
    private final TextField timeLimit = new TextField("5000");
    private final VBox constantControls = new VBox(5);
    private final VBox networkControls = new VBox(5);
    private final VBox grammarLimitControls = new VBox(5);
    private final Label executionDetails = new Label();
    private final Label learningDetails = new Label();

    private final Label portDetails = new Label("Select a port to wire it.");
    private final ComboBox<Port.Mode> bindingMode = new ComboBox<>();
    private final ComboBox<ComputationalInstance> bindingSource = new ComboBox<>();
    private final Label portIdentity = new Label();
    private final Button applyBinding = action("Apply binding", this::applyBinding);
    private final Button portAddress = action("Create port address constant", this::createPortAddressConstant);

    private final ComboBox<ComputationalInstance> chartSource = new ComboBox<>();
    private final XYChart.Series<Number, Number> chartSeries = new XYChart.Series<>();
    private final Label chartValue = new Label("No scalar selected.");
    private long chartStart = System.nanoTime();
    private long chartSequence = -1;
    private final Timeline monitor;

    // Preset setup only. Seed cycles by letting real grammars execute with
    // temporary manual bindings, never by inventing a starting output.
    private record Seed(ComputationalInstance subtract, ComputationalInstance loss,
                        ComputationalInstance a, ComputationalInstance b,
                        ComputationalInstance initialA, ComputationalInstance initialB) {}
    private Seed pendingSeed;

    public SelfWiringLab(IdentityGraph graph) {
        this.graph = graph;
        runtime = new ComputationalRuntime(graph);

        setPadding(new Insets(12));
        status.setWrapText(true);
        Label title = heading("Self-wiring laboratory");
        title.setStyle("-fx-font-size: 23px; -fx-font-weight: bold;");
        var header = new VBox(6, title, status, populationInfo,
                buttons(action("Load subtraction experiment", this::loadExperiment),
                        action("Start all", () -> { requireSeedComplete(); runtime.startAll(); report("Population started."); }),
                        action("Stop all", () -> { cancelSeed(); runtime.stopAll(); report("Population stopped."); }),
                        action("Clear population", this::clearPopulation)));
        header.setPadding(new Insets(0, 0, 10, 0));
        setTop(header);

        var split = new SplitPane(scroll(buildCreator()), scroll(buildInspector()));
        split.setDividerPositions(0.27);
        setCenter(split);

        refresh();
        monitor = new Timeline(new KeyFrame(Duration.millis(250), e -> {
            finishSeed();
            updateTelemetry();
        }));
        monitor.setCycleCount(Timeline.INDEFINITE);
        monitor.play();
    }

    private VBox buildCreator() {
        kind.getItems().setAll(Kind.values());
        kind.setValue(Kind.SCALAR_CONSTANT);
        kind.setMaxWidth(Double.MAX_VALUE);
        kind.valueProperty().addListener((obs, old, next) -> configureCreator());

        material.setMaxWidth(Double.MAX_VALUE);
        registeredGrammar.setMaxWidth(Double.MAX_VALUE);
        configureEntries(material);
        configureEntries(registeredGrammar);
        grammarTokens.setPrefRowCount(10);
        grammarTokens.setWrapText(false);

        materialControls.getChildren().setAll(
                new Label("Or use known material"),
                material,
                action("Clear material selection", () -> material.getSelectionModel().clearSelection()));
        grammarControls.getChildren().setAll(
                new Label("Registered grammar (from Lab 3)"),
                registeredGrammar,
                action("Clear grammar selection", () -> registeredGrammar.getSelectionModel().clearSelection()),
                new Label("Or paste enum instructions"),
                grammarTokens);
        configureCreator();

        var panel = new VBox(9,
                heading("Create computation"),
                field("Type", kind),
                field("Name", name),
                valueControls,
                materialControls,
                grammarControls,
                buttons(action("Create", this::createInstance),
                        action("Refresh registered material", this::refresh)),
                new Separator(),
                heading("Instance controls"),
                buttons(action("Start selected", () -> { requireSeedComplete(); selected().start(); }),
                        action("Stop selected", () -> { cancelSeed(); selected().stop(); })),
                buttons(action("Remove selected", this::removeSelected),
                        action("Create address constant", this::createAddressConstant)),
                new Separator(),
                constantControls,
                networkControls,
                grammarLimitControls);
        panel.setPadding(new Insets(6));

        constantControls.getChildren().setAll(
                heading("Publish manual value"),
                constantValue,
                action("Publish", this::publishConstant));

        networkControls.getChildren().setAll(
                heading("Network learning"),
                buttons(action("Enable", () -> selected().setLearningEnabled(true)),
                        action("Disable", () -> selected().setLearningEnabled(false))),
                field("Observations per phase", sampleCount),
                action("Apply observation count", () ->
                        selected().setSamplesPerPhase(Integer.parseInt(sampleCount.getText().strip()))),
                action("Randomize weights", () -> selected().randomizeWeights()));

        grammarLimitControls.getChildren().setAll(
                heading("Grammar execution limits"),
                field("Maximum operations", operationLimit),
                field("Timeout (ms)", timeLimit),
                action("Apply limits", () -> selected().setLimits(new GrammarExecutor.Limits(
                        Long.parseLong(operationLimit.getText().strip()),
                        Long.parseLong(timeLimit.getText().strip())))));

        show(constantControls, false);
        show(networkControls, false);
        show(grammarLimitControls, false);
        return panel;
    }

    private VBox buildInspector() {
        populationTable.getColumns().setAll(
                column("Name", ComputationalInstance::name, 130),
                column("Type", i -> label(i.kind()), 113),
                column("Published output", i -> format(i.output()), 150),
                column("State", ComputationalInstance::status, 170),
                column("Hz", i -> i.isConstant() ? "—" : shortNumber(i.firingsPerSecond()), 65),
                column("Publications", i -> Long.toString(i.firings()), 90),
                column("Iterations", i -> i.learning() == null
                        ? "—" : Long.toString(i.learning().iterations()), 85)
        );
        populationTable.setPrefHeight(172);
        populationTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        populationTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, next) -> selectInstance(next));

        instanceDetails.setWrapText(true);
        executionDetails.setWrapText(true);
        learningDetails.setWrapText(true);
        var ids = new GridPane();
        ids.setHgap(6);
        ids.setVgap(5);
        ids.addRow(0, new Label("Instance ID"), instanceId, action("Copy", () -> copy(instanceId.getText())));
        ids.addRow(1, new Label("Definition ID"), definitionId, action("Copy", () -> copy(definitionId.getText())));
        ids.addRow(2, new Label("Output"), publishedOutput, action("Copy", () -> copy(publishedOutput.getText())));
        GridPane.setHgrow(publishedOutput, Priority.ALWAYS);
        GridPane.setHgrow(instanceId, Priority.ALWAYS);
        GridPane.setHgrow(definitionId, Priority.ALWAYS);

        portsTable.getColumns().setAll(
                column("Port", Port::name, 120),
                column("Type", p -> p.type().toString(), 80),
                column("Binding", p -> describeBinding(p.binding()), 135),
                column("Resolved source", p -> sourceName(reading(p).source()), 135),
                column("Live value", p -> format(reading(p).value()), 110),
                column("Distance", p -> reading(p).distance() < 0
                        ? "—" : Integer.toString(reading(p).distance()), 70),
                column("Changes", p -> Long.toString(p.selectionChanges()), 75)
        );
        portsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        portsTable.setPrefHeight(170);
        portsTable.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, next) -> selectPort(next));

        bindingMode.getItems().setAll(Port.Mode.values());
        bindingMode.setValue(Port.Mode.UNBOUND);
        bindingMode.valueProperty().addListener((obs, old, next) -> updateBindingChoices(null));
        bindingSource.setMaxWidth(Double.MAX_VALUE);
        bindingMode.setDisable(true);
        bindingSource.setDisable(true);
        applyBinding.setDisable(true);
        portAddress.setDisable(true);

        portDetails.setWrapText(true);
        portIdentity.setWrapText(true);

        var bindingRow = new HBox(7, bindingMode, bindingSource, applyBinding);
        HBox.setHgrow(bindingSource, Priority.ALWAYS);

        chartSource.setMaxWidth(Double.MAX_VALUE);
        chartSource.valueProperty().addListener((obs, old, next) -> resetChart());
        NumberAxis time = new NumberAxis();
        time.setLabel("Seconds");
        NumberAxis value = new NumberAxis();
        value.setForceZeroInRange(false);
        value.setLabel("Published scalar");
        var chart = new LineChart<Number, Number>(time, value);
        chart.setAnimated(false);
        chart.setCreateSymbols(false);
        chart.setLegendVisible(false);
        chart.setPrefHeight(210);
        chart.getData().add(chartSeries);

        var chartRow = new HBox(7, chartSource, action("Clear plot", this::resetChart));
        HBox.setHgrow(chartSource, Priority.ALWAYS);

        var addressPanel = new TitledPane("Instance addresses and full output", ids);
        addressPanel.setExpanded(false);
        var portAddressPanel = new TitledPane("Port address", new VBox(5, portIdentity, portAddress));
        portAddressPanel.setExpanded(false);
        show(executionDetails, false);
        show(learningDetails, false);

        var panel = new VBox(7,
                heading("Global population"),
                populationTable,
                instanceDetails, executionDetails, learningDetails,
                heading("Live ports"),
                portsTable, bindingRow, portDetails,
                addressPanel, portAddressPanel,
                new Separator(),
                heading("Scalar history"),
                chartRow, chartValue, chart);
        panel.setPadding(new Insets(6));
        return panel;
    }

    private void configureCreator() {
        Kind selected = kind.getValue();
        if (selected == null) return;
        show(valueControls, selected != Kind.GRAMMAR);
        show(materialControls, selected == Kind.IDENTITY_CONSTANT);
        show(grammarControls, selected == Kind.GRAMMAR);

        switch (selected) {
            case SCALAR_CONSTANT -> {
                creationLabel.setText("Numeric value");
                creationValue.setText("1");
            }
            case IDENTITY_CONSTANT -> {
                creationLabel.setText("Text to hash, or hex:<84 hex digits>");
                creationValue.setText("Stimulus");
            }
            case SCALAR_NETWORK, IDENTITY_NETWORK -> {
                creationLabel.setText("Hidden layers (comma-separated)");
                creationValue.setText("336,336,336");
            }
            case COMPOSITOR -> {
                creationLabel.setText("Fixed arity");
                creationValue.setText("2");
            }
            case GRAMMAR -> { }
        }
    }

    private void createInstance() throws Exception {
        String label = name.getText().strip();
        ComputationalInstance instance = switch (kind.getValue()) {
            case SCALAR_CONSTANT -> runtime.addScalarConstant(label, number(creationValue.getText()));
            case IDENTITY_CONSTANT -> runtime.addIdentityConstant(label,
                    material.getValue() == null ? identity(creationValue.getText()) : material.getValue().id());
            case SCALAR_NETWORK -> runtime.addScalarNetwork(label, hiddenLayers());
            case IDENTITY_NETWORK -> runtime.addIdentityNetwork(label, hiddenLayers());
            case GRAMMAR -> runtime.addGrammar(label, loadGrammar());
            case COMPOSITOR -> runtime.addCompositor(label, Integer.parseInt(creationValue.getText().strip()));
        };
        updatePopulation(instance);
        refreshMaterial();
        report("Created " + instance + ". Bind its ports before starting.");
    }

    private int[] hiddenLayers() {
        String text = creationValue.getText().strip();
        if (text.isEmpty()) return new int[0];
        return Arrays.stream(text.split(",")).map(String::strip).mapToInt(Integer::parseInt).toArray();
    }

    private Grammar loadGrammar() throws Exception {
        if (registeredGrammar.getValue() != null) {
            return Grammar.fromBytes(Files.readAllBytes(graph.materialPath(registeredGrammar.getValue().id())));
        }
        var elements = new ArrayList<Grammar.Element>();
        for (String part : grammarTokens.getText().strip().split("\\s+")) {
            if (part.startsWith("READ_SLOT(") && part.endsWith(")")) {
                elements.add(new Grammar.Element(READ_SLOT,
                        Integer.parseInt(part.substring(10, part.length() - 1))));
            } else {
                elements.add(new Grammar.Element(GrammarToken.valueOf(part)));
            }
        }
        return new Grammar(elements);
    }

    private static Number number(String text) {
        return new BigDecimal(text.strip(), GrammarExecutor.PRECISION);
    }

    private static Identity identity(String text) {
        if (text.startsWith("hex:")) return Identity.fromHex(text.substring(4).strip());
        return Identity.hash(Material.text(text));
    }

    private void publishConstant() {
        var selected = selected();
        selected.setConstant(selected.outputType() == OutputType.SCALAR
                ? number(constantValue.getText()) : identity(constantValue.getText()));
        report("Published value for " + selected.name());
    }

    private void createAddressConstant() {
        var selected = selected();
        var address = runtime.addIdentityConstant("Address of " + selected.name(), selected.id());
        updatePopulation(address);
        refreshMaterial();
        report("Published the instance identity as an ordinary identity source.");
    }

    private void createPortAddressConstant() {
        Port port = portsTable.getSelectionModel().getSelectedItem();
        if (port == null) throw new IllegalStateException("Select a port");
        var address = runtime.addIdentityConstant("Address of " + selected().name() + " / " + port.name(), port.id());
        updatePopulation(address);
        refreshMaterial();
        report("Published the port identity as an ordinary identity source.");
    }

    private void removeSelected() {
        cancelSeed();
        var selected = selected();
        runtime.remove(selected.id());
        updatePopulation(null);
        report("Removed " + selected.name() + ". Direct bindings to it are now unavailable.");
    }

    private void clearPopulation() {
        if (runtime.population().instances().isEmpty()) return;
        if (!confirm("Remove all running instances and their learned weights from this lab? "
                + "Registered definitions and other Lab 1 material will remain.")) return;
        cancelSeed();
        runtime.clear();
        updatePopulation(null);
        resetChart();
        report("Population cleared.");
    }

    private void loadExperiment() {
        if (!runtime.population().instances().isEmpty()) {
            if (!confirm("Replace this lab's current population with the subtraction experiment?")) return;
            cancelSeed();
            runtime.clear();
        }
        // Everything that affects computation is represented by ordinary sources.
        var values = new ArrayList<ComputationalInstance>();
        for (int i = 0; i <= 9; i++) values.add(runtime.addScalarConstant("Value " + i, i));
        var target = runtime.addScalarConstant("Target", 5);
        var interval = runtime.addScalarConstant("Selector interval", 30);
        var grammarInterval = runtime.addScalarConstant("Grammar interval", 10);
        var rate = runtime.addScalarConstant("Learning rate", new BigDecimal("0.0001"));
        var magnitude = runtime.addScalarConstant("Perturbation", new BigDecimal("0.01"));
        var stimulus = runtime.addIdentityConstant("Experiment stimulus",
                Identity.hash(Material.text("subtraction experiment")));

        var a = runtime.addIdentityNetwork("Selector A", 336, 336, 336);
        var b = runtime.addIdentityNetwork("Selector B", 336, 336, 336);

        var subtract = runtime.addGrammar("Subtract", new Grammar()
                .append(BEGIN_BLOCK).append(DECLARE_INTEGER).append(DECLARE_INTEGER)
                .append(RETURN).append(SUBTRACT).append(READ_SLOT, 0).append(READ_SLOT, 1)
                .append(END_BLOCK));

        // No special evaluator API: the loss is an ordinary independently
        // executing grammar. Its repeated reads are live, like any grammar.
        var loss = runtime.addGrammar("Loss (squared error)", new Grammar()
                .append(BEGIN_BLOCK).append(DECLARE_DECIMAL).append(DECLARE_DECIMAL)
                .append(RETURN).append(MULTIPLY)
                .append(SUBTRACT).append(READ_SLOT, 0).append(READ_SLOT, 1)
                .append(SUBTRACT).append(READ_SLOT, 0).append(READ_SLOT, 1)
                .append(END_BLOCK));

        direct(subtract, INTERVAL, grammarInterval);
        // Initially manual, to produce actual seed publications even if the
        // selectors later choose Subtract or Loss themselves.
        direct(subtract, slot(0), values.get(2));
        direct(subtract, slot(1), values.get(1));

        direct(loss, INTERVAL, grammarInterval);
        direct(loss, slot(0), subtract);
        direct(loss, slot(1), target);

        for (var selector : List.of(a, b)) {
            direct(selector, INTERVAL, interval);
            direct(selector, STIMULUS, stimulus);
            direct(selector, LEARNING_RATE, rate);
            direct(selector, PERTURBATION, magnitude);
            direct(selector, LOSS, loss);
            selector.setLearningEnabled(true);
        }

        pendingSeed = new Seed(subtract, loss, a, b, values.get(2), values.get(1));
        subtract.start();
        loss.start();
        updatePopulation(a);
        chartSource.setValue(loss);
        resetChart();
        refreshMaterial();
        report("Seeding Subtract and Loss with real executions. Selectors will be wired when both publish.");
    }

    private void finishSeed() {
        Seed seed = pendingSeed;
        if (seed == null) return;
        if (!new Port.Binding(Port.Mode.DIRECT, seed.initialA().id()).equals(seed.subtract().port(slot(0)).binding())
                || !new Port.Binding(Port.Mode.DIRECT, seed.initialB().id()).equals(seed.subtract().port(slot(1)).binding())
                || !seed.subtract().running() || !seed.loss().running()) {
            cancelSeed();
            report("Preset seeding interrupted; current bindings were preserved.");
            return;
        }
        if (seed.subtract().output() == null || seed.loss().output() == null) return;
        pendingSeed = null;
        seed.subtract().stop();
        seed.loss().stop();
        seed.subtract().port(slot(0)).bindSelected(seed.a().id());
        seed.subtract().port(slot(1)).bindSelected(seed.b().id());
        var selectedPort = portsTable.getSelectionModel().getSelectedItem();
        if (selectedPort != null) selectPort(selectedPort);
        report("Experiment ready. Start all, then inspect Subtract's slots or change Target. "
                + "Every scalar producer, including parameters and loss, is eligible.");
    }

    private void requireSeedComplete() {
        finishSeed();
        if (pendingSeed != null) throw new IllegalStateException("Wait for the initial grammar publications.");
    }

    private void cancelSeed() {
        pendingSeed = null;
    }

    private static void direct(ComputationalInstance destination, String port,
                               ComputationalInstance source) {
        destination.port(port).bindDirect(source.id());
    }

    private void selectInstance(ComputationalInstance instance) {
        readings.clear();
        portsTable.getSelectionModel().clearSelection();
        portsTable.getItems().setAll(instance == null ? List.of() : instance.ports());
        selectPort(null);

        show(constantControls, instance != null && instance.isConstant());
        show(networkControls, instance != null && instance.isNetwork());
        show(grammarLimitControls, instance != null && instance.kind() == Kind.GRAMMAR);

        instanceId.setText(instance == null ? "" : instance.id().hex());
        definitionId.setText(instance == null ? "" : instance.definition().hex());
        publishedOutput.setText(instance == null || instance.output() == null ? "" : instance.output().toString());
        if (instance == null) {
            instanceDetails.setText("Select a computational instance.");
            executionDetails.setText("");
            learningDetails.setText("");
            show(executionDetails, false);
            show(learningDetails, false);
            return;
        }
        if (instance.isConstant()) {
            constantValue.setText(instance.output() instanceof Identity id
                    ? "hex:" + id.hex() : String.valueOf(instance.output()));
        }
        if (instance.isNetwork()) sampleCount.setText(Integer.toString(instance.learning().samplesPerPhase()));
        if (instance.kind() == Kind.GRAMMAR) {
            operationLimit.setText(Long.toString(instance.limits().maxOperations()));
            timeLimit.setText(Long.toString(instance.limits().timeoutMillis()));
        }
        updateTelemetry();
    }

    private void selectPort(Port port) {
        bindingMode.setDisable(port == null);
        applyBinding.setDisable(port == null);
        portAddress.setDisable(port == null);
        portIdentity.setText(port == null ? "" : "Port ID: " + port.id().hex());
        if (port == null) {
            portDetails.setText("Select a port to wire it.");
            bindingMode.setValue(Port.Mode.UNBOUND);
            updateBindingChoices(null);
            return;
        }
        bindingMode.setValue(port.binding().mode());
        updateBindingChoices(port.binding().source());
        updatePortDetails(port);
    }

    private void updateBindingChoices(Identity preferred) {
        Port port = portsTable.getSelectionModel().getSelectedItem();
        Port.Mode mode = bindingMode.getValue();
        if (port == null || mode == null || mode == Port.Mode.UNBOUND) {
            bindingSource.getItems().clear();
            bindingSource.setDisable(true);
            return;
        }
        var previous = bindingSource.getValue();
        Identity wanted = preferred == null && previous != null ? previous.id() : preferred;
        OutputType type = mode == Port.Mode.DIRECT ? port.type() : OutputType.IDENTITY;
        var view = runtime.population().view();
        var candidates = view.compatible(type).stream().map(view.instances()::get).toList();
        bindingSource.getItems().setAll(candidates);
        bindingSource.setValue(wanted == null ? null : view.instances().get(wanted));
        if (bindingSource.getValue() != null && !candidates.contains(bindingSource.getValue())) {
            bindingSource.setValue(null);
        }
        bindingSource.setDisable(false);
    }

    private void applyBinding() {
        Port port = portsTable.getSelectionModel().getSelectedItem();
        if (port == null) throw new IllegalStateException("Select a port");
        if (pendingSeed != null) cancelSeed();
        if (bindingMode.getValue() == Port.Mode.UNBOUND) {
            port.unbind();
        } else {
            var source = bindingSource.getValue();
            if (source == null) throw new IllegalArgumentException("Select a source");
            if (bindingMode.getValue() == Port.Mode.DIRECT) port.bindDirect(source.id());
            else port.bindSelected(source.id());
        }
        updateTelemetry();
        report("Binding updated: " + selected().name() + " / " + port.name());
    }

    private void updatePopulation(ComputationalInstance preferred) {
        var previous = populationTable.getSelectionModel().getSelectedItem();
        var previousPlot = chartSource.getValue();
        // Presentation order only; proximity selection always uses the
        // population's unsigned-ID-ordered compatible candidates.
        List<ComputationalInstance> instances = runtime.population().instances().stream()
                .sorted(java.util.Comparator.comparing(ComputationalInstance::isConstant))
                .toList();
        populationTable.getItems().setAll(instances);
        if (preferred != null && instances.contains(preferred)) {
            populationTable.getSelectionModel().select(preferred);
            populationTable.scrollTo(preferred);
        } else if (previous != null && instances.contains(previous)) {
            populationTable.getSelectionModel().select(previous);
        } else {
            populationTable.getSelectionModel().clearSelection();
            selectInstance(null);
        }
        var scalars = instances.stream().filter(i -> i.outputType() == OutputType.SCALAR).toList();
        chartSource.getItems().setAll(scalars);
        chartSource.setValue(scalars.contains(previousPlot) ? previousPlot : null);
        var port = portsTable.getSelectionModel().getSelectedItem();
        if (port != null) updateBindingChoices(port.binding().source());
        updateTelemetry();
    }

    public void refresh() {
        refreshMaterial();
        updatePopulation(null);
    }

    private void refreshMaterial() {
        List<IdentityGraph.Entry> entries = graph.entries();
        var oldMaterial = material.getValue();
        var oldGrammar = registeredGrammar.getValue();
        material.getItems().setAll(entries);
        registeredGrammar.getItems().setAll(entries.stream()
                .filter(e -> e.kind().equals("grammar"))
                .toList());
        if (material.getItems().contains(oldMaterial)) material.setValue(oldMaterial);
        if (registeredGrammar.getItems().contains(oldGrammar)) registeredGrammar.setValue(oldGrammar);
    }

    private Port.Reading reading(Port port) {
        var result = readings.get(port);
        return result == null ? port.inspect() : result;
    }

    private void updateTelemetry() {
        var view = runtime.population().view();
        populationInfo.setText(view.instances().size() + " sources  |  "
                + view.scalars().size() + " scalar  |  " + view.identities().size() + " identity");
        populationTable.refresh();

        var instance = populationTable.getSelectionModel().getSelectedItem();
        if (instance != null) {
            readings.clear();
            for (var port : instance.ports()) readings.put(port, port.inspect());
            portsTable.refresh();

            String structure = instance.isNetwork()
                    ? "  |  " + Arrays.toString(instance.layers()) + "  |  " + instance.weightCount() + " weights"
                    : instance.kind() == Kind.COMPOSITOR ? "  |  arity " + instance.arity() : "";
            instanceDetails.setText(instance.name() + " — " + label(instance.kind()) + structure
                    + "  |  " + instance.status());
            Object output = instance.output();
            String text = output == null ? "Unavailable" : output.toString();
            if (!publishedOutput.getText().equals(text)) publishedOutput.setText(text);
            var execution = instance.lastExecution();
            show(executionDetails, execution != null);
            executionDetails.setText(execution == null ? "" : "Last execution: " + execution.outcome()
                    + "  |  " + execution.operations() + " operations  |  "
                    + shortNumber(execution.elapsedMillis()) + " ms  |  " + execution.message());
            var learner = instance.learning();
            show(learningDetails, learner != null);
            learningDetails.setText(learner == null ? "" :
                    "Learning " + (learner.enabled() ? "enabled" : "disabled") + " — " + learner.phase()
                            + "  |  " + learner.iterations() + " pairs, " + learner.observations() + " loss events"
                            + "  |  samples " + learner.samples() + "/" + learner.samplesPerPhase()
                            + "\nLatest loss: " + shortNumber(learner.latestLoss())
                            + "  |  L+: " + shortNumber(learner.positiveLoss())
                            + "  |  L−: " + shortNumber(learner.negativeLoss())
                            + "  |  rate: " + shortNumber(learner.learningRate())
                            + "  |  magnitude: " + shortNumber(learner.perturbation())
                            + "\n" + learner.status());
            var port = portsTable.getSelectionModel().getSelectedItem();
            if (port != null) updatePortDetails(port);
        }
        updateChart();
    }

    private void updatePortDetails(Port port) {
        Port.Reading live = reading(port);
        Port.Reading last = port.lastRead();
        portDetails.setText(port.name() + ": " + live.status()
                + " — " + sourceName(live.source()) + " → " + format(live.value())
                + "\nLast consumed: " + (last == null ? "not read yet"
                : sourceName(last.source()) + " → " + format(last.value()))
                + "  |  " + port.selectionChanges() + " source changes");
    }

    private void resetChart() {
        chartSeries.getData().clear();
        chartStart = System.nanoTime();
        chartSequence = -1;
        chartValue.setText("Waiting for a scalar publication.");
    }

    private void updateChart() {
        var instance = chartSource.getValue();
        if (instance == null) {
            chartValue.setText("Select a scalar source to observe.");
            return;
        }
        var publication = instance.publication();
        if (publication == null) {
            chartValue.setText("Waiting for " + instance.name());
            return;
        }
        chartValue.setText(instance.name() + ": " + format(publication.value()));
        if (publication.sequence() != chartSequence && publication.value() instanceof Number n
                && Double.isFinite(n.doubleValue())) {
            double seconds = (System.nanoTime() - chartStart) / 1e9;
            chartSeries.getData().add(new XYChart.Data<>(seconds, n.doubleValue()));
            chartSequence = publication.sequence();
            if (chartSeries.getData().size() > 300) chartSeries.getData().remove(0);
        }
    }

    private String describeBinding(Port.Binding binding) {
        return switch (binding.mode()) {
            case UNBOUND -> "Unbound";
            case DIRECT -> "Direct: " + sourceName(binding.source());
            case SELECTED -> "Via: " + sourceName(binding.source());
        };
    }

    private String sourceName(Identity id) {
        if (id == null) return "—";
        var source = runtime.population().get(id);
        return source == null ? "Removed [" + id.hex().substring(0, 8) + "]" : source.name() + " [" + id.hex().substring(0, 8) + "]";
    }

    private ComputationalInstance selected() {
        var instance = populationTable.getSelectionModel().getSelectedItem();
        if (instance == null) throw new IllegalStateException("Select a computational instance.");
        return instance;
    }

    private static String format(Object output) {
        if (output == null) return "Unavailable";
        if (output instanceof Identity id) return id.hex().substring(0, 16) + "…";
        if (output instanceof Double value) return shortNumber(value);
        return output.toString();
    }

    private static String shortNumber(double value) {
        return Double.isFinite(value) ? String.format("%.5g", value) : "—";
    }

    private static String label(Kind kind) {
        return switch (kind) {
            case SCALAR_CONSTANT -> "Scalar constant";
            case IDENTITY_CONSTANT -> "Identity constant";
            case SCALAR_NETWORK -> "Scalar network";
            case IDENTITY_NETWORK -> "Identity network";
            case GRAMMAR -> "Grammar";
            case COMPOSITOR -> "Compositor";
        };
    }

    private static void configureEntries(ComboBox<IdentityGraph.Entry> box) {
        box.setCellFactory(list -> new ListCell<>() {
            @Override protected void updateItem(IdentityGraph.Entry entry, boolean empty) {
                super.updateItem(entry, empty);
                setText(empty || entry == null ? null : entry.label() + " [" + entry.id().hex().substring(0, 10) + "]");
            }
        });
        box.setButtonCell(new ListCell<>() {
            @Override protected void updateItem(IdentityGraph.Entry entry, boolean empty) {
                super.updateItem(entry, empty);
                setText(empty || entry == null ? null : entry.label() + " [" + entry.id().hex().substring(0, 10) + "]");
            }
        });
    }

    private static TextField readonlyField() {
        var field = new TextField();
        field.setEditable(false);
        return field;
    }

    private static void copy(String value) {
        var content = new ClipboardContent();
        content.putString(value);
        Clipboard.getSystemClipboard().setContent(content);
    }

    private static void show(Region element, boolean visible) {
        element.setVisible(visible);
        element.setManaged(visible);
    }

    private static Label heading(String text) {
        var label = new Label(text);
        label.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");
        return label;
    }

    private static VBox field(String name, Control control) {
        control.setMaxWidth(Double.MAX_VALUE);
        return new VBox(3, new Label(name), control);
    }

    private static FlowPane buttons(Button... buttons) { return new FlowPane(5, 5, buttons); }

    private static ScrollPane scroll(Region content) {
        var result = new ScrollPane(content);
        result.setFitToWidth(true);
        result.setPannable(false);
        result.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        return result;
    }

    private static <T> TableColumn<T, String> column(String header, Function<T, String> value, double width) {
        var column = new TableColumn<T, String>(header);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        column.setCellFactory(ignored -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item);
                if (empty || item == null) setTooltip(null);
                else {
                    Tooltip tip = getTooltip();
                    if (tip == null) setTooltip(new Tooltip(item));
                    else tip.setText(item);
                }
            }
        });
        column.setPrefWidth(width);
        return column;
    }

    private boolean confirm(String message) {
        return new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.OK, ButtonType.CANCEL)
                .showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    @FunctionalInterface private interface Operation { void run() throws Exception; }

    private Button action(String label, Operation operation) {
        var button = new Button(label);
        button.setOnAction(event -> {
            try {
                operation.run();
            } catch (Exception error) {
                report("Error: " + (error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage()));
            }
        });
        return button;
    }

    private void report(String text) { status.setText(text); }

    @Override public void close() {
        monitor.stop();
        runtime.close();
    }
}
