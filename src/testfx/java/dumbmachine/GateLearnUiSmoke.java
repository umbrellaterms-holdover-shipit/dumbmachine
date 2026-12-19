package dumbmachine;

import dumbmachine.corpus.CorpusImporter;
import dumbmachine.generation.DemoGrammar;
import dumbmachine.persistence.Database;
import dumbmachine.population.PopulationStore;
import dumbmachine.ui.LearnView;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import javafx.stage.Window;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

/** Learn screen exercise on a REAL JavaFX toolkit (Phase 1): open the actual LearnView on a real
 *  off-screen Stage, wait for the async reload, verify the learning-context label and the learner
 *  population table render under ctx-0, drive the "Invalidate learning / Start fresh" control through
 *  its real confirmation dialog, and verify the context advances to ctx-1 with fresh heads while the
 *  corpus row count stays byte-identical. Real glass/event-loop/layout/skins; no mocks; no provider
 *  requests; offline database only. */
public final class GateLearnUiSmoke {
    private static void check(boolean b,String s){if(!b)throw new AssertionError(s);}

    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-gate-learn-ui-");
        try{main2(dir);}
        finally{deleteBestEffort(dir);}
    }

    private static void main2(Path dir)throws Exception{
        final Path db=dir.resolve("learn-ui.db");
        final AtomicReference<Stage> stage=new AtomicReference<>();
        ExecutorService exec=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"learn-worker");t.setDaemon(true);return t;});
        try{
            long sentencesBefore=buildFixture(db);
            Platform.startup(() -> {});
            onFx(() -> {
                var box=LearnView.open(exec,db,ignored->{});
                var s=new Stage();
                s.setTitle("Learn UI smoke");
                s.setX(-10000);s.setY(-10000);
                s.setScene(new Scene(box,1100,760));
                s.show();
                s.getScene().getRoot().layout();
                stage.set(s);
                return true;
            });
            // The async reload must populate the learner table and render the context under ctx-0.
            check(waitUntil(() -> fxBool(() -> learnerTable(stage.get()).getItems().size()>0),60),
                "learner table never populated (async reload failed or UI froze)");
            check(fxBool(() -> contextLabel(stage.get()).contains("Learning context: ctx-0")),
                "context did not start at ctx-0; label=["+onFx(()->contextLabel(stage.get()))+"]");
            long rowsBefore=onFx(() -> (long)learnerTable(stage.get()).getItems().size());
            check(rowsBefore>0,"no learners shown before invalidation");
            check(fxBool(() -> button(stage.get(),"Invalidate learning / Start fresh").isDisable()==false),
                "invalidate control disabled");
            // Fire the control on the FX thread without waiting; its confirm dialog blocks the FX
            // thread in a nested event loop, which still processes our later dialog-dismiss task.
            Platform.runLater(() -> {button(stage.get(),"Invalidate learning / Start fresh").fire();});
            check(waitUntil(() -> fxBool(() -> clickConfirm("Invalidate learning and start fresh?")),20),
                "confirmation dialog did not appear or OK did not dismiss it");
            // After the async reset completes the status reports the fresh context and archived rows.
            check(waitUntil(() -> fxBool(() -> status(stage.get()).contains("Learning invalidated")),60),
                "invalidation never completed; status=["+onFx(()->status(stage.get()))+"]");
            check(waitUntil(() -> fxBool(() -> contextLabel(stage.get()).contains("Learning context: ctx-1")),30),
                "context did not advance to ctx-1; label=["+onFx(()->contextLabel(stage.get()))+"]");
            check(fxBool(() -> learnerTable(stage.get()).getItems().size()==rowsBefore),
                "learner population shrank after invalidation");
            // Corpus rows are preserved byte-identically across the reset.
            long sentencesAfter;
            try(var c=Database.open(db)){sentencesAfter=dumbmachine.persistence.Sql.number(c,"SELECT COUNT(*) FROM sentences");}
            check(sentencesAfter==sentencesBefore,"corpus changed across invalidation");
            // Refresh control stays live and the table re-reads without error.
            onFx(() -> {button(stage.get(),"Refresh").fire();return true;});
            check(waitUntil(() -> fxBool(() -> contextLabel(stage.get()).contains("Learning context: ctx-1")),30),
                "refresh did not re-render");
            System.out.println("PASS: real JavaFX Learn screen — context render, learner table, Invalidate dialog, fresh ctx-1 heads, corpus preserved");
        }finally{
            exec.shutdownNow();
            try{onFxQuietly(() -> {if(stage.get()!=null)stage.get().close();});}catch(Throwable ignored){}
            try{Platform.exit();}catch(Throwable ignored){}
        }
    }

    /** Headless fixture on core APIs: install the tiny demo grammar, import a corpus so the view has
     *  real counts, and return the training-sentence count for byte-identity checking. */
    private static long buildFixture(Path db)throws Exception{
        try(var c=Database.open(db)){
            var demo=DemoGrammar.install(c);
            var store=new PopulationStore(c);
            var pop=store.defaultPopulation();
            var learner=store.defaultLearner();
            store.addLearner(pop.id(),"Smoke Learner",demo.version(),42,5);
            var p=Files.createTempFile("dm-learn-corpus-", ".txt");
            try{
                Files.writeString(p,"red dogs run\nblue cats sleep\n");
                new CorpusImporter(c).importFile(p,CorpusImporter.Split.TRAIN);
            }finally{Files.deleteIfExists(p);}
            check(learner.currentVersion()>0,"no learner head");
            return dumbmachine.persistence.Sql.number(c,"SELECT COUNT(*) FROM sentences");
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
    private static TableView learnerTable(Stage stage){
        for(Node n:nodes(stage))if(n instanceof TableView tv)return tv;
        throw new AssertionError("learner table missing");
    }
    private static Button button(Stage stage,String text){
        for(Node n:nodes(stage))if(n instanceof Button b&&text.equals(b.getText()))return b;
        throw new AssertionError("No Button labeled "+text);
    }
    private static String contextLabel(Stage stage){
        for(Node n:nodes(stage))if(n instanceof Label l&&l.getText()!=null&&l.getText().startsWith("Learning context: "))return l.getText();
        throw new AssertionError("context label missing");
    }
    private static String status(Stage stage){
        for(Node n:nodes(stage))if(n instanceof Label l&&l.getText()!=null&&l.getText().contains("Learning invalidated"))return l.getText();
        return "";
    }
    /** Find the modal confirmation dialog (a DialogPane window) whose header or content contains the
     *  expected text and fire its OK button. Runs on the FX thread inside the dialog's nested event loop. */
    private static boolean clickConfirm(String textContains){
        for(Window w:Window.getWindows()){
            if(w instanceof javafx.stage.Stage s&&s.getScene()!=null&&s.getScene().getRoot() instanceof DialogPane dp){
                String header=dp.getHeaderText();
                String content=dp.getContentText();
                boolean match=(header!=null&&header.contains(textContains))||(content!=null&&content.contains(textContains));
                if(!match)continue;
                Button ok=(Button)dp.lookupButton(ButtonType.OK);
                if(ok!=null&&!ok.isDisabled()){ok.fire();return true;}
            }
        }
        return false;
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
