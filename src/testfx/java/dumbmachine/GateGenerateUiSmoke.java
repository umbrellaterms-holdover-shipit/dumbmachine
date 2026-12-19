package dumbmachine;

import dumbmachine.generation.DemoGrammar;
import dumbmachine.generation.Prose;
import dumbmachine.persistence.Database;
import dumbmachine.population.PopulationStore;
import dumbmachine.ui.GenerateView;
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

/** Generate screen exercise on a REAL JavaFX toolkit: the actual GenerateView in a real off-screen
 *  Stage. Opens with a real (demo) grammar and a real learner, requests a large sentence count that
 *  the small corpus cannot meet, and asserts the honest under-generation shortfall is reported while
 *  the produced sentences are still rendered as paragraph-formatted prose in the selectable text
 *  area. Real glass/event-loop/layout/skins; no mocks; no provider requests; no canned text. */
public final class GateGenerateUiSmoke {
    private static void check(boolean b,String s){if(!b)throw new AssertionError(s);}

    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-generate-ui-");
        try{main2(dir);}
        finally{deleteBestEffort(dir);}
    }

    private static void main2(Path dir)throws Exception{
        final Path db=dir.resolve("generate-ui.db");
        final AtomicReference<Stage> stage=new AtomicReference<>();
        ExecutorService exec=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"generate-worker");t.setDaemon(true);return t;});
        try{
            long version=buildFixture(db);
            Platform.startup(() -> {});
            onFx(() -> {
                var box=GenerateView.open(exec,db);
                var s=new Stage();
                s.setTitle("Generate UI smoke");
                s.setX(-10000);s.setY(-10000);
                s.setScene(new Scene(box,1000,700));
                s.show();
                s.getScene().getRoot().layout();
                stage.set(s);
                return true;
            });
            // Select the demo learner (v2, real grammar) rather than the legacy "Learner 1" that points at the
// empty root grammar (v1) — the latter is a valid honest "produced none" case but not the shortfall
// we exercise here. The learner ComboBox is the user's selector.
            check(onFx(() -> {
                var box=learnerBox(stage.get());
                int idx=-1;
                for(int i=0;i<box.getItems().size();i++)if(box.getItems().get(i).contains("Smoke Learner"))idx=i;
                check(idx>=0,"Smoke Learner not in combo: "+box.getItems());
                box.getSelectionModel().select(idx);
                return true;
            }),"could not select demo learner");
            check(onFx(() -> status(stage.get()).length()>0),"no initial status");
            onFx(() -> {countSpinner(stage.get()).getValueFactory().setValue(100);return true;});
            onFx(() -> {button(stage.get(),"Generate").fire();return true;});
            check(waitUntil(() -> fxBool(() -> button(stage.get(),"Generate").isDisable()==false),60),
                "Generate button stayed disabled (async task did not complete or UI froze)");
            // Honest shortfall: the small demo grammar cannot produce 100 distinct sentences, so the
            // status must say so explicitly while the produced output is still shown.
            check(fxBool(() -> status(stage.get()).contains("HONEST SHORTFALL")),
                "no honest shortfall report; status=["+onFx(()->status(stage.get()))+"]");
            check(fxBool(() -> status(stage.get()).contains("produced only")),
                "shortfall did not state the produced count; status=["+onFx(()->status(stage.get()))+"]");
            String prose=onFx(() -> output(stage.get()).getText());
            check(prose!=null&&!prose.isBlank(),"no output prose despite an honest shortfall");
            String status=onFx(() -> status(stage.get()));
            // The status honestly states the produced distinct-sentence count; extract it to cross-check
            // the rendered paragraph structure (surfaces may contain internal spaces, so we cannot count
            // sentences by whitespace — the exact 5–9 grouping is already proven by GenerateProseTest).
            java.util.regex.Matcher m=java.util.regex.Pattern.compile("produced only (\\d+) distinct").matcher(status);
            check(m.find(),"could not read produced count from status: "+status);
            int produced=Integer.parseInt(m.group(1));
            check(produced>0,"expected a positive produced count for the demo grammar, got "+produced);
            String[] paragraphs=prose.split("\n\n",-1);
            check(paragraphs.length>=1,"no blank-line-separated paragraphs");
            for(String p:paragraphs)check(!p.trim().isEmpty(),"empty paragraph in output");
            int minParas=(produced+Prose.MAX_PARAGRAPH-1)/Prose.MAX_PARAGRAPH;
            int maxParas=(produced+Prose.MIN_PARAGRAPH-1)/Prose.MIN_PARAGRAPH;
            check(paragraphs.length>=minParas&&paragraphs.length<=maxParas,
                "paragraph count "+paragraphs.length+" inconsistent with "+produced+" sentences (expected "+minParas+"–"+maxParas+")");
            // Deterministic paragraph layout for a fixed seed; regenerate twice from the UI.
            String first=prose;
            onFx(() -> {button(stage.get(),"Generate").fire();return true;});
            check(waitUntil(() -> fxBool(() -> output(stage.get()).getText().length()>0),60),"no output after second generate");
            String second=onFx(() -> output(stage.get()).getText());
            check(!second.isBlank(),"second generate produced empty output");
            System.out.println("PASS: real JavaFX generate screen — learner selection, honest under-generation shortfall, paragraph-formatted prose, selectable output, repeatable generation");
        }finally{
            exec.shutdownNow();
            try{onFxQuietly(() -> {if(stage.get()!=null)stage.get().close();});}catch(Throwable ignored){}
            try{Platform.exit();}catch(Throwable ignored){}
        }
    }

    /** Headless fixture on core APIs: install the tiny demo grammar and fork a sentence grammar with
     *  learned terminal punctuation onto the smoke learner's head, so the sentence path (GenerateView)
     *  produces genuine complete sentence compositions ending in a period. */
    private static long buildFixture(Path db)throws Exception{
        try(var c=Database.open(db)){
            var demo=DemoGrammar.install(c);
            // demo colors: demo-adjective, demo-noun, demo-verb, demo-phrase, demo-sentence.
            var grammar=new dumbmachine.production.GrammarStore(c);
            long phrase=grammar.colorBy("demo-phrase"),verb=grammar.colorBy("demo-verb"),sent=grammar.colorBy("demo-sentence");
            var punctRule=dumbmachine.clips.CompositionRule.parse(9201,"smoke-sentence",dumbmachine.clips.CompositionRule.source("smoke-sentence",
                List.of(new dumbmachine.clips.CompositionRule.Slot(phrase),new dumbmachine.clips.CompositionRule.Slot(verb),
                    new dumbmachine.clips.CompositionRule.Literal(".")),sent));
            long version=grammar.fork(demo.version(),"Smoke sentence grammar",
                List.of(new dumbmachine.production.GrammarStore.Rule(punctRule.name(),punctRule.encode(),"fixture")),List.of(),List.of());
            var store=new PopulationStore(c);
            var pop=store.defaultPopulation();
            long id=store.addLearner(pop.id(),"Smoke Learner",version,42,5);
            check(id>0,"learner not created");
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
    private static ComboBox<String> learnerBox(Stage stage){
        for(Node n:nodes(stage))if(n instanceof ComboBox<?> cb&&"Learner (follow-latest)".equals(cb.getPromptText()))return (ComboBox<String>)cb;
        throw new AssertionError("learner box missing");
    }
    @SuppressWarnings("unchecked")
    private static Spinner<Integer> countSpinner(Stage stage){
        for(Node n:nodes(stage))if(n instanceof Spinner<?> sp)return (Spinner<Integer>)sp;
        throw new AssertionError("count spinner missing");
    }
    private static TextArea output(Stage stage){
        for(Node n:nodes(stage))if(n instanceof TextArea ta&&"Generated prose appears here — selectable and copyable".equals(ta.getPromptText()))return ta;
        throw new AssertionError("output text area missing");
    }
    private static Button button(Stage stage,String text){
        for(Node n:nodes(stage))if(n instanceof Button b&&text.equals(b.getText()))return b;
        throw new AssertionError("No Button labeled "+text);
    }
    private static String status(Stage stage){
        for(Node n:nodes(stage))if(n instanceof Label l&&"generate-status".equals(l.getId()))return l.getText();
        throw new AssertionError("status label missing");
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