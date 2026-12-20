package dumbmachine;

import dumbmachine.clips.CompositionRule;
import dumbmachine.corpus.CorpusImporter;
import dumbmachine.generation.DemoGrammar;
import dumbmachine.learning.ActiveSweep;
import dumbmachine.learning.CoordinatorRuntime;
import dumbmachine.learning.EvidenceStoreV2;
import dumbmachine.learning.LearningCoordinator;
import dumbmachine.persistence.Database;
import dumbmachine.population.PopulationStore;
import dumbmachine.ui.GenerateView;
import dumbmachine.ui.LearnView;

import javafx.application.Platform;
import javafx.embed.swing.JFXPanel;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.Label;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

import javax.imageio.ImageIO;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Callable;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

/** REAL_CORPUS_ACCEPTANCE P4 verification: the real JavaFX Learn and Generate screens rendered at
 *  the owner-relevant window sizes (1024x768, 1366x768, 1920x1080). Asserts, on the live scene
 *  graph, that the page fills the viewport width (fit-to-width shell, no horizontal squeeze) and
 *  that the lifecycle Start control stays sticky (visible) even with the page scrolled to the
 *  bottom. Screenshots are written to out/ui-shots/ as render evidence. */
public final class GateResponsiveUiSmoke {
    private static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
    private static final int[] WIDTHS={1024,1366,1920};
    private static final int[] HEIGHTS={768,768,1080};

    public static void main(String[] args)throws Exception{
        var dir=Files.createTempDirectory("dm-gate-responsive-");
        Path db=dir.resolve("responsive.db");
        try{
            buildFixture(db);
            // AWT/JFX interop for ImageIO snapshots on the FX thread (JFXPanel starts the toolkit).
            new JFXPanel();
            Path shots=Path.of("out","ui-shots");
            Files.createDirectories(shots);
            ActiveSweep.Oracle oracle=surface->EvidenceStoreV2.Judgment.INVALID;
            LearningCoordinator.Author author=brief->null;
            LearnView.injectScriptedProviders(oracle,author,"fixture/test");
            for(int i=0;i<WIDTHS.length;i++){
                int w=WIDTHS[i],h=HEIGHTS[i];
                // ---- Learn page: shell geometry + sticky lifecycle bar at this size ----
                AtomicReference<Scene> scene=new AtomicReference<>();
                onFx(()->{
                    var root=LearnView.open(Runnable::run,db,ignored->{});
                    var s=new Scene(root,w,h);
                    scene.set(s);
                    var st=new Stage();st.setX(-10000);st.setY(-10000);st.setScene(s);st.show();
                    s.getRoot().layout();
                    return true;
                });
                onFx(()->{
                    var scroll=findShell(scene.get().getRoot());
                    check(scroll!=null,"Learn page shell (ScrollPane) missing at "+w+"x"+h);
                    check(scroll.isFitToWidth(),"Learn shell not fit-to-width at "+w+"x"+h);
                    double viewport=scroll.getViewportBounds().getWidth();
                    double content=scroll.getContent().getBoundsInParent().getWidth();
                    check(content<=viewport+0.5,"Learn page wider than viewport at "+w+"x"+h
                        +": content "+content+" > viewport "+viewport+" (horizontal squeeze)");
                    // Sticky proof: scroll the page body to the BOTTOM; the lifecycle bar lives
                    // outside the scrolled region, so Start stays on screen unchanged.
                    scroll.setVvalue(1.0);
                    return true;
                });
                Thread.sleep(250); // layout pulse after vvalue change
                check(onFx(()->{
                    var scroll=findShell(scene.get().getRoot());
                    check(scroll.getVvalue()>0.9,"Learn page did not scroll to bottom at "+w+"x"+h
                        +" (vvalue "+scroll.getVvalue()+") — nothing to scroll or shell broken");
                    Button start=button(scene.get().getRoot(),"Start learning");
                    double maxY=start.localToScene(start.getBoundsInLocal()).getMaxY();
                    return maxY>0 && maxY<=scene.get().getHeight();
                }),"Start learning control not visible (sticky) with page scrolled at "+w+"x"+h);
                onFx(()->{snap(scene.get(),shots.resolve("learn-"+w+"x"+h+".png"));return true;});
                // ---- Generate page renders inside the same shell discipline ----
                AtomicReference<Scene> gscene=new AtomicReference<>();
                onFx(()->{
                    var root=GenerateView.open(Runnable::run,db);
                    var s=new Scene(root,w,h);
                    gscene.set(s);
                    var st=new Stage();st.setX(-10000);st.setY(-10000);st.setScene(s);st.show();
                    s.getRoot().layout();
                    return true;
                });
                onFx(()->{
                    var scroll=findShell(gscene.get().getRoot());
                    if(scroll==null)return true; // Generate may host its own composition; shell optional there
                    double viewport=scroll.getViewportBounds().getWidth();
                    double content=scroll.getContent().getBoundsInParent().getWidth();
                    check(content<=viewport+0.5,"Generate page wider than viewport at "+w+"x"+h);
                    return true;
                });
                onFx(()->{snap(gscene.get(),shots.resolve("generate-"+w+"x"+h+".png"));return true;});
                System.out.println("PASS responsive "+w+"x"+h+": fit-to-width shell, sticky lifecycle bar, screenshots written");
            }
            LearnView.clearScriptedProviders();
            System.out.println("PASS: real JavaFX responsive layouts at 1024x768 / 1366x768 / 1920x1080 — no horizontal squeeze, sticky lifecycle controls, screenshots in out/ui-shots/");
        }finally{
            try{LearnView.clearScriptedProviders();}catch(Throwable ignored){}
            try{Platform.exit();}catch(Throwable ignored){}
            deleteBestEffort(dir);
        }
    }

