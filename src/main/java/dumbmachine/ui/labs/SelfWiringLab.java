package dumbmachine.ui.labs;

import dumbmachine.core.*;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.application.Platform;
import javafx.geometry.Orientation;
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
import java.util.function.Consumer;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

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
    private final List<LiveColumn<ComputationalInstance>> instanceColumns = new ArrayList<>();
    private final List<LiveColumn<Port>> portColumns = new ArrayList<>();
    private final ExecutorService commands = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "wiring-lab-commands"); t.setDaemon(true); return t;
    });
    private final ScheduledExecutorService sampler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "wiring-lab-telemetry"); t.setDaemon(true); return t;
    });
    private volatile boolean monitoring, closed;
    private boolean busy, stopQueued;
    private boolean fitNextGraph;
    private final AtomicBoolean materialQueued = new AtomicBoolean();
    private volatile ComputationalInstance observed;
    private ComputationalInstance pendingConstantText;
    private volatile Telemetry newest;
    private Telemetry rendered;
    private record InstanceSample(ComputationalInstance.Publication publication, String output, String full,
                                  String status, String hz, String count, String iterations,
                                  String details, String execution, String learning) {}
    private record PortSample(Port.Reading live, String binding, String source, String value,
                              String distance, String changes, String details) {}
    private record Telemetry(Map<Identity, InstanceSample> instances, Map<Port, PortSample> ports,
                             WiringGraphView.Graph graph, String count) {}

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
    private final TextField numericLimit = new TextField(Integer.toString(GrammarExecutor.DEFAULT_NUMERIC_DIGITS));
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
    private final ScalarHistoryView history = new ScalarHistoryView();
    private final WiringGraphView wiringGraph = new WiringGraphView(this::selectGraphNode);
    private final Tab graphTab = new Tab("Node graph");
    private final Tab tableTab = new Tab("Population table");
    private final Tab historyTab = new Tab("Scalar history");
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
                        action("Start all", () -> { requireSeedComplete(); command("Starting population", runtime::startAll, "Population started."); }),
                        action("Stop all", () -> { stopAll(); }),
                        action("Clear population", this::clearPopulation)));
        header.setPadding(new Insets(0, 0, 10, 0));
        setTop(header);

        var split = new SplitPane(scroll(buildCreator()), buildInspector());
        split.setDividerPositions(0.27);
        setCenter(split);

        refresh();
        monitor = new Timeline(new KeyFrame(Duration.millis(250), e -> {
            finishSeed();
            if (monitoring) updateTelemetry();
            else if (pendingSeed == null) pauseMonitor();
        }));
        monitor.setCycleCount(Timeline.INDEFINITE);
        sampler.scheduleWithFixedDelay(this::sampleTelemetry, 0, 250, TimeUnit.MILLISECONDS);
    }

    private void pauseMonitor() { monitor.pause(); }

    public void setMonitoring(boolean visible) {
        monitoring = visible;
        if (visible) monitor.play();
        else if (pendingSeed == null) pauseMonitor();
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
                buttons(action("Start selected", () -> { requireSeedComplete(); var i = selected(); command("Starting " + i.name(), i::start, "Started " + i.name()); }),
                        action("Stop selected", () -> { cancelSeed(); var i = selected(); command("Stopping " + i.name(), i::stop, "Stopped " + i.name()); })),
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
                buttons(action("Enable", () -> changeSelected(i -> i.setLearningEnabled(true), "Learning enabled")),
                        action("Disable", () -> changeSelected(i -> i.setLearningEnabled(false), "Learning disabled"))),
                field("Observations per phase", sampleCount),
                action("Apply observation count", () -> {
                    int count = Integer.parseInt(sampleCount.getText().strip());
                    changeSelected(i -> i.setSamplesPerPhase(count), "Observation count updated");
                }),
                action("Randomize weights", () -> changeSelected(ComputationalInstance::randomizeWeights, "Weights randomized")));

        grammarLimitControls.getChildren().setAll(
                heading("Grammar execution limits"),
                field("Maximum operations", operationLimit),
                field("Timeout (ms)", timeLimit),
                field("Maximum numeric digits", numericLimit),
                action("Apply limits", () -> {
                    var limits = new GrammarExecutor.Limits(Long.parseLong(operationLimit.getText().strip()),
                            Long.parseLong(timeLimit.getText().strip()), Integer.parseInt(numericLimit.getText().strip()));
                    changeSelected(i -> i.setLimits(limits), "Execution limits updated");
                }));

        show(constantControls, false);
        show(networkControls, false);
        show(grammarLimitControls, false);
        return panel;
    }

    private SplitPane buildInspector() {
        populationTable.getColumns().setAll(
                column(instanceColumns, "Name", ComputationalInstance::name, 130),
                column(instanceColumns, "Type", i -> label(i.kind()), 113),
                column(instanceColumns, "Published output", i -> sampled(i, InstanceSample::output), 150),
                column(instanceColumns, "State", i -> sampled(i, InstanceSample::status), 170),
                column(instanceColumns, "Hz", i -> sampled(i, InstanceSample::hz), 65),
                column(instanceColumns, "Publications", i -> sampled(i, InstanceSample::count), 90),
                column(instanceColumns, "Iterations", i -> sampled(i, InstanceSample::iterations), 85)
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
        ids.addRow(2, new Label("Output"), publishedOutput, action("Copy", () -> {
            var instance = selected();
            var sample = rendered == null ? null : rendered.instances().get(instance.id());
            if (sample != null) copy(sample.full());
        }));
        GridPane.setHgrow(publishedOutput, Priority.ALWAYS);
        GridPane.setHgrow(instanceId, Priority.ALWAYS);
        GridPane.setHgrow(definitionId, Priority.ALWAYS);

        portsTable.getColumns().setAll(
                column(portColumns, "Port", Port::name, 120),
                column(portColumns, "Type", p -> p.type().toString(), 80),
                column(portColumns, "Binding", p -> describeBinding(p.binding()), 135),
                column(portColumns, "Resolved source", p -> sampled(p, PortSample::source), 135),
                column(portColumns, "Live value", p -> sampled(p, PortSample::value), 110),
                column(portColumns, "Distance", p -> sampled(p, PortSample::distance), 70),
                column(portColumns, "Changes", p -> sampled(p, PortSample::changes), 75)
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
        var chartRow = new HBox(7, chartSource, action("Clear plot", this::resetChart));
        HBox.setHgrow(chartSource, Priority.ALWAYS);

        var addressPanel = new TitledPane("Instance addresses and full output", ids);
        addressPanel.setExpanded(false);
        var portAddressPanel = new TitledPane("Port address", new VBox(5, portIdentity, portAddress));
        portAddressPanel.setExpanded(false);
        show(executionDetails, false);
        show(learningDetails, false);

        var selectedOnly = new CheckBox("Selected connections only");
        selectedOnly.selectedProperty().addListener((o, a, b) -> wiringGraph.setFocusOnly(b));
        var tools = buttons(action("Fit", wiringGraph::fit), action("Reset layout", wiringGraph::resetLayout),
                action("Zoom +", () -> wiringGraph.zoom(1.25)), action("Zoom −", () -> wiringGraph.zoom(0.8)));
        var legend = new Label("Solid gray: direct   ·   Teal: last consumed source   ·   Dashed amber: selector");
        legend.setWrapText(true);
        tools.getChildren().add(selectedOnly);
        var graphPanel = new VBox(5, tools, legend, wiringGraph);
        graphPanel.setPadding(new Insets(5));
        VBox.setVgrow(wiringGraph, Priority.ALWAYS);
        var chartPanel = new VBox(6, chartRow, chartValue, history);
        chartPanel.setPadding(new Insets(5));
        VBox.setVgrow(history, Priority.ALWAYS);
        graphTab.setContent(graphPanel);
        tableTab.setContent(populationTable);
        historyTab.setContent(chartPanel);
        var views = new TabPane(graphTab, tableTab, historyTab);
        views.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        views.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            if (b == graphTab && rendered != null) wiringGraph.setGraph(rendered.graph());
            if (b == tableTab) instanceColumns.forEach(LiveColumn::update);
            if (b == historyTab) history.redraw();
        });
        var panel = new VBox(7, instanceDetails, executionDetails, learningDetails,
                heading("Live ports"), portsTable, bindingRow, portDetails, addressPanel, portAddressPanel);
        panel.setPadding(new Insets(6));
        var split = new SplitPane(views, scroll(panel));
        split.setOrientation(Orientation.VERTICAL);
        split.setDividerPositions(0.68);
        return split;
    }

    private void selectGraphNode(Identity id) {
        var instance = id == null ? null : runtime.population().get(id);
        if (instance == null) populationTable.getSelectionModel().clearSelection();
        else populationTable.getSelectionModel().select(instance);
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

    private void createInstance() {
        String label = name.getText().strip(), value = creationValue.getText(), tokens = grammarTokens.getText();
        Kind type = kind.getValue();
        Identity materialId = material.getValue() == null ? null : material.getValue().id();
        Identity grammarId = registeredGrammar.getValue() == null ? null : registeredGrammar.getValue().id();
        submit("Creating " + label, () -> switch (type) {
            case SCALAR_CONSTANT -> runtime.addScalarConstant(label, number(value));
            case IDENTITY_CONSTANT -> runtime.addIdentityConstant(label, materialId == null ? identity(value) : materialId);
            case SCALAR_NETWORK -> runtime.addScalarNetwork(label, hiddenLayers(value));
            case IDENTITY_NETWORK -> runtime.addIdentityNetwork(label, hiddenLayers(value));
            case GRAMMAR -> runtime.addGrammar(label, loadGrammar(grammarId, tokens));
            case COMPOSITOR -> runtime.addCompositor(label, Integer.parseInt(value.strip()));
        }, instance -> {
            updatePopulation(instance);
            refreshMaterial();
            report("Created " + instance + ". Bind its ports before starting.");
        });
    }

    private int[] hiddenLayers(String text) {
        if (text.isBlank()) return new int[0];
        return Arrays.stream(text.split(",")).map(String::strip).mapToInt(Integer::parseInt).toArray();
    }

    private Grammar loadGrammar(Identity registered, String tokens) throws Exception {
        if (registered != null) {
            return Grammar.fromBytes(Files.readAllBytes(graph.materialPath(registered)));
        }
        var elements = new ArrayList<Grammar.Element>();
        for (String part : tokens.strip().split("\\s+")) {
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
        if (text.strip().equalsIgnoreCase("NaN") || text.strip().equalsIgnoreCase("saturation")) return Saturation.SCALAR;
        return new BigDecimal(text.strip(), GrammarExecutor.PRECISION);
    }

    private static Identity identity(String text) {
        if (text.startsWith("hex:")) return Identity.fromHex(text.substring(4).strip());
        return Identity.hash(Material.text(text));
    }

    private void publishConstant() {
        var instance = selected();
        pendingConstantText = null;
        String text = constantValue.getText();
        command("Publishing " + instance.name(), () -> instance.setConstant(instance.outputType() == OutputType.SCALAR
                ? number(text) : identity(text)), "Published value for " + instance.name());
    }

    private void createAddressConstant() {
        var instance = selected();
        createAddress("Address of " + instance.name(), instance.id());
    }

    private void createPortAddressConstant() {
        Port port = portsTable.getSelectionModel().getSelectedItem();
        if (port == null) throw new IllegalStateException("Select a port");
        createAddress("Address of " + selected().name() + " / " + port.name(), port.id());
    }

    private void createAddress(String label, Identity id) {
        submit("Creating address", () -> runtime.addIdentityConstant(label, id), address -> {
            updatePopulation(address); refreshMaterial();
            report("Published address as an ordinary identity source.");
        });
    }

    private void removeSelected() {
        cancelSeed();
        var instance = selected();
        submit("Removing " + instance.name(), () -> { runtime.remove(instance.id()); return null; }, unused -> {
            updatePopulation(null);
            report("Removed " + instance.name() + ". Direct bindings to it are now unavailable.");
        });
    }

    private void clearPopulation() {
        if (runtime.population().instances().isEmpty()) return;
        if (!confirm("Remove all running instances and their learned weights from this lab? "
                + "Registered definitions and other Lab 1 material will remain.")) return;
        cancelSeed();
        submit("Clearing population", () -> { runtime.clear(); return null; }, unused -> {
            updatePopulation(null); resetChart(); report("Population cleared.");
        });
    }

    private void loadExperiment() {
        if (!runtime.population().instances().isEmpty()
                && !confirm("Replace this lab's current population with the subtraction experiment?")) return;
        cancelSeed();
        submit("Creating subtraction experiment", this::buildExperiment, seed -> {
            pendingSeed = seed;
            monitor.play();
            updatePopulation(seed.a());
            fitNextGraph = true;
            chartSource.setValue(seed.loss());
            resetChart(); refreshMaterial();
            report("Seeding Subtract and Loss with real executions. Selectors will be wired when both publish.");
        });
    }

    private Seed buildExperiment() {
        runtime.clear();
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

        subtract.start();
        loss.start();
        return new Seed(subtract, loss, a, b, values.get(2), values.get(1));
    }

    private void finishSeed() {
        Seed seed = pendingSeed;
        if (seed == null || busy) return;
        if (!new Port.Binding(Port.Mode.DIRECT, seed.initialA().id()).equals(seed.subtract().port(slot(0)).binding())
                || !new Port.Binding(Port.Mode.DIRECT, seed.initialB().id()).equals(seed.subtract().port(slot(1)).binding())
                || !seed.subtract().running() || !seed.loss().running()) {
            cancelSeed();
            report("Preset seeding interrupted; current bindings were preserved.");
            return;
        }
        if (seed.subtract().output() == null || seed.loss().output() == null) return;
        pendingSeed = null;
        submit("Finishing experiment seeding", () -> {
            seed.subtract().stop();
            seed.loss().stop();
            seed.subtract().port(slot(0)).bindSelected(seed.a().id());
            seed.subtract().port(slot(1)).bindSelected(seed.b().id());
            return null;
        }, unused -> {
            var selectedPort = portsTable.getSelectionModel().getSelectedItem();
            if (selectedPort != null) selectPort(selectedPort);
            report("Experiment ready. Start all, then inspect Subtract's slots or change Target. "
                    + "Every scalar producer, including parameters and loss, is eligible.");
        });
    }

    private void requireSeedComplete() {
        finishSeed();
        if (pendingSeed != null || busy) throw new IllegalStateException("Wait for the current operation to finish.");
    }

    private void cancelSeed() {
        pendingSeed = null;
    }

    private static void direct(ComputationalInstance destination, String port,
                               ComputationalInstance source) {
        destination.port(port).bindDirect(source.id());
    }

    private void selectInstance(ComputationalInstance instance) {
        observed = instance;
        pendingConstantText = null;
        wiringGraph.select(instance == null ? null : instance.id());
        portsTable.getSelectionModel().clearSelection();
        portsTable.getItems().setAll(instance == null ? List.of() : instance.ports());
        portColumns.forEach(c -> c.retain(portsTable.getItems()));
        selectPort(null);

        show(constantControls, instance != null && instance.isConstant());
        show(networkControls, instance != null && instance.isNetwork());
        show(grammarLimitControls, instance != null && instance.kind() == Kind.GRAMMAR);

        instanceId.setText(instance == null ? "" : instance.id().hex());
        definitionId.setText(instance == null ? "" : instance.definition().hex());
        publishedOutput.setText(instance == null ? "" : sampled(instance, InstanceSample::full));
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
                    ? "hex:" + id.hex() : sampled(instance, InstanceSample::full));
            if (instance.outputType() == OutputType.SCALAR && constantValue.getText().equals("—")) {
                constantValue.clear();
                pendingConstantText = instance;
            }
        }
        if (instance.isNetwork()) sampleCount.setText(Integer.toString(instance.learning().samplesPerPhase()));
        if (instance.kind() == Kind.GRAMMAR) {
            operationLimit.setText(Long.toString(instance.limits().maxOperations()));
            timeLimit.setText(Long.toString(instance.limits().timeoutMillis()));
            numericLimit.setText(Integer.toString(instance.limits().maxNumericDigits()));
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
        portColumns.forEach(LiveColumn::update);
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
        if (busy || stopQueued) throw new IllegalStateException("Wait for the current operation to finish.");
        if (pendingSeed != null) cancelSeed();
        if (bindingMode.getValue() == Port.Mode.UNBOUND) {
            port.unbind();
        } else {
            var source = bindingSource.getValue();
            if (source == null) throw new IllegalArgumentException("Select a source");
            if (bindingMode.getValue() == Port.Mode.DIRECT) port.bindDirect(source.id());
            else port.bindSelected(source.id());
        }
        portColumns.forEach(LiveColumn::update);
        updatePortDetails(port);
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
        if (populationTable.getItems().equals(instances)) {
            if (preferred != null && instances.contains(preferred)) populationTable.getSelectionModel().select(preferred);
            return;
        }
        populationTable.getItems().setAll(instances);
        instanceColumns.forEach(c -> c.retain(instances));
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
        if (!materialQueued.compareAndSet(false, true) || closed) return;
        commands.execute(() -> {
            try {
                var entries = graph.entries();
                Platform.runLater(() -> { materialQueued.set(false); if (!closed) applyMaterial(entries); });
            } catch (Exception error) {
                Platform.runLater(() -> { materialQueued.set(false); if (!closed) report("Material refresh failed: " + error.getMessage()); });
            }
        });
    }

    private void applyMaterial(List<IdentityGraph.Entry> entries) {
        var oldMaterial = material.getValue();
        var oldGrammar = registeredGrammar.getValue();
        material.getItems().setAll(entries);
        registeredGrammar.getItems().setAll(entries.stream()
                .filter(e -> e.kind().equals("grammar"))
                .toList());
        if (material.getItems().contains(oldMaterial)) material.setValue(oldMaterial);
        if (registeredGrammar.getItems().contains(oldGrammar)) registeredGrammar.setValue(oldGrammar);
    }

    /** Only immutable snapshots cross to the JavaFX thread. No resolution scans or
     * network locks are taken by table cells or graph drawing. Latest sample wins. */
    private void sampleTelemetry() {
        if (!monitoring || closed) return;
        try {
            var view = runtime.population().view();
            var nodes = new ArrayList<WiringGraphView.Node>();
            var edges = new ArrayList<WiringGraphView.Edge>();
            var stats = new LinkedHashMap<Identity, InstanceSample>();
            var ports = new LinkedHashMap<Port, PortSample>();
            var selected = observed;
            for (var instance : view.instances().values()) {
                var publication = instance.publication();
                Object value = publication == null ? null : publication.value();
                String state = instance.status();
                String full = value == null ? "" : value.toString();
                String output = format(value, full);
                String structure = instance.isNetwork()
                        ? "  |  " + Arrays.toString(instance.layers()) + "  |  " + instance.weightCount() + " weights"
                        : instance.kind() == Kind.COMPOSITOR ? "  |  arity " + instance.arity() : "";
                var execution = instance.lastExecution();
                var learner = instance.learning();
                stats.put(instance.id(), new InstanceSample(publication, output, full, state,
                        instance.isConstant() ? "—" : shortNumber(instance.firingsPerSecond()),
                        Long.toString(instance.firings()), learner == null ? "—" : Long.toString(learner.iterations()),
                        instance.name() + " — " + label(instance.kind()) + structure + "  |  " + state,
                        execution == null ? "" : "Last execution: " + execution.outcome()
                                + "  |  " + execution.operations() + " operations  |  "
                                + shortNumber(execution.elapsedMillis()) + " ms  |  " + execution.message(),
                        learner == null ? "" : "Learning " + (learner.enabled() ? "enabled" : "disabled")
                                + " — " + learner.phase() + "  |  " + learner.iterations() + " pairs, "
                                + learner.observations() + " loss events  |  samples " + learner.samples() + "/" + learner.samplesPerPhase()
                                + "\nLatest loss: " + shortNumber(learner.latestLoss()) + "  |  L+: " + shortNumber(learner.positiveLoss())
                                + "  |  L−: " + shortNumber(learner.negativeLoss()) + "  |  rate: " + shortNumber(learner.learningRate())
                                + "  |  magnitude: " + shortNumber(learner.perturbation()) + "\n" + learner.status()));
                nodes.add(new WiringGraphView.Node(instance.id(), instance.name(), label(instance.kind()), output, state,
                        instance.isConstant(), instance.outputType() == OutputType.IDENTITY, publication != null));
                var allPorts = instance.ports();
                for (int i = 0; i < allPorts.size(); i++) {
                    var port = allPorts.get(i);
                    var binding = port.binding();
                    var last = port.lastRead();
                    if (binding.mode() != Port.Mode.UNBOUND && view.instances().containsKey(binding.source())) {
                        var edgeKind = binding.mode() == Port.Mode.DIRECT
                                ? WiringGraphView.EdgeKind.DIRECT : WiringGraphView.EdgeKind.SELECTOR;
                        edges.add(new WiringGraphView.Edge(binding.source(), instance.id(), port.name(), i, allPorts.size(), edgeKind));
                    }
                    if (binding.mode() == Port.Mode.SELECTED && last != null && binding.equals(last.binding())
                            && last.source() != null && view.instances().containsKey(last.source())) {
                        edges.add(new WiringGraphView.Edge(last.source(), instance.id(), port.name(), i,
                                allPorts.size(), WiringGraphView.EdgeKind.SELECTED_SOURCE));
                    }
                    if (instance == selected) {
                        var live = port.inspect();
                        String source = sourceName(live.source()), display = format(live.value());
                        String changes = Long.toString(port.selectionChanges());
                        ports.put(port, new PortSample(live, describeBinding(live.binding()), source, display,
                                live.distance() < 0 ? "—" : Integer.toString(live.distance()), changes,
                                port.name() + ": " + live.status() + " — " + source + " → " + display
                                        + "\nLast consumed: " + (last == null ? "not read yet" : sourceName(last.source()) + " → " + format(last.value()))
                                        + "  |  " + changes + " source changes"));
                    }
                }
            }
            newest = new Telemetry(Map.copyOf(stats), Map.copyOf(ports),
                    new WiringGraphView.Graph(List.copyOf(nodes), List.copyOf(edges)),
                    view.instances().size() + " sources  |  " + view.scalars().size()
                            + " scalar  |  " + view.identities().size() + " identity");
        } catch (RuntimeException error) {
            // Keep sampling even if a changing population produces an unexpected transient exception.
            System.err.println("Wiring lab telemetry: " + error);
        }
    }

    private String sampled(ComputationalInstance instance, Function<InstanceSample, String> field) {
        var sample = rendered == null ? null : rendered.instances().get(instance.id());
        return sample == null ? "—" : field.apply(sample);
    }

    private String sampled(Port port, Function<PortSample, String> field) {
        var sample = rendered == null ? null : rendered.ports().get(port);
        return sample == null || !sample.live().binding().equals(port.binding()) ? "—" : field.apply(sample);
    }

    private void updateTelemetry() {
        var sample = newest;
        if (sample != null && sample != rendered) {
            rendered = sample;
            populationInfo.setText(sample.count());
            if (graphTab.isSelected()) {
                wiringGraph.setGraph(sample.graph());
                if (fitNextGraph && sample.instances().size() == populationTable.getItems().size()) {
                    wiringGraph.resetLayout();
                    fitNextGraph = false;
                }
            }
            if (tableTab.isSelected()) instanceColumns.forEach(LiveColumn::update);
            portColumns.forEach(LiveColumn::update);
            updateChart();
        }
        var instance = populationTable.getSelectionModel().getSelectedItem();
        if (instance == null) return;
        var info = rendered == null ? null : rendered.instances().get(instance.id());
        if (info == null) {
            instanceDetails.setText(instance.name() + " — " + label(instance.kind()));
            publishedOutput.setText("");
            show(executionDetails, false); show(learningDetails, false);
        } else {
            if (instance == pendingConstantText) {
                if (constantValue.getText().isEmpty()) constantValue.setText(info.full());
                pendingConstantText = null;
            }
            instanceDetails.setText(info.details());
            String displayed = info.full().length() > 1024
                    ? info.full().substring(0, 1024) + "… (Copy for full value)" : info.full();
            if (!publishedOutput.getText().equals(displayed)) publishedOutput.setText(displayed);
            show(executionDetails, !info.execution().isEmpty());
            executionDetails.setText(info.execution());
            show(learningDetails, !info.learning().isEmpty());
            learningDetails.setText(info.learning());
        }
        var port = portsTable.getSelectionModel().getSelectedItem();
        if (port != null) updatePortDetails(port);
    }

    private void updatePortDetails(Port port) {
        String details = sampled(port, PortSample::details);
        portDetails.setText(details.equals("—") ? port.name() + ": " + describeBinding(port.binding()) + " (awaiting sample)" : details);
    }

    private void resetChart() {
        history.clear();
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
        var sample = rendered.instances().get(instance.id());
        var publication = sample == null ? null : sample.publication();
        if (publication == null) {
            chartValue.setText("Waiting for " + instance.name());
            return;
        }
        chartValue.setText(instance.name() + ": " + sample.output());
        if (publication.sequence() != chartSequence && publication.value() instanceof Number n) {
            history.append((System.nanoTime() - chartStart) / 1e9, Saturation.asDouble(n), historyTab.isSelected());
            chartSequence = publication.sequence();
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
        return format(output, output == null ? "" : output.toString());
    }

    private static String format(Object output, String full) {
        if (output == null) return "Unavailable";
        if (Saturation.is(output)) return "SATURATION";
        if (output instanceof Identity id) return id.hex().substring(0, 16) + "…";
        if (output instanceof Double value) return shortNumber(value);
        return full.length() > 48 ? full.substring(0, 45) + "…" : full;
    }

    private static String shortNumber(double value) {
        if (Saturation.isCanonicalScalar(value) || value == Saturation.MAX) return "SATURATION";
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

    private static final class LiveColumn<T> {
        private final Function<T, String> value;
        private final Map<T, ReadOnlyStringWrapper> cells = new LinkedHashMap<>();
        LiveColumn(Function<T, String> value) { this.value = value; }
        ReadOnlyStringWrapper property(T item) {
            return cells.computeIfAbsent(item, key -> new ReadOnlyStringWrapper(value.apply(key)));
        }
        void update() {
            cells.forEach((item, property) -> {
                String next = value.apply(item);
                if (!next.equals(property.get())) property.set(next);
            });
        }
        void retain(List<T> items) { cells.keySet().retainAll(items); }
    }

    private static <T> TableColumn<T, String> column(List<LiveColumn<T>> columns, String header, Function<T, String> value, double width) {
        var column = new TableColumn<T, String>(header);
        var live = new LiveColumn<>(value);
        columns.add(live);
        column.setCellValueFactory(cell -> live.property(cell.getValue()));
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

    private void changeSelected(Consumer<ComputationalInstance> change, String message) {
        var instance = selected();
        command(message + " for " + instance.name(), () -> change.accept(instance), message);
    }

    private void command(String working, Runnable action, String done) {
        submit(working, () -> { action.run(); return null; }, unused -> report(done));
    }

    private <T> void submit(String working, Callable<T> action, Consumer<T> success) {
        if (busy || stopQueued || closed) throw new IllegalStateException("Wait for the current operation to finish.");
        busy = true;
        report(working + "…");
        commands.execute(() -> {
            try {
                T result = action.call();
                Platform.runLater(() -> {
                    busy = false;
                    if (!closed) {
                        try { success.accept(result); }
                        catch (Exception error) { report("Error: " + error.getMessage()); }
                    }
                });
            } catch (Exception error) {
                Platform.runLater(() -> {
                    busy = false;
                    if (!closed) {
                        updatePopulation(null);
                        report("Error: " + (error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage()));
                    }
                });
            }
        });
    }

    private void stopAll() {
        cancelSeed();
        if (stopQueued || closed) return;
        stopQueued = true;
        report("Stopping population…");
        // Interrupt current executions immediately, even if the command queue
        // is constructing another instance; then stop any newly created ones.
        var immediateStop = Thread.ofVirtual().start(() -> runtime.population().instances().forEach(ComputationalInstance::stop));
        commands.execute(() -> {
            try { immediateStop.join(); runtime.stopAll(); }
            catch (InterruptedException interrupted) { Thread.currentThread().interrupt(); runtime.stopAll(); }
            finally {
                Platform.runLater(() -> {
                    stopQueued = false;
                    if (!closed) { cancelSeed(); report("Population stopped."); }
                });
            }
        });
    }

    private void report(String text) { status.setText(text); }

    @Override public void close() {
        closed = true;
        monitoring = false;
        monitor.stop();
        sampler.shutdownNow();
        // Serialize shutdown behind any already-submitted mutation.
        runtime.population().instances().forEach(ComputationalInstance::stop);
        commands.execute(runtime::close);
        commands.shutdown();
        try {
            commands.awaitTermination(5, TimeUnit.SECONDS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }
}
