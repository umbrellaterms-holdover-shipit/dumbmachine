package dumbmachine.ui;

import dumbmachine.author.AuthorContext;
import dumbmachine.author.OpenRouterAuthor;
import dumbmachine.evaluation.Benchmark;
import dumbmachine.improvement.QuickLearning;
import dumbmachine.oracle.*;
import dumbmachine.persistence.Database;
import dumbmachine.persistence.Sql;
import dumbmachine.population.*;
import dumbmachine.settings.ModelSettings;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.*;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/** Primary workflow: a population of independent learners with shared budgets, per-learner controls,
 *  durable spend accounting and periodic head comparisons. Database work stays off the FX thread. */
public final class LearnView {
    private LearnView(){}
    private record Row(long learner,String name,String state,long head,long session,int cyclesDone,int cyclesLimit,
                       String stage,long valid,long invalid,long sampled,String spend,long attributed,boolean resumable,boolean blocked){}
    private record Snapshot(boolean running,List<Row> rows,long reservedMicros,long knownMicros,long accountedMicros,
                            long availableMicros,boolean overrun,long attempts,long completed,long pending,long cacheHits,
                            String corpus,String models,String status,List<String> comparison){}
    private static String USD(long micros){return String.format(Locale.ROOT,"$%.4f",micros/1e6);}

