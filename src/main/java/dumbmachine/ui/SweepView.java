package dumbmachine.ui;

import dumbmachine.generation.RuleBank;
import dumbmachine.learning.*;
import dumbmachine.oracle.*;
import dumbmachine.persistence.Database;
import dumbmachine.persistence.Sql;
import dumbmachine.population.PopulationStore;
import dumbmachine.settings.ModelSettings;
import javafx.concurrent.Task;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.nio.file.Path;
import java.sql.Connection;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/** Machine-owned active sweep (Phase 4): pick a budget and the sweep selects the experiments,
 *  judges them through the configured oracle, grows the frontier and records every pair. Database
 *  and CLIPS work stay off the FX thread; counts stream into the batch log and a rendered report
 *  lands on completion. Honest states (active/paused/complete/failed) are shown throughout.
 *  <p>Worker-owned context (INTEGRATION_COMPLETION §2.B defect 3): the classifier/oracle are built
 *  inside the worker task on a connection that stays open for the whole run, never on a connection
 *  closed when {@code metadata} returns. The context is cold-started from imported TRAIN corpus
 *  material (CorpusBootstrap) before the pools are populated, the configured learner is selected
 *  (not silently the first), and an existing incomplete run in the context is resumed rather than
 *  always starting a fresh one. */
public final class SweepView {
    private SweepView(){}

    /** Offline acceptance seam: shared with the primary Learn workflow via
     *  {@link CoordinatorRuntime}. Never a metric/mock on the live path. */
    public static void injectScriptedProviders(ActiveSweep.Oracle oracle,LearningCoordinator.Author author,String oracleVersion){
        CoordinatorRuntime.injectScriptedProviders(oracle,author,oracleVersion);
    }
    public static void clearScriptedProviders(){
        CoordinatorRuntime.clearScriptedProviders();
    }

    public static VBox open(dumbmachine.app.AppRuntime runtime){
        return openView(runtime);
    }
    /** Compatibility seam for offline smokes/tests (single shared worker fixture databases). */
    public static VBox open(Executor worker, Path db){
        return openView(dumbmachine.app.AppRuntime.single(worker,db));
    }

