package dumbmachine.ui;

import dumbmachine.corpus.CorpusStore;
import dumbmachine.corpus.HfTokenizer;
import dumbmachine.evidence.EvidenceStore;
import dumbmachine.evidence.ExperimentRunner;
import dumbmachine.evidence.PostingsIndex;
import dumbmachine.grammar.GrammarStore;
import dumbmachine.grammar.Machine;
import dumbmachine.loop.Chat;
import dumbmachine.loop.LearningLoop;
import dumbmachine.loop.SessionExport;
import dumbmachine.oracle.OracleBudget;
import dumbmachine.telemetry.LiveTelemetry;
import dumbmachine.telemetry.SessionTelemetry;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.control.cell.MapValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/** Minimal V4 corpus browser (milestone 1): real embedded store, import with progress, bounded
 *  browsing and an explicit startup state machine. Every state is truthful: OPENING, READY (with
 *  counts), BUSY (store locked elsewhere, retry offered), FAILED (reason shown). No loading state
 *  ever spins indefinitely: background work either completes, fails with a reason, or reports the
 *  store as busy. JavaFX application thread never touches the store; imports run on worker
 *  threads with per-batch progress from {@link CorpusStore}. */
public class CorpusApp extends Application {
    /** Explicit startup/work states shown verbatim in the status line. */
    enum State { OPENING, READY_EMPTY, READY, BUSY, FAILED, IMPORTING }

    private static final String DEFAULT_DIR = "data/v4/corpus";

    private final Label status = new Label();
    private final Label summary = new Label();
    private final ProgressIndicator progress = new ProgressIndicator();
    private final TableView<CorpusStore.SourceRow> sources = new TableView<>();
    private final ListView<String> utterances = new ListView<>();
    private final ChoiceBox<String> split = new ChoiceBox<>(FXCollections.observableArrayList("TRAIN", "DEV", "TEST"));
    private final AtomicReference<CorpusStore> store = new AtomicReference<>();
    /** Keyset paging state: cursor strictly before the displayed page, last dense id of it, and
     *  the page-start history that backs Prev. No OFFSET queries anywhere. */
    private volatile long pageCursor = -1;
    private volatile long pageLastDense = -1;
    private final java.util.ArrayDeque<Long> pageStarts = new java.util.ArrayDeque<>();

    private Stage stage;

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        // Application-wide telemetry from the earliest point this entry point can reach; the
        // Launcher already booted it before JavaFX — boot() is idempotent, whichever wins.
        SessionTelemetry.boot(Path.of(System.getProperty("dumbmachine.telemetry.dir", "data/v4/telemetry")));
        // FX-thread throwables route to the boot() default uncaught handler and are journaled.
        stage.setTitle("DumbMachine V4 — corpus");
        split.getSelectionModel().selectFirst();

        Button transcript = button("Import transcript…", this::pickTranscript);
        Button text = button("Import text file…", this::pickText);
        Button archive = button("Import archive…", this::pickArchive);
        Button folder = button("Import folder…", this::pickFolder);
        Button refresh = button("Refresh", this::refreshInBackground);
        Button prev = button("< Prev", () -> moveUtterancePage(-1));
        Button next = button("Next >", () -> moveUtterancePage(1));

        TableColumn<CorpusStore.SourceRow, String> name = new TableColumn<>("Name");
        name.setCellValueFactory(r -> new javafx.beans.property.SimpleStringProperty(r.getValue().name()));
        TableColumn<CorpusStore.SourceRow, String> kind = new TableColumn<>("Kind");
        kind.setCellValueFactory(r -> new javafx.beans.property.SimpleStringProperty(r.getValue().kind()));
        TableColumn<CorpusStore.SourceRow, String> splitCol = new TableColumn<>("Split");
        splitCol.setCellValueFactory(r -> new javafx.beans.property.SimpleStringProperty(r.getValue().split()));
        TableColumn<CorpusStore.SourceRow, Number> items = new TableColumn<>("Items");
        items.setCellValueFactory(r -> new javafx.beans.property.SimpleLongProperty(r.getValue().items()));
        TableColumn<CorpusStore.SourceRow, Number> utteranceCount = new TableColumn<>("Utterances");
        utteranceCount.setCellValueFactory(r -> new javafx.beans.property.SimpleLongProperty(r.getValue().utterances()));
        TableColumn<CorpusStore.SourceRow, Boolean> complete = new TableColumn<>("Complete");
        complete.setCellValueFactory(r -> new javafx.beans.property.SimpleBooleanProperty(r.getValue().complete()));
        sources.getColumns().setAll(List.of(name, kind, splitCol, items, utteranceCount, complete));
        sources.setPlaceholder(new Label("No sources imported"));
        utterances.setPlaceholder(new Label("No utterances imported"));

