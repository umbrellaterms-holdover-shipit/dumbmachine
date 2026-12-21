package dumbmachine.app;

import dumbmachine.clips.NativeSmoke;
import dumbmachine.persistence.Database;
import javafx.application.Application;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.layout.BorderPane;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.scene.Node;
import javafx.scene.layout.Priority;
import dumbmachine.ui.LibraryViews;
import java.nio.file.Path;
import java.time.Duration;

public final class DumbmachineApp extends Application {
    /** STARTUP_RELIABILITY: the resolved application database path. Overridable
     *  (-Ddumbmachine.db=…) so representative populated copies can be verified against the real
     *  application without touching the owner's live database. Default unchanged. */
    static Path databasePath(){
        return Path.of(System.getProperty("dumbmachine.db","data/dumbmachine.db"))
            .toAbsolutePath().normalize();
    }
    private AppRuntime runtime;
    /** The live runtime for diagnostics and acceptance drivers (null before start()); a minimal
     *  seam in the same spirit as LearnView's scripted-provider injection. */
    private static volatile AppRuntime sharedRuntime;
    public static AppRuntime runtime(){return sharedRuntime;}
    private javafx.animation.Timeline telemetrySamples;
    private final TextArea diagnostics = new TextArea();
    private final Label status = new Label("Not checked");
    private final Button run = new Button("Run foundation checks");

    @Override public void start(Stage stage) {
        try{dumbmachine.telemetry.SessionTelemetry.start(Path.of(System.getProperty("dumbmachine.telemetry",
            Path.of(System.getProperty("user.home"),"Documents","Dumbmachine","Telemetry").toString())));}
        catch(java.io.IOException ex){System.err.println("Telemetry unavailable: "+ex.getClass().getSimpleName());}
        // STARTUP_RELIABILITY P0: the independent heartbeat starts at PROCESS LAUNCH — before any
        // database, migration or UI work — so startup stalls are visible from the first second,
        // including while a legitimate migration runs. Idempotent; survives worker starvation.
        dumbmachine.telemetry.LiveTelemetry.start();
        dumbmachine.telemetry.SessionTelemetry.event("app.launch",java.util.Map.of(
            "db",databasePath().toString()));
        dumbmachine.telemetry.LiveTelemetry.stageBegin("app.start","database and UI initializing");
        Thread.setDefaultUncaughtExceptionHandler((thread,error)->{dumbmachine.telemetry.SessionTelemetry.error("uncaught",error);error.printStackTrace();});
        runtime=AppRuntime.create(databasePath());
        sharedRuntime=runtime;
        runtime.database.start();
        runtime.database.whenDone().thenAccept(snap ->
            dumbmachine.telemetry.LiveTelemetry.stageEnd(
                snap.state()==dumbmachine.app.DbInit.State.FAILED
                    ? dumbmachine.telemetry.LiveTelemetry.FAILED
                    : dumbmachine.telemetry.LiveTelemetry.OK,
                "database "+snap.state()+" after "+snap.elapsedMs()/1000+"s"));
        var nav = new ListView<String>();
        var basic = java.util.List.of("Learn","Corpus","Chat","Generate","Performance","Settings");
        // STANDALONE P1: the primary paragraph Generate screen stays present in BOTH laboratory
        // states. Enabling Laboratory tools only ADDS diagnostic pages; it never removes Generate.
        var advanced = java.util.List.of("Learn","Sweep","Corpus","Chat","Generate","Performance","Settings","Overview","Vocabulary / Colors","Fragments","Productions / Versions","Generator","Active Learning","Experiments");
        nav.getItems().setAll(basic);
        // STARTUP_RELIABILITY (acceptance-diagnosed): the sidebar must stay a single-selection
        // model. In SINGLE mode every select(item) clears prior selection state; keeping the
        // default explicit guards the selection semantics this screen relies on (a diverged
        // selectedIndices/selectedItem state — selectedIndex=-1 with a stale set bit — makes
        // MultipleSelectionModelBase.select(T) silently no-op on isSelected(i), freezing
        // programmatic navigation; diagnosed from an acceptance thread/journal reproduction).
        nav.getSelectionModel().setSelectionMode(javafx.scene.control.SelectionMode.SINGLE);
        var laboratory = new CheckBox("Laboratory tools");
        laboratory.setOnAction(e -> {
            String selected = nav.getSelectionModel().getSelectedItem();
            nav.getItems().setAll(laboratory.isSelected()?advanced:basic);
            nav.getSelectionModel().select(nav.getItems().contains(selected)?selected:"Learn");
        });
        java.util.function.Consumer<String> navigate = name -> {
            if(!nav.getItems().contains(name)){laboratory.setSelected(true);nav.getItems().setAll(advanced);}
            nav.getSelectionModel().select(name);
        };
        nav.setPrefWidth(200);
        var title = new Label("Overview");
        title.getStyleClass().add("heading");
        var subtitle = new Label("Wave 7 — autonomous grammar improvement");
        var placeholder = new Label();
        placeholder.setWrapText(true);
        diagnostics.setEditable(false);
        diagnostics.setWrapText(true);
        diagnostics.setPrefRowCount(12);
        var overview = new VBox(12, subtitle, status, run, diagnostics);
        var content = new VBox();
        VBox.setVgrow(content, Priority.ALWAYS);
        var dbPath = databasePath();
        var library = new LibraryViews(runtime.reads, runtime.tasks, stage, dbPath);
        var body = new VBox(16, title, content);
        var learnView = new Node[1];
        var chatView = new Node[1];
        // Preserve the corpus import task, progress, and controls across navigation.
        var corpusView = new Node[1];
        body.setPadding(new Insets(24));
        nav.getSelectionModel().selectedItemProperty().addListener((obs, previous, selected) -> {
            if (selected == null) return;
            title.setText(selected);
            dumbmachine.telemetry.SessionTelemetry.event("ui.navigation",java.util.Map.of("view",selected));
            Node view;
            if (selected.equals("Learn")) {
                if(learnView[0]==null)learnView[0]=dumbmachine.ui.LearnView.open(runtime,navigate);
                view=learnView[0];
            }
            else if (selected.equals("Sweep")) view = dumbmachine.ui.SweepView.open(runtime);
            else if (selected.equals("Overview")) view = overview;
            else if (selected.equals("Generator")) view = dumbmachine.ui.GeneratorView.open(runtime.tasks, dbPath);
            else if (selected.equals("Generate")) view = dumbmachine.ui.GenerateView.open(runtime.tasks, dbPath);
            else if (selected.equals("Chat")) {
                if (chatView[0] == null) chatView[0] = dumbmachine.ui.ChatView.open(dbPath);
                view = chatView[0];
            }
            else if (selected.equals("Experiments")) view = dumbmachine.ui.OracleView.open(runtime.tasks, dbPath);
            else if (selected.equals("Performance")) view = dumbmachine.ui.PerformanceView.open(runtime.tasks, dbPath);
            else if (selected.equals("Settings")) view = dumbmachine.ui.SettingsView.open(dbPath, runtime.tasks);
            else if (selected.equals("Corpus")) {
                if (corpusView[0] == null) corpusView[0] = library.open(selected);
                view = corpusView[0];
            }
            else if (library.supports(selected)) view = library.open(selected);
            else {
                placeholder.setText(selected + " is planned in BUILD_PLAN.md; not implemented yet.");
                view = placeholder;
            }
            // RESPONSIVE PAGE SHELL (REAL_CORPUS_ACCEPTANCE P4): every screen renders inside the
            // shared fit-to-width, vertically-scrollable shell. The Learn view manages its own
            // shell (its lifecycle Start/Pause/Resume/Stop bar stays sticky above the scrolled
            // page), so it is not wrapped again here.
            if(view instanceof javafx.scene.layout.BorderPane) content.getChildren().setAll(view);
            else content.getChildren().setAll(dumbmachine.ui.PageShell.wrap(view));
            VBox.setVgrow(content, Priority.ALWAYS);
        });
        nav.getSelectionModel().selectFirst();
        var sidebar=new VBox(8,nav,laboratory,dumbmachine.ui.TelemetryControls.create(stage,dbPath));VBox.setVgrow(nav,Priority.ALWAYS);sidebar.setPadding(new Insets(8));
        var root = new BorderPane(body, null, null, null, sidebar);
        var scene = new Scene(root, 1000, 640);
        var css = getClass().getResource("/dumbmachine.css");
        if (css != null) scene.getStylesheets().add(css.toExternalForm());
        stage.setScene(scene);
        stage.setTitle("Dumbmachine — Grammar Laboratory");
        run.setOnAction(e -> check());
        stage.show();
        telemetrySamples=new javafx.animation.Timeline(new javafx.animation.KeyFrame(javafx.util.Duration.seconds(30),sampleEvent->dumbmachine.telemetry.SessionTelemetry.sample()));
        telemetrySamples.setCycleCount(javafx.animation.Animation.INDEFINITE);telemetrySamples.play();
        // STARTUP_RELIABILITY: foundation checks run only AFTER database readiness (they verify
        // the schema), on the reads domain — never ahead of UI reads on a shared worker.
        runtime.database.whenDone().thenAccept(snap -> {
            if(snap.finished()&&snap.state()!=dumbmachine.app.DbInit.State.FAILED) javafx.application.Platform.runLater(this::check);
            else status.setText("Database not ready: "+snap.state()+(snap.error()==null?"":" — "+snap.error()));
        });
    }

