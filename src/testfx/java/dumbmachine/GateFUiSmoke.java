package dumbmachine;

import dumbmachine.generation.ChatFixture;
import dumbmachine.generation.ChatStore;
import dumbmachine.generation.Mechanics;
import dumbmachine.persistence.Database;
import dumbmachine.persistence.Sql;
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

/** Gate F2 UX exercise on a REAL JavaFX toolkit: the actual ChatView in a real off-screen Stage.
 *  The normal workflow requires no fixture install — the user pins a sealed version, types, and
 *  every contribution is persisted and the multi-turn transcript is reconstructed from the durable
 *  conversation. Real glass/event-loop/layout/skins; no mocks; no provider requests. */
public final class GateFUiSmoke {
    private static final String FOLLOW="Follow latest";
    private static void check(boolean b,String s){if(!b)throw new AssertionError(s);}

    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-gate-f2-ui-");
        try{main2(dir);}
        finally{deleteBestEffort(dir);}
    }

    private static void main2(Path dir)throws Exception{
        final Path db=dir.resolve("chat-ui.db");
        final long version=buildFixture(dir,db);
        final AtomicReference<Stage> stage=new AtomicReference<>();
        try{
            Platform.startup(() -> {});
            onFx(() -> {
                var box=ChatView.open(db);
                var s=new Stage();
                s.setTitle("Gate F2 UI smoke");
                s.setX(-10000);s.setY(-10000);
                s.setScene(new Scene(box,1000,700));
                s.show();
                s.getScene().getRoot().layout();
                stage.set(s);
                return true;
            });
            // Normal workflow: no fixture install. Pin the fixture version and follow=false.
            onFx(() -> {checkbox(stage.get(),"Follow latest").setSelected(false);return true;});
            onFx(() -> {pinField(stage.get()).setText(""+version);return true;});
            // First turn.
            onFx(() -> {input(stage.get()).setText("hi");return true;});
            onFx(() -> {button(stage.get(),"Send").fire();return true;});
            check(waitUntil(() -> fxBool(() -> transcript(stage.get()).getText().contains("understood \"hi\"")),60),
                "no supported reply to 'hi'; status=["+onFx(()->status(stage.get()))+"] transcript=["+onFx(()->transcript(stage.get()).getText())+"] pin=["+onFx(()->pinField(stage.get()).getText())+"] follow=["+onFx(()->checkbox(stage.get(),FOLLOW).isSelected())+"]");
            check(waitUntil(() -> fxBool(() -> status(stage.get()).contains("SUPPORTED")),10),"SUPPORTED status missing");
            // Second turn: context and boundaries retained, persisted and reconstructed.
            onFx(() -> {input(stage.get()).setText("bye");return true;});
            onFx(() -> {button(stage.get(),"Send").fire();return true;});
            check(waitUntil(() -> fxBool(() -> transcript(stage.get()).getText().contains("understood \"bye\"")),60),
                "no multi-turn reply in the transcript");
            String expected="USER: hi\nASSISTANT: understood \"hi\"\nUSER: bye\nASSISTANT: understood \"bye\"\n";
            check(onFx(() -> transcript(stage.get()).getText()).equals(expected),
                "multi-turn transcript lost boundaries: ["+onFx(()->transcript(stage.get()).getText()).replace("\n","\\n")+"]");
            // Unknown input: truthful diagnostic, contribution still persisted, view responsive.
            onFx(() -> {input(stage.get()).setText("qzx");return true;});
            onFx(() -> {button(stage.get(),"Send").fire();return true;});
            check(waitUntil(() -> fxBool(() -> status(stage.get()).contains("NONE")),60),
                "unknown input did not get a truthful diagnostic");
            check(waitUntil(() -> fxBool(() -> !button(stage.get(),"Send").isDisabled()),10),"Send stayed disabled (UI freeze)");
            // Durable persistence: contributions (including the failed qzx) are stored.
            long[] counts={-1,-1,-1};
            try(var c=Database.open(db)){
                var convs=ChatStore.conversations(c);
                check(convs.size()==1,"expected exactly one conversation");
                var msgs=ChatStore.messages(c,convs.get(0).id());
                counts[0]=msgs.size();
                counts[1]=msgs.stream().filter(m->m.role().equals("USER")).count();
                counts[2]=msgs.stream().filter(m->m.status().equals(Mechanics.STATUS_NONE)).count();
                String persistedExpected=expected+"USER: qzx\n"; // the failed contribution is still durable
                check(ChatStore.transcriptMaterial(c,convs.get(0).id()).equals(persistedExpected),"persisted transcript mismatch: ["
                    +ChatStore.transcriptMaterial(c,convs.get(0).id()).replace("\n","\\n")+"]");
            }
            check(counts[0]==5&&counts[1]==3,"persisted contributions not durable: messages="+counts[0]+" user="+counts[1]);
            check(counts[2]==1,"failed (NONE) contribution not persisted as a distinct record");
            // User-authorized feedback capture through the ordinary UI (spec §7.1.4): judging the latest
            // assistant reply ("understood \"bye\"") records durable, learner-scoped external evidence.
            onFx(() -> {button(stage.get(),"Good").fire();return true;});
            check(waitUntil(() -> fxBool(() -> feedbackStatus(stage.get()).contains("Recorded GOOD")),10),
                "feedback did not record through the UI; status=["+onFx(()->feedbackStatus(stage.get()))+"]");
            try(var c=Database.open(db)){
                var convs=ChatStore.conversations(c);
                var msgs=ChatStore.messages(c,convs.get(0).id());
                long lastAssistant=msgs.stream().filter(m->m.role().equals("ASSISTANT")).reduce((a,b)->b).orElseThrow().id();
                var ev=ChatStore.feedbackEvidence(c,0,10);
                check(ev.size()==1&&ev.get(0)[1].equals("GOOD")&&ev.get(0)[0].equals("understood \"bye\""),
                    "UI feedback not persisted as evidence: "+java.util.Arrays.toString(ev.get(0)));
                check(Sql.number(c,"SELECT COUNT(*) FROM chat_feedback WHERE chat_message_id=?",lastAssistant)==1,
                    "feedback not tied to the judged assistant message");
            }
            System.out.println("PASS: real JavaFX chat — no fixture in the normal workflow, pinned version, multi-turn boundaries, honest unknown diagnostic, durable conversation, user-authorized feedback capture");
        }finally{
            try{onFxQuietly(() -> {if(stage.get()!=null)stage.get().close();});}catch(Throwable ignored){}
            try{Platform.exit();}catch(Throwable ignored){}
        }
    }

    /** Headless fixture on core APIs: import a tiny conversation corpus and install the labeled chat
     *  fixture grammar; return its sealed version id (used only as a pinned demo version here). */
    private static long buildFixture(Path dir,Path db)throws Exception{
        Path conv=dir.resolve("conv.txt");
        Files.writeString(conv,"USER: hi\nASSISTANT: understood \"hi\"\nUSER: bye\nASSISTANT: understood \"bye\"\n",StandardCharsets.UTF_8);
        try(var c=Database.open(db)){
            new dumbmachine.corpus.TranscriptImporter(c).importFile(conv,dumbmachine.corpus.CorpusImporter.Split.TRAIN);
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
    private static TextField pinField(Stage stage){
        for(Node n:nodes(stage))if(n instanceof TextField tf&&"Pinned version id".equals(tf.getPromptText()))return tf;
        throw new AssertionError("pinned version field missing");
    }
    private static CheckBox checkbox(Stage stage,String text){
        for(Node n:nodes(stage))if(n instanceof CheckBox cb&&text.equals(cb.getText()))return cb;
        throw new AssertionError("No CheckBox labeled "+text);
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
    private static String feedbackStatus(Stage stage){
        for(Node n:nodes(stage))if(n instanceof Label l&&"chat-feedback-status".equals(l.getId()))return l.getText();
        throw new AssertionError("feedback status label missing");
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