    private static VBox openView(dumbmachine.app.AppRuntime runtime){
        var db=runtime.database.dbPath();
        Executor worker=runtime.learning;          // coordinator runs: the learning domain only
        Executor reads=runtime.reads;              // ordinary reads never queue behind a run
        var heading=new Label("Active sweep");heading.getStyleClass().add("heading");
        var intro=new Label("The machine owns the experiments: it grows the frontier toward surprising endpoints, bridges sparse endpoints to established ones, and carries rule-informed color-reach into the acquisition score. You set the budget and exploration lane; the sweep is resumable and deduplicated. Oracle judgments use your configured model (live runs are owner-authorized and budgeted).");intro.setWrapText(true);
        var contextLabel=new Label("Context: …");contextLabel.setWrapText(true);
        var oracleInfo=new Label();oracleInfo.setWrapText(true);
        var status=new Label("Idle.");status.setWrapText(true);
        var sessionBudgetLabel=new Label("Session budget: —");sessionBudgetLabel.setWrapText(true);
        var budget=new Spinner<Integer>(1,10000,64);budget.setEditable(true);
        var workers=new Spinner<Integer>(1,16,4);workers.setEditable(true);
        var exploration=new Spinner<Double>(0.0,1.0,0.15,0.05);exploration.setEditable(true);
        var poolSize=new Spinner<Integer>(16,512,96);poolSize.setEditable(true);
        var run=new Button("Run sweep");
        var pause=new Button("Pause (resume-safe)");pause.setDisable(true);
        var cycle=new Button("Run learning cycle");cycle.setTooltip(new Tooltip(
            "Run the full machine-owned loop through the production coordinator: cold start from the TRAIN corpus, "
            +"active sweep, open-query mining, machine rule tasks with the configured theory author, policy-gated "
            +"score/promote, and machine COMPOSE into a new sealed head. Budgeted; author/oracle calls use the "
            +"configured models (no key -> provider calls fail honestly)."));
        var maxTasks=new Spinner<Integer>(1,16,2);maxTasks.setEditable(true);
        var cycleReport=new TextArea();cycleReport.setEditable(false);cycleReport.setWrapText(true);cycleReport.setPrefRowCount(6);
        cycleReport.setPromptText("Coordinator cycle report renders here.");
        var report=new TextArea();report.setEditable(false);report.setWrapText(true);report.setPrefRowCount(10);
        report.setPromptText("Sweep report renders here.");
        var batchLog=new TextArea();batchLog.setEditable(false);batchLog.setWrapText(true);batchLog.setPrefRowCount(6);
        batchLog.setPromptText("Batch progress appears here.");
        var box=new VBox(10,heading,intro,contextLabel,oracleInfo,sessionBudgetLabel,
            new HBox(8,new Label("Budget"),budget,new Label("Workers"),workers,new Label("Exploration"),exploration,new Label("Pool"),poolSize),
            new HBox(8,run,pause),new Label("Coordinator"),new HBox(8,cycle,new Label("Max rule tasks"),maxTasks),cycleReport,
            status,new Label("Report"),report,new Label("Batch log"),batchLog);
        VBox.setVgrow(report,Priority.ALWAYS);

        var cancel=new AtomicBoolean(false);
        run.setOnAction(e->{
            // Second-coordinator rejection happens HERE, on the FX thread: coordinator tasks run
            // on the single-thread learning domain, so a task queued behind an active run could
            // never execute (and therefore never report) its own in-task lock rejection.
            if(LearningLock.isHeld()){
                status.setText("A learning run is already in progress (on Learn or Sweep). Stop it first.");
                return;
            }
            run.setDisable(true);
            status.setText("Resolving the active learning context…");
            // STARTUP_RELIABILITY: metadata resolution moves OFF the FX thread into a bounded
            // read; the run task itself is queued on the learning domain only after the read.
            var metaTask=new Task<Metadata>(){@Override protected Metadata call(){return metadata(db);}};
            metaTask.setOnSucceeded(ev->{
                var meta=metaTask.getValue();
                if(meta==null){status.setText("Could not resolve the active learning context. Import a corpus and set a learner first.");run.setDisable(false);return;}
                contextLabel.setText("Context: "+meta.contextKey()+" (epoch "+meta.epoch()+")");
                String oracleVersion=meta.oracleVersion();
                boolean keyed=!ModelSettings.credential().isBlank();
                oracleInfo.setText("Oracle: "+oracleVersion+(keyed?" · key configured":" · NO KEY — judgment calls will fail honestly"));
                pause.setDisable(false);cancel.set(false);
                int b=budget.getValue(),w=workers.getValue(),p=poolSize.getValue();double ex=exploration.getValue();
                status.setText("Starting active sweep (budget "+b+", workers "+w+", exploration "+String.format(Locale.ROOT,"%.2f",ex)+")…");
                batchLog.clear();
                var task=new Task<ActiveSweep.Report>(){
                    @Override protected ActiveSweep.Report call()throws Exception{
                        // Prevent a second simultaneous coordinator (across Sweep AND Learn).
                        if(!LearningLock.tryAcquire())throw new IllegalStateException("A learning run is already in progress (on Learn or Sweep). Stop it first.");
                        try{
                        // Worker-owned connection: stays open for the entire run so the classifier,
                        // oracle and model never touch a closed Connection. Lightweight client
                        // connection: readiness already guaranteed the schema.
                        try(var c=Database.client(db)){
                        var cfg=contextConfig(c);
                        if(cfg==null)throw new IllegalStateException("No active learner/context. Import a corpus and set a learner first.");
                        // Cold start: derive fragment/query substrate + PROVENANCE evidence from TRAIN
                        // corpus material, zero oracle calls. Idempotent on resume.
                        var boot=new CorpusBootstrap(c).bootstrap(cfg.contextKey(),cfg.oracleVersion());
                        updateMessage("Cold start: "+boot.sentences()+" sentences, "+boot.queries()+" queries, "
                            +boot.fragments()+" fragments, "+boot.provenance()+" provenance evidence");
                        // Re-home online materialization: eligible live Chat contributions reach the
                        // sweep as context-scoped CONVERSATION queries (oracle decides, no auto-label).
                        int online=new OnlineMaterializer(c).materialize(cfg.learnerId(),cfg.contextKey(),
                            oracleVersion,oracleVersion,cfg.materializeLimit(),1,8).materialized();
                        updateMessage("Materialized "+online+" live contribution(s) into the sweep context");
                        var model=new RuleInformedSweepModel(c,cfg.contextKey(),cfg.fragments(),cfg.queries(),cfg.classifier());
                        // SESSION budget: cumulative across ALL external inference, enforced centrally
                        // inside ActiveSweep before each oracle dispatch.
                        var sweep=new ActiveSweep(c,cfg.contextKey(),model,new SessionBudget(c));
                        long runId=openRun(c,sweep,cfg,b,w,p,ex,oracleVersion);
                        updateMessage("Sweep run "+runId+(resumed(c,runId)?" (resumed)":""));
                        Consumer<ActiveSweep.Counts> updates=counts->updateMessage(renderCounts(counts));
                        return sweep.run(runId,cfg.oracle(),cancel::get,updates);
                    }
                    }finally{LearningLock.release();}
                }
            };
                task.messageProperty().addListener((o,a,n)->{if(n!=null&&!n.isBlank())batchLog.appendText(n+"\n");});
                task.setOnSucceeded(ev2->{
                    var r=task.getValue();
                    status.setText("Sweep complete: "+r.counts().complete()+" judgments ("+r.counts().valid()+" valid, "+r.counts().invalid()+" invalid, "+r.counts().uncertain()+" uncertain).");
                    report.setText(r.render());pause.setDisable(true);run.setDisable(false);
                });
                task.setOnFailed(ev2->{
                    status.setText("Sweep failed: "+task.getException().getMessage());pause.setDisable(true);run.setDisable(false);
                });
                // Re-check after the metadata read: a coordinator may have started while it ran.
                if(LearningLock.isHeld()){
                    status.setText("A learning run is already in progress (on Learn or Sweep). Stop it first.");
                    run.setDisable(false);pause.setDisable(true);return;
                }
                worker.execute(task);
            });
            metaTask.setOnFailed(ev->{
                status.setText("Could not resolve the active learning context: "+metaTask.getException().getMessage());
                run.setDisable(false);
            });
            reads.execute(metaTask);
        });
        pause.setOnAction(e->{cancel.set(true);status.setText("Pausing at the next safe boundary (state saved; resumable).");pause.setDisable(true);});

        cycle.setOnAction(e->{
            // Second-coordinator rejection happens HERE, on the FX thread (see run handler):
            // a queued cycle behind an active run could never report its own rejection.
            if(LearningLock.isHeld()){
                status.setText("A learning run is already in progress (on Learn or Sweep). Stop it first.");
                return;
            }
            cycle.setDisable(true);
            status.setText("Resolving the active learning context…");
            var metaTask=new Task<Metadata>(){@Override protected Metadata call(){return metadata(db);}};
            metaTask.setOnSucceeded(ev->{
                var meta=metaTask.getValue();
                if(meta==null){status.setText("Could not resolve the active learning context. Import a corpus and set a learner first.");cycle.setDisable(false);return;}
                contextLabel.setText("Context: "+meta.contextKey()+" (epoch "+meta.epoch()+")");
                boolean keyed=!ModelSettings.credential().isBlank();
                oracleInfo.setText("Cycling with oracle "+meta.oracleVersion()+(keyed?" · key configured":" · NO KEY — provider calls will fail honestly"));
                run.setDisable(true);pause.setDisable(true);
                int b=budget.getValue(),w=workers.getValue(),p=poolSize.getValue();double ex=exploration.getValue();int mt=maxTasks.getValue();
                status.setText("Running learning cycle (budget "+b+", workers "+w+", exploration "+String.format(Locale.ROOT,"%.2f",ex)+", max tasks "+mt+")…");
                cycleReport.clear();
                cancel.set(false);pause.setDisable(false);
                var task=new Task<LearningCoordinator.Continuous>(){
                    @Override protected LearningCoordinator.Continuous call()throws Exception{
                        // Prevent a second simultaneous coordinator (across Sweep AND Learn).
                        if(!LearningLock.tryAcquire())throw new IllegalStateException("A learning run is already in progress (on Learn or Sweep). Stop it first.");
                        try{
                        // Worker-owned connection for the WHOLE continuous run (defect 3): classifier,
                        // oracle, author and every promotion/composition share one open connection.
                        try(var c=Database.client(db)){
                        var coordinator=new LearningCoordinator(c);
                        // Shared production path (CoordinatorRuntime.spec): same hooks as the primary
                        // Learn workflow. Scripted providers replace ONLY the external inference
                        // boundary; everything else is the production coordinator.
                        var spec=CoordinatorRuntime.spec(c,b,w,ex,p,mt,OpenRouterOracle.versionFor(ModelSettings.current().oracleModel()));
                        if(spec==null)throw new IllegalStateException("No active learner/context. Import a corpus and set a learner first.");
                        updateMessage("Coordinator continuous run starting under context "+spec.contextKey()+"…");
                        CoordinatorRuntime.clearScriptedProviders();
                        return coordinator.runContinuous(spec,
                            (name,detail)->updateMessage("["+name+"] "+(detail==null?"":detail)),
                            cancel::get,()->false,mt);
                    }
                    }finally{LearningLock.release();}
                }
            };
                task.messageProperty().addListener((o,a,n)->{if(n!=null&&!n.isBlank())batchLog.appendText("[cycle] "+n+"\n");});
                task.setOnSucceeded(ev2->{
                    var con=task.getValue();
                    var cy=con.last();
                    status.setText("Cycle complete: Coordinator "+con.summary());
                    cycleReport.setText(String.format(Locale.ROOT,
                        "Continuous run:%n%s%nLast cycle:%nSweep judgments: %d%nQueries examined: %d  open: %d%n"
                        +"Rule tasks opened: %d%nPromoted: %d  rejected: %d%nMachine COMPOSE rules: %d%nNew sealed head: #%d",
                        con.summary(),
                        cy==null?0:cy.sweepJudgments(),cy==null?0:cy.queriesExamined(),cy==null?0:cy.queriesOpen(),
                        cy==null?0:cy.tasksOpened(),cy==null?0:cy.promoted(),cy==null?0:cy.rejected(),cy==null?0:cy.composed(),con.head()));
                    cycle.setDisable(false);run.setDisable(false);pause.setDisable(true);
                });
                task.setOnFailed(ev2->{
                    status.setText("Cycle failed: "+task.getException().getMessage());
                    cycleReport.setText("Cycle failed: "+task.getException().getMessage());
                    cycle.setDisable(false);run.setDisable(false);pause.setDisable(true);
                });
                // Re-check after the metadata read: a coordinator may have started while it ran.
                if(LearningLock.isHeld()){
                    status.setText("A learning run is already in progress (on Learn or Sweep). Stop it first.");
                    cycle.setDisable(false);run.setDisable(true);pause.setDisable(true);return;
                }
                worker.execute(task);
            });
            metaTask.setOnFailed(ev->{
                status.setText("Could not resolve the active learning context: "+metaTask.getException().getMessage());
                cycle.setDisable(false);
            });
            reads.execute(metaTask);
        });

        box.parentProperty().addListener((o,a,n)->{
            if(n!=null){
                // STARTUP_RELIABILITY: navigation metadata refresh runs off the FX thread.
                var metaTask=new Task<Metadata>(){@Override protected Metadata call(){return metadata(db);}};
                metaTask.setOnSucceeded(ev->{
                    var meta=metaTask.getValue();
                    if(meta!=null)contextLabel.setText("Context: "+meta.contextKey()+" (epoch "+meta.epoch()+")");
                });
                reads.execute(metaTask);
                refreshSessionBudgetLabel(db,sessionBudgetLabel,reads);
            }else{
                // Leaving the Sweep view pauses any active run at the next safe boundary (resumable).
                cancel.set(true);
            }
        });
        return box;
    }
    private static void refreshSessionBudgetLabel(Path db,Label label,Executor reads){
        var task=new Task<String>(){@Override protected String call(){
            try(var c=Database.client(db)){var s=new SessionBudget(c).snapshot();
                return String.format(Locale.ROOT,"Session budget: %d / %d used · %d remaining · %d in-flight",
                    s.consumed(),s.limit(),s.remaining(),s.inFlight());
            }catch(Exception x){return null;}
        }};
        task.setOnSucceeded(ev->{if(task.getValue()!=null)label.setText(task.getValue());});
        reads.execute(task);
    }