    private static void buildFixture(Path db)throws Exception{
        try(var c=Database.open(db)){
            long version=DemoGrammar.install(c).version();
            var ps=new PopulationStore(c);
            ps.setHead(ps.defaultLearner().id(),version);
            var p=Files.createTempFile("dm-responsive-corpus-",".txt");
            try{
                Files.writeString(p,"red dogs run\nred cats sleep\ngreen birds fly\ngreen cats sing\n");
                new CorpusImporter(c).importFile(p,CorpusImporter.Split.TRAIN);
            }finally{Files.deleteIfExists(p);}
        }
    }

    /** The fit-to-width ScrollPane of a page shell (LearnView nests it in a BorderPane center). */
    private static ScrollPane findShell(Parent root){
        if(root instanceof ScrollPane sp)return sp;
        for(Node n:root.getChildrenUnmodifiable()){
            var found=findShell(n);
            if(found!=null)return found;
        }
        return null;
    }
    private static ScrollPane findShell(Node n){
        if(n instanceof Parent p)return findShell(p);
        return null;
    }
    private static Button button(Parent root,String text){
        if(root instanceof Button b&&text.equals(b.getText()))return b;
        for(Node n:root.getChildrenUnmodifiable()){
            if(n instanceof Parent p){var found=button(p,text);if(found!=null)return found;}
        }
        throw new AssertionError("No Button labeled "+text);
    }
    private static void snap(Scene scene,Path out){
        try{
            var img=scene.snapshot(new WritableImage((int)scene.getWidth(),(int)scene.getHeight()));
            ImageIO.write(javafx.embed.swing.SwingFXUtils.fromFXImage(img,null),"png",out.toFile());
        }catch(Exception e){throw new RuntimeException(e);}
    }
    private static <T> T onFx(Callable<T> work)throws Exception{
        AtomicReference<T> out=new AtomicReference<>();AtomicReference<Throwable> fail=new AtomicReference<>();
        java.util.concurrent.CountDownLatch latch=new java.util.concurrent.CountDownLatch(1);
        Platform.runLater(()->{try{out.set(work.call());}catch(Throwable t){fail.set(t);}finally{latch.countDown();}});
        check(latch.await(20,java.util.concurrent.TimeUnit.SECONDS),"JavaFX event thread did not respond");
        if(fail.get()!=null)throw new RuntimeException("FX work failed",fail.get());
        return out.get();
    }
    private static void deleteBestEffort(Path dir){
        try{try(var paths=Files.walk(dir)){for(var path:paths.sorted(java.util.Comparator.reverseOrder()).toList())Files.deleteIfExists(path);}}catch(Exception ignored){}
    }
}
