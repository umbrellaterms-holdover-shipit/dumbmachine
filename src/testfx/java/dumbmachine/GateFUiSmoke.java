package dumbmachine;

import dumbmachine.corpus.CorpusImporter;
import dumbmachine.corpus.TranscriptImporter;
import dumbmachine.generation.ChatFixture;
import dumbmachine.persistence.Database;
import dumbmachine.ui.ChatView;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

/** Gate F UX exercise on a REAL JavaFX toolkit: the actual ChatView in a real off-screen Stage —
 *  install the chat fixture grammar through its own button, send messages through the real Send
 *  action (worker-task completions on the FX event loop), verify multi-turn boundary retention
 *  and a truthful unknown-input diagnostic, and confirm the view stays responsive across sends.
 *  Real glass/event-loop/layout/skins; no mocks; no provider requests. */
public final class GateFUiSmoke {
    private static void check(boolean b,String s){if(!b)throw new AssertionError(s);}

    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-gate-f-ui-");
        try{main2(dir);}
        finally{deleteBestEffort(dir);}
    }

    private static void main2(Path dir)throws Exception{
        final Path db=dir.resolve("chat-ui.db");
        final long version=buildFixture(dir,db);
        final ExecutorService executor=Executors.newSingleThreadExecutor(r->{var t=new Thread(r,"gate-f-ui-worker");t.setDaemon(true);return t;});
        final AtomicReference<Stage> stage=new AtomicReference<>();
        try{
            Platform.startup(() -> {});
            onFx(() -> {
                var box=ChatView.open(executor,db);
                var s=new Stage();
                s.setTitle("Gate F UI smoke");
                s.setX(-10000);s.setY(-10000);
                s.setScene(new Scene(box,1000,700));
                s.show();
                s.getScene().getRoot().layout();
                stage.set(s);
                return true;
            });
            // Install the fixture through the real view.
            onFx(() -> {button(stage.get(),"Install chat fixture grammar").fire();return true;});
            check(waitUntil(() -> fxBool(() -> versionField(stage.get()).getText().equals(""+version)),60),
                "install action did not select the fixture version");
            // First turn: 'hi' completes with the question-class reply.
            onFx(() -> {input(stage.get()).setText("hi");return true;});
            onFx(() -> {button(stage.get(),"Send").fire();return true;});
            check(waitUntil(() -> fxBool(() -> transcript(stage.get()).getText().contains("understood \"hi\"")),60),
                "no supported reply to 'hi' in the transcript");
            check(waitUntil(() -> fxBool(() -> status(stage.get()).contains("reconstructed byte-for-byte")),10),
                "reply diagnostics missing");
            // Second turn: context and boundaries retained.
            onFx(() -> {input(stage.get()).setText("bye");return true;});
            onFx(() -> {button(stage.get(),"Send").fire();return true;});
            check(waitUntil(() -> fxBool(() -> transcript(stage.get()).getText().contains("understood \"bye\"")),60),
                "no multi-turn reply in the transcript");
            String expected="USER: hi\nASSISTANT: understood \"hi\"\nUSER: bye\nASSISTANT: understood \"bye\"\n";
            check(onFx(() -> transcript(stage.get()).getText()).equals(expected),
                "multi-turn transcript lost boundaries: ["+onFx(()->transcript(stage.get()).getText()).replace("\n","\\n")+"]");
            // Unknown input: truthful diagnostic, view still responsive.
            onFx(() -> {input(stage.get()).setText("qzx");return true;});
            onFx(() -> {button(stage.get(),"Send").fire();return true;});
            check(waitUntil(() -> fxBool(() -> status(stage.get()).contains("NONE")&&status(stage.get()).contains("no supported reply")),60),
                "unknown input did not get a truthful diagnostic");
            check(waitUntil(() -> fxBool(() -> !button(stage.get(),"Send").isDisabled()),10),"Send stayed disabled (UI freeze)");
            System.out.println("PASS: real JavaFX chat — fixture install, same-seed completions, multi-turn boundaries, honest unknown diagnostic");
        }finally{
            try{onFxQuietly(() -> {if(stage.get()!=null)stage.get().close();});}catch(Throwable ignored){}
            try{Platform.exit();}catch(Throwable ignored){}
            executor.shutdownNow();
            try{executor.awaitTermination(5,TimeUnit.SECONDS);}catch(InterruptedException ie){Thread.currentThread().interrupt();}
        }
    }

    /** Headless fixture on core APIs: import a tiny conversation corpus and install the labeled
     *  chat fixture grammar; return its sealed version id. */
    private static long buildFixture(Path dir,Path db)throws Exception{
        Path conv=dir.resolve("conv.txt");
        Files.writeString(conv,"USER: hi\nASSISTANT: understood \"hi\"\nUSER: bye\nASSISTANT: understood \"bye\"\n",StandardCharsets.UTF_8);
        try(var c=Database.open(db)){
            new TranscriptImporter(c).importFile(conv,CorpusImporter.Split.TRAIN);
            var chat=ChatFixture.install(c);
            check(chat.version()>0,"fixture not installed");
            return chat.version();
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
    private static TextField versionField(Stage stage){
        for(Node n:nodes(stage))if(n instanceof TextField tf&&"Version id (sealed)".equals(tf.getPromptText()))return tf;
        throw new AssertionError("version field missing");
    }
    private static TextArea input(Stage stage){
        for(Node n:nodes(stage))if(n instanceof TextArea ta&&"Type a message — Enter sends, Shift+Enter inserts a newline".equals(ta.getPromptText()))return ta;
        throw new AssertionError("input field missing");
    }
    private static TextArea transcript(Stage stage){
        for(Node n:nodes(stage))if(n instanceof TextArea ta&&ta.getPromptText()!=null&&ta.getPromptText().startsWith("Boundary-delimited transcript"))return ta;
        throw new AssertionError("transcript missing");
    }
    private static Button button(Stage stage,String text){
        for(Node n:nodes(stage))if(n instanceof Button b&&text.equals(b.getText()))return b;
        throw new AssertionError("No Button labeled "+text);
    }
    private static String status(Stage stage){
        for(Node n:nodes(stage))if(n instanceof Label l&&"chat-status".equals(l.getId()))return l.getText();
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