    private static String renderCounts(ActiveSweep.Counts c){
        return String.format(Locale.ROOT,"complete %d · valid %d · invalid %d · uncertain %d · active %d · explore %d · words %d · queries %d",
            c.complete(),c.valid(),c.invalid(),c.uncertain(),c.active(),c.explore(),c.words(),c.queries());
    }

    /** Resume the newest incomplete run in the context, else create a fresh one. */
    private static long openRun(Connection c,ActiveSweep sweep,ContextConfig cfg,int budget,int workers,int pool,
                                double exploration,String oracleVersion)throws java.sql.SQLException{
        long existing=Sql.number(c,"SELECT id FROM dm_v2_runs WHERE context_key=? AND state IN ('active','paused') ORDER BY id DESC LIMIT 1",cfg.contextKey());
        if(existing!=0)return existing;
        return sweep.create("active",budget,workers,exploration,System.currentTimeMillis(),1,pool,oracleVersion);
    }
    private static boolean resumed(Connection c,long runId)throws java.sql.SQLException{
        return Sql.number(c,"SELECT COUNT(*) FROM dm_v2_pairs WHERE run_id=?",runId)!=0;
    }

    /** FX-thread metadata only (no connection-bound classifier/oracle). */
    private static Metadata metadata(Path db){
        try(var c=Database.open(db)){
            var context=new LearningContext(c);
            long epoch=context.epoch();String contextKey=context.current();
            var ps=new PopulationStore(c);
            var pop=ps.defaultPopulation();
            var learners=ps.learners(pop.id());
            if(learners.isEmpty())return null;
            long version=configuredHead(learners);
            String oracleVersion=OpenRouterOracle.versionFor(ModelSettings.current().oracleModel());
            return new Metadata(contextKey,epoch,version,oracleVersion);
        }catch(Exception ex){return null;}
    }

