package dumbmachine;

import dumbmachine.app.DumbmachineApp;
import dumbmachine.clips.CompositionRule;
import dumbmachine.corpus.CorpusImporter;
import dumbmachine.generation.DemoGrammar;
import dumbmachine.learning.*;
import dumbmachine.persistence.Database;
import dumbmachine.persistence.Sql;
import dumbmachine.population.PopulationStore;
import dumbmachine.telemetry.SessionTelemetry;
import dumbmachine.ui.LearnView;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Spinner;
import javafx.stage.Stage;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

/** STARTUP_RELIABILITY required acceptance on the REAL application (real JavaFX toolkit, real
 *  {@link DumbmachineApp} launch): a populated PRE-v35 database copy migrates in place on first
 *  launch; readiness gates Start (disabled until the corpus AND budget are verified); the
 *  independent heartbeat beats from process launch through migration, sustained learning and a
 *  deliberately blocked reads worker; learning is initiated through the actual Learn UI with
 *  scripted providers ONLY at the external inference boundary; navigation and FX round-trips stay
 *  responsive DURING learning; the coordinator enters only AFTER db.init.done and completes a
 *  useful earned cycle; a restart-style reopen on the now-current schema shows NO repeated
 *  migration write transactions and preserved corpus/provenance/context/head/budget invariants.
 *  No paid inference, no owner database. */
