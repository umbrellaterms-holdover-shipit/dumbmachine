package dumbmachine.ui;

import dumbmachine.learning.*;
import dumbmachine.oracle.*;
import dumbmachine.persistence.Database;
import dumbmachine.persistence.Sql;
import dumbmachine.population.*;
import dumbmachine.settings.ModelSettings;
import dumbmachine.telemetry.LiveTelemetry;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Duration;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.*;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/** Primary workflow: one machine, durable learning contexts, fresh heads on invalidation.
 *  The author-driven AAC cycle was retired (owner mandate 2026-12-19); the machine-owned
 *  active sweep and rule tasks take its place. This view owns the Invalidate learning /
 *  Start fresh control and shows the learner population as durable history under the
 *  current context. Database work stays off the FX thread. */
public final class LearnView {
    private LearnView(){}
    private record Row(long learner,String name,String state,long head,String contextKey,String detail,String spend){}
    private record Snapshot(String context,long epoch,List<Row> rows,String ledger,String evidence,String corpus,
                            String models,String status,List<String> comparison,int archived,int persistedSessionLimit){}
    private static String USD(long micros){return String.format(Locale.ROOT,"$%.4f",micros/1e6);}

    /** Offline acceptance seam: shared with the Sweep workflow via {@link CoordinatorRuntime}. The
     *  primary Learn workflow runs the same production coordinator/spec path; injected scripted
     *  providers replace ONLY the external inference boundary and are consumed (cleared) by the next
     *  continuous run. Never a metric/mock on the live path. */
    public static void injectScriptedProviders(ActiveSweep.Oracle oracle,LearningCoordinator.Author author,String oracleVersion){
        CoordinatorRuntime.injectScriptedProviders(oracle,author,oracleVersion);
    }
    public static void clearScriptedProviders(){
        CoordinatorRuntime.clearScriptedProviders();
    }

