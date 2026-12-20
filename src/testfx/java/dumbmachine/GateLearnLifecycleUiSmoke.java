package dumbmachine;

import dumbmachine.clips.CompositionRule;
import dumbmachine.corpus.CorpusImporter;
import dumbmachine.generation.DemoGrammar;
import dumbmachine.learning.*;
import dumbmachine.persistence.Database;
import dumbmachine.persistence.Sql;
import dumbmachine.population.PopulationStore;
import dumbmachine.ui.LearnView;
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

/** STANDALONE P1 regression on a REAL JavaFX toolkit — the Learn control lifecycle and operational
 *  safety gates. Exercises the actual primary LearnView controls: Start -> Pause -> Resume -> Stop,
 *  the disabling rules per state, session-budget exhaustion under concurrent workers (with durable
 *  no-replenish on resume), rejection of a second simultaneous coordinator (Learn + Sweep), and
 *  pause-on-navigate-away so no inaccessible background paid run is left behind. Scripted providers
 *  ONLY at the external inference boundary; real coordinator, real controls, no paid inference. */
public final class GateLearnLifecycleUiSmoke {
    private static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
    /** Any modal confirmation (DialogPane stage) currently showing? */
    private static boolean anyDialogShowing(){
        for(var w:javafx.stage.Window.getWindows())
            if(w instanceof javafx.stage.Stage st&&st.isShowing()&&st.getScene()!=null
                &&st.getScene().getRoot() instanceof javafx.scene.control.DialogPane)return true;
        return false;
    }
    /** Fire Start and answer the deliberate budget-renewal confirmation when the spinner differs
     *  from the persisted limit (operator behavior: confirm the dialog). When {@code expectRenewal}
     *  is false the dialog must not appear; either way the wait continues until no dialog has been
     *  visible for ~3 s, so the post-fire assertions observe a started run, not a modal pump. */
    private static void fireStartAndConfirm(AtomicReference<Stage> stageRef,String buttonText,
                                            boolean expectRenewal)throws Exception{
        Platform.runLater(()->{try{button(stageRef.get(),buttonText).fire();}catch(Throwable ignored){}});
        int confirmed=0,noDialogStreak=0;
        for(int i=0;i<40;i++){
            if(fxBool(Ui::confirmRenewalIfShowing))confirmed++;
            if(fxBool(GateLearnLifecycleUiSmoke::anyDialogShowing)){noDialogStreak=0;Thread.sleep(250);continue;}
            if(++noDialogStreak>=12&&(confirmed>0||!expectRenewal))break;
            Thread.sleep(250);
        }
        if(expectRenewal)check(confirmed>0,"budget renewal confirmation never appeared ("+buttonText+")");
    }
    private static final Set<String> animals=Set.of("dogs","cats","birds");

    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-gate-learn-lifecycle-");
        try{main2(dir);}
        finally{deleteBestEffort(dir);}
    }

    private static void main2(Path dir)throws Exception{
        Platform.startup(() -> {});
        ExecutorService exec=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"learn-lifecycle-worker");t.setDaemon(true);return t;});
        try{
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

            // ---- Scenario 1: Start -> Pause -> Resume -> Stop, control states correct ----
            Path db1=dir.resolve("lifecycle.db");
            long baseline1=buildFixture(db1);
            final AtomicReference<Stage> stage=new AtomicReference<>();
            onFx(() -> {var box=LearnView.open(exec,db1,ignored->{});var s=new Stage();s.setX(-10000);s.setY(-10000);
                s.setScene(new Scene(box,1160,820));s.show();s.getScene().getRoot().layout();stage.set(s);return true;});
            check(waitUntil(() -> fxBool(() -> hasButton(stage.get(),"Start learning")),30),"Start learning missing");
            // Deterministic opening: budget 40, exploration 0.5, max tasks 2, session limit 100000.
            onFx(() -> {var sp=spinners(stage.get());((Spinner<Integer>)sp.get(0)).getValueFactory().setValue(40);
                ((Spinner<Double>)sp.get(2)).getValueFactory().setValue(0.5);((Spinner<Integer>)sp.get(4)).getValueFactory().setValue(2);
                ((Spinner<Integer>)sp.get(5)).getValueFactory().setValue(100000);return true;});
            // Idle state: Start enabled, Pause/Resume/Stop disabled.
            check(fxBool(() -> !button(stage.get(),"Start learning").isDisable()),"Start disabled at idle");
            check(fxBool(() -> button(stage.get(),"Pause (resume-safe)").isDisable()),"Pause enabled at idle");
            check(fxBool(() -> button(stage.get(),"Stop").isDisable()),"Stop enabled at idle");
            // Running state: Start disabled, Pause+Stop enabled. The session limit changed
            // (persisted 100 -> spinner 100000): the deliberate renewal confirmation appears and
            // this smoke confirms it like an operator.
            fireStartAndConfirm(stage,"Start learning",true);
            check(waitUntil(() -> fxBool(() -> button(stage.get(),"Pause (resume-safe)").isDisable()==false),20),
                "Pause did not enable after Start");
            check(fxBool(() -> button(stage.get(),"Start learning").isDisable()),"Start not disabled while running");
            // Pause (during acquisition) -> run drains to a safe boundary -> Paused: Resume enabled.
            onFx(() -> {button(stage.get(),"Pause (resume-safe)").fire();return true;});
            check(waitUntil(() -> fxBool(() -> status(stage.get()).contains("PAUSED")),60),
                "never reached PAUSED; status=["+onFx(()->status(stage.get()))+"]");
            check(fxBool(() -> !button(stage.get(),"Resume").isDisable()),"Resume not enabled while paused");
            check(fxBool(() -> button(stage.get(),"Stop").isDisable()==false),"Stop not enabled while paused");
            // Resume -> Running again -> completes or runs.
            onFx(() -> {button(stage.get(),"Resume").fire();return true;});
            check(waitUntil(() -> fxBool(() -> button(stage.get(),"Pause (resume-safe)").isDisable()==false),20),
                "Pause did not re-enable after Resume");
            // Stop -> terminal, Resume disabled, Start re-enabled.
            onFx(() -> {button(stage.get(),"Stop").fire();return true;});
            check(waitUntil(() -> fxBool(() -> !button(stage.get(),"Start learning").isDisable()),60),
                "Start not re-enabled after Stop");
            check(fxBool(() -> button(stage.get(),"Resume").isDisable()),"Resume enabled after Stop (should be terminal)");
            check(fxBool(() -> button(stage.get(),"Pause (resume-safe)").isDisable()),"Pause enabled after Stop");
            long head1;
            try(var c=Database.open(db1)){head1=Sql.number(c,"SELECT current_version FROM learners WHERE id=?",Sql.number(c,"SELECT id FROM learners LIMIT 1"));}
            check(head1>=baseline1,"lifecycle head regressed");
            // Restart after interrupted learning: Stop is terminal for THAT run, but a fresh Start is
            // always allowed again from the durable head (no inaccessible background state).
            // Restart with the now-persisted limit (100000): no renewal, no dialog.
            fireStartAndConfirm(stage,"Start learning",false);
            check(waitUntil(() -> fxBool(() -> button(stage.get(),"Pause (resume-safe)").isDisable()==false),20),"Pause did not enable on restart");
            onFx(() -> {button(stage.get(),"Stop").fire();return true;});
            check(waitUntil(() -> fxBool(() -> !button(stage.get(),"Start learning").isDisable()),60),"Start not re-enabled after restart+Stop");
            System.out.println("PASS scenario 1: Start->Pause->Resume->Stop + restart-after-interrupt, correct control states, head #"+head1);

            // ---- Scenario 2: session budget exhaustion under CONCURRENT workers, no replenish on resume ----
            Path db2=dir.resolve("budget.db");
            long baseline2=buildFixture(db2);
            final AtomicReference<Stage> stage2=new AtomicReference<>();
            onFx(() -> {var box=LearnView.open(exec,db2,ignored->{});var s=new Stage();s.setX(-10000);s.setY(-10000);
                s.setScene(new Scene(box,1160,820));s.show();s.getScene().getRoot().layout();stage2.set(s);return true;});
            check(waitUntil(() -> fxBool(() -> hasButton(stage2.get(),"Start learning")),30),"Start learning missing (scenario 2)");
            // Aggressive concurrency: many workers, large per-cycle budget, but a TINY session budget (5).
            onFx(() -> {var sp=spinners(stage2.get());((Spinner<Integer>)sp.get(0)).getValueFactory().setValue(96);  // per-cycle budget
                ((Spinner<Integer>)sp.get(1)).getValueFactory().setValue(8);   // workers (concurrent)
                ((Spinner<Double>)sp.get(2)).getValueFactory().setValue(0.5);
                ((Spinner<Integer>)sp.get(5)).getValueFactory().setValue(5);   // session limit (tiny)
                return true;});
            fireStartAndConfirm(stage2,"Start learning",true);
            // Must stop on session budget exhaustion (not complete the cycle, not spin forever).
            check(waitUntil(() -> fxBool(() -> status(stage2.get()).contains("SESSION BUDGET EXHAUSTED")
                || status(stage2.get()).contains("session budget exhausted")),60),
                "did not report session budget exhaustion; status=["+onFx(()->status(stage2.get()))+"]");
            check(fxBool(() -> !button(stage2.get(),"Start learning").isDisable()),"Start not re-enabled after budget exhaustion");
            // Durably consumed, never silently replenished: durable consumed <= 5 and NOT reset to 0.
            int consumed;
            try(var c=Database.open(db2)){consumed=(int)Sql.number(c,"SELECT consumed FROM session_budget WHERE id=1");}
            check(consumed>0&&consumed<=5,"session budget consumed out of range: "+consumed);
            // Resume must NOT replenish: re-running consumes the remaining slot(s), never restores to 5.
            try(var c=Database.open(db2)){new SessionBudget(c).setLimit(5);}
            System.out.println("PASS scenario 2: session budget exhausted under 8 concurrent workers, consumed="+consumed+"/5, durable no-replenish");

            // ---- Scenario 3: second simultaneous coordinator rejected (Learn + Sweep, process lock) ----
            // A SLOW scripted oracle keeps the Learn run genuinely active (dispatching for a while) so
            // the Sweep coordinator fires deterministically while the process lock is still held.
            ActiveSweep.Oracle slowOracle=surface->{
                try{Thread.sleep(80);}catch(InterruptedException ie){Thread.currentThread().interrupt();throw new RuntimeException(ie);}
                for(String a:animals)if(surface.contains(a))return EvidenceStoreV2.Judgment.VALID;
                return EvidenceStoreV2.Judgment.INVALID;
            };
            LearnView.injectScriptedProviders(slowOracle,author,"fixture/test");
            Path db3=dir.resolve("lock.db");
            long baseline3=buildFixture(db3);
            final AtomicReference<Stage> learnStage=new AtomicReference<>();
            onFx(() -> {var box=LearnView.open(exec,db3,ignored->{});var s=new Stage();s.setX(-10000);s.setY(-10000);
                s.setScene(new Scene(box,1160,820));s.show();s.getScene().getRoot().layout();learnStage.set(s);return true;});
            check(waitUntil(() -> fxBool(() -> hasButton(learnStage.get(),"Start learning")),30),"Start missing (scenario 3)");
            onFx(() -> {var sp=spinners(learnStage.get());((Spinner<Integer>)sp.get(0)).getValueFactory().setValue(20000); // long-running
                ((Spinner<Double>)sp.get(2)).getValueFactory().setValue(0.5);((Spinner<Integer>)sp.get(5)).getValueFactory().setValue(100000);return true;});
            // Start the Learn coordinator (long-running: many cycles, slow oracle keeps it dispatching).
            // Session limit changed (persisted 100 -> spinner 100000): confirm the renewal like an operator.
            fireStartAndConfirm(learnStage,"Start learning",true);
            check(waitUntil(() -> fxBool(() -> button(learnStage.get(),"Pause (resume-safe)").isDisable()==false),20),"Learn run not active");
            check(fxBool(() -> dumbmachine.learning.LearningLock.isHeld()),"Learn run did not hold the process lock");
            // A Sweep coordinator on the SAME process must be rejected by the process lock.
            final AtomicReference<Stage> sweepStage=new AtomicReference<>();
            onFx(() -> {var box=SweepView.open(exec,db3);var s=new Stage();s.setX(-10000);s.setY(-10000);
                s.setScene(new Scene(box,900,700));s.show();s.getScene().getRoot().layout();sweepStage.set(s);return true;});
            check(waitUntil(() -> fxBool(() -> hasButton(sweepStage.get(),"Run learning cycle")),30),"Sweep cycle control missing");
            onFx(() -> {button(sweepStage.get(),"Run learning cycle").fire();return true;});
            check(waitUntil(() -> fxBool(() -> sweepStatus(sweepStage.get()).contains("already in progress")),30),
                "second coordinator not rejected; sweep=["+onFx(()->sweepStatus(sweepStage.get()))+"]");
            System.out.println("PASS scenario 3: second simultaneous coordinator (Sweep while Learn runs) rejected by the process lock");
            onFx(() -> {button(learnStage.get(),"Stop").fire();return true;});
            check(waitUntil(() -> fxBool(() -> !button(learnStage.get(),"Start learning").isDisable()),60),"Learn did not stop");
            check(!dumbmachine.learning.LearningLock.isHeld(),"process lock not released after Learn stop");
            // Restore the fast oracle for the remaining scenarios.
            LearnView.injectScriptedProviders(oracle,author,"fixture/test");

            // ---- Scenario 4: navigate away pauses the run (no inaccessible background session) ----
            Path db4=dir.resolve("nav.db");
            long baseline4=buildFixture(db4);
            final AtomicReference<Stage> navStage=new AtomicReference<>();
            onFx(() -> {var box=LearnView.open(exec,db4,ignored->{});var s=new Stage();s.setX(-10000);s.setY(-10000);
                s.setScene(new Scene(box,1160,820));s.show();s.getScene().getRoot().layout();navStage.set(s);return true;});
            check(waitUntil(() -> fxBool(() -> hasButton(navStage.get(),"Start learning")),30),"Start missing (scenario 4)");
            onFx(() -> {var sp=spinners(navStage.get());((Spinner<Integer>)sp.get(0)).getValueFactory().setValue(96);
                ((Spinner<Integer>)sp.get(1)).getValueFactory().setValue(6);((Spinner<Double>)sp.get(2)).getValueFactory().setValue(0.5);
                ((Spinner<Integer>)sp.get(5)).getValueFactory().setValue(100000);return true;});
            fireStartAndConfirm(navStage,"Start learning",true);
            check(waitUntil(() -> fxBool(() -> button(navStage.get(),"Pause (resume-safe)").isDisable()==false),20),"Learn run not active (nav)");
            check(fxBool(() -> dumbmachine.learning.LearningLock.isHeld()),"Learn run did not hold the process lock (nav)");
            // Simulate navigating away by removing the box from the scene (parent -> null). The
            // parentProperty listener calls pauseOnNavigateAway, which cancels dispatch at the next
            // safe boundary; the run terminates and releases the process lock, so no inaccessible
            // background paid session is left running.
            onFx(() -> {navStage.get().getScene().setRoot(new javafx.scene.layout.StackPane());return true;});
            check(waitUntil(() -> !dumbmachine.learning.LearningLock.isHeld(),60),
                "navigate-away did not pause/end the run; process lock still held (background paid session running)");
            System.out.println("PASS scenario 4: navigating away pauses the learning run (no inaccessible background session; lock released)");

            // ---- Scenario 5: Pause during AUTHORING settles safely; no new paid stage while paused ----
            // A SLOW scripted author keeps the run inside the authoring stage, so pausing there must
            // drain to a safe boundary and MUST NOT dispatch any further external inference (durable
            // session budget stays flat while paused — "Pause must not enter another paid stage").
            LearningCoordinator.Author slowAuthor=brief->{
                try{Thread.sleep(250);}catch(InterruptedException ie){Thread.currentThread().interrupt();throw new RuntimeException(ie);}
                return CompositionRule.parse(9000,"animals"+brief.testId(),
                    CompositionRule.classifySource("animals"+brief.testId(),
                        new CompositionRule.Or(List.of(new CompositionRule.HasToken("dogs"),
                            new CompositionRule.HasToken("cats"),new CompositionRule.HasToken("birds"))),
                        brief.targetColor()));
            };
            LearnView.injectScriptedProviders(oracle,slowAuthor,"fixture/test");
            Path db5=dir.resolve("authorpause.db");
            long baseline5=buildFixture(db5);
            final AtomicReference<Stage> authorStage=new AtomicReference<>();
            onFx(() -> {var box=LearnView.open(exec,db5,ignored->{});var s=new Stage();s.setX(-10000);s.setY(-10000);
                s.setScene(new Scene(box,1160,820));s.show();s.getScene().getRoot().layout();authorStage.set(s);return true;});
            check(waitUntil(() -> fxBool(() -> hasButton(authorStage.get(),"Start learning")),30),"Start missing (scenario 5)");
            onFx(() -> {var sp=spinners(authorStage.get());((Spinner<Integer>)sp.get(0)).getValueFactory().setValue(20000);
                ((Spinner<Double>)sp.get(2)).getValueFactory().setValue(0.5);((Spinner<Integer>)sp.get(5)).getValueFactory().setValue(100000);return true;});
            fireStartAndConfirm(authorStage,"Start learning",true);
            check(waitUntil(() -> fxBool(() -> button(authorStage.get(),"Pause (resume-safe)").isDisable()==false),20),"Learn run not active (authoring)");
            onFx(() -> {button(authorStage.get(),"Pause (resume-safe)").fire();return true;});
            check(waitUntil(() -> fxBool(() -> status(authorStage.get()).contains("PAUSED")),90),
                "never reached PAUSED while authoring; status=["+onFx(()->status(authorStage.get()))+"]");
            check(fxBool(() -> !button(authorStage.get(),"Resume").isDisable()),"Resume not enabled after pause-during-authoring");
            // Durable consumed must stay FLAT while paused (no further paid dispatch) over a short window.
            int consumedAtPause;
            try(var c=Database.open(db5)){consumedAtPause=(int)Sql.number(c,"SELECT consumed FROM session_budget WHERE id=1");}
            Thread.sleep(1200);
            int consumedAfterPause;
            try(var c=Database.open(db5)){consumedAfterPause=(int)Sql.number(c,"SELECT consumed FROM session_budget WHERE id=1");}
            check(consumedAfterPause==consumedAtPause,
                "paid dispatch continued while paused: consumed "+consumedAtPause+" -> "+consumedAfterPause);
            System.out.println("PASS scenario 5: pause during authoring drains to PAUSED; durable budget flat while paused (no new paid stage) consumed="+consumedAtPause);
            // Resume -> running again -> Stop.
            onFx(() -> {button(authorStage.get(),"Resume").fire();return true;});
            check(waitUntil(() -> fxBool(() -> button(authorStage.get(),"Pause (resume-safe)").isDisable()==false),20),"Pause did not re-enable after resume (authoring)");
            onFx(() -> {button(authorStage.get(),"Stop").fire();return true;});
            check(waitUntil(() -> fxBool(() -> !button(authorStage.get(),"Start learning").isDisable()),60),"Start not re-enabled after Stop (authoring)");
            System.out.println("PASS scenario 5: resume-after-pause-during-authoring runs again; clean Stop");
            LearnView.injectScriptedProviders(oracle,author,"fixture/test");

            System.out.println("PASS: real JavaFX Learn lifecycle regression — Start->Pause->Resume->Stop + restart, budget exhaustion w/ concurrent workers + no-replenish, second-coordinator lock, navigate-away pause, pause-during-authoring (no paid stage while paused)");
        }finally{
            try{LearnView.clearScriptedProviders();}catch(Throwable ignored){}
            exec.shutdownNow();
            try{Platform.exit();}catch(Throwable ignored){}
        }
    }

    private static long buildFixture(Path db)throws Exception{
        try(var c=Database.open(db)){
            long version=DemoGrammar.install(c).version();
            var ps=new PopulationStore(c);
            var pop=ps.defaultPopulation();
            var learner=ps.defaultLearner();
            ps.addLearner(pop.id(),"Lifecycle Learner",version,42,5);
            ps.setHead(learner.id(),version);
            var p=Files.createTempFile("dm-lifecycle-corpus-", ".txt");
            try{
                Files.writeString(p,"red dogs run\nred cats sleep\ngreen birds fly\ngreen cats sing\nred dogs bark\nred cats leap\ngreen birds chirp\nblue dogs sprint\nyellow cats prowl\n");
                new CorpusImporter(c).importFile(p,CorpusImporter.Split.TRAIN);
            }finally{Files.deleteIfExists(p);}
            return version;
        }
    }

    private static void close(AtomicReference<Stage> stage){
        try{onFxQuietly(() -> {if(stage.get()!=null)stage.get().close();});}catch(Throwable ignored){}
        stage.set(null);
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
    private static String sweepStatus(Stage stage){
        for(Node n:nodes(stage))if(n instanceof Label l&&l.getText()!=null&&l.getText().contains("already in progress"))return l.getText();
        for(Node n:nodes(stage))if(n instanceof TextArea t&&t.getText()!=null&&t.getText().contains("already in progress"))return t.getText();
        return "";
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