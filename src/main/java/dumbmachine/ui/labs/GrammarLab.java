
package dumbmachine.ui.labs;

import dumbmachine.core.Grammar;
import dumbmachine.core.Saturation;
import dumbmachine.core.GrammarToken;
import dumbmachine.core.GrammarValidator;
import dumbmachine.core.GrammarExecutor;
import dumbmachine.core.GrammarGenerator;
import dumbmachine.core.IdentityGraph;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

public final class GrammarLab
        extends BorderPane
        implements AutoCloseable {

    private final IdentityGraph graph;

    private final GrammarGenerator generator =
            new GrammarGenerator();

    private final ExecutorService worker =
            Executors.newSingleThreadExecutor(task -> {
                Thread thread =
                        new Thread(task, "grammar-lab");

                thread.setDaemon(true);

                return thread;
            });

    private Grammar grammar = new Grammar();

    private final List<Grammar> undoHistory =
            new ArrayList<>();

    private final List<Grammar> redoHistory =
            new ArrayList<>();

    private final List<SlotControl> slots =
            new ArrayList<>();

    private GrammarExecutor.Cancellation
            executionCancellation;

    private GrammarGenerator.Cancellation
            generationCancellation;

    private boolean busy;
    private boolean closed;

    private final Label status =
            new Label("Ready");

    private final Label validationInfo =
            new Label();

    private final Label identityInfo =
            new Label();

    private final Label executionInfo =
            new Label("No execution yet");

    private final Label generationInfo =
            new Label("No generation yet");

    private final ListView<Grammar.Element> sequence =
            new ListView<>();

    private final ListView<Grammar.Element> possibilities =
            new ListView<>();

    private final ComboBox<GrammarToken> mutationToken =
            new ComboBox<>();

    private final TextField mutationOperand =
            new TextField("0");

    private final TextField maxTokens =
            new TextField("100");

    private final TextField maxAttempts =
            new TextField("100");

    private final TextField generationTimeout =
            new TextField("5000");

    private final TextField maxOperations =
            new TextField("100000");

    private final TextField executionTimeout =
            new TextField("5000");

    private final TextField numericDigits =
            new TextField(Integer.toString(GrammarExecutor.DEFAULT_NUMERIC_DIGITS));

    private final VBox slotPanel =
            new VBox(8);

    private final TextArea executionOutput =
            new TextArea();

    private final TextArea sourcePreview =
            new TextArea();

    private final List<Button> idleButtons =
            new ArrayList<>();

    private Button executeButton;
    private Button stopButton;
    private Button undoButton;
    private Button redoButton;
    private Button appendButton;
    private Button randomStepButton;

    private static final class SlotControl {

        private final GrammarToken declaration;

        private final AtomicReference<Number> value;

        private final TextField field;

        private SlotControl(
                GrammarToken declaration,
                String initialValue
        ) {

            this.declaration = declaration;

            this.value = new AtomicReference<>(
                    parse(initialValue)
            );

            this.field = new TextField(initialValue);

            field.textProperty().addListener(
                    (observable, previous, next) -> {

                        try {

                            Number parsed = parse(next);

                            value.set(parsed);

                            field.setStyle("");

                        } catch (RuntimeException error) {

                            // Keep the last valid value
                            // while the user edits the field.

                            field.setStyle(
                                    "-fx-border-color: #d97706;"
                            );
                        }
                    }
            );
        }

        private Number parse(String text) {

            if (text.strip().equalsIgnoreCase("NaN") || text.strip().equalsIgnoreCase("saturation")) {
                return Saturation.SCALAR;
            }

            if (declaration ==
                    GrammarToken.DECLARE_INTEGER) {

                return new BigInteger(text.strip());
            }

            return new BigDecimal(text.strip());
        }

        private Number read() {
            return value.get();
        }
    }

    public GrammarLab(IdentityGraph graph) {

        this.graph = graph;

        setPadding(new Insets(12));

        setTop(header());

        SplitPane main = new SplitPane(
                constructionPanel(),
                experimentPanel()
        );

        main.setDividerPositions(0.53);

        setCenter(main);

        setBottom(status);

        BorderPane.setMargin(
                status,
                new Insets(8, 0, 0, 0)
        );

        refreshGrammar();
    }

    private VBox header() {

        Label title = new Label("Grammar Factory");

        title.setStyle(
                "-fx-font-size: 20px;"
                        + "-fx-font-weight: bold;"
        );

        identityInfo.setWrapText(true);

        validationInfo.setWrapText(true);

        VBox box = new VBox(
                5,
                title,
                validationInfo,
                identityInfo
        );

        box.setPadding(
                new Insets(0, 0, 12, 0)
        );

        return box;
    }

    private VBox constructionPanel() {

        sequence.setCellFactory(list ->
                new ListCell<>() {

                    @Override
                    protected void updateItem(
                            Grammar.Element item,
                            boolean empty
                    ) {

                        super.updateItem(item, empty);

                        setText(
                                empty || item == null
                                        ? null
                                        : getIndex()
                                        + "   "
                                        + item
                        );
                    }
                }
        );

        sequence.setPrefHeight(280);

        sequence.getSelectionModel()
                .selectedItemProperty()
                .addListener(
                        (observable, previous, next) -> {

                            if (next != null) {

                                mutationToken.setValue(
                                        next.token()
                                );

                                if (next.operand() != null) {

                                    mutationOperand.setText(
                                            next.operand()
                                                    .toString()
                                    );
                                }
                            }
                        }
                );

        possibilities.setPrefHeight(180);

        possibilities.getSelectionModel()
                .selectedItemProperty()
                .addListener(
                        (observable, previous, next) ->
                                updateButtons()
                );

        possibilities.setOnMouseClicked(event -> {

            if (event.getClickCount() == 2
                    && !busy
                    && possibilities
                    .getSelectionModel()
                    .getSelectedItem() != null) {

                perform(this::appendSelected);
            }
        });

        mutationToken.getItems().setAll(
                GrammarToken.values()
        );

        mutationToken.setValue(
                GrammarToken.READ_SLOT
        );

        mutationOperand.setPrefColumnCount(4);

        mutationToken.valueProperty().addListener(
                (observable, previous, next) ->
                        mutationOperand.setDisable(
                                next == null
                                        || !next.requiresOperand()
                        )
        );

        Button clear = idleButton(
                "New",
                () -> changeGrammar(new Grammar())
        );

        Button example = idleButton(
                "Loop example",
                this::loadExample
        );

        undoButton = idleButton(
                "Undo",
                this::undo
        );

        redoButton = idleButton(
                "Redo",
                this::redo
        );

        Button remove = idleButton(
                "Remove selected",
                this::removeSelected
        );

        Button insert = idleButton(
                "Insert",
                this::insertSelected
        );

        Button replace = idleButton(
                "Replace",
                this::replaceSelected
        );

        appendButton = idleButton(
                "Append selected",
                this::appendSelected
        );

        randomStepButton = idleButton(
                "Random step",
                () -> changeGrammar(
                        generator.extend(grammar)
                )
        );

        sourcePreview.setEditable(false);

        sourcePreview.setStyle(
                "-fx-font-family: monospace;"
        );

        sourcePreview.setPrefHeight(160);

        VBox panel = new VBox(
                8,

                heading("Grammar sequence"),

                new FlowPane(
                        6, 6,
                        clear,
                        example,
                        undoButton,
                        redoButton
                ),

                sequence,

                heading("Structural mutation"),

                new HBox(
                        6,
                        mutationToken,
                        mutationOperand
                ),

                new FlowPane(
                        6, 6,
                        insert,
                        replace,
                        remove
                ),

                heading("Legal next elements"),

                possibilities,

                new FlowPane(
                        6, 6,
                        appendButton,
                        randomStepButton
                ),

                heading("Indented representation"),

                sourcePreview
        );

        panel.setPadding(new Insets(10));

        VBox.setVgrow(
                sequence,
                Priority.ALWAYS
        );

        VBox.setVgrow(
                possibilities,
                Priority.SOMETIMES
        );

        return panel;
    }

    private ScrollPane experimentPanel() {

        Button generate = idleButton(
                "Generate new",
                () -> generate(new Grammar())
        );

        Button complete = idleButton(
                "Complete current",
                () -> generate(grammar)
        );

        executeButton = idleButton(
                "Execute",
                this::execute
        );

        stopButton = new Button("Stop");

        stopButton.setOnAction(
                event -> cancelCurrent()
        );

        stopButton.setDisable(true);

        Button register = idleButton(
                "Register grammar",
                this::registerGrammar
        );

        executionOutput.setEditable(false);

        executionOutput.setWrapText(true);

        executionOutput.setPrefRowCount(5);

        executionInfo.setWrapText(true);

        generationInfo.setWrapText(true);

        Label slotInstructions = new Label(
                "Slot values can be changed during execution. "
                        + "Invalid edits retain the last valid value."
        );

        slotInstructions.setWrapText(true);

        VBox panel = new VBox(
                10,

                heading("Grammar generation"),

                field("Maximum tokens", maxTokens),

                field("Maximum attempts", maxAttempts),

                field(
                        "Generation timeout (ms)",
                        generationTimeout
                ),

                new FlowPane(
                        6, 6,
                        generate,
                        complete
                ),

                generationInfo,

                new Separator(),

                heading("Live slot values"),

                slotInstructions,

                slotPanel,

                new Separator(),

                heading("Execution limits"),

                field(
                        "Maximum operations",
                        maxOperations
                ),

                field(
                        "Execution timeout (ms)",
                        executionTimeout
                ),
                field("Numeric digit budget", numericDigits),

                new HBox(
                        6,
                        executeButton,
                        stopButton
                ),

                heading("Execution result"),

                executionInfo,

                executionOutput,

                new Separator(),

                heading("Identity graph"),

                register
        );

        panel.setPadding(new Insets(10));

        ScrollPane scroll = new ScrollPane(panel);

        scroll.setFitToWidth(true);

        return scroll;
    }

    private Label heading(String text) {

        Label label = new Label(text);

        label.setStyle(
                "-fx-font-weight: bold;"
        );

        return label;
    }

    private HBox field(
            String label,
            TextField input
    ) {

        Label name = new Label(label);

        name.setMinWidth(165);

        HBox row = new HBox(8, name, input);

        HBox.setHgrow(input, Priority.ALWAYS);

        return row;
    }

    private Button idleButton(
            String label,
            Runnable action
    ) {

        Button button = new Button(label);

        button.setOnAction(
                event -> perform(action)
        );

        idleButtons.add(button);

        return button;
    }

    private void perform(Runnable action) {

        try {

            action.run();

        } catch (RuntimeException error) {

            status.setText(
                    error.getClass().getSimpleName()
                            + ": "
                            + error.getMessage()
            );
        }
    }

    private void changeGrammar(Grammar next) {

        if (next.equals(grammar)) {
            return;
        }

        undoHistory.add(grammar);

        redoHistory.clear();

        grammar = next;

        refreshGrammar();
    }

    private void undo() {

        if (undoHistory.isEmpty()) {
            return;
        }

        redoHistory.add(grammar);

        grammar = undoHistory.remove(
                undoHistory.size() - 1
        );

        refreshGrammar();
    }

    private void redo() {

        if (redoHistory.isEmpty()) {
            return;
        }

        undoHistory.add(grammar);

        grammar = redoHistory.remove(
                redoHistory.size() - 1
        );

        refreshGrammar();
    }

    private void appendSelected() {

        Grammar.Element selected =
                possibilities
                        .getSelectionModel()
                        .getSelectedItem();

        if (selected == null) {
            return;
        }

        changeGrammar(
                grammar.append(selected)
        );
    }

    private Grammar.Element mutationElement() {

        GrammarToken token =
                mutationToken.getValue();

        if (token == null) {

            throw new IllegalArgumentException(
                    "Select a token"
            );
        }

        if (token.requiresOperand()) {

            return new Grammar.Element(
                    token,
                    Integer.parseInt(
                            mutationOperand
                                    .getText()
                                    .strip()
                    )
            );
        }

        return new Grammar.Element(token);
    }

    private void insertSelected() {

        int position = sequence
                .getSelectionModel()
                .getSelectedIndex();

        if (position < 0) {
            position = grammar.size();
        }

        changeGrammar(
                grammar.insert(
                        position,
                        mutationElement()
                )
        );
    }

    private void replaceSelected() {

        int position = sequence
                .getSelectionModel()
                .getSelectedIndex();

        if (position < 0) {

            throw new IllegalStateException(
                    "Select an element to replace"
            );
        }

        changeGrammar(
                grammar.replace(
                        position,
                        mutationElement()
                )
        );
    }

    private void removeSelected() {

        int position = sequence
                .getSelectionModel()
                .getSelectedIndex();

        if (position < 0) {
            return;
        }

        changeGrammar(
                grammar.remove(position)
        );
    }

    private void loadExample() {

        Grammar example = new Grammar()

                .append(GrammarToken.BEGIN_BLOCK)

                .append(GrammarToken.DECLARE_INTEGER)

                .append(GrammarToken.DECLARE_INTEGER)

                .append(GrammarToken.DECLARE_INTEGER)

                .append(GrammarToken.WHILE)

                .append(GrammarToken.EQUAL)

                .append(GrammarToken.READ_SLOT, 0)

                .append(GrammarToken.READ_SLOT, 1)

                .append(GrammarToken.BEGIN_BLOCK)

                .append(GrammarToken.SLEEP)

                .append(GrammarToken.READ_SLOT, 2)

                .append(GrammarToken.END_BLOCK)

                .append(GrammarToken.RETURN)

                .append(GrammarToken.SUBTRACT)

                .append(GrammarToken.READ_SLOT, 0)

                .append(GrammarToken.READ_SLOT, 1)

                .append(GrammarToken.END_BLOCK);

        changeGrammar(example);

        slots.get(0).field.setText("10");

        slots.get(1).field.setText("10");

        slots.get(2).field.setText("100");

        status.setText(
                "Loop example loaded. "
                        + "Change slot 0 or 1 during execution."
        );
    }

    private void refreshGrammar() {

        sequence.getItems().setAll(
                grammar.getElements()
        );

        GrammarValidator.Result validation =
                GrammarValidator.validate(grammar);

        validationInfo.setText(
                validation.status()
                        + " | "
                        + grammar.size()
                        + " elements | "
                        + grammar.getSlotCount()
                        + " slots | "
                        + validation.message()
        );

        validationInfo.setStyle(
                switch (validation.status()) {

                    case COMPLETE ->
                            "-fx-text-fill: #16a34a;";

                    case INCOMPLETE ->
                            "-fx-text-fill: #d97706;";

                    case INVALID ->
                            "-fx-text-fill: #dc2626;";
                }
        );

        identityInfo.setText(
                grammar.getIdentity().hex()
        );

        possibilities.getItems().setAll(
                GrammarValidator.nextElements(grammar)
        );

        rebuildSlots();

        sourcePreview.setText(
                formatGrammar(grammar)
        );

        updateButtons();
    }

    private void rebuildSlots() {

        List<SlotControl> previous =
                new ArrayList<>(slots);

        slots.clear();

        slotPanel.getChildren().clear();

        for (Grammar.Element element :
                grammar.getElements()) {

            GrammarToken token = element.token();

            if (token != GrammarToken.DECLARE_INTEGER
                    && token !=
                    GrammarToken.DECLARE_DECIMAL) {

                continue;
            }

            int index = slots.size();

            SlotControl control;

            if (index < previous.size()
                    && previous.get(index).declaration
                    == token) {

                control = previous.get(index);

            } else {

                control = new SlotControl(
                        token,
                        "1"
                );
            }

            slots.add(control);

            String type =
                    token == GrammarToken.DECLARE_INTEGER
                            ? "Integer"
                            : "Decimal";

            slotPanel.getChildren().add(
                    field(
                            "Slot " + index + " (" + type + ")",
                            control.field
                    )
            );
        }

        if (slots.isEmpty()) {

            slotPanel.getChildren().add(
                    new Label("No declared slots")
            );
        }
    }

    private String formatGrammar(Grammar grammar) {

        StringBuilder text = new StringBuilder();

        int depth = 0;

        for (Grammar.Element element :
                grammar.getElements()) {

            if (element.token()
                    == GrammarToken.END_BLOCK) {

                depth = Math.max(0, depth - 1);
            }

            text.append(
                    "    ".repeat(depth)
            );

            text.append(element);

            text.append('\n');

            if (element.token()
                    == GrammarToken.BEGIN_BLOCK) {

                depth++;
            }
        }

        return text.toString();
    }

    private void generate(Grammar seed) {

        GrammarGenerator.Limits limits =
                new GrammarGenerator.Limits(

                        Integer.parseInt(
                                maxTokens.getText().strip()
                        ),

                        Integer.parseInt(
                                maxAttempts.getText().strip()
                        ),

                        Long.parseLong(
                                generationTimeout
                                        .getText()
                                        .strip()
                        )
                );

        GrammarGenerator.Cancellation cancellation =
                new GrammarGenerator.Cancellation();

        generationCancellation = cancellation;

        setBusy(true);

        generationInfo.setText("Generating...");

        status.setText("Constructing grammar");

        worker.submit(() -> {

            try {

                GrammarGenerator.Result result =
                        generator.generate(
                                seed,
                                limits,
                                cancellation,
                                (previous, selected, next) -> {}
                        );

                Platform.runLater(() -> {

                    if (closed) {
                        return;
                    }

                    generationCancellation = null;

                    setBusy(false);

                    changeGrammar(result.grammar());

                    generationInfo.setText(
                            result.outcome()
                                    + "\nAttempts: "
                                    + result.attempts()
                                    + "\nSelections: "
                                    + result.selections()
                                    + "\nElapsed: "
                                    + String.format(
                                    "%.2f ms",
                                    result.elapsedMillis()
                            )
                    );

                    status.setText(result.message());
                });

            } catch (RuntimeException error) {

                reportWorkerError(error);
            }
        });
    }

    private void execute() {

        GrammarExecutor.Limits limits =
                new GrammarExecutor.Limits(

                        Long.parseLong(
                                maxOperations
                                        .getText()
                                        .strip()
                        ),

                        Long.parseLong(
                                executionTimeout
                                        .getText()
                                        .strip()
                        ),
                        Integer.parseInt(numericDigits.getText().strip())
                );

        Grammar snapshot = grammar;

        List<SlotControl> sources =
                List.copyOf(slots);

        GrammarExecutor.Cancellation cancellation =
                new GrammarExecutor.Cancellation();

        executionCancellation = cancellation;

        setBusy(true);

        executionInfo.setText("Executing...");

        executionOutput.clear();

        status.setText(
                "Executing grammar. Slot values remain live."
        );

        worker.submit(() -> {

            try {

                GrammarExecutor.Program program =
                        GrammarExecutor.compile(snapshot);

                GrammarExecutor.Result result =
                        program.execute(
                                slot -> sources.get(slot).read(),
                                limits,
                                cancellation
                        );

                Platform.runLater(() -> {

                    if (closed) {
                        return;
                    }

                    executionCancellation = null;

                    setBusy(false);

                    executionInfo.setText(
                            result.outcome()
                                    + "\nOperations: "
                                    + result.operations()
                                    + "\nElapsed: "
                                    + String.format(
                                    "%.2f ms",
                                    result.elapsedMillis()
                            )
                    );

                    executionOutput.setText(
                            Saturation.is(result.value())
                                    ? "SATURATION (0xffffffffffffffff)\n" + result.message()
                                    : result.value().toString()
                    );

                    status.setText(result.message());
                });

            } catch (RuntimeException error) {

                reportWorkerError(error);
            }
        });
    }

    private void registerGrammar() {

        try {

            var entry = graph.register(
                    grammar.toBytes(),
                    "grammar",
                    "Grammar (" + grammar.size() + " elements)"
            );

            status.setText(
                    "Registered: " + entry.id().hex()
            );

        } catch (Exception error) {

            throw new IllegalStateException(
                    "Could not register grammar",
                    error
            );
        }
    }

    private void cancelCurrent() {

        if (executionCancellation != null) {

            executionCancellation.cancel();
        }

        if (generationCancellation != null) {

            generationCancellation.cancel();
        }

        status.setText("Cancellation requested");

        stopButton.setDisable(true);
    }

    private void reportWorkerError(
            RuntimeException error
    ) {

        Platform.runLater(() -> {

            if (closed) {
                return;
            }

            executionCancellation = null;

            generationCancellation = null;

            setBusy(false);

            status.setText(
                    error.getClass().getSimpleName()
                            + ": "
                            + error.getMessage()
            );
        });
    }

    private void setBusy(boolean value) {

        busy = value;

        updateButtons();
    }

    private void updateButtons() {

        for (Button button : idleButtons) {

            button.setDisable(busy);
        }

        stopButton.setDisable(!busy);

        undoButton.setDisable(
                busy || undoHistory.isEmpty()
        );

        redoButton.setDisable(
                busy || redoHistory.isEmpty()
        );

        appendButton.setDisable(
                busy || possibilities
                        .getSelectionModel()
                        .getSelectedItem() == null
        );

        randomStepButton.setDisable(
                busy || possibilities
                        .getItems()
                        .isEmpty()
        );

        executeButton.setDisable(
                busy || !GrammarValidator
                        .validate(grammar)
                        .isComplete()
        );

        maxTokens.setDisable(busy);

        maxAttempts.setDisable(busy);

        generationTimeout.setDisable(busy);

        maxOperations.setDisable(busy);

        executionTimeout.setDisable(busy);
        numericDigits.setDisable(busy);

        // Deliberately do not disable slot controls.
        // Their values can change during execution.
    }

    public void refresh() {

        // Grammar construction state is retained
        // when switching laboratory tabs.
    }

    @Override
    public void close() {

        closed = true;

        if (executionCancellation != null) {

            executionCancellation.cancel();
        }

        if (generationCancellation != null) {

            generationCancellation.cancel();
        }

        worker.shutdownNow();
    }
}