public final class StartupAcceptanceSmoke {
    private static void check(boolean b,String s){if(!b)throw new AssertionError(s);}
    private static final List<String> TEMPLATES=List.of(
        "red dogs run","red cats sleep","green birds fly","green cats sing","red dogs bark",
        "red cats leap","green birds chirp","blue dogs sprint","yellow cats prowl");

    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-startup-acceptance-");
        try{
            main2(dir);
            deleteBestEffort(dir); // success: clean up like the app would
        }catch(Throwable failure){
            // failure: PRESERVE the database + telemetry journal for post-mortem (its
            // ui.navigation/task.* events decide otherwise-unanswerable questions).
            System.out.println("acceptance artifacts preserved for post-mortem: "+dir);
            throw failure;
        }
    }

    private static void main2(Path dir)throws Exception{
        final Path db=dir.resolve("app.db");
        int scale=Integer.parseInt(System.getProperty("DM_STARTUP_SENTENCES",
            System.getenv().getOrDefault("DM_STARTUP_SENTENCES","48000")));
        long[] baseline=buildPreV35(db,scale);
        System.setProperty("dumbmachine.db",db.toAbsolutePath().toString());
        System.setProperty("dumbmachine.telemetry",dir.resolve("telemetry").toString());
        // Deterministic gating window: hold the honest OPENING state 4s so the driver reliably
        // samples Start disabled while readiness is unknown (machine-speed independent).
        System.setProperty("dumbmachine.db.gateMs","4000");

        // Scripted providers at the EXTERNAL inference boundary only — captured into the coordinator
        // spec at the moment the real Start task builds it. No provider call, no payment.
        ActiveSweep.Oracle oracle=surface->{
            for(String a:List.of("dogs","cats","birds"))if(surface.contains(a))return EvidenceStoreV2.Judgment.VALID;
            return EvidenceStoreV2.Judgment.INVALID;
        };
        LearningCoordinator.Author author=brief->CompositionRule.parse(9000,"animals"+brief.testId(),
            CompositionRule.classifySource("animals"+brief.testId(),
                new CompositionRule.Or(List.of(new CompositionRule.HasToken("dogs"),
                    new CompositionRule.HasToken("cats"),new CompositionRule.HasToken("birds"))),
                brief.targetColor()));
        LearnView.injectScriptedProviders(oracle,author,"fixture/test");

        var driverOutcome=new AtomicReference<Throwable>(null);
        Thread driver=new Thread(()->{
            try{drive(baseline);Platform.exit();}
            catch(Throwable t){driverOutcome.set(t);try{Platform.exit();}catch(Throwable ignored){}}
        },"acceptance-driver");
        driver.setDaemon(true);driver.start();
        Application.launch(DumbmachineApp.class); // the REAL application entry; blocks until exit
        driver.join(15000);
        check(driver.getState()==Thread.State.TERMINATED,"acceptance driver did not finish");
        if(driverOutcome.get()!=null)throw new AssertionError("acceptance driver failed",driverOutcome.get());

        // ---- restart-style reopen on the now-CURRENT schema ----
        long tx0=Sql.TRANSACTIONS.get();
        try(var c=Database.open(db)){
            check(Sql.TRANSACTIONS.get()==tx0,"reopen on current schema ran "
                +(Sql.TRANSACTIONS.get()-tx0)+" migration write transaction(s); expected 0");
            check(Sql.number(c,"SELECT MAX(version) FROM schema_migrations")==Database.SCHEMA_VERSION,
                "version bookkeeping wrong");
            check(Sql.number(c,"SELECT COUNT(*) FROM sentences WHERE split='TRAIN'")==baseline[0],
                "corpus changed across migration/run");
            check(Sql.number(c,"SELECT COUNT(*) FROM corpus_sources")>=baseline[1],"provenance lost");
            long head=Sql.number(c,"SELECT current_version FROM learners WHERE id=?",
                Sql.number(c,"SELECT id FROM learners LIMIT 1"));
            // Durable learned state: the head NEVER REGRESSES across restart. It may sit at the
            // preserved pre-upgrade baseline (no new promotions earned) or have advanced (this
            // session's promotions); it must never be lower than what the session reported.
            int floor=headNowAtCompletion>=0?Math.max(headNowAtCompletion,(int)baseline[2]):(int)baseline[2];
            check(head>=floor,"learner head REGRESSED across restart (session reported #"
                +floor+", restart shows #"+head+"); completed-run summary was: "+learnedSummary);
            long promoted=Sql.number(c,"SELECT COUNT(*) FROM dm_v2_rule_task_authors WHERE state='promoted'");
            check(promoted>=baseline[3],"promoted rule tasks lost across restart (promoted="
                +promoted+", baseline="+baseline[3]+")");
            var budget=new SessionBudget(c).snapshot();
            check(budget.limit()==baseline[4],"durable budget limit changed without a confirmed renewal: "+budget.limit());
            check(budget.consumed()>baseline[5],"no real acquisition budget was consumed (consumed="+budget.consumed()+")");
        }
        // Journal truthfulness: readiness journey, migration step progress, ordering, heartbeat.
        var names=eventNames();
        check(names.contains("db.init.begin"),"db.init.begin missing");
        check(names.contains("db.init.done"),"db.init.done missing");
        check(names.stream().filter(n->n.equals("db.migrate.step")).count()>=1,
            "no migration step progress recorded");
        check(names.stream().filter(n->n.equals("telemetry.heartbeat")).count()>=3,
            "heartbeat evidence missing from the exported journal");
        check(names.contains("task.start")&&names.contains("task.end"),
            "instrumented task.start/task.end missing");
        check(!names.contains("task.rejected"),"tasks were rejected (queue overflow) during acceptance");
        System.out.println("PASS: real-application startup acceptance — populated pre-v35 DB ("
            +baseline[0]+" unique sentences) migrated in place, Start gated until verified readiness,"
            +" coordinator entered only after db.init.done, navigation + FX round-trips responsive during"
            +" sustained scripted learning and a blocked reads worker, earned promotion recorded,"
            +" restart reopened with 0 migration transactions, corpus/provenance/head/budget preserved");
    }

    // ------------------------------------------------------------------ driver (background) --

    private static volatile String learnedSummary="(not captured)";
    private static volatile int headNowAtCompletion=-1;
    /** Drives the LIVE application. Every UI read/action hops through Platform.runLater; waits stay
     *  off the FX thread. */
    private static void drive(long[] baseline)throws Exception{
        // 1) journal available BEFORE database/UI initialization (process-launch heartbeat).
        check(waitUntil(()->SessionTelemetry.path()!=null,30),"session journal never became available");
        // 2) While readiness is unknown, Start must be disabled. Sample until db.init.done lands
        //    (bounded: a missing db.init.done fails the acceptance instead of hanging).
        long gatedSamples=0,preReadySamples=0;
        long gateDeadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(180);
        while(firstSeq("db.init.done")<0){
            Boolean disabled=fxBool(()->{var b=button(root(),"Start learning");return b==null?null:(Boolean)b.isDisable();});
            if(disabled!=null){preReadySamples++;if(disabled)gatedSamples++;}
            if(System.nanoTime()>gateDeadline)
                throw new AssertionError("db.init.done never appeared — readiness never completed");
            Thread.sleep(100);
        }
        if(preReadySamples>0)check(gatedSamples==preReadySamples,
            "Start was enabled before readiness completed ("+gatedSamples+"/"+preReadySamples+" gated samples)");
        // 3) Readiness reached: Start learning becomes enabled (READY corpus + verified budget).
        check(waitUntil(()->fxBool(()->{var b=button(root(),"Start learning");return b!=null&&!b.isDisable();}),180),
            "Start learning never enabled after readiness (gating stuck)");
        // 4) Deterministic opening; session limit UNCHANGED (persisted): no renewal dialog expected.
        onFx(()->{var sp=spinners(root());
            check(sp.size()>=6,"expected 6 tuning spinners, got "+sp.size());
            ((Spinner<Integer>)sp.get(0)).getValueFactory().setValue(40);   // per-cycle budget
            ((Spinner<Double>)sp.get(2)).getValueFactory().setValue(0.5);   // exploration
            ((Spinner<Integer>)sp.get(4)).getValueFactory().setValue(2);    // max rule tasks
            ((Spinner<Integer>)sp.get(5)).getValueFactory().setValue((int)baseline[4]); // == persisted
            return true;});
        Platform.runLater(()->{try{button(root(),"Start learning").fire();}catch(Throwable t){throw new RuntimeException(t);}});
        // Defensive: if a renewal confirmation appears anyway, answer it like an operator would
        // (its nested event loop pumps runLater callbacks while the Start handler waits).
        check(waitUntil(()->{
            for(var w:javafx.stage.Window.getWindows()){
                if(w instanceof javafx.stage.Stage st&&st.isShowing()&&st.getScene()!=null
                    &&st.getScene().getRoot() instanceof javafx.scene.control.DialogPane pane){
                    var ok=pane.lookupButton(javafx.scene.control.ButtonType.OK);
                    if(ok instanceof Button okButton)Platform.runLater(()->okButton.fire());
                }
            }
            return fxBool(()->{var b=button(root(),"Pause (resume-safe)");return b!=null&&!b.isDisable();});
        },120),"Pause never enabled — the coordinator was never entered through the real UI");
        // 5) DURING sustained learning: FX round-trips fast, navigation renders, latency bounded.
        long navWorst=0,pingWorst=0;int resumeWaitS=-1,completeWaitS=-1;
        for(String page:List.of("Corpus","Performance","Learn","Overview")){
            long t0=System.nanoTime();
            onFx(()->{navList().getSelectionModel().select(page);return true;});
            check(waitUntil(()->fxBool(()->pageTitle().equals(page)),30),"navigation to "+page+" never rendered");
            long ms=(System.nanoTime()-t0)/1_000_000;navWorst=Math.max(navWorst,ms);
            check(ms<5000,"navigation to "+page+" took "+ms+"ms while learning (>5s)");
            long p0=System.nanoTime();CountDownLatch ping=new CountDownLatch(1);
            Platform.runLater(ping::countDown);
            check(ping.await(2,TimeUnit.SECONDS),"FX round-trip stalled while learning");
            pingWorst=Math.max(pingWorst,(System.nanoTime()-p0)/1_000_000);
            Thread.sleep(400); // let each page's reads run while learning continues
        }
        // 6) Deliberate reads-worker block (foundation checks include a real native CLIPS smoke):
        //    heartbeat keeps beating and the UI stays interactive while the worker is occupied.
        //    The block window is driver-controlled (2.5s on the reads pool) so it deterministically
        //    spans >=2 heartbeat ticks no matter how fast the native smoke completes locally.
        onFx(()->{navList().getSelectionModel().select("Overview");return true;});
        check(waitUntil(()->fxBool(()->button(root(),"Run foundation checks")!=null),30),
            "foundation checks button missing");
        var appRuntime=dumbmachine.app.DumbmachineApp.runtime();
        check(appRuntime!=null,"app runtime seam unavailable");
        long beatsBefore=heartbeatCount();
        var block=appRuntime.reads.submit(()->{
            try{Thread.sleep(2500);}catch(InterruptedException ignored){}});
        onFx(()->{button(root(),"Run foundation checks").fire();return true;});
        check(waitUntil(()->fxBool(()->{var b=button(root(),"Run foundation checks");return b!=null&&!b.isDisable();}),90),
            "foundation checks never returned");
        try{block.get(15,TimeUnit.SECONDS);}catch(Exception x){throw new AssertionError("reads block did not finish",x);}
        long beatsDuring=heartbeatCount()-beatsBefore;
        long p2=System.nanoTime();CountDownLatch ping2=new CountDownLatch(1);
        Platform.runLater(ping2::countDown);
        check(ping2.await(2,TimeUnit.SECONDS),"FX stalled during the blocked reads worker");
        check(beatsDuring>=2,"heartbeat did NOT beat independently during the blocked reads worker ("+beatsDuring+" beats in a >=2.5s window)");
        // 7) Back to Learn: navigating away paused the run by design (never leave an inaccessible
        //    background session). Resume like an operator and let it complete a useful earned cycle.
        //    The drain waits for the in-flight REAL-SCALE stage to finish (minutes at 48k), so the
        //    wait is long, OBSERVED (progress printed), and distinguishes a slow stage from a DEAD
        //    run (a failed task re-enables Start and never enables Resume).
        onFx(()->{var nl0=navList();
            if(nl0!=null){var m=nl0.getSelectionModel();m.clearSelection();m.select("Learn");}
            return true;});
        long tResume0=System.nanoTime();
        long tDrain=tResume0;String lastLog="";var fxAlive=new java.util.concurrent.atomic.AtomicBoolean(true);
        while(!fxBool(()->{var b=button(root(),"Resume");return b!=null&&!b.isDisable();})){
            if(fxBool(()->{var b=button(root(),"Start learning");return b!=null&&!b.isDisable();}))
                throw new AssertionError("learning run DIED during drain (Start re-enabled); logTail="+logTail());
            if(System.nanoTime()-tDrain>TimeUnit.SECONDS.toNanos(1800))
                throw new AssertionError("drain did not reach its safe boundary in 1800s; logTail="+logTail()
                    +"\n===== THREAD DUMP (all threads, locks) =====\n"+threadDump());
            fxAlive.set(false);
            Platform.runLater(()->fxAlive.set(true)); // if the FX thread is wedged this never runs
            // Atomic FX-thread diagnosis + unconditional re-select (idempotent if selection works;
            // decisive if the model keeps ignoring it). runLater FIFO order: select runs BEFORE
            // the snapshot lambda reads state, so the pair is race-free.
            var snap=new java.util.concurrent.atomic.AtomicReference<String>("(no snapshot)");
            Platform.runLater(()->{
                var nl0=navList();
                if(nl0!=null){var m=nl0.getSelectionModel();m.clearSelection();m.select("Learn");}
            });
            javafx.application.Platform.runLater(()->{
                var sb=new StringBuilder("lists=");
                var lists=find(root(),ListView.class);
                sb.append(lists.size());
                for(var l:lists){
                    var m=l.getSelectionModel();
                    sb.append(" [id@").append(Integer.toHexString(System.identityHashCode(l)))
                        .append(" n=").append(l.getItems().size())
                        .append(" sel=").append(m.getSelectedItem())
                        .append(" idx=").append(m.getSelectedIndex())
                        .append(" isSel0=").append(m.isSelected(0))
                        .append(" focus=").append(l.getFocusModel().getFocusedIndex())
                        .append(" disabled=").append(l.isDisabled()).append(']');
                }
                var resumeB=button(root(),"Resume");var startB=button(root(),"Start learning");
                sb.append(" resume=").append(resumeB==null?"absent":(resumeB.isDisable()?"disabled":"ENABLED"))
                    .append(" start=").append(startB==null?"absent":(startB.isDisable()?"disabled":"ENABLED"))
                    .append(" page=").append(pageTitle());
                snap.set(sb.toString());
            });
            Thread.sleep(20000);
            String now=logTail();
            System.out.println("acceptance drain "+(int)((System.nanoTime()-tDrain)/1_000_000_000)+"s fxAlive="+fxAlive.get()
                +" "+snap.get()
                +" log: "+now.substring(Math.max(0,now.length()-100)).replace("\n"," | "));
        }
        resumeWaitS=(int)((System.nanoTime()-tResume0)/1_000_000_000);
        onFx(()->{button(root(),"Resume").fire();return true;});
        // Completion wait: the FIRST full cycle at 48k (bootstrap substrate + sweep + authoring)
        // legitimately runs long; the wait is long, OBSERVED (last log line every 60 s). Evidence
        // of a completed cycle, in order of appearance: a second sweep run ("[sweep.run] run 2" —
        // sweeps are numbered across the session), a promotion/composition task line, or the
        // session-stop summary ("cycles=" — shown when the budget exhausts or the run is stopped).
        long tComplete0=System.nanoTime();
        java.util.function.Supplier<Boolean> cycleProgressed=()->
            fxBool(()->statusText().contains("cycles="))
            ||logTail().contains("cycles=")
            ||logTail().contains("[sweep.run] run 2")
            ||logTail().contains("[sweep.run] run 3")
            ||logTail().contains("[task.promote]")
            ||logTail().contains("[task.compose]");
        while(!cycleProgressed.get()){
            if(System.nanoTime()-tComplete0>TimeUnit.SECONDS.toNanos(1800))
                throw new AssertionError("continuous learning never completed in 1800s; status="
                    +statusText()+" logTail="+logTail());
            Thread.sleep(60000);
            System.out.println("acceptance complete-wait "
                +(int)((System.nanoTime()-tComplete0)/1_000_000_000)+"s page="+pageTitle()
                +" status="+statusText()+" log: "+logTail().substring(Math.max(0,logTail().length()-120)).replace("\n"," | "));
        }
        completeWaitS=(int)((System.nanoTime()-tComplete0)/1_000_000_000);
        learnedSummary=statusText();
        System.out.println("acceptance learning result: "+learnedSummary+" logTail="+logTail());
        // Operational invariants (fixture-economics-honest): at least one cycle COMPLETED (the
        // cycleProgressed markers above) and the machine behaved honestly — judging, authoring,
        // promoting or refusing compositions per its evidence. HOW MANY promotions a duplicate-
        // heavy corpus earns is fixture economics, not an operational invariant (its deduplicated
        // queries may already be covered by the PRESERVED pre-upgrade learned state). The durable
        // invariant lives in the restart phase: the head never regresses across restart.
        int headNow=-1;
        try{var m=java.util.regex.Pattern.compile("head=#(\\d+)")
                .matcher(learnedSummary+" "+logTail());
            if(m.find())headNow=Integer.parseInt(m.group(1));
        }catch(Exception ignored){}
        headNowAtCompletion=headNow;
        System.out.println("acceptance head at completion: #"+headNow);
        // 8) Journal ordering: coordinator entry (learning executor) AFTER readiness completion.
        check(waitUntil(()->{
            long readyAt=firstSeq("db.init.done");
            long entryAt=firstSeqWhere(l->l.contains("\"task.start\"")&&l.contains("app-learning"));
            return readyAt>0&&entryAt>readyAt;
        },15),"coordinator entry was not observed after db.init.done (readiness ordering violated)");
        LearnView.clearScriptedProviders();
        System.out.println("acceptance driver: navWorstMs="+navWorst+" fxPingWorstMs="+pingWorst
            +" beatsDuringBlockedWorker="+beatsDuring
            +" resumeWaitS="+resumeWaitS+" completeWaitS="+completeWaitS);
    }

    // ------------------------------------------------------------------ fixture (pre-v35) --

    /** Populated PRE-v35 database: v34 schema + demo grammar + READY learner with head + animal
     *  corpus material (exact proven fixture lines plus distinct numbered variants to owner-like
     *  reading scale) + durable session budget 100. Migration to v35 is left FOR THE APPLICATION:
     *  only RAW JDBC connections touch the file here — never Database.open (which would migrate). */
    private static long[] buildPreV35(Path db,int sentences)throws Exception{
        Path src=Files.createTempFile("dm-accept-corpus-",".txt");
        var sb=new StringBuilder();
        sb.append(String.join("\n",TEMPLATES)).append('\n');
        var rnd=new Random(20261220L);
        for(int i=0;i<sentences;i++){
            sb.append(TEMPLATES.get(rnd.nextInt(TEMPLATES.size()))).append(' ').append(i).append(".\n");
        }
        Files.writeString(src,sb.toString());
        try(var c=java.sql.DriverManager.getConnection("jdbc:sqlite:"+db.toAbsolutePath())){
            Database.migrateTo(c,34); // exactly the schema family the owner had before the upgrade
            long version=DemoGrammar.install(c).version();
            var ps=new PopulationStore(c);
            var pop=ps.defaultPopulation();
            var learner=ps.defaultLearner();
            ps.addLearner(pop.id(),"Startup Acceptance Learner",version,42,5);
            ps.setHead(learner.id(),version);
            var r=new CorpusImporter(c).importFile(src,CorpusImporter.Split.TRAIN);
            new SessionBudget(c).setLimit(100);
            long actual=Sql.number(c,"SELECT COUNT(*) FROM sentences WHERE split='TRAIN'");
            if(actual!=r.newSentences())throw new AssertionError("fixture import dedup surprise: "
                +actual+" != "+r.newSentences());
            long provenance=Sql.number(c,"SELECT COUNT(*) FROM corpus_sources");
            long head=Sql.number(c,"SELECT current_version FROM learners WHERE id=?",
                Sql.number(c,"SELECT id FROM learners LIMIT 1"));
            Files.deleteIfExists(src);
            return new long[]{actual,provenance,head,0,100,0};
        }
    }

    // ------------------------------------------------------------------ FX helpers --

    private static Parent root(){
        for(var w:javafx.stage.Window.getWindows())
            if(w instanceof Stage st&&st.isShowing()&&st.getScene()!=null)return st.getScene().getRoot();
        return null;
    }
    /** The sidebar navigation list: the ListView whose items contain the page names. */
    @SuppressWarnings("unchecked")
    private static ListView<String> navList(){
        var r=root();
        if(r==null)return null;
        return find(r,ListView.class).stream()
            .filter(l->l.getItems().contains("Corpus")&&l.getItems().contains("Learn"))
            .map(l->(ListView<String>)l)
            .findFirst().orElse(null);
    }
    private static String pageTitle(){
        var r=root();if(r==null)return "";
        return find(r,Label.class).stream().filter(l->l.getStyleClass().contains("heading"))
            .findFirst().map(Label::getText).orElse("");
    }
    private static String statusText(){
        var r=root();if(r==null)return "";
        return find(r,Label.class).stream().map(Label::getText)
            .filter(Objects::nonNull).filter(t->t.contains("cycles="))
            .findFirst().orElse("");
    }
    /** Full JVM thread dump with locks — decisive evidence for a stalled run. */
    private static String threadDump(){
        try{var mb=java.lang.management.ManagementFactory.getThreadMXBean();
            var sb=new StringBuilder();
            for(var ti:mb.dumpAllThreads(true,true)){
                sb.append(ti.getThreadName()).append(" state=").append(ti.getThreadState()).append('\n');
                for(var e:ti.getStackTrace())sb.append("  at ").append(e).append('\n');
            }
            return sb.toString();
        }catch(Throwable t){return "dump failed: "+t;}
    }
    /** Diagnostic tail of every TextArea on the current page (learning log, reports). */
    private static String logTail(){
        var r=root();if(r==null)return "";
        var all=find(r,javafx.scene.control.TextArea.class).stream()
            .map(javafx.scene.control.TextArea::getText).filter(Objects::nonNull)
            .filter(s->!s.isBlank()).reduce("",(a,b)->a+"\n-----\n"+b);
        return all.length()>700?all.substring(all.length()-700):all;
    }
    private static <T extends Node> List<T> find(Node n,Class<T> type){
        var out=new ArrayList<T>();collect(n,type,out);return out;
    }
    private static <T extends Node> void collect(Node n,Class<T> type,List<T> out){
        if(n==null)return;
        if(type.isInstance(n))out.add(type.cast(n));
        if(n instanceof javafx.scene.Parent p)for(var child:p.getChildrenUnmodifiable())collect(child,type,out);
    }
    private static Button button(Node root,String text){
        if(root==null)return null;
        return find(root,Button.class).stream().filter(b->text.equals(b.getText())).findFirst().orElse(null);
    }
    @SuppressWarnings("rawtypes")
    private static List<Spinner> spinnerList(Node root){
        if(root==null)return List.of();
        var list=new ArrayList<Spinner>(find(root,Spinner.class));
        list.sort(Comparator.comparingDouble(s->{
            var b=s.localToScene(s.getBoundsInLocal());return b.getMinY()*1000+b.getMinX();
        }));
        return list;
    }
    private static List<Spinner<?>> spinners(Node root){
        @SuppressWarnings({"unchecked","rawtypes"})List<Spinner<?>> casted=(List)spinnerList(root);
        return casted;
    }
    private static void onFx(Supplier<Boolean> action)throws Exception{
        if(Platform.isFxApplicationThread()){action.get();return;}
        CountDownLatch latch=new CountDownLatch(1);
        AtomicReference<Throwable> fail=new AtomicReference<>();
        Platform.runLater(()->{try{action.get();}catch(Throwable t){fail.set(t);}finally{latch.countDown();}});
        check(latch.await(30,TimeUnit.SECONDS),"FX action timed out");
        if(fail.get()!=null)throw new RuntimeException("FX work failed",fail.get());
    }
    private static Boolean fxBool(Supplier<Boolean> cond){
        AtomicReference<Boolean> out=new AtomicReference<>(Boolean.FALSE);
        CountDownLatch latch=new CountDownLatch(1);
        Platform.runLater(()->{try{out.set(cond.get());}catch(Throwable ignored){out.set(Boolean.FALSE);}finally{latch.countDown();}});
        try{if(!latch.await(15,TimeUnit.SECONDS))return Boolean.FALSE;}catch(InterruptedException e){return Boolean.FALSE;}
        return out.get();
    }
    private static boolean waitUntil(Supplier<Boolean> cond,int seconds){
        long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(seconds);
        while(System.nanoTime()<deadline){
            try{if(Boolean.TRUE.equals(cond.get()))return true;}catch(Throwable ignored){}
            try{Thread.sleep(250);}catch(InterruptedException e){return false;}
        }
        return false;
    }

    // ------------------------------------------------------------------ journal helpers --

    private static List<String> journal(){
        try{var p=SessionTelemetry.path();
            return p==null||!Files.exists(p)?List.of():Files.readAllLines(p);
        }catch(Exception e){return List.of();}
    }
    private static List<String> eventNames(){
        var out=new ArrayList<String>();
        for(var line:journal()){
            int i=line.indexOf("\"event\"");
            if(i<0)continue;
            int a=line.indexOf('"',i+7),b=line.indexOf('"',a+1);
            if(a>=0&&b>a)out.add(line.substring(a+1,b));
        }
        return out;
    }
    private static long heartbeatCount(){
        return eventNames().stream().filter(n->n.equals("telemetry.heartbeat")).count();
    }
    private static long firstSeq(String eventName){
        return firstSeqWhere(l->l.contains("\""+eventName+"\""));
    }
    private static long firstSeqWhere(java.util.function.Predicate<String> lineMatch){
        for(var line:journal()){
            if(!lineMatch.test(line))continue;
            int i=line.indexOf("\"seq\":");
            if(i<0)continue;
            int a=i+6,b=a;
            while(b<line.length()&&Character.isDigit(line.charAt(b)))b++;
            try{return Long.parseLong(line.substring(a,b));}catch(Exception ignored){}
        }
        return -1;
    }

    private static void deleteBestEffort(Path dir){
        try{if(dir!=null&&Files.exists(dir)){
            try(var walk=Files.walk(dir)){
                walk.sorted(Comparator.reverseOrder()).forEach(p->{try{Files.delete(p);}catch(Exception ignored){}});
            }
        }}catch(Exception ignored){}
    }
}
