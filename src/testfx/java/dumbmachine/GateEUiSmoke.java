package dumbmachine;

import dumbmachine.corpus.*;
import dumbmachine.fragments.Fragments;
import dumbmachine.generation.*;
import dumbmachine.oracle.Json;
import dumbmachine.persistence.Database;
import dumbmachine.persistence.Sql;
import dumbmachine.production.GrammarStore;
import dumbmachine.ui.GeneratorView;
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

/** Gate E UX exercise on a REAL JavaFX toolkit: build an exact-spans Java grammar fixture, open the
 *  actual Generator view in a real (off-screen) Stage, run real bounded CLIPS generation through
 *  its worker task, select a novel combination, and export exact .java bytes through the view's
 *  Export action. The exported bytes are compared byte-for-byte against the expected novel source.
 *  Real glass/event-loop/layout/skins throughout; no mocks; no domain engine. */
public final class GateEUiSmoke {
    private static void check(boolean b,String s){if(!b)throw new AssertionError(s);}

    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-gate-e-ui-");
        try{main2(args,dir);}
        finally{deleteBestEffort(dir);}
    }

    private static void main2(String[] args,Path dir)throws Exception{
        final Path db=dir.resolve("ui.db");
        final String[] fixture=buildFixture(dir,db);
        final String version=fixture[0],color=fixture[1],novel=fixture[2],fileName=fixture[3];
        final Path exportDir=Files.createDirectory(dir.resolve("ui-export"));
        final ExecutorService executor=Executors.newSingleThreadExecutor(r->{var t=new Thread(r,"gate-e-ui-worker");t.setDaemon(true);return t;});
        final AtomicReference<Stage> stage=new AtomicReference<>();
        try{
            Platform.startup(() -> {});
            onFx(() -> {
                // The real view in a real (off-screen) stage: layout/CSS/skins are exercised.
                var box=GeneratorView.open(executor,db);
                var s=new Stage();
                s.setTitle("Gate E UI smoke");
                s.setX(-10000);s.setY(-10000);
                s.setScene(new Scene(box,1200,800));
                s.show();
                s.getScene().getRoot().layout();
                stage.set(s);
                return true;
            });
            // Drive the real view: configure the request, fire Generate, wait for the worker task.
            onFx(() -> {
                field(stage.get(),"Version id").setText(version);
                field(stage.get(),"Color id").setText(color);
                return true;
            });
            onFx(() -> {button(stage.get(),"Generate locally").fire();return true;});
            check(waitUntil(() -> fxBool(() -> {
                for(var item:outputs(stage.get()))if(item.surface().equals(novel))return true;
                return false;
            }),60),"Generator view never produced the novel combination");
            // Select the novel output; the export control derives its file name from the class.
            onFx(() -> {
                for(var item:outputs(stage.get()))if(item.surface().equals(novel)){list(stage.get()).getSelectionModel().select(item);break;}
                return true;
            });
            check(waitUntil(() -> fxBool(() -> !button(stage.get(),"Export output").isDisabled()),10),
                "Export control stayed disabled after selection");
            onFx(() -> {field(stage.get(),"Export folder").setText(exportDir.toString());return true;});
            check(onFx(() -> field(stage.get(),"Output file name (.java)").getText()).equals(fileName),
                "Export file name not derived from the generated class name");
            onFx(() -> {button(stage.get(),"Export output").fire();return true;});
            check(waitUntil(() -> Files.exists(exportDir.resolve(fileName)),30),"Export action wrote no file");
            byte[] written=Files.readAllBytes(exportDir.resolve(fileName));
            check(Arrays.equals(written,novel.getBytes(StandardCharsets.UTF_8)),
                "Exported bytes differ from the generated novel source");
            // E2 prefix/material control through the real FX view: constrain generation to outputs whose
            // surface begins with an exact literal prefix. The novel surface is the only output starting
            // with the "return 9" branch, so only it must remain in the results.
            // E2 prefix/material control (newline-free prefix): a TextField is single-line, so use a prefix that
            // is genuinely a prefix of every compilation-unit surface. "package shapes;" is always a prefix
            // of the generated .java surfaces, so a matching prefix must show all outputs that begin with it
            // (non-empty, every one matching); an impossible prefix ("zzz") must narrow to none. This proves
            // the filter narrows the results deterministically regardless of the bounded generator's output.
            final String matchPfx="package shapes;";
            onFx(() -> {field(stage.get(),"Required literal prefix material").setText(matchPfx);return true;});
            onFx(() -> {button(stage.get(),"Generate locally").fire();return true;});
            boolean keptMatches=waitUntil(() -> fxBool(() -> {
                var shown=outputs(stage.get());
                if(shown.isEmpty())return false;
                for(var item:shown)if(!item.surface().startsWith(matchPfx))return false;
                return true;
            }),60);
            check(keptMatches,"prefix/material filter dropped outputs that begin with the literal prefix");
            onFx(() -> {field(stage.get(),"Required literal prefix material").setText("zzz");return true;});
            onFx(() -> {button(stage.get(),"Generate locally").fire();return true;});
            // Wait for the run task to finish (status reports the filtered count with the prefix), then
            // require that the shown results are empty — the impossible prefix must exclude every output.
            boolean noMatchDone=waitUntil(() -> fxBool(() -> {
                for(Node n:stage.get().getScene().getRoot().lookupAll(".label")){
                    if(n instanceof Label l&&"gen-status".equals(l.getId())&&l.getText().contains("prefix \"zzz\""))
                        return !button(stage.get(),"Generate locally").isDisabled() && outputs(stage.get()).isEmpty();
                }
                return false;
            }),60);
            check(noMatchDone,"prefix/material filter did not exclude outputs that do not begin with the literal prefix");
            System.out.println("PASS: real JavaFX generate + derivation-exact export ("+written.length+" bytes) + prefix/material filter");
        }finally{
            try{onFxQuietly(() -> {if(stage.get()!=null)stage.get().close();});}catch(Throwable ignored){}
            try{Platform.exit();}catch(Throwable ignored){}
            executor.shutdownNow();
            try{executor.awaitTermination(5,TimeUnit.SECONDS);}catch(InterruptedException ie){Thread.currentThread().interrupt();}
        }
    }

    /** Headless fixture on core APIs: import the tiny Java corpus, build an exact-spans fixture
     *  grammar directly (file byte ranges -> fragments, class-name and numeric-literal colors,
     *  memberships + one canonical production), verify the novel mixed combination generates, and
     *  return the version/color ids plus the expected novel surface and its export file name. */
    private static String[] buildFixture(Path dir,Path db)throws Exception{
        Path src=Files.createDirectory(dir.resolve("src"));
        final String alpha="package shapes;\npublic class Alpha {\n  int size() { return 7; }\n}\n";
        final String beta ="package shapes;\npublic class Beta {\n  int size() { return 9; }\n}\n";
        Files.write(src.resolve("Alpha.java"),alpha.getBytes(StandardCharsets.UTF_8));
        Files.write(src.resolve("Beta.java"),beta.getBytes(StandardCharsets.UTF_8));
        Path conv=dir.resolve("conv.txt");
        Files.writeString(conv,"USER: hi\nASSISTANT: hello\n");
        long trial;long unit;
        try(var c=Database.open(db)){
            new FolderImporter(c).importFolder(src,p->{});
            new TranscriptImporter(c).importFile(conv,CorpusImporter.Split.TRAIN);
            long fa=Sql.number(c,"SELECT id FROM source_files WHERE rel_path='Alpha.java'");
            long fb=Sql.number(c,"SELECT id FROM source_files WHERE rel_path='Beta.java'");
            int aCls=alpha.indexOf("Alpha"),aNum=alpha.indexOf("7"),bCls=beta.indexOf("Beta"),bNum=beta.indexOf("9");
            String clips="java-unit :: lit "+Json.quote("package shapes;\npublic class ")
                +", slot @classname, lit "+Json.quote(" {\n  int size() { return ")
                +", slot @literal, lit "+Json.quote("; }\n}\n")+" => @unit";
            // The AAC proposal-staging path is retired; build the same fixture grammar directly from the
            // exact source spans (byte ranges -> fragments, colors, memberships, one canonical rule).
            final long[] tu=Sql.transaction(c,()->{
                var grammar=new GrammarStore(c);
                long classname=grammar.colorInTransaction("ui-classname","declared class name");
                long literal=grammar.colorInTransaction("ui-literal","numeric literal");
                long unitColor=grammar.colorInTransaction("ui-unit","complete compilation unit");
                String canonical=dumbmachine.clips.CompositionRule.parse(1,"java-unit",
                    clips.replace("@classname",Long.toString(classname)).replace("@literal",Long.toString(literal)).replace("@unit",Long.toString(unitColor))).encode();
                var sourceFiles=new SourceFiles(c);
                var fragments=new Fragments(c);
                var memberships=new ArrayList<GrammarStore.Membership>();
                long[] spans={fa,aCls,aCls+"Alpha".length(),classname,
                              fb,bCls,bCls+"Beta".length(),classname,
                              fa,aNum,aNum+1,literal,
                              fb,bNum,bNum+1,literal};
                for(int i=0;i<spans.length;i+=4){
                    String surface=sourceFiles.sliceText(spans[i],spans[i+1],spans[i+2]);
                    sourceFiles.registerSpanInTransaction(spans[i],spans[i+1],spans[i+2],surface);
                    long fragment=fragments.literalInTransaction(surface);
                    memberships.add(new GrammarStore.Membership(fragment,spans[i+3],GrammarStore.State.VALID,GrammarStore.Basis.INFERRED,.5,"Gate E UI fixture"));
                }
                long trialVersion=grammar.forkInTransaction(1,"Gate E UI trial",
                    List.of(new GrammarStore.Rule("java-unit",canonical,"Gate E UI fixture")),List.of(),memberships);
                return new long[]{trialVersion,unitColor};
            });
            trial=tu[0];unit=tu[1];
            String novel=alpha.replace("return 7","return 9");
            var gen=new Generator(c).generate(new Generator.Request(trial,42,64,4,1,24,1000,200,unit,List.of(),Map.of(),java.time.Duration.ofSeconds(30)));
            boolean found=false;
            for(var o:gen.outputs())if(novel.equals(o.surface()))found=true;
            check(found,"fixture grammar does not generate the novel unit headlessly");
            return new String[]{Long.toString(trial),Long.toString(unit),novel,SourceExport.fileName(novel)};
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
    private static TextField field(Stage stage,String prompt){
        for(Node n:stage.getScene().getRoot().lookupAll(".text-field")){
            if(n instanceof TextField tf&&prompt.equals(tf.getPromptText()))return tf;
        }
        throw new AssertionError("No TextField with prompt "+prompt);
    }
    private static Button button(Stage stage,String text){
        for(Node n:stage.getScene().getRoot().lookupAll(".button")){
            if(n instanceof Button b&&text.equals(b.getText()))return b;
        }
        throw new AssertionError("No Button labeled "+text);
    }
    @SuppressWarnings("rawtypes")
    private static ListView list(Stage stage){
        for(Node n:stage.getScene().getRoot().lookupAll(".list-view"))if(n instanceof ListView lv)return lv;
        throw new AssertionError("No ListView in generator view");
    }
    private static List<Generator.Output> outputs(Stage stage){
        var out=new ArrayList<Generator.Output>();
        for(Object item:list(stage).getItems())if(item!=null)out.add((Generator.Output)item);
        return out;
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
