
package dumbmachine.ui.labs;

import dumbmachine.core.Identity;
import dumbmachine.core.IdentityGraph;
import dumbmachine.core.Material;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.stage.FileChooser;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class IdentityLab extends BorderPane implements AutoCloseable {

    private final IdentityGraph graph;
    private Material tokenizer;

    private final ExecutorService fileWorker =
            Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "identity-file");
                t.setDaemon(true);
                return t;
            });

    private final TableView<IdentityGraph.Entry> population = new TableView<>();
    private final ListView<Material.Token> tokens = new ListView<>();
    private final TextArea input = new TextArea();
    private final TextField number = new TextField("42");
    private final TextField index = new TextField("0");
    private final TextArea detail = new TextArea();
    private final TextArea probe = new TextArea();
    private final GridPane bits = new GridPane();
    private final Label status = new Label();
    private final Label counts = new Label();
    private final CheckBox showInactive = new CheckBox("Show inactive");

    private final Path tokenizerPath = Path.of("data/tokenizer.json");

    private List<IdentityGraph.Entry> active = List.of();

    public IdentityLab(IdentityGraph graph) {
        this.graph = graph;

        input.setId("material-input");
        number.setId("number-input");
        index.setId("index-input");
        population.setId("population");
        tokens.setId("tokens");
        probe.setId("probe");
        detail.setId("identity-detail");
        bits.setId("identity-bits");
        showInactive.setId("show-inactive");

        Label title = new Label("Identity playground");
        title.setStyle("-fx-font-size: 23px; -fx-font-weight: bold;");

        status.setWrapText(true);
        counts.setStyle("-fx-font-size: 13px;");

        var header = new VBox(5, title, counts, status);
        header.setPadding(new Insets(12));

        var inputs = inputPanel();
        var registry = populationPanel();

        var split = new SplitPane(inputs, registry);
        split.setDividerPositions(0.39);

        setTop(header);
        setCenter(split);

        refresh();

        status.setText(Files.isRegularFile(tokenizerPath)
                ? "Tokenizer ready at " + tokenizerPath
                : "Add your existing data/tokenizer.json to enable subword tokenization. Other inputs work now.");
    }

    private ScrollPane inputPanel() {
        input.setPromptText("Enter text, source code, or any UTF-8 material");
        input.setWrapText(true);
        input.setPrefRowCount(4);

        var text = action("Hash text", () ->
                introduce(
                        Material.text(input.getText()),
                        "text",
                        shortLabel(input.getText())
                ));

        var tokenize = action("Tokenize & register", this::tokenize);

        tokens.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        tokens.setPrefHeight(190);

        tokens.setCellFactory(ignored -> new ListCell<>() {
            @Override
            protected void updateItem(Material.Token token, boolean empty) {
                super.updateItem(token, empty);

                setText(empty || token == null
                        ? null
                        : token.position() + "  "
                        + token.surface()
                        + "  [" + token.vocabularyId() + "]  "
                        + token.identity().hex().substring(0, 16) + "…");
            }
        });

        tokens.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, selected) -> {
                    if (selected != null) {
                        showIdentity(
                                selected.identity(),
                                "Token: " + selected.surface()
                        );
                    }
                });

        var combineTokens = action("Combine all tokens", () ->
                combine(tokens.getItems().stream()
                        .map(Material.Token::identity)
                        .toList()));

        var combineSelected = action("Combine selected tokens", () ->
                combine(tokens.getSelectionModel()
                        .getSelectedItems().stream()
                        .map(Material.Token::identity)
                        .toList()));

        var file = new Button("Import file");

        file.setOnAction(event -> {
            var chooser = new FileChooser();

            var selected = chooser.showOpenDialog(
                    getScene().getWindow()
            );

            if (selected != null) {
                importFile(selected.toPath(), file);
            }
        });

        number.setPromptText("int or float");

        var integer = action("Hash int", () -> {
            int value = Integer.parseInt(number.getText().strip());

            introduce(
                    Material.integer(value),
                    "int",
                    Integer.toString(value)
            );
        });

        var floating = action("Hash float", () -> {
            float value = Float.parseFloat(number.getText().strip());

            introduce(
                    Material.floating(value),
                    "float",
                    Float.toString(value)
            );
        });

        var panel = new VBox(
                10,
                heading("Material"),
                input,
                new FlowPane(8, 8, text, tokenize),
                heading("Tokens in original sequence"),
                tokens,
                new FlowPane(8, 8, combineTokens, combineSelected),
                new Separator(),
                heading("Other material"),
                number,
                new FlowPane(8, 8, integer, floating, file),
                new Separator(),
                heading("Identity inspector"),
                bits,
                detail
        );

        detail.setEditable(false);
        detail.setWrapText(true);
        detail.setPrefRowCount(7);

        panel.setPadding(new Insets(12));

        var scroll = new ScrollPane(panel);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        return scroll;
    }

    private VBox populationPanel() {
        population.getSelectionModel()
                .setSelectionMode(SelectionMode.MULTIPLE);

        population.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN
        );

        population.getColumns().add(column("Index", e -> {
            if (!e.active()) {
                return "—";
            }

            int i = java.util.Collections.binarySearch(
                    active,
                    e,
                    java.util.Comparator.comparing(IdentityGraph.Entry::id)
            );

            return i < 0 ? "—" : Integer.toString(i);
        }, 65));

        population.getColumns().add(
                column("Kind", IdentityGraph.Entry::kind, 85)
        );

        population.getColumns().add(
                column("Material", IdentityGraph.Entry::label, 165)
        );

        population.getColumns().add(
                column("Identity (hex)", e -> e.id().hex(), 400)
        );

        population.getColumns().add(
                column("Bytes", e -> Long.toString(e.size()), 75)
        );

        population.setPlaceholder(
                new Label("Introduce material to populate the graph.")
        );

        population.getSelectionModel().getSelectedItems().addListener(
                (javafx.collections.ListChangeListener<IdentityGraph.Entry>)
                        change -> inspectSelection()
        );

        showInactive.selectedProperty()
                .addListener((obs, old, now) -> refresh());

        var exclude = action("Exclude selected", () -> setActive(false));
        var restore = action("Restore selected", () -> setActive(true));
        var compose = action("Combine selected", () -> combine(selectedIds()));

        index.setPrefColumnCount(9);

        index.textProperty()
                .addListener((obs, old, now) -> resolveIndex());

        population.setPrefHeight(400);
        VBox.setVgrow(population, Priority.ALWAYS);

        var controls = new FlowPane(
                8, 8,
                compose,
                exclude,
                restore,
                showInactive
        );

        var indexRow = new HBox(
                8,
                new Label("Resolve active index (zero-based)"),
                index
        );

        probe.setEditable(false);
        probe.setWrapText(true);
        probe.setPrefRowCount(4);

        var panel = new VBox(
                10,
                heading("Known identities — unsigned numerical order"),
                controls,
                population,
                new Separator(),
                heading("Live index selection"),
                indexRow,
                probe
        );

        panel.setPadding(new Insets(12));

        return panel;
    }

    private static TableColumn<IdentityGraph.Entry, String> column(
            String name,
            java.util.function.Function<IdentityGraph.Entry, String> value,
            double width
    ) {
        var column = new TableColumn<IdentityGraph.Entry, String>(name);

        column.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(value.apply(cell.getValue()))
        );

        column.setPrefWidth(width);

        // Index selection is defined by identity order.
        column.setSortable(false);

        return column;
    }

    private static Label heading(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-size: 15px; -fx-font-weight: bold;");
        return label;
    }

    @FunctionalInterface
    private interface Operation {
        void run() throws Exception;
    }

    private Button action(String text, Operation operation) {
        var button = new Button(text);

        button.setOnAction(event -> {
            try {
                operation.run();
            } catch (Exception error) {
                status.setText("Error: " + error.getMessage());
            }
        });

        return button;
    }

    private void introduce(
            byte[] bytes,
            String kind,
            String label
    ) throws Exception {
        var entry = graph.register(bytes, kind, label);

        refresh();

        showIdentity(entry.id(), kind + ": " + label);

        status.setText(
                "Registered " + kind + " (" + bytes.length + " bytes)."
        );
    }

    private void tokenize() throws Exception {
        if (!Files.isRegularFile(tokenizerPath)) {
            throw new IllegalStateException(
                    "Missing " + tokenizerPath
                            + "; supply your existing Hugging Face tokenizer JSON."
            );
        }

        if (tokenizer == null) {
            tokenizer = new Material(tokenizerPath);
        }

        List<Material.Token> result = tokenizer.tokenize(input.getText());

        for (var token : result) {
            graph.register(
                    Material.text(token.surface()),
                    "token",
                    token.surface()
            );
        }

        tokens.getItems().setAll(result);

        refresh();

        status.setText(
                "Registered " + result.size() + " token occurrences."
        );
    }

    private void importFile(Path path, Button button) {
        button.setDisable(true);

        status.setText(
                "Hashing and snapshotting " + path.getFileName() + "…"
        );

        Task<IdentityGraph.Entry> task = new Task<>() {
            @Override
            protected IdentityGraph.Entry call() throws Exception {
                return graph.registerFile(path);
            }
        };

        task.setOnSucceeded(event -> {
            button.setDisable(false);

            var entry = task.getValue();

            refresh();

            showIdentity(entry.id(), "File: " + entry.label());

            status.setText(
                    "Registered file (" + entry.size() + " bytes)."
            );
        });

        task.setOnFailed(event -> {
            button.setDisable(false);

            status.setText(
                    "File error: " + task.getException().getMessage()
            );
        });

        fileWorker.submit(task);
    }

    private void combine(List<Identity> ids) throws Exception {
        var entry = graph.combine(ids);

        refresh();

        showIdentity(
                entry.id(),
                "Composite (" + ids.size() + " members)"
        );

        status.setText(
                "Combined " + ids.size() + " identities; repetitions retained."
        );
    }

    private List<Identity> selectedIds() {
        return population.getSelectionModel()
                .getSelectedItems().stream()
                .map(IdentityGraph.Entry::id)
                .toList();
    }

    private void setActive(boolean enabled) {
        List<Identity> ids = selectedIds();

        if (ids.isEmpty()) {
            throw new IllegalArgumentException(
                    "Select at least one identity"
            );
        }

        graph.setActive(ids, enabled);

        refresh();

        status.setText(
                (enabled ? "Restored " : "Excluded ")
                        + ids.size()
                        + " identities; source material remains stored."
        );
    }

    public void refresh() {
        var all = graph.entries();

        active = all.stream()
                .filter(IdentityGraph.Entry::active)
                .toList();

        population.getItems().setAll(
                showInactive.isSelected() ? all : active
        );

        counts.setText(
                active.size() + " active  ·  "
                        + all.size() + " known identities"
        );

        resolveIndex();
    }

    private void resolveIndex() {
        try {
            int value = Integer.parseInt(index.getText().strip());

            if (value < 0 || value >= active.size()) {
                probe.setText(
                        "Index outside current population ("
                                + active.size() + ")."
                );

                return;
            }

            var entry = active.get(value);

            probe.setText(
                    entry.kind() + ": " + entry.label()
                            + "\n" + entry.id().hex()
            );

        } catch (NumberFormatException error) {
            probe.setText("Enter an integer index.");
        }
    }

    private void inspectSelection() {
        var selection = new ArrayList<>(
                population.getSelectionModel().getSelectedItems()
        );

        if (selection.isEmpty()) {
            return;
        }

        var first = selection.get(0);

        String text = first.kind() + ": " + first.label()
                + "\n" + first.size() + " source bytes";

        if (selection.size() == 2) {
            var other = selection.get(1);

            text += "\nHamming distance to " + other.label() + ": "
                    + first.id().distance(other.id())
                    + " / " + Identity.BITS;
        }

        var members = graph.members(first.id());

        if (!members.isEmpty()) {
            text += "\nSorted members:\n"
                    + String.join(
                    "\n",
                    members.stream()
                            .map(Identity::hex)
                            .toList()
            );
        }

        showIdentity(first.id(), text);
    }

    private void showIdentity(Identity id, String description) {
        bits.getChildren().clear();
        bits.setHgap(2);
        bits.setVgap(2);

        float[] features = id.bits();

        for (int i = 0; i < features.length; i++) {
            var pixel = new Rectangle(
                    8,
                    8,
                    features[i] == 1
                            ? Color.DARKCYAN
                            : Color.LIGHTGRAY
            );

            bits.add(pixel, i % 28, i / 28);
        }

        detail.setText(
                description + "\n42 bytes / 336 bits\n" + id.hex()
        );
    }

    private static String shortLabel(String text) {
        String oneLine = text.replaceAll("\\s+", " ");

        return oneLine.length() > 60
                ? oneLine.substring(0, 60) + "…"
                : oneLine;
    }

    @Override
    public void close() throws Exception {
        fileWorker.shutdownNow();

        if (tokenizer != null) {
            tokenizer.close();
        }
    }
}