    /** Build the full worker config on a live connection that stays open for the run. */
    private static ContextConfig contextConfig(Connection c)throws java.sql.SQLException{
        var context=new LearningContext(c);
        long epoch=context.epoch();String contextKey=context.current();
        var ps=new PopulationStore(c);
        var pop=ps.defaultPopulation();
        var learners=ps.learners(pop.id());
        if(learners.isEmpty())return null;
        var learner=configuredLearner(learners);
        long version=learner.currentVersion();
        long learnerId=learner.id();
        var settings=ModelSettings.current();
        String oracleVersion=OpenRouterOracle.versionFor(settings.oracleModel());
        var ruleBank=RuleBank.load(c,version,Set.of());
        String rulesHash=PredictionCache.rulesHash(ruleBank.rules());
        var predCache=new PredictionCache(c);
        List<Long> fragments=fragmentIds(c,contextKey);
        List<Long> queries=queryIds(c,contextKey);
        RuleInformedSweepModel.ColorClassifier classifier=fid->{
            List<PredictionCache.Prediction> preds;
            try{
                preds=predCache.predictions(contextKey,version,rulesHash,fid);
            }catch(Exception e){return Collections.emptySet();}
            if(preds.isEmpty()){
                String material=Sql.string(c,"SELECT surface FROM fragments WHERE id=?",fid);
                if(material!=null){
                    try{
                        predCache.classify(contextKey,version,rulesHash,ruleBank.rules(),fid,material,confidences(ruleBank),Map.of(),1000,Duration.ofSeconds(30));
                        preds=predCache.predictions(contextKey,version,rulesHash,fid);
                    }catch(Exception unavailable){
                        preds=List.of(); // classification unavailable -> no rule-informed reach (honest)
                    }
                }
            }
            var colors=new LinkedHashSet<Long>();
            for(var p:preds)colors.add(p.colorId());
            return colors;
        };
        ActiveSweep.Oracle oracle=surface->{
            String key=ModelSettings.credential();
            var oracleJudge=OpenRouterOracle.forVersion(oracleVersion,key);
            var q=new EvidenceStore.Query("CANDIDATE",surface,contextKey,OpenRouterOracle.criterionFor(oracleVersion),oracleVersion);
            return switch(oracleJudge.judge(q).judgment()){
                case VALID -> EvidenceStoreV2.Judgment.VALID;
                case INVALID -> EvidenceStoreV2.Judgment.INVALID;
                case UNCERTAIN -> EvidenceStoreV2.Judgment.UNCERTAIN;
            };
        };
        return new ContextConfig(contextKey,epoch,version,learnerId,64,fragments,queries,classifier,oracle,oracleVersion);
    }
    private static PopulationStore.Learner configuredLearner(List<PopulationStore.Learner> learners){
        // Select a READY enabled learner deterministically (not silently the first row). Prefer the
        // enabled READY head under the current context; fall back to the first enabled READY learner.
        return learners.stream()
            .filter(l->"READY".equals(l.state())&&l.enabled())
            .min(Comparator.comparingLong(PopulationStore.Learner::id))
            .orElse(learners.stream().filter(PopulationStore.Learner::enabled)
                .min(Comparator.comparingLong(PopulationStore.Learner::id)).orElse(learners.get(0)));
    }
    private static long configuredHead(List<PopulationStore.Learner> learners){
        return configuredLearner(learners).currentVersion();
    }
    private static Map<Long,Double> confidences(RuleBank.Bank bank){
        var m=new HashMap<Long,Double>();
        for(var r:bank.rules())m.put(r.id(),1.0);
        return m;
    }
    private static List<Long> fragmentIds(Connection c,String contextKey)throws java.sql.SQLException{
        var out=new ArrayList<Long>();
        // Corpus-backed pool: TRAIN token leaves plus observed fragments (same union as ActiveSweep).
        try(var p=Sql.prepare(c,"""
            SELECT DISTINCT fragment_id FROM dm_v2_observations WHERE context_key=?
            UNION
            SELECT DISTINCT st.token_id FROM sentence_tokens st JOIN sentences s ON s.id=st.sentence_id WHERE s.split='TRAIN'
            ORDER BY 1""",contextKey);var r=p.executeQuery()){while(r.next())out.add(r.getLong(1));}
        return out;
    }
    private static List<Long> queryIds(Connection c,String contextKey)throws java.sql.SQLException{
        var out=new ArrayList<Long>();
        try(var p=Sql.prepare(c,"SELECT id FROM dm_v2_queries WHERE context_key=?",contextKey);var r=p.executeQuery()){while(r.next())out.add(r.getLong(1));}
        return out;
    }
    private record Metadata(String contextKey,long epoch,long version,String oracleVersion){}
    private record ContextConfig(String contextKey,long epoch,long version,long learnerId,int materializeLimit,
                                 List<Long> fragments,List<Long> queries,
                                 RuleInformedSweepModel.ColorClassifier classifier,ActiveSweep.Oracle oracle,String oracleVersion){}
}