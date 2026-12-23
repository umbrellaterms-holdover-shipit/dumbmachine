
package dumbmachine.ui;

import com.arcadedb.database.RID;
import dumbmachine.core.DumbMachine;
import dumbmachine.core.RuleGraph;
import dumbmachine.core.ExpansionWorker;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import org.fxmisc.richtext.InlineCssTextArea;

import java.util.*;
import java.util.concurrent.*;

public class DumbmachineApp extends Application {

    private DumbMachine machine;
    private RuleGraph graph;
    private ExpansionWorker worker;

    private final NodeGraph nodeGraph = new NodeGraph();
    private final GraphLayout graphLayout = new GraphLayout();
    private final InlineCssTextArea editor = new InlineCssTextArea();

    private final Label status = new Label();
    private final Label statistics = new Label();
    private final Label inspectorTitle = new Label("Ruleset inspector");

    private final Button expand = new Button("Start");
    private final Button autoLayout = new Button("Auto Layout");

    private final Map<String, RID> identities = new HashMap<>();
    private final Set<String> edgeIds = new HashSet<>();

    private final ConcurrentLinkedQueue<DumbMachine.Discovery>
            discoveries = new ConcurrentLinkedQueue<>();

    private final ExecutorService inspector =
            Executors.newSingleThreadExecutor();

    private volatile String workerStatus = "Ready";

    private long inspectionVersion;
    private AnimationTimer updater;

    @Override
    public void start(Stage stage) throws Exception {
        machine = new DumbMachine();
        graph = machine.getGraph();

        worker = new ExpansionWorker(
                machine,
                discoveries::add,
                message -> workerStatus = message
        );

        configureEditor();
        nodeGraph.setOnSelect(this::inspect);

        SplitPane split = new SplitPane(
                nodeGraph, createInspector()
        );

        split.setDividerPositions(0.72);

        BorderPane root = new BorderPane();
        root.setTop(createToolbar());
        root.setCenter(split);
        root.setBottom(createStatusBar());

        stage.setTitle("DumbMachine V5");
        stage.setScene(new Scene(root, 1400, 850));
        stage.show();

        refreshGraph();
        Platform.runLater(nodeGraph::fit);

        startUpdater();
    }

    // Interface

    private ToolBar createToolbar() {
        expand.setOnAction(e -> {
            if (worker.isRunning()) {
                worker.pause();
            } else {
                worker.start();
            }
        });

        autoLayout.setOnAction(e -> refreshGraph());

        Button fit = new Button("Fit");
        fit.setOnAction(e -> nodeGraph.fit());

        return new ToolBar(expand, autoLayout, fit);
    }

    private VBox createInspector() {
        inspectorTitle.setStyle(
                "-fx-font-size: 16px; -fx-font-weight: bold;"
        );

        VBox panel = new VBox(10, inspectorTitle, editor);

        panel.setPadding(new Insets(12));
        VBox.setVgrow(editor, Priority.ALWAYS);

        return panel;
    }

    private HBox createStatusBar() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox bar = new HBox(10, status, spacer, statistics);
        bar.setPadding(new Insets(6, 10, 6, 10));

