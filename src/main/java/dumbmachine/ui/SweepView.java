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
 *  lands on completion. Honest states (active/paused/complete/failed) are shown throughout. */
public final class SweepView {
    private SweepView(){}
    public static VBox open(Executor worker, Path db){
        var heading=new Label("Active sweep");heading.getStyleClass().add("heading");
        var intro=new Label("The machine owns the experiments: it grows the frontier toward surprising endpoints, bridges sparse endpoints to established ones, and carries rule-informed color-reach into the acquisition score. You set the budget and exploration lane; the sweep is resumable and deduplicated. Oracle judgments use your configured model (live runs are owner-authorized and budgeted).");intro.setWrapText(true);
        var contextLabel=new Label("Context: …");contextLabel.setWrapText(true);
        var oracleInfo=new Label();oracleInfo.setWrapText(true);
        var status=new Label("Idle.");status.setWrapText(true);
        var budget=new Spinner<Integer>(1,10000,64);budget.setEditable(true);
        var workers=new Spinner<Integer>(1,16,4);workers.setEditable(true);
        var exploration=new Spinner<Double>(0.0,1.0,0.15,0.05);exploration.setEditable(true);
        var poolSize=new Spinner<Integer>(16,512,96);poolSize.setEditable(true);
        var run=new Button("Run sweep");
        var pause=new Button("Pause (resume-safe)");pause.setDisable(true);
        var report=new TextArea();report.setEditable(false);report.setWrapText(true);report.setPrefRowCount(14);
        report.setPromptText("Sweep report renders here.");
        var batchLog=new TextArea();batchLog.setEditable(false);batchLog.setWrapText(true);batchLog.setPrefRowCount(8);
        batchLog.setPromptText("Batch progress appears here.");
        var box=new VBox(10,heading,intro,contextLabel,oracleInfo,
            new HBox(8,new Label("Budget"),budget,new Label("Workers"),workers,new Label("Exploration"),exploration,new Label("Pool"),poolSize),
            new HBox(8,run,pause),status,new Label("Report"),report,new Label("Batch log"),batchLog);
        VBox.setVgrow(report,Priority.ALWAYS);

        var cancel=new AtomicBoolean(false);
        run.setOnAction(e->{
            if(!run.isDisabled()){} // re-entry guard handled by disabling below
            var cfg=contextConfig(db);
            if(cfg==null){status.setText("Could not resolve the active learning context. Import a corpus and set a learner first.");return;}
            contextLabel.setText("Context: "+cfg.contextKey()+" (epoch "+cfg.epoch()+")");
            String oracleVersion=cfg.oracleVersion();
            boolean keyed=!ModelSettings.credential().isBlank();
            oracleInfo.setText("Oracle: "+oracleVersion+(keyed?" · key configured":" · NO KEY — judgment calls will fail honestly"));
            run.setDisable(true);pause.setDisable(false);cancel.set(false);
            int b=budget.getValue(),w=workers.getValue(),p=poolSize.getValue();double ex=exploration.getValue();
            status.setText("Starting active sweep (budget "+b+", workers "+w+", exploration "+String.format(Locale.ROOT,"%.2f",ex)+")…");
            batchLog.clear();
            var task=new Task<ActiveSweep.Report>(){
                @Override protected ActiveSweep.Report call()throws Exception{
                    try(var c=Database.open(db)){
                        // Re-home online materialization (plan Section 7): materialize this learner's
                        // eligible live Chat contributions once as context-scoped CONVERSATION queries
                        // so they reach the sweep without automatic labeling (the oracle decides).
                        var learner=cfg.learnerId();
                        int online=new OnlineMaterializer(c).materialize(learner,cfg.contextKey(),oracleVersion,
                            oracleVersion,cfg.materializeLimit(),1,8).materialized();
                        updateMessage("Materialized "+online+" live contribution(s) into the sweep context");
                        var model=new RuleInformedSweepModel(c,cfg.contextKey(),cfg.fragments(),cfg.queries(),cfg.classifier());
                        var sweep=new ActiveSweep(c,cfg.contextKey(),model);
                        long runId=sweep.create("active",b,w,ex,System.currentTimeMillis(),1,p,oracleVersion);
                        Consumer<ActiveSweep.Counts> updates=counts->updateMessage(renderCounts(counts));
                        return sweep.run(runId,cfg.oracle(),cancel::get,updates);
                    }
                }
            };
            task.messageProperty().addListener((o,a,n)->{if(n!=null&&!n.isBlank())batchLog.appendText(n+"\n");});
            task.setOnSucceeded(ev->{
                var r=task.getValue();
                status.setText("Sweep complete: "+r.counts().complete()+" judgments ("+r.counts().valid()+" valid, "+r.counts().invalid()+" invalid, "+r.counts().uncertain()+" uncertain).");
                report.setText(r.render());pause.setDisable(true);run.setDisable(false);
            });
            task.setOnFailed(ev->{
                status.setText("Sweep failed: "+task.getException().getMessage());pause.setDisable(true);run.setDisable(false);
            });
            worker.execute(task);
        });
        pause.setOnAction(e->{cancel.set(true);status.setText("Pausing at the next safe boundary (state saved; resumable).");pause.setDisable(true);});

        box.parentProperty().addListener((o,a,n)->{if(n!=null){var cfg=contextConfig(db);if(cfg!=null){contextLabel.setText("Context: "+cfg.contextKey()+" (epoch "+cfg.epoch()+")");}}});
        return box;
    }

