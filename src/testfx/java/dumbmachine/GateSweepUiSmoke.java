package dumbmachine;

import dumbmachine.clips.CompositionRule;
import dumbmachine.corpus.CorpusImporter;
import dumbmachine.generation.DemoGrammar;
import dumbmachine.learning.*;
import dumbmachine.persistence.Database;
import dumbmachine.persistence.Sql;
import dumbmachine.population.PopulationStore;
import dumbmachine.ui.SweepView;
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

/** INTEGRATION_COMPLETION §3.6 acceptance on a REAL JavaFX toolkit: open the actual SweepView on an
 *  off-screen Stage, inject scripted providers ONLY at the external inference boundary, fire the real
 *  "Run learning cycle" control and wait for the production coordinator to complete a full loop —
 *  cold start from ordinary imported TRAIN corpus -> active sweep -> open-query mining -> machine rule
 *  task -> scripted theory author -> score -> policy-gated promote -> machine COMPOSE into a new sealed
 *  head. Real glass/event-loop/layout/skins; no mocks of the coordinator; no provider call, no payment;
 *  offline database only. */
public final class GateSweepUiSmoke {
    private static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
    private static final Set<String> animals=Set.of("dogs","cats","birds");

    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-gate-sweep-ui-");
        try{main2(dir);}
        finally{deleteBestEffort(dir);}
    }

    private static void main2(Path dir)throws Exception{
        final Path db=dir.resolve("sweep-ui.db");
        final AtomicReference<Stage> stage=new AtomicReference<>();
        ExecutorService exec=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"sweep-worker");t.setDaemon(true);return t;});
        try{
            long baseline=buildFixture(db);
            Platform.startup(() -> {});
            // Scripted provider boundary (offline): an animal filler is VALID anywhere, any other
            // filler is INVALID; the author emits a CLASSIFY rule for the machine-allocated color.
            ActiveSweep.Oracle oracle=surface->{
                for(String a:animals)if(surface.contains(a))return EvidenceStoreV2.Judgment.VALID;
                return EvidenceStoreV2.Judgment.INVALID;
            };
            LearningCoordinator.Author author=brief->CompositionRule.parse(9000,"animals"+brief.testId(),
                CompositionRule.classifySource("animals"+brief.testId(),
                    new CompositionRule.Or(List.of(new CompositionRule.HasToken("dogs"),
                        new CompositionRule.HasToken("cats"),new CompositionRule.HasToken("birds"))),
                    brief.targetColor()));
            SweepView.injectScriptedProviders(oracle,author,"fixture/test");
            onFx(() -> {
                var box=SweepView.open(exec,db);
                var s=new Stage();
                s.setTitle("Sweep UI smoke");
                s.setX(-10000);s.setY(-10000);
                s.setScene(new Scene(box,1180,820));
                s.show();
                s.getScene().getRoot().layout();
                stage.set(s);
                return true;
            });
            // Deterministic opening: same budget/exploration the coordinator regression uses.
            onFx(() -> {
                var sp=spinners(stage.get());
                check(sp.size()>=5,"expected budget/workers/exploration/pool/maxTasks spinners, got "+sp.size());
                ((Spinner<Integer>)sp.get(0)).getValueFactory().setValue(48);   // budget
                ((Spinner<Double>)sp.get(2)).getValueFactory().setValue(0.8);   // exploration
                ((Spinner<Integer>)sp.get(4)).getValueFactory().setValue(2);    // max rule tasks
                return true;
            });
            onFx(() -> {button(stage.get(),"Run learning cycle").fire();return true;});
            check(waitUntil(() -> fxBool(() -> status(stage.get()).contains("Cycle complete")),300),
                "learning cycle never completed; status=["+onFx(()->status(stage.get()))+"]");
            check(fxBool(() -> cycleReport(stage.get()).contains("New sealed head")),
                "cycle report did not render");
            // Durable evidence of the coordinated loop through the real UI control path.
            long finalHead;
            long promoted;
            long composed;
            try(var c=Database.open(db)){
                finalHead=Sql.number(c,"SELECT current_version FROM learners WHERE id=?",Sql.number(c,"SELECT id FROM learners LIMIT 1"));
                promoted=Sql.number(c,"SELECT COUNT(*) FROM dm_v2_rule_task_authors WHERE state='promoted'");
                composed=Sql.number(c,"SELECT COUNT(*) FROM version_productions v JOIN productions p ON p.id=v.production_id WHERE v.version_id=? AND p.name LIKE 'compose-q%'",finalHead);
            }
            check(finalHead>baseline,"learner head did not advance past the baseline");
            check(promoted>=1,"no task recorded promoted");
            check(composed>=1,"learner head lacks a machine COMPOSE production");
            System.out.println("PASS: real JavaFX SweepView drives the production coordinator end-to-end (scripted provider boundary) — promoted="+promoted+", composed="+composed+", head #"+finalHead);
        }finally{
            try{SweepView.clearScriptedProviders();}catch(Throwable ignored){}
            exec.shutdownNow();
            try{onFxQuietly(() -> {if(stage.get()!=null)stage.get().close();});}catch(Throwable ignored){}
            try{Platform.exit();}catch(Throwable ignored){}
        }
    }

    /** Ordinary imported TRAIN corpus + a real learner on the demo grammar head (the loop must fork
     *  strictly from here; no hand-seeded rules, no installed grammar added by this fixture). */
    private static long buildFixture(Path db)throws Exception{
        try(var c=Database.open(db)){
            long version=DemoGrammar.install(c).version();
            var ps=new PopulationStore(c);
            var pop=ps.defaultPopulation();
            var learner=ps.defaultLearner();
            ps.addLearner(pop.id(),"Smoke Learner",version,42,5);
            ps.setHead(learner.id(),version);
            var p=Files.createTempFile("dm-sweep-corpus-", ".txt");
            try{
                Files.writeString(p,"red dogs run\nred cats sleep\ngreen birds fly\ngreen cats sing\n");
                new CorpusImporter(c).importFile(p,CorpusImporter.Split.TRAIN);
            }finally{Files.deleteIfExists(p);}
            return version;
        }
    }

    // ---- real-JavaFX helpers over the shown (off-screen) scene ----
    private static <T> T onFx(Callable<T> work)throws Exception{
        AtomicReference<T> out=new AtomicReference<>();AtomicReference<Throwable> fail=new AtomicReference<>();
        CountDownLatch latch=new CountDownLatch(1);
        Platform.runLater(()->{try{out.set(work.call());}catch(Throwable t){fail.set(t);}finally{latch.countDown();}});
        check(latch.await(20,TimeUnit.SECONDS),"JavaFX event thread did not respond");
        if(fail.get()!=null)throw new RuntimeException("FX work failed",fail.get());
        return out.get();
    }
    private static void onFxQuietly(Runnable work){
        try{onFx(()->{work.run();return true;});}catch(Exception ignored){}
    }
    private static boolean fxBool(Callable<Boolean> work){
        try{return onFx(work);}catch(Exception e){throw new RuntimeException(e);}
    }
    private static boolean waitUntil(Supplier<Boolean> cond,int timeoutSec)throws Exception{
        long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(timeoutSec);
        while(System.nanoTime()<deadline){
            if(cond.get())return true;
            Thread.sleep(100);
        }
        return false;
    }
    private static List<Node> nodes(Stage stage){
        var out=new ArrayList<Node>();
        collect(stage.getScene().getRoot(),out);
        return out;
    }
    private static void collect(Node n,List<Node> out){
        out.add(n);
        if(n instanceof Parent p)for(var child:p.getChildrenUnmodifiable())collect(child,out);
    }
    @SuppressWarnings("rawtypes")
    private static List<Spinner> spinners(Stage stage){
        var out=new ArrayList<Spinner>();
        for(Node n:nodes(stage))if(n instanceof Spinner s)out.add(s);
        return out;
    }
    private static Button button(Stage stage,String text){
        for(Node n:nodes(stage))if(n instanceof Button b&&text.equals(b.getText()))return b;
        throw new AssertionError("No Button labeled "+text);
    }
    private static String status(Stage stage){
        for(Node n:nodes(stage))if(n instanceof Label l&&l.getText()!=null&&(l.getText().contains("Cycle complete")||l.getText().contains("Cycle failed")))return l.getText();
        return "";
    }
    private static String cycleReport(Stage stage){
        for(Node n:nodes(stage))if(n instanceof TextArea t&&t.getText()!=null&&t.getText().contains("New sealed head"))return t.getText();
        return "";
    }

    /** Windows keeps WAL handles briefly after the last close; deleting is best-effort here. */
    private static void deleteBestEffort(Path dir){
        for(int attempt=0;attempt<5;attempt++){
            boolean failed=false;
            try(var paths=Files.walk(dir)){
                for(var path:paths.sorted(Comparator.reverseOrder()).toList()){
                    try{Files.deleteIfExists(path);}catch(java.io.IOException e){failed=true;}
                }
            }catch(java.io.IOException e){failed=true;}
            if(!failed)return;
            try{Thread.sleep(300);}catch(InterruptedException ie){Thread.currentThread().interrupt();return;}
        }
    }
}