        return bar;
    }

    private void configureEditor() {
        editor.setWrapText(true);
        editor.setEditable(false);
        editor.setStyle(
                "-fx-font-family: 'Consolas'; -fx-font-size: 14px;"
        );
    }

    // Live updates

    private void startUpdater() {
        updater = new AnimationTimer() {
            @Override
            public void handle(long now) {
                processDiscoveries();

                status.setText(workerStatus);

                statistics.setText(
                        identities.size() + " rulesets | "
                                + edgeIds.size() + " transformations"
                );

                expand.setText(
                        worker.isRunning() ? "Pause" : "Start"
                );

                autoLayout.setDisable(worker.isRunning());
            }
        };

        updater.start();
    }

    private void processDiscoveries() {
        long deadline = System.nanoTime() + 5_000_000;

        DumbMachine.Discovery discovery;

        while (System.nanoTime() < deadline
                && (discovery = discoveries.poll()) != null) {

            addDiscovery(discovery);
        }
    }

    private void addDiscovery(DumbMachine.Discovery discovery) {
        RID id = discovery.resultingRuleset();

        String identity = id.toString();
        String parent = discovery.rulesetBeingTransformed().toString();
        String transformer = discovery.transformingRuleset().toString();
        String edgeId = discovery.transformation().toString();

        identities.put(identity, id);

        nodeGraph.addNode(
                identity,
                "Ruleset " + id,
                describe(id, discovery.valid()),
                parent,
                getNodeColor(id, discovery.valid())
        );

        if (edgeIds.add(edgeId)) {
            nodeGraph.addEdge(
                    edgeId, parent, identity, transformer
            );
        }
    }

    // Full graph layout

    private void refreshGraph() {
        List<NodeGraph.Node> nodes = new ArrayList<>();
        List<NodeGraph.Edge> edges = new ArrayList<>();

        identities.clear();
        edgeIds.clear();

        for (RID id : graph.getRulesets()) {
            Boolean valid = graph.getValidity(id);

            identities.put(id.toString(), id);

            nodes.add(new NodeGraph.Node(
                    id.toString(),
                    "Ruleset " + id,
                    describe(id, valid),
                    0, 0,
                    getNodeColor(id, valid)
            ));
        }

        for (var transformation : graph.getTransformations()) {
            String id = transformation.id().toString();

            edgeIds.add(id);

            edges.add(new NodeGraph.Edge(
                    id,
                    transformation.rulesetBeingTransformed().toString(),
                    transformation.resultingRuleset().toString(),
                    transformation.transformingRuleset().toString(),
                    List.of()
            ));
        }

        var layout = graphLayout.calculate(nodes, edges);

        nodeGraph.setGraph(layout.nodes(), layout.edges());
    }

    private String describe(RID id, Boolean valid) {
        if (id.equals(machine.getRoot())) return "Root";
        if (valid == null) return "Untested";

        return valid ? "Valid" : "Invalid";
    }

    private Color getNodeColor(RID id, Boolean valid) {
        return switch (describe(id, valid)) {
            case "Root" -> Color.web("#69479a");
            case "Valid" -> Color.web("#28634f");
            case "Invalid" -> Color.web("#993d48");
            default -> Color.web("#475569");
        };
    }

    // Inspector

    private void inspect(String identity) {
        long version = ++inspectionVersion;

        RID id = identities.get(identity);

        if (id == null) {
            editor.clear();
            inspectorTitle.setText("Ruleset inspector");
            return;
        }

        inspectorTitle.setText("Ruleset " + id);
        editor.replaceText("Loading...");

        inspector.submit(() -> {
            try {
                String source = graph.getRuleset(id);

                List<DumbMachine.Classification> colors =
                        Boolean.TRUE.equals(graph.getValidity(id))
                                ? machine.classify(id, source)
                                : List.of();

                Platform.runLater(() -> {
                    if (version != inspectionVersion) return;

                    editor.replaceText(source);

                    for (var classification : colors) {
                        editor.setStyle(
                                classification.start(),
                                classification.end(),
                                "-fx-fill: " + classification.color() + ";"
                        );
                    }
                });

            } catch (Exception e) {
                Platform.runLater(() -> {
                    if (version == inspectionVersion) {
                        editor.replaceText(
                                "Inspection failed: " + e.getMessage()
                        );
                    }
                });
            }
        });
    }

    @Override
    public void stop() throws Exception {
        if (updater != null) updater.stop();

        if (worker != null) {
            worker.pause();
            worker.awaitStopped();
        }

        inspector.shutdownNow();
        inspector.awaitTermination(Long.MAX_VALUE, TimeUnit.NANOSECONDS);

        if (machine != null) machine.close();
    }
}
