
package dumbmachine.ui;

import com.arcadedb.database.RID;
import dumbmachine.core.DumbMachine;
import dumbmachine.core.RuleGraph;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import org.fxmisc.richtext.InlineCssTextArea;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DumbmachineApp extends Application {

    private DumbMachine machine;
    private RuleGraph graph;

    private final NodeGraph nodeGraph = new NodeGraph();
    private final GraphLayout graphLayout = new GraphLayout();

    private final InlineCssTextArea editor =
            new InlineCssTextArea();

    private final ComboBox<RID> transformingRuleset =
            new ComboBox<>();

    private final ComboBox<RID> rulesetBeingTransformed =
            new ComboBox<>();

    private final Label status = new Label();
    private final Label inspectorTitle = new Label("Ruleset inspector");

    private final Map<String, RID> identities = new HashMap<>();

    @Override
    public void start(Stage stage) throws Exception {

        machine = new DumbMachine();
        graph = machine.getGraph();

        configureEditor();

        nodeGraph.setOnSelect(this::inspect);

        SplitPane split = new SplitPane(
                nodeGraph,
                createInspector()
        );

        split.setDividerPositions(0.72);

        BorderPane root = new BorderPane();

        root.setTop(createToolbar());
        root.setCenter(split);
        root.setBottom(status);

        status.setPadding(new Insets(6, 10, 6, 10));

        stage.setTitle("DumbMachine V5");
        stage.setScene(new Scene(root, 1400, 850));
        stage.show();

        refreshGraph();

        Platform.runLater(nodeGraph::fit);
    }

    // Interface construction

    private ToolBar createToolbar() {

        Button autoLayout = new Button("Auto Layout");
        autoLayout.setOnAction(e -> refreshGraph());

        Button fit = new Button("Fit");
        fit.setOnAction(e -> nodeGraph.fit());

        Button refresh = new Button("Refresh");
        refresh.setOnAction(e -> refreshGraph());

        return new ToolBar(
                autoLayout,
                fit,
                refresh
        );
    }

    private VBox createInspector() {

        inspectorTitle.setStyle(
                "-fx-font-size: 16px; -fx-font-weight: bold;"
        );

        transformingRuleset.setMaxWidth(Double.MAX_VALUE);
        rulesetBeingTransformed.setMaxWidth(Double.MAX_VALUE);

        transformingRuleset.setValue(machine.getRoot());
        transformingRuleset.setDisable(true);

        Button apply = new Button("Apply Transformation");

        apply.setMaxWidth(Double.MAX_VALUE);
        apply.setOnAction(e -> applyTransformation());

        VBox panel = new VBox(
                10,
                inspectorTitle,
                editor,
                new Separator(),
                new Label("Transforming ruleset"),
                transformingRuleset,
                new Label("Ruleset being transformed"),
                rulesetBeingTransformed,
                apply
        );

        panel.setPadding(new Insets(12));

        VBox.setVgrow(editor, Priority.ALWAYS);

        return panel;
    }

    private void configureEditor() {

        editor.setWrapText(true);
        editor.setEditable(false);

        editor.setStyle(
                "-fx-font-family: 'Consolas';"
                        + "-fx-font-size: 14px;"
        );
    }

    // Database to visual graph

    private void refreshGraph() {

        List<NodeGraph.Node> nodes = new ArrayList<>();
        List<NodeGraph.Edge> edges = new ArrayList<>();

        List<RID> rulesets = graph.getRulesets();

        identities.clear();

        for (RID id : rulesets) {

            machine.validate(id);

            identities.put(id.toString(), id);

            nodes.add(new NodeGraph.Node(
                    id.toString(),
                    "Ruleset " + id,
                    describe(id),
                    0,
                    0,
                    getNodeColor(id)
            ));
        }

        for (var transformation : graph.getTransformations()) {

            edges.add(new NodeGraph.Edge(
                    transformation.rulesetBeingTransformed().toString(),
                    transformation.resultingRuleset().toString(),
                    transformation.transformingRuleset().toString(),
                    List.of()
            ));
        }

        var layout = graphLayout.calculate(nodes, edges);

        nodeGraph.setGraph(
                layout.nodes(),
                layout.edges()
        );

        refreshSelectors(rulesets);

        status.setText(
                nodes.size() + " rulesets | "
                        + edges.size() + " transformations"
        );
    }

    private void refreshSelectors(List<RID> rulesets) {

        RID previous = rulesetBeingTransformed.getValue();

        transformingRuleset.getItems().setAll(rulesets);
        transformingRuleset.setValue(machine.getRoot());

        rulesetBeingTransformed.getItems().setAll(rulesets);

        if (previous != null && rulesets.contains(previous)) {
            rulesetBeingTransformed.setValue(previous);
        } else {
            rulesetBeingTransformed.setValue(machine.getRoot());
        }
    }

    private String describe(RID id) {

        if (id.equals(machine.getRoot())) return "Root";

        Boolean valid = graph.getValidity(id);

        if (valid == null) return "Untested";

        return valid ? "Valid" : "Invalid";
    }

    private Color getNodeColor(RID id) {

        return switch (describe(id)) {
            case "Root" -> Color.web("#69479a");
            case "Valid" -> Color.web("#28634f");
            case "Invalid" -> Color.web("#993d48");
            default -> Color.web("#475569");
        };
    }

    // Ruleset inspection

    private void inspect(String identity) {

        RID id = identities.get(identity);

        if (id == null) {
            editor.clear();
            inspectorTitle.setText("Ruleset inspector");
            return;
        }

        inspectorTitle.setText("Ruleset " + id);

        rulesetBeingTransformed.setValue(id);

        String source = graph.getRuleset(id);

        editor.replaceText(source);

        renderColors(id, source);
    }

    private void renderColors(RID id, String source) {

        editor.setStyle(
                0,
                source.length(),
                "-fx-fill: black;"
        );

        if (!machine.validate(id)) return;

        try {

            for (var classification : machine.classify(id, source)) {

                editor.setStyle(
                        classification.start(),
                        classification.end(),
                        "-fx-fill: " + classification.color() + ";"
                );
            }

        } catch (RuntimeException e) {
            status.setText("Classification failed: " + e.getMessage());
        }
    }

    // Transformation

    private void applyTransformation() {

        RID target = rulesetBeingTransformed.getValue();

        if (target == null) return;

        var results = machine.expand(target);

        refreshGraph();

        status.setText(
                results.size() + " candidates generated | "
                        + graph.getRulesets().size() + " total rulesets"
        );
    }

    @Override
    public void stop() {
        if (machine != null) {
            machine.close();
        }
    }
}
