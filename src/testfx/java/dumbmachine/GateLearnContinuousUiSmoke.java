package dumbmachine;

import dumbmachine.clips.CompositionRule;
import dumbmachine.corpus.CorpusImporter;
import dumbmachine.generation.DemoGrammar;
import dumbmachine.learning.*;
import dumbmachine.persistence.Database;
import dumbmachine.persistence.Sql;
import dumbmachine.population.PopulationStore;
import dumbmachine.ui.LearnView;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

/** STANDALONE P1 acceptance on a REAL JavaFX toolkit: open the actual primary LearnView on an
 *  off-screen Stage, inject scripted providers ONLY at the external inference boundary, fire the real
 *  "Start learning" control (no lab switch, no Sweep screen, no repeated cycle clicks), and wait for
 *  the production coordinator's continuous run to complete automatic bounded cycles that advance the
 *  learner head through earned promotion + machine COMPOSE. Real glass/event-loop/layout/skins; no
 *  mocks of the coordinator; no provider call, no payment; offline database only. */
public final class GateLearnContinuousUiSmoke {
    private static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
    /** Any modal confirmation still open? (renewal dialog health check) */
    private static boolean dialogShowing(){
        for(var w:javafx.stage.Window.getWindows())
            if(w instanceof javafx.stage.Stage st&&st.isShowing()&&st.getScene()!=null
                &&st.getScene().getRoot() instanceof javafx.scene.control.DialogPane)return true;
        return false;
    }
    private static final Set<String> animals=Set.of("dogs","cats","birds");

    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-gate-learn-cont-");
        try{main2(dir);}
        finally{deleteBestEffort(dir);}
    }

    private static void main2(Path dir)throws Exception{
        final Path db=dir.resolve("learn-cont.db");
        final AtomicReference<Stage> stage=new AtomicReference<>();
        ExecutorService exec=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"learn-cont-worker");t.setDaemon(true);return t;});
        try{
            long baseline=buildFixture(db);
            Platform.startup(() -> {});
            ActiveSweep.Oracle oracle=surface->{
                for(String a:animals)if(surface.contains(a))return EvidenceStoreV2.Judgment.VALID;
                return EvidenceStoreV2.Judgment.INVALID;
            };
            LearningCoordinator.Author author=brief->CompositionRule.parse(9000,"animals"+brief.testId(),
                CompositionRule.classifySource("animals"+brief.testId(),
                    new CompositionRule.Or(List.of(new CompositionRule.HasToken("dogs"),
                        new CompositionRule.HasToken("cats"),new CompositionRule.HasToken("birds"))),
                    brief.targetColor()));
            LearnView.injectScriptedProviders(oracle,author,"fixture/test");
            onFx(() -> {
                var box=LearnView.open(exec,db,ignored->{});
                var s=new Stage();
                s.setTitle("Learn continuous UI smoke");
                s.setX(-10000);s.setY(-10000);
                s.setScene(new Scene(box,1160,820));
                s.show();
                s.getScene().getRoot().layout();
                stage.set(s);
                return true;
            });
            // Wait for the async reload to settle, then fire the primary Start learning control.
            check(waitUntil(() -> fxBool(() -> hasButton(stage.get(),"Start learning")),30),
                "primary Start learning control missing");
            // Deterministic opening matching the coordinator regression (budget/exploration/tasks).
            onFx(() -> {
                var sp=spinners(stage.get());
                check(sp.size()>=6,"expected budget/workers/exploration/pool/maxTasks/sessionLimit spinners, got "+sp.size());
                ((Spinner<Integer>)sp.get(0)).getValueFactory().setValue(40);   // budget
                ((Spinner<Double>)sp.get(2)).getValueFactory().setValue(0.5);   // exploration
                ((Spinner<Integer>)sp.get(4)).getValueFactory().setValue(2);    // max rule tasks
                ((Spinner<Integer>)sp.get(5)).getValueFactory().setValue(100000); // session limit (durable)
                return true;
            });
            // Fire Start WITHOUT awaiting completion: a changed session limit opens the deliberate
            // renewal confirmation, whose nested event loop must be answered from here (like an
            // operator clicking Confirm). The persisted fixture limit is 100, spinner sets 100000.
            Platform.runLater(() -> {try{button(stage.get(),"Start learning").fire();}catch(Throwable ignored){}});
            boolean renewalConfirmed=false;
            for(int i=0;i<60;i++){
                if(fxBool(Ui::confirmRenewalIfShowing)){renewalConfirmed=true;break;}
                // Fallback exit: if Start proceeded with NO dialog (unexpected here), the run is live.
                if(fxBool(()->!button(stage.get(),"Pause (resume-safe)").isDisable()))break;
                Thread.sleep(500);
            }
            check(renewalConfirmed,"deliberate budget-renewal confirmation never appeared (limit changed 100 -> 100000)");
            // The continuous run completes automatically (bounded cycles) without repeated clicks.
            check(waitUntil(() -> fxBool(() -> status(stage.get()).contains("cycles=")),300),
                "continuous learning never completed; labels="+onFx(()->labels(stage.get())));
            // Earned evidence: the learner head advanced past the baseline and carries a machine COMPOSE rule.
            long finalHead;
            long promoted;
            long composed;
            try(var c=Database.open(db)){
                finalHead=Sql.number(c,"SELECT current_version FROM learners WHERE id=?",Sql.number(c,"SELECT id FROM learners LIMIT 1"));
                promoted=Sql.number(c,"SELECT COUNT(*) FROM dm_v2_rule_task_authors WHERE state='promoted'");
                composed=Sql.number(c,"SELECT COUNT(*) FROM version_productions v JOIN productions p ON p.id=v.production_id WHERE v.version_id=? AND p.name LIKE 'compose-q%'",finalHead);
            }
            check(finalHead>baseline,"learner head did not advance past the baseline");
            check(promoted>=1,"no task recorded promoted through the primary Start control");
            check(composed>=1,"learner head lacks a machine COMPOSE production");
            System.out.println("PASS: real JavaFX primary Learn Start drives continuous autonomous learning end-to-end — promoted="+promoted+", composed="+composed+", head #"+finalHead);
        }finally{
            try{LearnView.clearScriptedProviders();}catch(Throwable ignored){}
            exec.shutdownNow();
            try{onFxQuietly(() -> {if(stage.get()!=null)stage.get().close();});}catch(Throwable ignored){}
            try{Platform.exit();}catch(Throwable ignored){}
        }
    }

    private static long buildFixture(Path db)throws Exception{
        try(var c=Database.open(db)){
            long version=DemoGrammar.install(c).version();
            var ps=new PopulationStore(c);
            var pop=ps.defaultPopulation();
            var learner=ps.defaultLearner();
            ps.addLearner(pop.id(),"Smoke Learner",version,42,5);
            ps.setHead(learner.id(),version);
            var p=Files.createTempFile("dm-learn-cont-corpus-", ".txt");
            try{
                Files.writeString(p,"red dogs run\nred cats sleep\ngreen birds fly\ngreen cats sing\nred dogs bark\nred cats leap\ngreen birds chirp\nblue dogs sprint\nyellow cats prowl\n");
                new CorpusImporter(c).importFile(p,CorpusImporter.Split.TRAIN);
            }finally{Files.deleteIfExists(p);}
            return version;
        }
    }

    private static <T> T onFx(Callable<T> work)throws Exception{
        AtomicReference<T> out=new AtomicReference<>();AtomicReference<Throwable> fail=new AtomicReference<>();
        CountDownLatch latch=new CountDownLatch(1);
        Platform.runLater(()->{try{out.set(work.call());}catch(Throwable t){fail.set(t);}finally{latch.countDown();}});
        check(latch.await(20,TimeUnit.SECONDS),"JavaFX event thread did not respond");
        if(fail.get()!=null)throw new RuntimeException("FX work failed",fail.get());
        return out.get();
    }
    private static void onFxQuietly(Runnable work){try{onFx(()->{work.run();return true;});}catch(Exception ignored){}}
    private static boolean fxBool(Callable<Boolean> work){try{return onFx(work);}catch(Exception e){throw new RuntimeException(e);}}
    private static boolean waitUntil(Supplier<Boolean> cond,int timeoutSec)throws Exception{
        long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(timeoutSec);
        while(System.nanoTime()<deadline){if(cond.get())return true;Thread.sleep(100);}
        return false;
    }
    private static List<Node> nodes(Stage stage){var out=new ArrayList<Node>();collect(stage.getScene().getRoot(),out);return out;}
    private static void collect(Node n,List<Node> out){out.add(n);if(n instanceof Parent p)for(var child:p.getChildrenUnmodifiable())collect(child,out);}
    private static boolean hasButton(Stage stage,String text){for(Node n:nodes(stage))if(n instanceof Button b&&text.equals(b.getText()))return true;return false;}
    private static Button button(Stage stage,String text){
        for(Node n:nodes(stage))if(n instanceof Button b&&text.equals(b.getText()))return b;
        throw new AssertionError("No Button labeled "+text);
    }
    @SuppressWarnings("rawtypes")
    private static List<Spinner> spinners(Stage stage){
        var out=new ArrayList<Spinner>();
        for(Node n:nodes(stage))if(n instanceof Spinner s)out.add(s);
        return out;
    }
    private static String status(Stage stage){
        for(Node n:nodes(stage))if(n instanceof Label l&&l.getText()!=null&&l.getText().contains("cycles="))return l.getText();
        return "";
    }
    /** All label texts — failure diagnostics (the informative status may not contain "cycles="). */
    private static String labels(Stage stage){
        var out=new StringBuilder();
        for(Node n:nodes(stage))if(n instanceof Label l&&l.getText()!=null&&!l.getText().isBlank())
            out.append("[").append(l.getText().length()>160?l.getText().substring(0,160)+"…":l.getText()).append("] ");
        return out.toString();
    }
    private static void deleteBestEffort(Path dir){
        for(int attempt=0;attempt<5;attempt++){
            boolean failed=false;
            try(var paths=Files.walk(dir)){for(var path:paths.sorted(Comparator.reverseOrder()).toList()){try{Files.deleteIfExists(path);}catch(java.io.IOException e){failed=true;}}}
            catch(java.io.IOException e){failed=true;}
            if(!failed)return;
            try{Thread.sleep(300);}catch(InterruptedException ie){Thread.currentThread().interrupt();return;}
        }
    }
}