    public static VBox open(Executor worker,Path db,Consumer<String> navigate){
        var heading=new Label("Learn from your corpus");heading.getStyleClass().add("heading");
        var intro=new Label("Independent learners propose grammars, generate sentences locally, ask the oracle to judge them, and keep measured improvements. Each learner owns its head; evidence and costs are shared.");intro.setWrapText(true);
        var corpus=new Label("Checking corpus…");corpus.setWrapText(true);
        var models=new Label();models.setWrapText(true);
        var count=new TextField("4");count.setPrefColumnCount(4);count.setTooltip(new Tooltip("1–64 learners. 1 keeps the classic single-learner workflow."));
        count.setTextFormatter(new TextFormatter<String>(change->change.getControlNewText().matches("[0-9]{0,2}")?change:null));
        var cycles=new TextField("1");cycles.setPrefColumnCount(4);cycles.setTooltip(new Tooltip("1–100 cycles per learner, or 0 for unlimited cycles. The shared budget still bounds spending."));
        cycles.setTextFormatter(new TextFormatter<String>(change->change.getControlNewText().matches("[0-9]{0,3}")?change:null));
        var budget=new TextField("0.24");budget.setPrefColumnCount(8);budget.setTooltip(new Tooltip("Shared population spend cap in dollars across all learners (0 = unlimited). Reservations are estimates; provider charges can exceed them."));
        var authorLimit=new TextField("4");var oracleLimit=new TextField("8");var genLimit=new TextField("2");
        for(var f:new TextField[]{authorLimit,oracleLimit,genLimit}){f.setPrefColumnCount(3);f.setTextFormatter(new TextFormatter<String>(change->change.getControlNewText().matches("[0-9]{0,2}")?change:null));}
        var start=new Button("Start learning");start.getStyleClass().add("primary-button");start.setDisable(true);
        var pauseAll=new Button("Pause all");pauseAll.setDisable(true);
        var compare=new Button("Prepare head comparison");
        var refresh=new Button("Refresh");
        var importButton=new Button("Import corpus");importButton.setOnAction(e->navigate.accept("Corpus"));
        var settings=new Button("Model settings");settings.setOnAction(e->navigate.accept("Settings"));
        var status=new Label("Loading…");status.setWrapText(true);
        var estimate=new Label();estimate.setWrapText(true);
        Runnable estimateText=()->{
            try{
                double dollars=Double.parseDouble(budget.getText().strip());
                int n=count.getText().isBlank()?4:Integer.parseInt(count.getText().strip());
                int cyc=cycles.getText().isBlank()?1:Integer.parseInt(cycles.getText().strip());
                estimate.setText((dollars<=0?"Shared budget: unlimited (explicitly confirmed at start)":"Shared budget: up to "+USD((long)(dollars*1_000_000)))
                    +" · "+n+" learner(s) · "+cyc+" cycle(s) per learner · limits author/oracle/generation "
                    +authorLimit.getText().strip()+"/"+oracleLimit.getText().strip()+"/"+genLimit.getText().strip()+". Reservations can be exceeded by reported costs.");
            }catch(RuntimeException ex){estimate.setText("Enter a valid budget and counts.");}
        };
        estimateText.run();
        var table=new TableView<Row>();table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        var ledger=new Label();ledger.setWrapText(true);
        var queue=new Label();queue.setWrapText(true);
        var comparison=new TextArea();comparison.setEditable(false);comparison.setWrapText(true);comparison.setPrefRowCount(4);
        comparison.setPromptText("Prepare and refresh head comparisons to see matched per-learner measurements here.");
        // Corpus scope and evaluation criterion selection (spec D2): source-only and conversation-only
        // learning select their own TRAIN material and criterion; the legacy English workflow keeps its default.
        var scopeBox=new ComboBox<String>();scopeBox.getItems().setAll("ALL","SOURCE","CONVERSATION");scopeBox.setValue("ALL");
        scopeBox.setTooltip(new Tooltip("TRAIN corpus scope the learners sample evidence from. SOURCE/CONVERSATION use only those kinds of material and stay usable with no English sentences."));
        var criterionBox=new ComboBox<String>();criterionBox.getItems().setAll(
            dumbmachine.oracle.Criteria.ENGLISH,dumbmachine.oracle.Criteria.ENGLISH_LEGACY,
            dumbmachine.oracle.Criteria.SOURCE,dumbmachine.oracle.Criteria.CONVERSATION);criterionBox.setValue(dumbmachine.oracle.Criteria.ENGLISH);
        criterionBox.setTooltip(new Tooltip("Evaluation criterion the oracle rubric follows. Source/conversation learning must pick its own criterion, never silently the English prompt."));
        scopeBox.valueProperty().addListener((o,a,b)->{
            if(b!=null&&(b.equals("SOURCE")||b.equals("CONVERSATION")))
                criterionBox.setValue(b.equals("SOURCE")?dumbmachine.oracle.Criteria.SOURCE:dumbmachine.oracle.Criteria.CONVERSATION);
        });
        var onlineBox=new CheckBox("Online learning");
        onlineBox.setTooltip(new Tooltip("Opt in to online learning (spec §4/H): each cycle materializes eligible live Chat contributions for this learner as scoped TRAIN evidence, so a promotion can offer an improved grammar version that subsequent Chat turns follow. Budget/cost authorization for any provider calls is separate."));
        var box=new VBox(10,heading,intro,corpus,models,new HBox(8,importButton,settings),
            new HBox(8,new Label("Learners"),count,new Label("Cycles/learner"),cycles,new Label("Shared budget ($)"),budget),
            new HBox(8,new Label("Author"),authorLimit,new Label("Oracle"),oracleLimit,new Label("Gen"),genLimit),
            new HBox(8,new Label("Scope"),scopeBox,new Label("Criterion"),criterionBox,new Label("Online"),onlineBox),
            new HBox(8,start,pauseAll,compare,refresh),
            estimate,status,ledger,queue,new Label("Learners"),table,new Label("Head comparisons (matched settings only)"),comparison);
        VBox.setVgrow(table,Priority.ALWAYS);
        class Controller{
            volatile PopulationRunner runner;
            boolean busy,loading,allPaused;
            long lastUpdate;
            Row current;
            void columns(){
                table.getColumns().clear();
                String[] names={"Learner","State","Head","Cycles","Stage","Trial valid/invalid/sample","Spend"};
                for(int i=0;i<names.length;i++){
                    final int index=i;
                    var column=new TableColumn<Row,String>(names[i]);
                    column.setCellValueFactory(r->switch(index){
                        case 0 -> new ReadOnlyStringWrapper(r.getValue().name()+" (#"+r.getValue().learner()+")");
                        case 1 -> new ReadOnlyStringWrapper(r.getValue().state());
                        case 2 -> new ReadOnlyStringWrapper(Long.toString(r.getValue().head()));
                        case 3 -> new ReadOnlyStringWrapper(r.getValue().cyclesDone()+"/"+(r.getValue().cyclesLimit()==0?"∞":r.getValue().cyclesLimit()));
                        case 4 -> new ReadOnlyStringWrapper(r.getValue().stage());
                        case 5 -> new ReadOnlyStringWrapper(r.getValue().sampled()==0?"—":(r.getValue().valid()+" / "+r.getValue().invalid()+" / "+r.getValue().sampled()));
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
                        var pause=new Button("Pause");
                        pause.setOnAction(e->{var r=Controller.this.runner;if(r!=null){r.pause(row.learner());status.setText("Pausing learner "+row.learner()+" at its next checkpoint.");}});
                        var resume=new Button("Resume");
                        resume.setOnAction(e->resumeLearner(row));
                        var retry=new Button("Retry oracle");retry.setVisible(row.blocked());retry.managedProperty().bind(retry.visibleProperty());
                        retry.setOnAction(e->retryBlocked(row));
                        var end=new Button("End blocked");end.setVisible(row.blocked());end.managedProperty().bind(end.visibleProperty());
                        end.setOnAction(e->endBlocked(row));
                        var adopt=new Button("Adopt version…");adopt.setTooltip(new Tooltip("Reparent this idle learner to an existing sealed grammar version (explicit non-destructive recovery). Refused while it has an active session."));
                        adopt.setOnAction(e->reparent(row));
                        buttons.getChildren().addAll(pause,resume,retry,end,adopt);
                        setGraphic(buttons);
                    }
                });
                table.getColumns().add(actions);
                table.refresh();
            }
            void resumeLearner(Row row){
                var active=runner;
                if(active!=null){
                    active.resume(row.learner());
                    status.setText("Resuming learner "+row.learner()+".");
                    return;
                }
                if(busy||loading)return;
                busy=true;controls();
                var task=new Task<Boolean>(){@Override protected Boolean call()throws Exception{
                    var s=ModelSettings.current();
                    try(var c=Database.open(db)){new QuickLearning(c).startPopulationSession(new PopulationStore(c).getLearner(row.learner()),s);}
                    if(runner!=null)runner.resume(row.learner());
                    return Boolean.TRUE;
                }};
                task.setOnSucceeded(e->{busy=false;reload();});
                task.setOnFailed(e->{busy=false;controls();status.setText("Could not resume learner: "+task.getException().getMessage());});
                worker.execute(task);
            }
            void reparent(Row row){
                if(busy||loading||runner!=null)return;
                var prompt=new TextInputDialog(Long.toString(row.head()));
                prompt.setTitle("Adopt a grammar version for "+row.name());
                prompt.setHeaderText("Reparent learner "+row.learner()+" to an existing sealed version");
                prompt.setContentText("Version ID (any sealed grammar version, including a prior legacy head):");
                var answer=prompt.showAndWait();
                if(answer.isEmpty())return;
                long version;
                try{version=Long.parseLong(answer.get().strip());}catch(NumberFormatException ex){status.setText("Enter a numeric version ID.");return;}
                var confirm=new Alert(Alert.AlertType.CONFIRMATION,"Fork learner "+row.learner()+" from version "+version+"? This changes only that learner's head for its next session; no versions, evidence or ledger entries are modified.",ButtonType.OK,ButtonType.CANCEL);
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
            void retryBlocked(Row row){
                if(busy||loading)return;
                var confirm=new Alert(Alert.AlertType.CONFIRMATION,"Authorize retry of the failed oracle requests for this learner? Prior attempts and charges stay in the ledger. Retries use the remaining budget. No requests are sent until the learner resumes.",ButtonType.OK,ButtonType.CANCEL);
                if(confirm.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;
                busy=true;controls();
                var task=new Task<Boolean>(){@Override protected Boolean call()throws Exception{
                    try(var c=Database.open(db)){new QuickLearning(c).retryBlockedOracleFor(row.session());}
                    if(runner!=null)runner.resume(row.learner());
                    return Boolean.TRUE;
                }};
                task.setOnSucceeded(e->{busy=false;reload();});
                task.setOnFailed(e->{busy=false;controls();status.setText("Retry unavailable: "+task.getException().getMessage());});
                worker.execute(task);
            }
            void endBlocked(Row row){
                if(busy||loading)return;
                var confirm=new Alert(Alert.AlertType.CONFIRMATION,"End this blocked learner session without resending its requests? Prior attempts and charges stay in the ledger. Its next cycles start a new session.",ButtonType.OK,ButtonType.CANCEL);
                if(confirm.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;
                busy=true;controls();
                var task=new Task<Boolean>(){@Override protected Boolean call()throws Exception{
                    try(var c=Database.open(db)){new QuickLearning(c).endBlockedFor(row.session());}
                    return Boolean.TRUE;
                }};
                task.setOnSucceeded(e->{busy=false;reload();});
                task.setOnFailed(e->{busy=false;controls();status.setText("Could not end session: "+task.getException().getMessage());});
                worker.execute(task);
            }
            void controls(){
                boolean runningNow=runner!=null;
                start.setDisable(busy||loading||runningNow);
                pauseAll.setDisable(!runningNow);
                pauseAll.setText(allPaused?"Resume all":"Pause all");
                compare.setDisable(busy||loading||runningNow);
                refresh.setDisable(loading||(busy&&!runningNow));
                count.setDisable(busy||loading||runningNow);
                cycles.setDisable(busy||loading||runningNow);
                budget.setDisable(busy||loading||runningNow);
                authorLimit.setDisable(busy||loading||runningNow);
                oracleLimit.setDisable(busy||loading||runningNow);
                genLimit.setDisable(busy||loading||runningNow);
            }
            Snapshot load()throws Exception{
                var runnerMap=runner==null?null:runner.learnerStates();
                var s=ModelSettings.current();
                try(var c=Database.open(db)){
                    var ps=new PopulationStore(c);
                    var pop=ps.defaultPopulation();
                    var learners=ps.learners(pop.id());
                    var ledger=new ResourceLedger(c).summary(pop.id());
                    long sentences=Sql.number(c,"SELECT COUNT(*) FROM sentences WHERE split='TRAIN'");
                    long words=Sql.number(c,"SELECT COUNT(*) FROM tokens");
                    var rows=new ArrayList<Row>();
                    long attempts=0,completed=0,pending=0;
                    var blocked=learners.stream().anyMatch(l->l.state().equals("BLOCKED"));
                    for(var learner:learners){
                        String state=runnerMap==null?learner.state():runnerMap.getOrDefault(learner.id(),learner.state());
                        long session=0;int done=0;String detail=learner.detail();
                        long valid=0,invalid=0,sampled=0,attributed=0;
                        try(var p=Sql.prepare(c,"SELECT id,COALESCE((SELECT COUNT(*) FROM improvement_cycles cy WHERE cy.session_id=improvement_sessions.id AND cy.outcome IS NOT NULL),0),detail FROM improvement_sessions WHERE learner_id=? ORDER BY id DESC LIMIT 1",learner.id());var r2=p.executeQuery()){
                            if(r2.next()){session=r2.getLong(1);done=r2.getInt(2);if(r2.getString(3)!=null&&!r2.getString(3).isBlank())detail=r2.getString(3);}
                        }
                        if(session!=0){
                            var latest=trialMetrics(c,learner.id());
                            if(latest!=null){valid=latest[0];invalid=latest[1];sampled=latest[2];}
                            var q=queueStats(c,learner.id());
                            attempts+=q[0];completed+=q[1];pending+=q[2];
                            attributed=attribution(c,learner.id());
                        }
                        rows.add(new Row(learner.id(),learner.name(),state,learner.currentVersion(),session,done,learner.cycleLimit(),
                            session==0?"No session yet":"Session "+session+" · "+detail,valid,invalid,sampled,USD(attributed),attributed,
                            state.equals("PAUSED")||state.equals("READY"),state.equals("BLOCKED")));
                    }
                    long cacheHits=Math.max(0,completed-attempts);
                    String statusText;
                    if(sentences==0)statusText="Import a training corpus to begin.";
                    else if(ModelSettings.credential().isBlank())statusText="Configure OpenRouter in Settings.";
                    else if(runner!=null)statusText="Population active. Pause settles in-flight requests at checkpoints.";
                    else if(blocked)statusText="One or more learners are blocked and need review; other learners are unaffected.";
                    else{
                        long budgetLimited=learners.stream().filter(l->l.state().equals("PAUSED")&&l.detail()!=null&&l.detail().startsWith("Budget limited")).count();
                        if(budgetLimited>0)statusText="Learner"+(budgetLimited==1?"":"s")+" paused on the shared spend limit; raise the shared budget (or release reservations) and resume — existing checkpoints continue and paid work is not repeated.";
                        else statusText="Ready. Start runs every enabled learner; heads are compared only on matched settings.";
                    }
                    var comparisonLines=comparisonLines(c);
                    return new Snapshot(runner!=null,List.copyOf(rows),ledger.reservedMicros(),ledger.knownMicros(),ledger.accountedMicros(),ledger.availableMicros(),ledger.overrun(),
                        attempts,completed,pending,cacheHits,
                        String.format(Locale.ROOT,"%,d training sentences · %,d vocabulary entries",sentences,words),
                        "Author: "+s.authorModel()+"\nOracle: "+s.oracleModel()+" · "+ModelSettings.keySource(),statusText,comparisonLines);
                }
            }
            void reload(){
                if(loading||(busy&&runner==null))return;
                loading=true;controls();
                var active=runner;
                var task=new Task<Snapshot>(){@Override protected Snapshot call()throws Exception{return load();}};
                task.setOnSucceeded(e->{loading=false;if(active==runner)display(task.getValue());else controls();});
                task.setOnFailed(e->{loading=false;controls();if(active==runner)status.setText("Could not read learning state: "+task.getException().getMessage());});
                // A run may occupy the application executor while awaiting learners.
                // Read progress separately so refreshes cannot queue behind the whole run.
                if(active!=null){var reader=new Thread(task,"learn-snapshot");reader.setDaemon(true);reader.start();}
                else worker.execute(task);
            }
            void display(Snapshot s){
                corpus.setText(s.corpus());models.setText(s.models());status.setText(s.status());
                ledger.setText("Shared ledger: pending reservations "+USD(s.reservedMicros())+" · known spend "+USD(s.knownMicros())+" · accounted "+USD(s.accountedMicros())
                    +(s.availableMicros()<0?" · no total cap":" · available "+USD(s.availableMicros()))+(s.overrun()?" · OVERRUN: further reservations stop":""));
                queue.setText("Evidence: "+s.attempts()+" attempts · "+s.completed()+" judgments used · "+s.pending()+" pending · ~"+s.cacheHits()+" shared cache hits.");
                table.setItems(FXCollections.observableArrayList(s.rows()));
                comparison.setText(String.join("\n",s.comparison()));
                controls();
            }
            void compareHeads(){
                if(busy||loading)return;
                var s=ModelSettings.current();String ov=OpenRouterOracle.versionFor(s.oracleModel());
                var confirm=new Alert(Alert.AlertType.CONFIRMATION,"Measure every learner head with identical generation settings ("+ov+")? Samples are fixed and judged only when you run the experiments; no provider call happens during preparation.",ButtonType.OK,ButtonType.CANCEL);
                if(confirm.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;
                busy=true;controls();status.setText("Preparing matched head benchmarks…");
                var task=new Task<Long>(){@Override protected Long call()throws Exception{
                    try(var c=Database.open(db)){
                        var oracleCfg=new OracleQueue.Config(ov,0,-1,1000,"RANDOM",4);
                        var config=new PopulationCompare.Config(42,64,4,2,24,1000,200,24,45,oracleCfg);
                        return new PopulationCompare(c).prepare(new PopulationStore(c).defaultPopulation().id(),config);
                    }
                }};
                task.setOnSucceeded(e->{busy=false;reload();});
                task.setOnFailed(e->{busy=false;controls();status.setText("Comparison failed: "+task.getException().getMessage());});
                worker.execute(task);
            }
            void startPopulation(){
                if(busy||loading)return;
                int learnerCount,cycleLimit;long budgetMicros;long authorL,oracleL,genL;
                try{
                    learnerCount=Integer.parseInt(count.getText().strip());
                    if(learnerCount<1||learnerCount>64)throw new NumberFormatException();
                    cycleLimit=Integer.parseInt(cycles.getText().strip());
                    if(cycleLimit<0||cycleLimit>100)throw new NumberFormatException();
                    double dollars=Double.parseDouble(budget.getText().strip());
                    if(dollars<0)throw new NumberFormatException();
                    budgetMicros=dollars==0?-1:(long)(dollars*1_000_000);
                    authorL=Long.parseLong(authorLimit.getText().strip());oracleL=Long.parseLong(oracleLimit.getText().strip());genL=Long.parseLong(genLimit.getText().strip());
                    new PopulationRunner.Limits((int)authorL,(int)oracleL,(int)genL);
                }catch(RuntimeException ex){status.setText("Enter valid learner count (1–64), cycles (0–100), budget and concurrency limits.");return;}
                var s=ModelSettings.current();String key=ModelSettings.credential();
                if(key.isBlank()){navigate.accept("Settings");return;}
                String message="Run "+learnerCount+" independent learner(s) for "+cycleLimit+" cycle(s) each with a "
                    +(budgetMicros<0?"shared budget of unlimited spend":"shared budget of up to "+USD(budgetMicros))
                    +", concurrency author/oracle/generation "+authorL+"/"+oracleL+"/"+genL+"?\n\nTraining excerpts and generated candidates will be sent to OpenRouter. Reservations are estimates; actual provider charges can exceed them."
                    +(budgetMicros<0?"\n\nUnlimited shared spend requires this explicit confirmation.":"");
                var confirm=new Alert(Alert.AlertType.CONFIRMATION,message,ButtonType.OK,ButtonType.CANCEL);
                if(confirm.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;
                busy=true;allPaused=false;controls();status.setText("Starting population…");
                final AuthorContext.Scope scope=AuthorContext.Scope.valueOf(scopeBox.getValue());
                final String criterion=criterionBox.getValue();
                final boolean online=onlineBox.isSelected();
                final PopulationRunner.Limits limits=new PopulationRunner.Limits((int)authorL,(int)oracleL,(int)genL);
                var task=new Task<Snapshot>(){@Override protected Snapshot call()throws Exception{
                    var models=ModelSettings.current();
                    long population;
                    try(var c=Database.open(db)){
                        var ps=new PopulationStore(c);
                        ps.setLearnerCount(learnerCount);
                        population=ps.defaultPopulation().id();
                        ps.setBudget(population,budgetMicros,-1,-1);
                        ps.ensureLearnerCount();
                        for(var learner:ps.learners(population)){
                            Sql.update(c,"UPDATE learners SET cycle_limit=?,updated_at=CURRENT_TIMESTAMP WHERE id=?",cycleLimit,learner.id());
                            new QuickLearning(c).startPopulationSession(new PopulationStore(c).getLearner(learner.id()),models,scope,criterion,online);
                        }
                    }
                    String ov=OpenRouterOracle.versionFor(models.oracleModel());
                    if(!OpenRouterOracle.supports(ov))throw new IllegalStateException("Not a live OpenRouter session");
                    var author=new OpenRouterAuthor(models.authorModel(),key,models.authorTokens(),models.authorEffort(),models.authorTimeoutSeconds());
                    var oracle=OpenRouterOracle.forVersion(ov,key,models.oracleTokens(),models.oracleEffort(),models.oracleTimeoutSeconds());
                    var runner=new PopulationRunner(db);
                    Controller.this.runner=runner;
                    try(runner){
                        runner.start(population,limits,(c,l)->author::propose,oracle,
                            (c,l)->new QuickLearning(c).startPopulationSession(l,models,scope,criterion,online),2,
                            p->{long now=System.currentTimeMillis();if(now-lastUpdate>750){lastUpdate=now;Platform.runLater(Controller.this::reload);}});
                        Platform.runLater(Controller.this::controls);
                        runner.await();
                    }finally{Controller.this.runner=null;}
                    return load();
                }};
                task.setOnSucceeded(e->{busy=false;display(task.getValue());});
                task.setOnFailed(e->{busy=false;controls();dumbmachine.telemetry.SessionTelemetry.error("learn.task",task.getException());String error=task.getException().getMessage();status.setText("Learning stopped: "+error);var alert=new Alert(Alert.AlertType.ERROR,Objects.toString(error,"Learning failed"));alert.setHeaderText("Learning stopped");alert.show();reload();});
                worker.execute(task);
            }
        }
        final var controller=new Controller();
        count.textProperty().addListener((o,a,n)->{estimateText.run();controller.controls();});
        cycles.textProperty().addListener((o,a,n)->{estimateText.run();controller.controls();});
        budget.textProperty().addListener((o,a,n)->{estimateText.run();controller.controls();});
        authorLimit.textProperty().addListener((o,a,n)->estimateText.run());
        oracleLimit.textProperty().addListener((o,a,n)->estimateText.run());
        genLimit.textProperty().addListener((o,a,n)->estimateText.run());
        refresh.setOnAction(e->controller.reload());
        pauseAll.setOnAction(e->{
            var r=controller.runner;
            if(r==null)return;
            if(controller.allPaused){r.resumeAll();controller.allPaused=false;status.setText("Resuming all learners.");}
            else{r.pauseAll();controller.allPaused=true;status.setText("Pausing all learners; in-flight requests may finish.");}
            controller.controls();
        });
        start.setOnAction(e->controller.startPopulation());
        compare.setOnAction(e->controller.compareHeads());
        controller.columns();
        box.parentProperty().addListener((o,a,n)->{if(n!=null&&!controller.busy)controller.reload();});
        controller.reload();
        return box;
    }
    private static long[] trialMetrics(Connection c,long learner)throws java.sql.SQLException{
        Long run=null;
        try(var p=Sql.prepare(c,"SELECT cy.trial_benchmark FROM improvement_cycles cy JOIN improvement_sessions s ON s.id=cy.session_id WHERE s.learner_id=? AND cy.trial_benchmark IS NOT NULL ORDER BY cy.id DESC LIMIT 1",learner);var r=p.executeQuery()){
            if(r.next())run=r.getLong(1);
        }
        if(run==null)return null;
        var m=new Benchmark(c).read(run);
        return new long[]{m.valid(),m.invalid(),m.sampled()};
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
        if(out.isEmpty())out.add("No comparisons yet. Prepare one to measure all learner heads with matched settings.");
        return out;
    }
}