    private void check() {
        run.setDisable(true);
        status.setText("Checking local dependencies…");
        var task = new Task<String>() {
            @Override protected String call() {
                StringBuilder report = new StringBuilder();
                try (var db = Database.client(runtime.database.dbPath())) {
                    String result = Database.verify(db);
                    report.append("PASS: ").append(result).append('\n');
                } catch (Exception | LinkageError e) {
                    report.append("FAIL: SQLite: ").append(e).append('\n');
                }
                try {
                    String result = NativeSmoke.run(Duration.ofSeconds(15));
                    report.append("PASS: ").append(result).append('\n');
                } catch (Exception | LinkageError e) {
                    report.append("FAIL: CLIPS: ").append(e).append('\n');
                }
                return report.toString();
            }
        };
        task.setOnSucceeded(e -> {
            diagnostics.setText(task.getValue());
            status.setText(task.getValue().contains("FAIL:") ? "Integration check failed" : "Foundation checks passed");
            dumbmachine.telemetry.SessionTelemetry.event("foundation.result",java.util.Map.of("pass",!task.getValue().contains("FAIL:")));
            run.setDisable(false);
        });
        task.setOnFailed(e -> {
            diagnostics.setText(String.valueOf(task.getException()));
            status.setText("Integration check failed");
            run.setDisable(false);
        });
        runtime.reads.execute(task);
    }

    @Override public void stop() {
        if(telemetrySamples!=null)telemetrySamples.stop();
        if(runtime!=null)runtime.shutdown();
        dumbmachine.telemetry.LiveTelemetry.stop();
        dumbmachine.telemetry.SessionTelemetry.stop();
    }
}