    public static javafx.scene.Parent open(Executor worker,Path db,Consumer<String> navigate){
        var heading=new Label("Learn from your corpus");heading.getStyleClass().add("heading");
        var intro=new Label("One production machine learns bidirectional substitution evidence from your corpus: machine-run active sweeps select the experiments, executable CLIPS colors carry the derived knowledge, and rule tasks give the theory author fixed briefs. Learning state lives under a durable context; invalidating it archives learned state and forks fresh heads without touching the corpus.");intro.setWrapText(true);
        var corpus=new Label("Checking corpus…");corpus.setWrapText(true);
        var models=new Label();models.setWrapText(true);
        var contextLabel=new Label("Learning context: …");contextLabel.setWrapText(true);
        var importButton=new Button("Import corpus");importButton.setOnAction(e->navigate.accept("Corpus"));
        var settings=new Button("Model settings");settings.setOnAction(e->navigate.accept("Settings"));
        var invalidate=new Button("Invalidate learning / Start fresh");invalidate.getStyleClass().add("danger-button");
        invalidate.setTooltip(new Tooltip("Archive all current learned state (learner heads, evidence, in-flight author work) under the old context and fork fresh active heads from the preserved root. No rows are deleted: the corpus, provenance, ledger and chat history stay byte-identical. Old learned state becomes historical and is never read by the fresh context."));
        var refresh=new Button("Refresh");
        var status=new Label("Loading…");status.setWrapText(true);
        var ledger=new Label();ledger.setWrapText(true);
        var evidence=new Label();evidence.setWrapText(true);
        var table=new TableView<Row>();table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        var comparison=new TextArea();comparison.setEditable(false);comparison.setWrapText(true);comparison.setPrefRowCount(4);
        comparison.setPromptText("Historical head comparisons (matched settings only) appear here.");

        // ---- STANDALONE P1: primary continuous learning workflow (the one the owner uses) ----
        // One obvious Start / Pause (resume-safe) / Resume workflow backed by the shared production
        // coordinator. It runs repeated bounded cycles automatically until explicit pause/stop, a
        // resource or budget limit, a genuine lack of eligible work, or an unrecoverable error.
        var learnControls=new Label("Continuous learning");learnControls.getStyleClass().add("heading");
        var learnIntro=new Label("Start the machine learning continuously: the coordinator cold-starts from the "
            +"corpus, runs bounded active sweeps, mines open queries, sends narrow code-only tasks to the theory author, "
            +"scores/promotes/rejects locally, emits machine COMPOSE grammar, and reuses the adopted head for the next "
            +"cycle — until you pause/stop, a budget/resource limit, or genuine exhaustion. No automatic paid run after launch.");
        learnIntro.setWrapText(true);
        var budget=new Spinner<Integer>(1,10000,64);budget.setEditable(true);
        var workers=new Spinner<Integer>(1,16,4);workers.setEditable(true);
        var exploration=new Spinner<Double>(0.0,1.0,0.15,0.05);exploration.setEditable(true);
        var poolSize=new Spinner<Integer>(16,512,96);poolSize.setEditable(true);
        var maxTasks=new Spinner<Integer>(1,16,2);maxTasks.setEditable(true);
        // OPERATIONAL SAFETY (P0): the SESSION budget is a cumulative limit across ALL external
        // inference (oracle + authoring + retries), separate from the per-cycle budget above. It is
        // enforced centrally and durably; consumed is never silently replenished by resume/restart.
        var sessionLimit=new Spinner<Integer>(1,10000,SessionBudget.DEFAULT_LIMIT);sessionLimit.setEditable(true);
        sessionLimit.setTooltip(new Tooltip("Cumulative session request budget across ALL external inference (oracle judgments, authoring, retries), separate from the per-cycle budget. Enforced before every dispatch; never replenished by resume or restart. Changing it during Start is a deliberate renewal, confirmed and recorded in the renewal history."));
        var sessionBudgetLabel=new Label("Session budget: —");sessionBudgetLabel.setWrapText(true);
        var startLearning=new Button("Start learning");startLearning.getStyleClass().add("primary-button");
        var pauseLearning=new Button("Pause (resume-safe)");pauseLearning.setDisable(true);
        var resumeLearning=new Button("Resume");resumeLearning.setDisable(true);
        var stopLearning=new Button("Stop");stopLearning.setDisable(true);
        stopLearning.setTooltip(new Tooltip("Stop the current learning run and do not allow resume. All acquired learning is preserved."));
        var learningStatus=new Label("Idle.");learningStatus.setWrapText(true);
        var learningLog=new TextArea();learningLog.setEditable(false);learningLog.setWrapText(true);
        learningLog.setPrefRowCount(8);learningLog.setPromptText("Live learning progress appears here.");
        // ---- OPERATIONAL VISIBILITY (P1): structured live telemetry, distinct from the raw log ----
        var stageLabel=new Label("—");var stageTimeLabel=new Label("—");var elapsedLabel=new Label("—");
        var validLabel=new Label("0");var invalidLabel=new Label("0");
        var authoredLabel=new Label("0");var rejectedLabel=new Label("0");var promotedLabel=new Label("0");var composedLabel=new Label("0");
        var headLabel=new Label("—");var stopReasonLabel=new Label("—");
        var telemetry=new GridPane();telemetry.setHgap(12);telemetry.setVgap(4);
        telemetry.addRow(0,new Label("Stage"),stageLabel,new Label("In stage"),stageTimeLabel);
        telemetry.addRow(1,new Label("Elapsed"),elapsedLabel,new Label("Head"),headLabel);
        telemetry.addRow(2,new Label("Valid"),validLabel,new Label("Invalid"),invalidLabel);
        telemetry.addRow(3,new Label("Authored"),authoredLabel,new Label("Rejected"),rejectedLabel);
        telemetry.addRow(4,new Label("Promoted"),promotedLabel,new Label("Composed"),composedLabel);
        telemetry.addRow(5,new Label("Stop reason"),stopReasonLabel,new Label(""),new Label(""));
        // RESPONSIVE (P4): the tuning controls WRAP as a flow instead of overflowing a fixed row,
        // so narrow windows never squeeze or hide a control.
        var settingsRow=new FlowPane(8,6,
            new Label("Budget/cycle"),budget,new Label("Workers"),workers,new Label("Exploration"),exploration,
            new Label("Pool"),poolSize,new Label("Max tasks"),maxTasks,
            new Label("Session limit"),sessionLimit);
        settingsRow.setStyle("-fx-padding: 2 0 2 0;");
        // STICKY LIFECYCLE BAR (P4): Start/Pause/Resume/Stop + run status + durable session budget
        // live OUTSIDE the scrolled page region — the primary safety controls stay reachable
        // wherever the operator has scrolled to.
        var lifecycleBar=new HBox(8,startLearning,pauseLearning,resumeLearning,stopLearning);
        var sticky=new VBox(8,lifecycleBar,learningStatus,sessionBudgetLabel);
        var page=new VBox(10,heading,intro,corpus,models,contextLabel,
            new HBox(8,importButton,settings,invalidate,refresh),
            status,ledger,evidence,
            learnControls,learnIntro,
            settingsRow,
            new Label("Live telemetry"),telemetry,new Label("Live progress"),learningLog,
            new Label("Learners (current context)"),table,
            new Label("Head comparisons (historical)"),comparison);
        // Minimum sizes (P4): every interactive/log region keeps a usable footprint inside the
        // scrolled page instead of collapsing to a sliver on short windows.
        learningLog.setMinHeight(220);learningLog.setPrefRowCount(10);
        table.setMinHeight(200);table.setPrefHeight(260);
        comparison.setMinHeight(120);
        VBox.setVgrow(page,Priority.ALWAYS);
        var box=PageShell.stickyTop(sticky,page);
        class Controller{
            boolean busy,loading;
            Row current;
            void columns(){
                table.getColumns().clear();
                String[] names={"Learner","State","Head","Context","Detail","Attributed spend"};
                for(int i=0;i<names.length;i++){
                    final int index=i;
                    var column=new TableColumn<Row,String>(names[i]);
                    column.setCellValueFactory(r->switch(index){
                        case 0 -> new ReadOnlyStringWrapper(r.getValue().name()+" (#"+r.getValue().learner()+")");
                        case 1 -> new ReadOnlyStringWrapper(r.getValue().state());
                        case 2 -> new ReadOnlyStringWrapper(Long.toString(r.getValue().head()));
                        case 3 -> new ReadOnlyStringWrapper(r.getValue().contextKey());
                        case 4 -> new ReadOnlyStringWrapper(r.getValue().detail());
                        default -> new ReadOnlyStringWrapper(r.getValue().spend());
                    });
                    table.getColumns().add(column);
                }
                var actions=new TableColumn<Row,Row>("Actions");
                actions.setCellValueFactory(r->new javafx.beans.property.ReadOnlyObjectWrapper<>(r.getValue()));
                actions.setCellFactory(c->new TableCell<>(){
                    @Override protected void updateItem(Row row,boolean empty){
                        super.updateItem(row,empty);
                        setText(null);setGraphic(null);
                        if(empty)return;
                        var buttons=new HBox(6);
                        var adopt=new Button("Adopt version…");adopt.setTooltip(new Tooltip("Reparent this idle learner to an existing sealed grammar version (explicit non-destructive recovery). Refused while it has an active session or belongs to a different context."));
                        adopt.setOnAction(e->reparent(row));
                        buttons.getChildren().add(adopt);
                        setGraphic(buttons);
                    }
                });
                table.getColumns().add(actions);
                table.refresh();
            }
            void reparent(Row row){
                if(busy||loading)return;
                var prompt=new TextInputDialog(Long.toString(row.head()));
                prompt.setTitle("Adopt a grammar version for "+row.name());
                prompt.setHeaderText("Reparent learner "+row.learner()+" to an existing sealed version");
                prompt.setContentText("Version ID (any sealed grammar version, including a prior historical head):");
                var answer=prompt.showAndWait();
                if(answer.isEmpty())return;
                long version;
                try{version=Long.parseLong(answer.get().strip());}catch(NumberFormatException ex){status.setText("Enter a numeric version ID.");return;}
                var confirm=new Alert(Alert.AlertType.CONFIRMATION,"Fork learner "+row.learner()+" from version "+version+"? This changes only that learner's head; no versions, evidence or ledger entries are modified.",ButtonType.OK,ButtonType.CANCEL);
                if(confirm.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;
                busy=true;controls();
                var task=new Task<Boolean>(){@Override protected Boolean call()throws Exception{
                    try(var c=Database.open(db)){new PopulationStore(c).forkLearnerFromVersion(row.learner(),version);}
                    return Boolean.TRUE;
                }};
                task.setOnSucceeded(e->{busy=false;reload();});
                task.setOnFailed(e->{busy=false;controls();status.setText("Reparent refused: "+task.getException().getMessage());});
                worker.execute(task);
            }
            void invalidate(){
                if(busy||loading)return;
                var confirm=new Alert(Alert.AlertType.CONFIRMATION,
                    "Invalidate learning and start fresh?\n\n"
                    +"• All current learned state is archived to quarantine_history under the old context (learner heads, in-flight learner states, unsealed author work).\n"
                    +"• Fresh sealed active heads are forked from the preserved root under a new context for every learner.\n"
                    +"• Nothing is deleted: corpus, provenance, ledger and chat history stay byte-identical.\n"
                    +"• Historical learned state becomes read-only and is never used by the fresh context.\n"
                    +"• In-flight/stale workers under the old context can no longer write into learning state.",
                    ButtonType.OK,ButtonType.CANCEL);
                if(confirm.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;
                busy=true;controls();status.setText("Invalidating learning…");
                var task=new Task<LearningContext.Reset>(){@Override protected LearningContext.Reset call()throws Exception{
                    try(var c=Database.open(db)){return new LearningContext(c).reset("user initiated from Learn");}
                }};
                task.setOnSucceeded(e->{busy=false;var r=task.getValue();
                    status.setText("Learning invalidated: context "+r.contextKey()+", fresh heads for "+r.freshHeads().size()+" learner(s), "+r.archivedRows()+" archived row(s).");reload();});
                task.setOnFailed(e->{busy=false;controls();status.setText("Invalidation failed: "+task.getException().getMessage());});
                worker.execute(task);
            }
            void controls(){
                invalidate.setDisable(busy||loading);
                refresh.setDisable(loading||busy);
            }
            // ---- STANDALONE P1/P0: continuous learning lifecycle (shared production coordinator) ----
            // Control state machine (OPERATIONAL SAFETY): Idle / Running / Pausing / Paused / Completed.
            //   Idle:      Start E, Pause D, Resume D, Stop D
            //   Running:   Start D, Pause E, Resume D, Stop E
            //   Pausing:   Start D, Pause D, Resume D, Stop E
            //   Paused:    Start D, Pause D, Resume E, Stop E
            //   Completed: Start E, Pause D, Resume D, Stop D
            final AtomicBoolean learningCancel=new AtomicBoolean(false);
            boolean learningPaused=false;      // a pause completed -> resumable
            boolean learningPauseRequested=false; // Pause clicked, still draining to the safe boundary
            boolean learningStopped=false;     // Stop clicked -> terminal, no resume
            Timeline budgetTimeline;
            // ---- P1 operational visibility: structured telemetry derived from coordinator progress ----
            long learningStartNanos=0, stageStartNanos=0;
            String currentStage="—";
            int cycleCount=0, validCount=0, invalidCount=0, authoredCount=0, rejectedCount=0, promotedCount=0, composedCount=0;
            void applyProgress(String message){
                // Progress LINES still stream into the raw log below; the structured labels are now
                // driven by LiveTelemetry snapshots (refreshLiveTelemetry) — never string-parsed.
                if(message==null||message.isBlank())return;
                updateTelemetry();
            }
            /** Pull the shared structured snapshot (thread-safe, in-memory) and refresh the
             *  telemetry labels. Called from the 1 s FX timeline — in-memory reads only, so this
             *  stays on the FX thread without touching the coordinator's worker executor. */
            void refreshLiveTelemetry(){
                var s=LiveTelemetry.snapshot();
                if(s.runElapsedMs()>0||!"idle".equals(s.runState())){
                    if(!s.stage().equals("—")){
                        currentStage=s.stage();
                        stageStartNanos=System.nanoTime()-s.stageAgeMs()*1_000_000;
                    }
                    var c=s.counters();
                    validCount=(int)(long)c.getOrDefault("sweep.valid",0L);
                    invalidCount=(int)(long)c.getOrDefault("sweep.invalid",0L);
                    authoredCount=(int)(long)c.getOrDefault("author.opened",0L);
                    rejectedCount=(int)(long)c.getOrDefault("author.rejected",0L);
                    promotedCount=(int)(long)c.getOrDefault("author.promoted",0L);
                    composedCount=(int)(long)c.getOrDefault("author.composed",0L);
                    long head=c.getOrDefault("head",0L);
                    if(head>0)headLabel.setText("#"+head);
                    if(s.stallSuspected()&&s.stallDetail()!=null){
                        stopReasonLabel.setText("stall suspected");
                        learningLog.appendText("[stall] "+s.stallDetail()+"\n");
                    }
                }
                updateTelemetry();
            }
            void updateTelemetry(){
                long now=System.nanoTime();
                long elapsedMs=TimeUnit.NANOSECONDS.toMillis(now-learningStartNanos);
                long stageMs=TimeUnit.NANOSECONDS.toMillis(now-stageStartNanos);
                stageLabel.setText(currentStage+" · "+formatDuration(stageMs));
                elapsedLabel.setText(formatDuration(elapsedMs));
                validLabel.setText(Integer.toString(validCount));
                invalidLabel.setText(Integer.toString(invalidCount));
                authoredLabel.setText(Integer.toString(authoredCount));
                rejectedLabel.setText(Integer.toString(rejectedCount));
                promotedLabel.setText(Integer.toString(promotedCount));
                composedLabel.setText(Integer.toString(composedCount));
            }
            static String formatDuration(long ms){
                long s=ms/1000;long m=s/60;s%=60;
                return m+"m "+s+"s";
            }
            void learningControls(){
                boolean running=learningTask!=null;
                boolean pausing=running&&learningPauseRequested;
                boolean paused=!running&&learningPaused;
                startLearning.setDisable(running||paused);   // Idle/Completed enable
                pauseLearning.setDisable(!(running&&!pausing)); // only in Running
                resumeLearning.setDisable(!paused);          // only in Paused
                stopLearning.setDisable(!(running||paused)); // Running/Pausing/Paused
            }
            Task<LearningCoordinator.Continuous> learningTask;
            void startLearning(boolean resume){
                if(learningTask!=null)return; // already running (or resuming)
                // Prevent a second simultaneous coordinator (across Learn AND Sweep).
                if(!LearningLock.tryAcquire()){
                    learningStatus.setText("A learning run is already in progress (on Learn or Sweep). Stop it before starting another.");
                    return;
                }
                // OPERATIONAL SAFETY (REAL_CORPUS_ACCEPTANCE P0): the spinner never silently
                // overwrites the durable limit. A changed value is a deliberate RENEWAL: confirmed
                // here, recorded in budget_renewals + telemetry, and only then applied. Declining
                // keeps the persisted limit and starts with it.
                int requested=sessionLimit.getValue();
                int persisted;
                try(var c=Database.open(db)){persisted=new SessionBudget(c).limit();}
                catch(Exception x){persisted=requested;}
                if(requested!=persisted){
                    int consumed;
                    try(var c=Database.open(db)){consumed=new SessionBudget(c).snapshot().consumed();}
                    catch(Exception x){consumed=0;}
                    var dlg=new Alert(Alert.AlertType.CONFIRMATION);
                    dlg.setTitle("Renew session budget");
                    dlg.setHeaderText("Change the durable session budget from "+persisted+" to "+requested+"?");
                    dlg.setContentText("Consumed so far: "+consumed+". The new limit applies immediately and is recorded in the renewal history; declining keeps the persisted limit. Continue?");
                    boolean confirmed=dlg.showAndWait().filter(ButtonType.OK::equals).isPresent();
                    if(!confirmed){
                        sessionLimit.getValueFactory().setValue(persisted);
                        learningLog.appendText("Session-budget renewal declined; continuing with the persisted limit "+persisted+".\n");
                    }
                }
                learningPaused=false;learningPauseRequested=false;learningStopped=false;
                learningCancel.set(false);
                learningStatus.setText(resume?"Resuming continuous learning…":"Starting continuous learning…");
                learningLog.clear();
                learningStartNanos=System.nanoTime();stageStartNanos=learningStartNanos;
                currentStage="starting";cycleCount=validCount=invalidCount=authoredCount=rejectedCount=promotedCount=composedCount=0;
                stageLabel.setText("—");stageTimeLabel.setText("—");elapsedLabel.setText("0m 0s");
                headLabel.setText("—");stopReasonLabel.setText("—");
                validLabel.setText("0");invalidLabel.setText("0");authoredLabel.setText("0");rejectedLabel.setText("0");
                promotedLabel.setText("0");composedLabel.setText("0");
                int b=budget.getValue(),w=workers.getValue(),p=poolSize.getValue();
                double ex=exploration.getValue();int mt=maxTasks.getValue();
                int sessionLimitValue=sessionLimit.getValue(); // possibly reverted by a declined renewal
                startBudgetTimeline();
                var task=new Task<LearningCoordinator.Continuous>(){
                    @Override protected LearningCoordinator.Continuous call()throws Exception{
                        try(var c=Database.open(db)){
                            // The durable limit is only written here when the operator confirmed a
                            // renewal above (spinner != persisted). Resume/restart never changes it.
                            if(sessionLimitValue!=new SessionBudget(c).limit())
                                new SessionBudget(c).renew(sessionLimitValue,"Learn start/restart confirmation");
                            var coordinator=new LearningCoordinator(c);
                            var spec=CoordinatorRuntime.spec(c,b,w,ex,p,mt,
                                OpenRouterOracle.versionFor(ModelSettings.current().oracleModel()));
                            if(spec==null)throw new IllegalStateException("No active learner/context. Import a corpus and set a learner first.");
                            updateMessage("Continuous learning starting under context "+spec.contextKey()+"…");
                            CoordinatorRuntime.clearScriptedProviders();
                            // Run up to a generous per-launch cycle cap; the loop keeps going until
                            // pause/stop, session-budget exhaustion, no-progress, or the cap.
                            return coordinator.runContinuous(spec,
                                (name,detail)->updateMessage("["+name+"] "+(detail==null?"":detail)),
                                learningCancel::get,()->false,4096);
                        }
                    }
                };
                task.messageProperty().addListener((o,a,n)->{if(n!=null&&!n.isBlank()){learningLog.appendText(n+"\n");applyProgress(n);}});
                task.setOnSucceeded(e->finishLearning(task));
                task.setOnFailed(e->{
                    learningTask=null;learningPaused=false;learningPauseRequested=false;
                    stopBudgetTimeline();
                    learningStatus.setText("Continuous learning failed: "+task.getException().getMessage());
                    learningLog.appendText("FAILED: "+task.getException().getMessage()+"\n");
                    LearningLock.release();
                    learningControls();reload();
                });
                learningTask=task;
                learningControls();
                worker.execute(task);
            }
            void finishLearning(Task<LearningCoordinator.Continuous> task){
                var con=task.getValue();
                learningTask=null;learningPauseRequested=false;
                stopBudgetTimeline();
                // Finalize structured telemetry: adopted head, stop reason, elapsed.
                headLabel.setText(con.head()>=0?"#"+con.head():"—");
                updateTelemetry();
                if(learningStopped||con.budgetExhausted()){
                    learningPaused=false;
                    String reason=con.budgetExhausted()?"session budget exhausted":"stopped by operator";
                    stopReasonLabel.setText(reason);
                    learningStatus.setText("Continuous learning "+reason+": "+con.summary());
                    learningLog.appendText("RUN "+(con.budgetExhausted()?"STOPPED (SESSION BUDGET EXHAUSTED)":"STOPPED")+": "+con.summary()+"\n");
                }else if(con.paused()){
                    learningPaused=true;
                    stopReasonLabel.setText("paused");
                    learningStatus.setText("Continuous learning PAUSED: "+con.summary());
                    learningLog.appendText("RUN PAUSED: "+con.summary()+"\n");
                }else{
                    learningPaused=false;
                    stopReasonLabel.setText(con.noProgress()?"no-progress (candidate space exhausted)":(con.exhausted()?"completed (cycle cap)":"completed"));
                    learningStatus.setText("Continuous learning "+con.summary());
                    learningLog.appendText("RUN ENDED: "+con.summary()+"\n");
                }
                LearningLock.release();
                learningControls();
                reload();
            }
            void pauseLearning(){
                if(learningTask==null)return;
                learningPauseRequested=true;
                learningCancel.set(true);
                learningStatus.setText("Pausing at the next safe cycle boundary (state saved; resumable)…");
                learningControls();
            }
            void resumeLearning(){
                if(learningTask!=null)return;
                if(!learningPaused)return;
                // A paused run terminated its task at a safe boundary; starting a fresh continuous
                // run resumes from the durable head/context (bootstrap idempotent, sweep resumable,
                // open queries already-resolved are never re-authored) WITHOUT replenishing the
                // durable session budget.
                startLearning(true);
            }
            void stopLearning(){
                learningStopped=true;
                if(learningTask!=null){
                    learningPauseRequested=true;
                    learningCancel.set(true);
                    learningStatus.setText("Stopping continuous learning at the next safe boundary…");
                    learningControls();
                }else{
                    // Paused with no active task: terminate, disallow resume.
                    learningPaused=false;
                    learningStatus.setText("Continuous learning stopped.");
                    learningLog.appendText("RUN STOPPED\n");
                    learningControls();
                }
            }
            void pauseOnNavigateAway(){
                // Never leave an inaccessible background paid session: leaving the Learn view asks the
                // coordinator to pause at the next safe boundary (resumable on return).
                if(learningTask!=null&&!learningPauseRequested){
                    learningPauseRequested=true;
                    learningCancel.set(true);
                    learningControls();
                }
            }
            // ---- Session-budget visibility (consumed / remaining / in-flight) ----
            // The poller runs on a DEDICATED single-thread executor, never on the coordinator's
            // worker: budget/heartbeat reads must stay responsive even while the coordinator task
            // occupies the shared worker (REAL_CORPUS_ACCEPTANCE telemetry-starvation defect).
            final java.util.concurrent.ExecutorService telemetryExecutor=
                java.util.concurrent.Executors.newSingleThreadExecutor(r->{
                    var t=new Thread(r,"learn-telemetry");t.setDaemon(true);return t;
                });
            void startBudgetTimeline(){
                stopBudgetTimeline();
                budgetTimeline=new Timeline(new KeyFrame(Duration.seconds(1),e->{
                    refreshSessionBudget();
                    refreshLiveTelemetry(); // structured snapshot: in-memory, FX-thread safe
                }));
                budgetTimeline.setCycleCount(Animation.INDEFINITE);
                budgetTimeline.play();
            }
            void stopBudgetTimeline(){if(budgetTimeline!=null){budgetTimeline.stop();budgetTimeline=null;}}
            void refreshSessionBudget(){
                var t=new Task<String>(){@Override protected String call(){
                    try(var c=Database.open(db)){
                        var s=new SessionBudget(c).snapshot();
                        return String.format(Locale.ROOT,"Session budget: %d / %d used · %d remaining · %d in-flight",
                            s.consumed(),s.limit(),s.remaining(),s.inFlight());
                    }catch(Exception x){return null;}
                }};
                t.setOnSucceeded(ev->{if(t.getValue()!=null)sessionBudgetLabel.setText(t.getValue());});
                telemetryExecutor.execute(t);
            }
            Snapshot load()throws Exception{
                var s=ModelSettings.current();
                try(var c=Database.open(db)){
                    var context=new LearningContext(c);
                    long epoch=context.epoch();String contextKey=context.current();
                    var ps=new PopulationStore(c);
                    var pop=ps.defaultPopulation();
                    var learners=ps.learners(pop.id());
                    var ledger=new ResourceLedger(c).summary(pop.id());
                    long sentences=Sql.number(c,"SELECT COUNT(*) FROM sentences WHERE split='TRAIN'");
                    long words=Sql.number(c,"SELECT COUNT(*) FROM tokens");
                    int archived=(int)Sql.number(c,"SELECT COUNT(*) FROM quarantine_history");
                    var rows=new ArrayList<Row>();
                    long attempts=0,completed=0,pending=0;
                    for(var learner:learners){
                        long attributed=attribution(c,learner.id());
                        String detail=learner.detail();
                        try(var p=Sql.prepare(c,"SELECT detail FROM improvement_sessions WHERE learner_id=? ORDER BY id DESC LIMIT 1",learner.id());var r2=p.executeQuery()){
                            if(r2.next()&&r2.getString(1)!=null&&!r2.getString(1).isBlank())detail=r2.getString(1);
                        }
                        var q=queueStats(c,learner.id());
                        attempts+=q[0];completed+=q[1];pending+=q[2];
                        rows.add(new Row(learner.id(),learner.name(),learner.state(),learner.currentVersion(),learner.contextKey(),
                            detail==null||detail.isBlank()?"—":detail,USD(attributed)));
                    }
                    long cacheHits=Math.max(0,completed-attempts);
                    // Load the PERSISTED session limit into the spinner so a restart/resume shows
                    // the durable value (never a silently-overwriting default).
                    int persistedLimit=new SessionBudget(c).limit();
                    String statusText;
                    if(sentences==0)statusText="Import a training corpus to begin.";
                    else statusText="Ready. The machine-owned active sweep will drive experiments under this context.";
                    return new Snapshot(contextKey,epoch,List.copyOf(rows),
                        "Shared ledger: pending reservations "+USD(ledger.reservedMicros())+" · known spend "+USD(ledger.knownMicros())+" · accounted "+USD(ledger.accountedMicros())
                            +(ledger.availableMicros()<0?" · no total cap":" · available "+USD(ledger.availableMicros()))+(ledger.overrun()?" · OVERRUN":"")
                            +" · "+archived+" archived quarantine row(s)",
                        "Evidence: "+attempts+" attempts · "+completed+" judgments used · "+pending+" pending · ~"+cacheHits+" shared cache hits.",
                        String.format(Locale.ROOT,"%,d training sentences · %,d vocabulary entries",sentences,words),
                        "Author: "+s.authorModel()+"\nOracle: "+s.oracleModel()+" · "+ModelSettings.keySource(),statusText,comparisonLines(c),archived,
                        persistedLimit);
                }
            }
            void reload(){
                if(loading||busy)return;
                loading=true;controls();
                var task=new Task<Snapshot>(){@Override protected Snapshot call()throws Exception{return load();}};
                task.setOnSucceeded(e->{loading=false;display(task.getValue());});
                task.setOnFailed(e->{loading=false;controls();status.setText("Could not read learning state: "+task.getException().getMessage());});
                worker.execute(task);
            }
            void display(Snapshot s){
                corpus.setText(s.corpus());models.setText(s.models());status.setText(s.status());
                contextLabel.setText("Learning context: "+s.context()+" (epoch "+s.epoch()+") · invalidate archives learned state and forks fresh heads without touching the corpus.");
                // Spinner reflects the durable limit (operator edits still win while typing; only an
                // active learning task suppresses the refresh so a mid-run edit is not clobbered).
                if(learningTask==null&&sessionLimit.getValue()!=s.persistedSessionLimit())
                    sessionLimit.getValueFactory().setValue(s.persistedSessionLimit());
                ledger.setText(s.ledger());evidence.setText(s.evidence());
                table.setItems(FXCollections.observableArrayList(s.rows()));
                comparison.setText(String.join("\n",s.comparison()));
                controls();
            }
        }
        final var controller=new Controller();
        refresh.setOnAction(e->controller.reload());
        invalidate.setOnAction(e->controller.invalidate());
        startLearning.setOnAction(e->controller.startLearning(false));
        pauseLearning.setOnAction(e->controller.pauseLearning());
        resumeLearning.setOnAction(e->controller.resumeLearning());
        stopLearning.setOnAction(e->controller.stopLearning());
        controller.columns();
        box.parentProperty().addListener((o,a,n)->{
            if(n!=null){if(!controller.busy)controller.reload();}
            else controller.pauseOnNavigateAway(); // never leave an inaccessible background paid run
        });
        controller.reload();
        return box;
    }
    private static long[] queueStats(Connection c,long learner)throws java.sql.SQLException{
        String experiments="SELECT cy.active_experiment FROM improvement_cycles cy JOIN improvement_sessions s ON s.id=cy.session_id WHERE s.learner_id=? AND cy.active_experiment IS NOT NULL"
            +" UNION SELECT b.experiment_id FROM benchmark_runs b JOIN improvement_cycles cy ON b.id IN (cy.parent_benchmark,cy.trial_benchmark) JOIN improvement_sessions s ON s.id=cy.session_id WHERE s.learner_id=? AND b.experiment_id IS NOT NULL";
        long attempts=0,completed=0,pending=0;
        try(var p=Sql.prepare(c,"SELECT COUNT(*),COUNT(DISTINCT CASE WHEN o.query_id IS NOT NULL THEN o.query_id END) FROM oracle_attempts a JOIN experiments e ON e.id=a.experiment_id LEFT JOIN observations o ON o.query_id=a.query_id WHERE e.id IN ("+experiments+")",learner,learner);var r=p.executeQuery()){
            if(r.next()){attempts=r.getLong(1);completed=r.getLong(2);}
        }
        try(var p=Sql.prepare(c,"SELECT COUNT(*) FROM experiment_candidates ec JOIN experiments e ON e.id=ec.experiment_id WHERE e.id IN ("+experiments+") AND ec.state='PENDING' AND NOT EXISTS(SELECT 1 FROM observations o WHERE o.query_id=ec.query_id)",learner,learner);var r=p.executeQuery()){
            if(r.next())pending=r.getLong(1);
        }
        return new long[]{attempts,completed,pending};
    }
    private static long attribution(Connection c,long learner)throws java.sql.SQLException{
        String experiments="SELECT cy.active_experiment FROM improvement_cycles cy JOIN improvement_sessions s ON s.id=cy.session_id WHERE s.learner_id=? AND cy.active_experiment IS NOT NULL"
            +" UNION SELECT b.experiment_id FROM benchmark_runs b JOIN improvement_cycles cy ON b.id IN (cy.parent_benchmark,cy.trial_benchmark) JOIN improvement_sessions s ON s.id=cy.session_id WHERE s.learner_id=? AND b.experiment_id IS NOT NULL";
        return Sql.number(c,"SELECT COALESCE(SUM(CASE WHEN l.state='ACTUAL' THEN COALESCE(l.actual_micros,l.amount_micros) ELSE l.amount_micros END),0) FROM reservation_ledger l WHERE l.state IN ('RESERVED','ACTUAL') AND ((l.ref_kind='AUTHOR_RUN' AND l.ref_id IN (SELECT cy.author_run FROM improvement_cycles cy JOIN improvement_sessions s ON s.id=cy.session_id WHERE s.learner_id=?) ) OR (l.ref_kind='ORACLE_ATTEMPT' AND l.ref_id IN (SELECT a.id FROM oracle_attempts a WHERE a.experiment_id IN ("+experiments+"))))",learner,learner,learner);
    }
    private static List<String> comparisonLines(Connection c)throws java.sql.SQLException{
        var out=new ArrayList<String>();
        for(var result:new PopulationCompare(c).recent(5)){
            out.add("Comparison #"+result.id()+" · "+result.profile());
            for(var h:result.heads()){
                String validity=h.fullyBinary()?String.format(Locale.ROOT,"valid-novel [%.3f, %.3f]",h.validNovelLow(),h.validNovelHigh()):"awaiting binary judgments";
                String efficiency=h.efficiency()==null?"":" · payload "+String.format(Locale.ROOT,"%.2f",h.efficiency());
                String intermediates=h.intermediateFragments()==0&&h.reusedIntermediates()==0?"":" · intermediates "+h.intermediateFragments()+" (reused "+h.reusedIntermediates()+")";
                out.add("  "+h.name()+" #"+h.learner()+" · version "+h.version()+" · "+h.eligible()+" eligible, "+h.sampled()+" sampled, "+h.valid()+"/"+h.invalid()+"/"+h.uncertain()+" · "+(h.bounded()?"bounded":"exhaustive")+" · "+validity+efficiency+intermediates);
            }
            if(result.heads().isEmpty())out.add("  (no heads recorded)");
        }
        if(out.isEmpty())out.add("No comparisons yet.");
        return out;
    }
}