        progress.setVisible(false);
        progress.setPrefSize(20, 20);
        HBox controls = new HBox(8, transcript, text, archive, folder, new Label("Split:"), split, refresh);
        controls.setPadding(new Insets(8));
        HBox paging = new HBox(8, prev, next, utterances);
        VBox corpusPane = new VBox(8, controls, summary, sources, paging);
        VBox.setVgrow(sources, Priority.ALWAYS);
        Tab corpusTab = new Tab("Corpus", corpusPane);
        corpusTab.setClosable(false);
        Tab evidenceTab = new Tab("Evidence", evidencePane());
        evidenceTab.setClosable(false);
        Tab loopTab = new Tab("Learn & Chat", loopPane());
        loopTab.setClosable(false);
        Tab diagnosticsTab = new Tab("Diagnostics", diagnosticsPane());
        diagnosticsTab.setClosable(false);
        TabPane tabs = new TabPane(corpusTab, evidenceTab, loopTab, diagnosticsTab);
        VBox.setVgrow(tabs, Priority.ALWAYS);
        VBox root = new VBox(8, statusLine(), tabs);
        stage.setScene(new Scene(root, 980, 640));
        stage.show();
        openStoreInBackground();
    }

    // ---------------------------------------------------------------- evidence tab (milestone 2)

    private final TableView<CorpusApp.EvidenceLine> evidenceTable = new TableView<>();
    private final Label evidenceStatus = new Label("queue not built");
    private final Label budgetLabel = new Label(budgetText());
    private final Button runLocal = button("Run local-only", this::runLocalEvidence);
    private final Button runPaid = paidRunButton();
    private final boolean paidAllowed = !runPaid.isDisabled();
    /** Which machine activity the table shows: the pending in-memory queue just built, or the
     *  durable observations recorded so far. Never pretend one is the other. */
    private enum EvidenceView { PENDING_QUEUE, OBSERVATIONS }
    private volatile EvidenceView evidenceView = EvidenceView.OBSERVATIONS;
    private volatile PostingsIndex postingsIndex;
    private volatile List<EvidenceStore.Query> queue = List.of();

    /** One display row unifying pending-queue questions and durable observations. */
    private record EvidenceLine(String direction, String context, String candidate, String criterion,
                                String state, String oracle, String why, String cost) {}

    /** Evidence pane: candidate, both contexts, result, why selected and paid budget. */
    private VBox evidencePane() {
        TableColumn<CorpusApp.EvidenceLine, String> direction = new TableColumn<>("Direction");
        direction.setCellValueFactory(r -> new javafx.beans.property.SimpleStringProperty(r.getValue().direction()));
        TableColumn<CorpusApp.EvidenceLine, String> context = new TableColumn<>("Context");
        context.setCellValueFactory(r -> new javafx.beans.property.SimpleStringProperty(r.getValue().context()));
        TableColumn<CorpusApp.EvidenceLine, String> candidate = new TableColumn<>("Candidate");
        candidate.setCellValueFactory(r -> new javafx.beans.property.SimpleStringProperty(r.getValue().candidate()));
        TableColumn<CorpusApp.EvidenceLine, String> criterion = new TableColumn<>("Criterion");
        criterion.setCellValueFactory(r -> new javafx.beans.property.SimpleStringProperty(r.getValue().criterion()));
        TableColumn<CorpusApp.EvidenceLine, String> result = new TableColumn<>("State");
        result.setCellValueFactory(r -> new javafx.beans.property.SimpleStringProperty(r.getValue().state()));
        TableColumn<CorpusApp.EvidenceLine, String> oracle = new TableColumn<>("Oracle");
        oracle.setCellValueFactory(r -> new javafx.beans.property.SimpleStringProperty(r.getValue().oracle()));
        TableColumn<CorpusApp.EvidenceLine, String> why = new TableColumn<>("Why selected / provenance");
        why.setCellValueFactory(r -> new javafx.beans.property.SimpleStringProperty(r.getValue().why()));
        TableColumn<CorpusApp.EvidenceLine, String> cost = new TableColumn<>("Cost µ$");
        cost.setCellValueFactory(r -> new javafx.beans.property.SimpleStringProperty(r.getValue().cost()));
        evidenceTable.getColumns().setAll(List.of(direction, context, candidate, criterion, result,
            oracle, why, cost));
        evidenceTable.setPlaceholder(new Label("No evidence yet — build the experiment queue"));
        Button buildQueue = button("Build experiment queue", this::buildQueue);
        Button showQueue = button("Pending queue", () -> { evidenceView = EvidenceView.PENDING_QUEUE; refreshEvidenceRows(); });
        Button showObserved = button("Observations", () -> { evidenceView = EvidenceView.OBSERVATIONS; refreshEvidenceRows(); });
        HBox bar = new HBox(8, buildQueue, runLocal, runPaid, showQueue, showObserved, budgetLabel);
        bar.setPadding(new Insets(8));
        VBox pane = new VBox(8, bar, evidenceStatus, evidenceTable);
        pane.setPadding(new Insets(8));
        VBox.setVgrow(evidenceTable, Priority.ALWAYS);
        return pane;
    }

    /** Paid dispatch exists only when the user configured both a key and a positive budget. */
    private Button paidRunButton() {
        Button paid = button("Run paid (OpenRouter)", this::runPaidEvidence);
        boolean keyConfigured = System.getenv("OPENROUTER_API_KEY") != null
            || (System.getProperty("openrouter.api.key", "").length() > 0);
        boolean budgetConfigured = budgetLimitMicros() > 0;
        paid.setDisable(!keyConfigured || !budgetConfigured);
        paid.setTooltip(new javafx.scene.control.Tooltip(!keyConfigured
            ? "No OPENROUTER_API_KEY configured — explicit local-only mode"
            : !budgetConfigured ? "No paid budget configured (-Ddumbmachine.budget.micros)"
            : "Charges the configured budget for unanswered identities only"));
        return paid;
    }

    private static long budgetLimitMicros() {
        return Long.getLong("dumbmachine.budget.micros", 0);
    }

    private static String budgetText() {
        return "paid budget: 0 / " + budgetLimitMicros() + " µ$";
    }

    private void buildQueue() {
        CorpusStore corpus = store.get();
        if (corpus == null) {
            evidenceStatus.setText("store not ready");
            return;
        }
        evidenceStatus.setText("building queue…");
        thread(() -> {
            try {
                PostingsIndex postings = new PostingsIndex(corpus);
                postings.load();
                postingsIndex = postings;
                dumbmachine.evidence.Experiments experiments = new dumbmachine.evidence.Experiments(corpus, postings);
                var build = experiments.build(dumbmachine.oracle.Criteria.LOCAL,
                    dumbmachine.oracle.LocalExactOracle.VERSION, dumbmachine.evidence.Experiments.DEFAULT_LIMIT, -1);
                queue = build.queue();
                // The queue IS the pending work: show it, and let local dispatch start from it.
                evidenceView = EvidenceView.PENDING_QUEUE;
                Platform.runLater(() -> {
                    evidenceStatus.setText("queue=" + queue.size()
                        + " contexts=" + build.contextsExamined()
                        + (build.wrapped() ? " (sweep wrapped)" : "")
                        + " postings-revision=" + postings.revision()
                        + " artifactHits=" + postings.artifactHits() + " rebuilds=" + postings.rebuilds());
                    runLocal.setDisable(queue.isEmpty());
                    refreshEvidenceRows();
                });
            } catch (Exception failure) {
                Platform.runLater(() -> evidenceStatus.setText("FAILED — " + failure.getMessage()));
            }
        });
    }

    private void runLocalEvidence() {
        runEvidence(new dumbmachine.oracle.LocalExactOracle(store.get(), postingsIndex,
            dumbmachine.corpus.HfTokenizer.shared()), null);
    }

    private void runPaidEvidence() {
        String key = System.getProperty("openrouter.api.key", System.getenv("OPENROUTER_API_KEY"));
        OracleBudget budget = OracleBudget.load(store.get(), budgetLimitMicros(), 10_000);
        var settings = dumbmachine.settings.ModelSettings.current();
        runEvidence(new dumbmachine.oracle.OpenRouterOracle(settings.oracleModel(), key,
            settings.oracleTokens(), settings.oracleEffort(), settings.oracleTimeoutSeconds(), budget.gate()), budget);
    }

    private void runEvidence(dumbmachine.oracle.Oracle oracle, OracleBudget budget) {
        List<EvidenceStore.Query> pending = queue;
        if (pending.isEmpty()) {
            evidenceStatus.setText("build the queue first");
            return;
        }
        runLocal.setDisable(true);
        runPaid.setDisable(true);
        evidenceStatus.setText("running " + oracle.version() + "…");
        thread(() -> {
            try {
                EvidenceStore evidence = new EvidenceStore(store.get());
                var report = new ExperimentRunner(evidence).run(pending, oracle, budget,
                    id -> Thread.currentThread().isInterrupted(), null);
                // Judged work is durable: switch the table to the observation record.
                evidenceView = EvidenceView.OBSERVATIONS;
                Platform.runLater(() -> {
                    evidenceStatus.setText(oracle.version() + " — " + report.describe());
                    runLocal.setDisable(false);
                    runPaid.setDisable(!paidAllowed);
                    budgetLabel.setText("paid budget: " + (budget == null ? 0 : budget.spentMicros())
                        + " / " + budgetLimitMicros() + " µ$ (attempts " + (budget == null ? 0 : budget.attempts()) + ")");
                    refreshEvidenceRows();
                });
            } catch (Exception failure) {
                Platform.runLater(() -> {
                    evidenceStatus.setText("FAILED — " + failure.getMessage());
                    runLocal.setDisable(false);
                });
            }
        });
    }

    /** Fills the table with the CURRENT view: the pending in-memory queue (what dispatch will
     *  ask next, with its anchor provenance) or the durable observations (state, oracle,
     *  provenance, cost). Reads the store only on the worker thread. */
    private void refreshEvidenceRows() {
        CorpusStore corpus = store.get();
        if (corpus == null) return;
        boolean pendingView = evidenceView == EvidenceView.PENDING_QUEUE;
        List<EvidenceStore.Query> pending = pendingView ? queue : List.of();
        thread(() -> {
            var lines = new ArrayList<CorpusApp.EvidenceLine>();
            try {
                if (pendingView) {
                    for (EvidenceStore.Query q : pending)
                        lines.add(new CorpusApp.EvidenceLine(q.direction().name(),
                            q.contextWithHole(), q.candidate(), q.criterion(), "pending",
                            q.oracleVersion(),
                            "anchor dense=" + q.sourceDenseId()
                                + (q.candidateSourceDenseId() >= 0
                                    ? " · filler dense=" + q.candidateSourceDenseId() : ""),
                            "—"));
                } else {
                    for (EvidenceStore.EvidenceRow row : new EvidenceStore(corpus).rows(500))
                        lines.add(new CorpusApp.EvidenceLine(row.direction(),
                            row.contextWithHole(), row.candidate(), row.criterion(), row.result(),
                            row.oracleIdentity(), row.provenance(),
                            row.costMicros() == null ? "0 (local)" : String.valueOf(row.costMicros())));
                }
                Platform.runLater(() -> evidenceTable.setItems(
                    FXCollections.observableArrayList(lines)));
            } catch (Exception ignored) {
                // store closed during shutdown; the status line already reports state
            }
        });
    }

    // ---------------------------------------------------------------- diagnostics tab (always on)

    private final TableView<Map<String, Object>> diagCounters = new TableView<>();
    private final javafx.scene.control.TextArea diagLog = new javafx.scene.control.TextArea();
    private final Label diagStatus = new Label();
    private Timeline diagPoller;

    /** Whole-app diagnostics surface, reachable from launch with nothing imported and nothing
     *  learned: journal state, live stage/spans/counters, copy + pack actions. Reads only the
     *  in-memory snapshot — never the store — on a 1 s FX poller. */
    private VBox diagnosticsPane() {
        diagLog.setEditable(false);
        diagLog.setStyle("-fx-font-family: monospace; -fx-font-size: 11px;");
        TableColumn<Map<String, Object>, Object> counterName = new TableColumn<>("Counter");
        counterName.setCellValueFactory(f -> new javafx.beans.property.SimpleObjectProperty<>(f.getValue().get("name")));
        TableColumn<Map<String, Object>, Object> counterValue = new TableColumn<>("Value");
        counterValue.setCellValueFactory(f -> new javafx.beans.property.SimpleObjectProperty<>(f.getValue().get("value")));
        diagCounters.getColumns().setAll(List.of(counterName, counterValue));
        diagCounters.setPlaceholder(new Label("no counters yet"));
        Button exportCopy = button("Export session copy…", this::exportSessionCopy);
        Button sealJournal = button("Seal journal for packing", this::sealJournal);
        HBox bar = new HBox(8, exportCopy, sealJournal, diagStatus);
        bar.setPadding(new Insets(8));
        VBox pane = new VBox(8, bar, diagLog, diagCounters);
        pane.setPadding(new Insets(8));
        diagLog.setPrefHeight(200);
        VBox.setVgrow(diagLog, Priority.NEVER);
        VBox.setVgrow(diagCounters, Priority.ALWAYS);
        diagPoller = new Timeline(new javafx.animation.KeyFrame(javafx.util.Duration.seconds(1), e -> pollDiagnostics()));
        diagPoller.setCycleCount(Timeline.INDEFINITE);
        diagPoller.play();
        return pane;
    }

    private void pollDiagnostics() {
        LiveTelemetry.Snapshot snap = LiveTelemetry.snapshot();
        Path journal = SessionTelemetry.path();
        diagStatus.setText("journal: " + (journal == null ? "(not recording)" : journal.getFileName().toString())
            + " · loop=" + snap.runState() + " · stage=" + snap.stage()
            + (snap.stageAgeMs() > 0 ? " (" + snap.stageAgeMs() / 1000 + "s, progress " + snap.lastProgressAgeMs() / 1000 + "s ago)" : "")
            + (snap.stallSuspected() ? " · STALL SUSPECTED" : ""));
        var rows = new ArrayList<Map<String, Object>>();
        snap.counters().forEach((k, v) -> rows.add(Map.of("name", k, "value", v)));
        diagCounters.setItems(FXCollections.observableArrayList(rows));
        var lines = new StringBuilder();
        for (String recent : snap.recentStages()) lines.append(recent).append('\n');
        var spans = SessionTelemetry.activeSpans();
        if (!spans.isEmpty()) lines.append("open spans: ").append(spans).append('\n');
        if (SessionTelemetry.droppedEvents() > 0)
            lines.append("dropped journal events (queue overflow): ").append(SessionTelemetry.droppedEvents()).append('\n');
        String failure = SessionTelemetry.failure();
        if (!failure.isEmpty()) lines.append("JOURNAL RECORDING FAILED: ").append(failure).append('\n');
        diagLog.setText(lines.toString());
    }

    /** Coherent copy of the current journal — works at any moment (idle, importing, failed). */
    private void exportSessionCopy() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export session copy");
        chooser.setInitialFileName("dumbmachine-session.jsonl");
        File file = chooser.showSaveDialog(stage);
        if (file == null) return;
        thread(() -> {
            try {
                SessionTelemetry.snapshot(file.toPath());
                Platform.runLater(() -> diagStatus.setText("exported session copy → " + file));
            } catch (Exception failure) {
                Platform.runLater(() -> diagStatus.setText("export FAILED — " + failure.getMessage()));
                SessionTelemetry.error("diagnostics.export", failure);
            }
        });
    }

    /** Seals the current journal part for archiving; recording continues into the next part. */
    private void sealJournal() {
        thread(() -> {
            try {
                Path sealed = SessionTelemetry.sealForPacking();
                Platform.runLater(() -> diagStatus.setText("sealed " + sealed + " — recording continues"));
            } catch (Exception failure) {
                Platform.runLater(() -> diagStatus.setText("seal FAILED — " + failure.getMessage()));
                SessionTelemetry.error("diagnostics.seal", failure);
            }
        });
    }

    // ---------------------------------------------------------------- learn & chat tab (milestone 4)

    private final Label loopStatus = new Label("loop not started — explicit start/pause/resume/stop");
    private final ListView<String> timeline = new ListView<>();
    private final ListView<String> chatLog = new ListView<>();
    private final javafx.scene.control.TextField chatInput = new javafx.scene.control.TextField();
    private final Label provenance = new Label("provenance: (no turn yet)");
    private final Button loopStart = button("Start", this::loopStartClicked);
    private final Button loopPause = button("Pause", () -> withLoop(LearningLoop::pause));
    private final Button loopResume = button("Resume", () -> withLoop(LearningLoop::resume));
    /** Stop joins the worker (up to 10 s) — always off the FX thread, never freezing the UI. */
    private final Button loopStop = button("Stop", () -> thread(() -> withLoop(LearningLoop::stop)));
    private final Button exportButton = button("Export session…", this::exportSession);
    private volatile LearningLoop loop;
    private volatile Chat chat;
    private volatile com.microsoft.z3.Context loopZ3;
    private volatile String importKind = "text";

    /** Learning runs on its own worker thread over the SAME embedded store; corpus browsing stays
     *  responsive because every round phase is bounded and the UI is only touched via runLater. */
    private VBox loopPane() {
        timeline.setPlaceholder(new Label("telemetry timeline (learning rounds, measured)"));
        chatLog.setPlaceholder(new Label("chat — replies come from learned rules only; failures are explicit"));
        chatInput.setPromptText("say something…");
        HBox bar = new HBox(8, loopStart, loopPause, loopResume, loopStop, exportButton, loopStatus);
        bar.setPadding(new Insets(8));
        Button send = button("Send", this::sendChat);
        HBox chatBar = new HBox(8, chatInput, send);
        chatBar.setPadding(new Insets(8));
        HBox.setHgrow(chatInput, Priority.ALWAYS);
        VBox pane = new VBox(8, bar, timeline, chatBar, chatLog, provenance);
        pane.setPadding(new Insets(8));
        VBox.setVgrow(timeline, Priority.ALWAYS);
        VBox.setVgrow(chatLog, Priority.ALWAYS);
        timeline.prefHeightProperty().bind(pane.heightProperty().multiply(0.35));
        chatLog.prefHeightProperty().bind(pane.heightProperty().multiply(0.35));
        return pane;
    }

    private void loopStartClicked() {
        CorpusStore corpus = store.get();
        if (corpus == null) {
            loopStatus.setText("store not ready");
            return;
        }
        LearningLoop current = loop;
        if (current == null || current.state() == LearningLoop.State.STOPPED
            || current.state() == LearningLoop.State.FAILED) {
            // A stopped/failed loop's native Z3 context is done: close it before replacing
            // (the loop and its chat are replaced together, so nothing still references it).
            com.microsoft.z3.Context stale = loopZ3;
            if (stale != null) stale.close();
            loopZ3 = new com.microsoft.z3.Context();
            Machine machine = new Machine(new GrammarStore(corpus), new EvidenceStore(corpus),
                loopZ3, 5_000);
            LearningLoop created = new LearningLoop(corpus, machine, HfTokenizer.shared());
            // Paid learning is wired only when the operator configured key AND budget: the loop
            // stays strictly local otherwise (never spends at launch, never without a budget).
            if (!runPaid.isDisabled())
                created.setBudget(OracleBudget.load(corpus, budgetLimitMicros(), 10_000));
            created.addListener(line -> Platform.runLater(() -> {
                if (timeline.getItems().size() > 500) timeline.getItems().remove(0);
                timeline.getItems().add(line);
                refreshLoopStatus();
            }));
            loop = created;
            chat = new Chat(machine, new GrammarStore(corpus), new EvidenceStore(corpus),
                HfTokenizer.shared());
            current = created;
        }
        current.start();
        refreshLoopStatus();
    }

    private void withLoop(java.util.function.Consumer<LearningLoop> action) {
        LearningLoop current = loop;
        if (current == null) {
            loopStatus.setText("loop not started");
            return;
        }
        action.accept(current);
        refreshLoopStatus();
    }

    private void refreshLoopStatus() {
        LearningLoop current = loop;
        if (current == null) return;
        LearningLoop.State state = current.state();
        loopStatus.setText("loop " + state + (current.failureReason().isEmpty() ? ""
            : " — " + current.failureReason()) + " (last round " + current.lastRoundMs() + " ms)");
        loopPause.setDisable(state != LearningLoop.State.RUNNING);
        loopResume.setDisable(state != LearningLoop.State.PAUSED);
        loopStop.setDisable(state == LearningLoop.State.STOPPED || state == LearningLoop.State.IDLE);
    }

    private void sendChat() {
        String input = chatInput.getText();
        if (input == null || input.isBlank()) return;
        Chat surface = chat;
        if (surface == null) {
            chatLog.getItems().add("machine: (start the learning loop first — replies need learned rules)");
            return;
        }
        chatInput.clear();
        chatLog.getItems().add("you: " + input.strip());
        if (chatLog.getItems().size() > 500) chatLog.getItems().remove(0);
        thread(() -> {
            try {
                Chat.Turn turn = surface.turn(input);
                Platform.runLater(() -> {
                    String reply = turn.derived() ? turn.reply() : "(" + turn.status() + " — " + turn.note() + ")";
                    chatLog.getItems().add("machine [" + turn.status() + ", " + turn.ms() + " ms]: " + reply);
                    if (chatLog.getItems().size() > 500) chatLog.getItems().remove(0);
                    var described = new StringBuilder();
                    for (Chat.Provenance p : turn.provenance())
                        described.append(p.name()).append(" (prod").append(p.productionId())
                            .append(", source=").append(p.source())
                            .append(", score=").append(p.heldOutScore()).append(") ");
                    provenance.setText("provenance: " + (described.length() == 0 ? "none — " + turn.note() : described));
                });
            } catch (Exception failure) {
                Platform.runLater(() -> chatLog.getItems().add("machine [FAILED]: " + failure.getMessage()));
            }
        });
    }

    private void exportSession() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export session");
        chooser.setInitialFileName("dumbmachine-session.json");
        File file = chooser.showSaveDialog(stage);
        if (file == null) return;
        CorpusStore corpus = store.get();
        LearningLoop current = loop;
        if (corpus == null || current == null) {
            loopStatus.setText("nothing to export — start the loop first");
            return;
        }
        thread(() -> {
            try {
                Path written = SessionExport.export(file.toPath(), corpus, new GrammarStore(corpus),
                    new EvidenceStore(corpus), current);
                Platform.runLater(() -> loopStatus.setText("exported " + written));
            } catch (Exception failure) {
                Platform.runLater(() -> loopStatus.setText("export FAILED — " + failure.getMessage()));
            }
        });
    }

    private HBox statusLine() {
        status.setText("OPENING");
        HBox line = new HBox(8, status, progress);
        line.setPadding(new Insets(8));
        return line;
    }

    private Button button(String label, Runnable action) {
        Button button = new Button(label);
        button.setOnAction(e -> action.run());
        return button;
    }

    private Path storeDir() {
        return Path.of(System.getProperty("dumbmachine.corpus.dir", DEFAULT_DIR));
    }

    // ---------------------------------------------------------------- startup state machine

    private void openStoreInBackground() {
        setState(State.OPENING, storeDir().toString());
        progress.setVisible(true);
        var op = SessionTelemetry.span("corpus", "open", Map.of("dir", storeDir().toString()));
        thread(() -> {
            try {
                CorpusStore opened = CorpusStore.openOrCreate(storeDir());
                CorpusStore previous = store.getAndSet(opened);
                if (previous != null) previous.close();
                // Every store read happens on this thread — including summary() (which sizes the
                // database directory) and the first pages. The FX thread only touches controls.
                CorpusStore.CorpusSummary s = opened.summary();
                List<CorpusStore.SourceRow> sourceRows = opened.sourcesWithStats(200, 0);
                pageCursor = -1;
                pageStarts.clear();
                List<CorpusStore.UtteranceRow> page = opened.utterancesAfter(-1, 200);
                pageLastDense = page.isEmpty() ? -1 : page.get(page.size() - 1).denseId();
                op.end(LiveTelemetry.OK, Map.of("utterances", s.utterances()));
                Platform.runLater(() -> {
                    boolean empty = s.sources() == 0;
                    setState(empty ? State.READY_EMPTY : State.READY, describe(s));
                    progress.setVisible(false);
                    sources.setItems(FXCollections.observableArrayList(sourceRows));
                    utterances.getItems().setAll(page.stream()
                        .map(CorpusApp::utteranceLine)
                        .toList());
                });
            } catch (CorpusStore.StoreBusyException busy) {
                op.end(LiveTelemetry.FAILED, Map.of("reason", "store locked by another process"));
                Platform.runLater(() -> {
                    setState(State.BUSY, "store in use by another process: " + storeDir()
                        + " — close it there, then Retry");
                    progress.setVisible(false);
                    Button retry = button("Retry", this::openStoreInBackground);
                    ((HBox) status.getParent()).getChildren().removeIf(n -> n instanceof Button);
                    ((HBox) status.getParent()).getChildren().add(retry);
                });
            } catch (Exception failure) {
                op.fail(failure);
                Platform.runLater(() -> {
                    setState(State.FAILED, String.valueOf(failure.getMessage()));
                    progress.setVisible(false);
                });
            }
        });
    }

    private static String describe(CorpusStore.CorpusSummary s) {
        return "sources=%d occurrences=%d utterances=%d (train=%d) tokens=%d db=%.1f MiB tokenizer=%s"
            .formatted(s.sources(), s.occurrences(), s.utterances(), s.trainUtterances(), s.tokens(),
                s.dbBytes() / 1048576.0, shortIdentity(s.tokenizerIdentity()));
    }

    private static String shortIdentity(String identity) {
        return identity == null || identity.isEmpty() ? "(none)" : identity.split(" ")[0];
    }

    private void setState(State state, String detail) {
        status.setText(state + (detail == null || detail.isEmpty() ? "" : " — " + detail));
    }

    // ---------------------------------------------------------------- imports

    private void pickTranscript() { importText("Role-delimited transcript", "*.txt", true); }
    private void pickText() { importText("Plain text (one utterance per line)", "*.txt", false); }
    private void pickArchive() { importText("Chat export archive", "*.zip", true); }

    private void importText(String title, String extension, boolean archivePicker) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(title, extension));
        File file = chooser.showOpenDialog(stage);
        if (file == null) return;
        importKind = archivePicker ? "archive" : "text";
        CorpusStore.Split chosen = CorpusStore.Split.valueOf(split.getValue());
        runImport(() -> {
            CorpusStore corpus = store.get();
            return archivePicker
                ? (extension.equals("*.zip")
                    ? corpus.importArchive(file.toPath(), chosen, p -> report(p.items(), p.newUtterances()))
                    : corpus.importTranscript(file.toPath(), chosen, p -> report(p.items(), p.newUtterances())))
                : corpus.importTextFile(file.toPath(), chosen, p -> report(p.items(), p.newUtterances()));
        });
    }

    private void pickFolder() {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Source folder snapshot");
        File dir = chooser.showDialog(stage);
        if (dir == null) return;
        importKind = "folder";
        runImport(() -> {
            CorpusStore corpus = store.get();
            CorpusStore.FolderImport result = corpus.importFolder(dir.toPath(),
                p -> report(p.files(), p.bytes()));
            return new CorpusStore.TextImport(result.sourceRid(), result.name(), result.alreadyImported(),
                new CorpusStore.TextProgress(result.progress().files(), 0, 0, 0));
        });
    }

    private void report(long done, long total) {
        Platform.runLater(() -> setState(State.IMPORTING, "items=" + done + " new-utterances=" + total));
    }

    private void runImport(java.util.concurrent.Callable<CorpusStore.TextImport> work) {
        setState(State.IMPORTING, "starting");
        progress.setVisible(true);
        var op = SessionTelemetry.span("corpus", "import", Map.of("kind", importKind));
        importThread(() -> {
            try {
                CorpusStore.TextImport result = work.call();
                op.end(LiveTelemetry.OK, Map.of("alreadyImported", result.alreadyImported()));
                Platform.runLater(() -> {
                    setState(result.alreadyImported() ? State.READY : State.READY,
                        result.alreadyImported() ? "already imported: " + result.name()
                            : "imported " + result.name() + " — " + result.progress());
                    progress.setVisible(false);
                    refreshInBackground();
                });
            } catch (Exception failure) {
                op.fail(failure);
                Platform.runLater(() -> {
                    setState(State.FAILED, String.valueOf(failure.getMessage()));
                    progress.setVisible(false);
                    refreshInBackground();
                    alert("Import failed", failure);
                });
            }
        });
    }

    private void refreshInBackground() {
        thread(() -> {
            CorpusStore corpus = store.get();
            if (corpus == null) return;
            try {
                CorpusStore.CorpusSummary s = corpus.summary();
                // Every store read happens on this thread — the FX thread only touches controls.
                // sourcesWithStats also backfills tallies for sources imported before stat
                // persistence (one Says-traversal per legacy source, then written back).
                List<CorpusStore.SourceRow> sourceRows = corpus.sourcesWithStats(200, 0);
                pageCursor = -1;
                pageStarts.clear();
                List<CorpusStore.UtteranceRow> page = corpus.utterancesAfter(-1, 200);
                pageLastDense = page.isEmpty() ? -1 : page.get(page.size() - 1).denseId();
                Platform.runLater(() -> {
                    setState(State.READY, describe(s));
                    sources.setItems(FXCollections.observableArrayList(sourceRows));
                    utterances.getItems().setAll(page.stream()
                        .map(CorpusApp::utteranceLine)
                        .toList());
                });
            } catch (Exception failure) {
                Platform.runLater(() -> setState(State.FAILED, String.valueOf(failure.getMessage())));
            }
        });
    }

    private static String utteranceLine(CorpusStore.UtteranceRow r) {
        return "%s  [%s#%d] %s".formatted(r.rid(), r.split(), r.denseId(), abbreviate(r.surface()));
    }

    private void moveUtterancePage(int delta) {
        CorpusStore corpus = store.get();
        if (corpus == null) return;
        thread(() -> {
            long target;
            if (delta > 0) {
                target = pageLastDense; // keyset: strictly after the displayed page's last row
                if (target < 0) return;
            } else {
                Long previous = pageStarts.pollFirst();
                if (previous == null) return; // no earlier page: the button was already truthful
                target = previous;
            }
            List<CorpusStore.UtteranceRow> rows = corpus.utterancesAfter(target, 200);
            if (rows.isEmpty()) {
                if (delta > 0) LiveTelemetry.count("ui.page.end");
                else pageStarts.addFirst(target);
                return;
            }
            if (delta > 0) pageStarts.addFirst(pageCursor);
            pageCursor = target;
            pageLastDense = rows.get(rows.size() - 1).denseId();
            LiveTelemetry.count(delta > 0 ? "ui.page.next" : "ui.page.prev");
            Platform.runLater(() -> utterances.getItems().setAll(rows.stream()
                .map(CorpusApp::utteranceLine)
                .toList()));
        });
    }

    private static String abbreviate(String surface) {
        return surface.length() <= 110 ? surface : surface.substring(0, 107) + "…";
    }

    private void alert(String title, Exception failure) {
        Alert alert = new Alert(Alert.AlertType.ERROR, String.valueOf(failure.getMessage()));
        alert.setHeaderText(title);
        alert.show();
    }

    /** Bounded named executors — never thread-per-click, never an import starving paging:
     *  UI_WORK serializes fast store reads (open/refresh/pages/evidence builds); IMPORT_WORK
     *  isolates long imports so browsing stays responsive during them. */
    private static final java.util.concurrent.ExecutorService UI_WORK =
        java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
            var t = new Thread(r, "dumbmachine-ui-worker");
            t.setDaemon(true);
            return t;
        });
    private static final java.util.concurrent.ExecutorService IMPORT_WORK =
        java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
            var t = new Thread(r, "dumbmachine-import-worker");
            t.setDaemon(true);
            return t;
        });

    private static void thread(Runnable work) {
        UI_WORK.execute(work);
    }

    private static void importThread(Runnable work) {
        IMPORT_WORK.execute(work);
    }

    @Override
    public void stop() {
        if (diagPoller != null) diagPoller.stop();
        LearningLoop current = loop;
        if (current != null) current.close();
        com.microsoft.z3.Context context = loopZ3;
        if (context != null) context.close();
        CorpusStore corpus = store.get();
        if (corpus != null) corpus.close();
        SessionTelemetry.event("app.shutdown", Map.of("reason", "JavaFX stop"));
        SessionTelemetry.stop(); // flush exactly once (shutdown hook path is idempotent)
    }

    public static void main(String[] args) {
        launch(args);
    }
}