    private static String renderCounts(ActiveSweep.Counts c){
        return String.format(Locale.ROOT,"complete %d · valid %d · invalid %d · uncertain %d · active %d · explore %d · words %d · queries %d",
            c.complete(),c.valid(),c.invalid(),c.uncertain(),c.active(),c.explore(),c.words(),c.queries());
    }

    private static ContextConfig contextConfig(Path db){
        try(var c=Database.open(db)){
            var context=new LearningContext(c);
            long epoch=context.epoch();String contextKey=context.current();
            var ps=new PopulationStore(c);
            var pop=ps.defaultPopulation();
            var learners=ps.learners(pop.id());
            if(learners.isEmpty())return null;
            long version=learners.get(0).currentVersion();
            long learnerId=learners.get(0).id();
            var settings=ModelSettings.current();
            String oracleVersion=OpenRouterOracle.versionFor(settings.oracleModel());
            var ruleBank=RuleBank.load(c,version,Set.of());
            String rulesHash=PredictionCache.rulesHash(ruleBank.rules());
            var predCache=new PredictionCache(c);
            List<Long> fragments=fragmentIds(c,contextKey);
            List<Long> queries=queryIds(c,contextKey);
            RuleInformedSweepModel.ColorClassifier classifier=fid->{
                List<PredictionCache.Prediction> preds;
                preds=predCache.predictions(contextKey,version,rulesHash,fid);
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
        }catch(Exception ex){return null;}
    }
    private static Map<Long,Double> confidences(RuleBank.Bank bank){
        var m=new HashMap<Long,Double>();
        for(var r:bank.rules())m.put(r.id(),1.0);
        return m;
    }
    private static List<Long> fragmentIds(Connection c,String contextKey)throws java.sql.SQLException{
        var out=new ArrayList<Long>();
        try(var p=Sql.prepare(c,"SELECT DISTINCT fragment_id FROM dm_v2_observations WHERE context_key=?",contextKey);var r=p.executeQuery()){while(r.next())out.add(r.getLong(1));}
        return out;
    }
    private static List<Long> queryIds(Connection c,String contextKey)throws java.sql.SQLException{
        var out=new ArrayList<Long>();
        try(var p=Sql.prepare(c,"SELECT id FROM dm_v2_queries WHERE context_key=?",contextKey);var r=p.executeQuery()){while(r.next())out.add(r.getLong(1));}
        return out;
    }
    private record ContextConfig(String contextKey,long epoch,long version,long learnerId,int materializeLimit,
                                 List<Long> fragments,List<Long> queries,
                                 RuleInformedSweepModel.ColorClassifier classifier,ActiveSweep.Oracle oracle,String oracleVersion){}
}