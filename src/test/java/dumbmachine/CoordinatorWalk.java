package dumbmachine;

import dumbmachine.clips.CompositionRule;
import dumbmachine.corpus.CorpusImporter;
import dumbmachine.generation.DemoGrammar;
import dumbmachine.learning.*;
import dumbmachine.persistence.Database;
import dumbmachine.population.PopulationStore;
import java.nio.file.*;
import java.sql.Connection;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

/** Stage-timed walkthrough of the production coordinator (INTEGRATION_COMPLETION §2.B). Unlike
 *  CoordinatorTest — which runs the monolithic {@code runCycle} and hides WHERE wall-clock goes —
 *  this driver walks the exact same production cycle through the coordinator's stage log, printing
 *  every stage with elapsed markers as it executes, and SELF-TERMINATES after a hard limit, naming
 *  the stage that did not return. A stall can never sit silently for minutes again.
 *  <p>Offline: real file-backed SQLite, real native CLIPS workers, scripted oracle/author injected
 *  ONLY at the external inference boundary. No provider call, no payment. Usage:
 *  {@code java dumbmachine.CoordinatorWalk}. */
public final class CoordinatorWalk {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static final long HARD_LIMIT_SECONDS = 90;
    private static final Set<String> animals = Set.of("dogs","cats","birds");

    public static void main(String[] args)throws Exception{
        Path dir = Files.createTempDirectory("dm-coordwalk-");
        try{
            main2(dir);
            deleteBestEffort(dir); // only on success; a stall must be inspectable
        }catch(Throwable t){
            System.err.println("Walk database retained for inspection at " + dir.resolve("walk.db"));
            throw t;
        }
    }

    private static void main2(Path dir)throws Exception{
        Path dbPath = dir.resolve("walk.db");
        try(Connection c = Database.open(dbPath)){
            long baseline = coldStart(c, dir);
            ActiveSweep.Oracle oracle = surface -> {
                for(String a : animals) if(surface.contains(a)) return EvidenceStoreV2.Judgment.VALID;
                return EvidenceStoreV2.Judgment.INVALID;
            };
            LearningCoordinator.Author author = brief -> CompositionRule.parse(9000, "animals"+brief.testId(),
                CompositionRule.classifySource("animals"+brief.testId(),
                    new CompositionRule.Or(List.of(new CompositionRule.HasToken("dogs"),
                        new CompositionRule.HasToken("cats"), new CompositionRule.HasToken("birds"))),
                    brief.targetColor()));

            var ps = new PopulationStore(c);
            long learnerId = ps.defaultLearner().id();
            var coordinator = new LearningCoordinator(c);
            var spec = new LearningCoordinator.Spec("ctx-0", learnerId, 48, 4, 0.8, 96, 3,
                "fake/test", oracle, author);

            System.out.println("CoordinatorWalk: fixture head #"+baseline+", learner #"+learnerId
                +", budget 48, exploration 0.8, maxTasks 3, hard limit "+HARD_LIMIT_SECONDS+"s");
            System.out.flush();

            long t0 = System.nanoTime();
            long[] last = { t0 };
            AtomicReference<String> stage = new AtomicReference<>("boot");
            AtomicReference<String> lastDetail = new AtomicReference<>("");
            // Daemon worker: if the cycle stalls, the guard below times out and this thread must
            // never keep the JVM alive afterwards.
            ExecutorService exec = Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "coordinator-walk"); t.setDaemon(true); return t;
            });
            try{
                var future = exec.submit(() -> coordinator.runCycle(spec, (name, detail) -> {
                    stage.set(name); lastDetail.set(String.valueOf(detail));
                    long now = System.nanoTime();
                    System.out.printf("[%8.2fs] %-14s (+%6.2fs) %s%n", (now - t0) / 1e9,
                        name, (now - last[0]) / 1e9, detail == null ? "" : detail);
                    System.out.flush();
                    last[0] = now;
                }));
                LearningCoordinator.Cycle cycle;
                try{
                    cycle = future.get(HARD_LIMIT_SECONDS, TimeUnit.SECONDS);
                }catch(TimeoutException te){
                    System.err.println("STALL: stage '"+stage.get()+"' did not return within "
                        +HARD_LIMIT_SECONDS+"s (last detail: "+lastDetail.get()+")");
                    dumpStall(c);
                    throw new AssertionError("STALL: stage '"+stage.get()+"' did not return within "
                        +HARD_LIMIT_SECONDS+"s");
                }
                double total = (System.nanoTime() - t0) / 1e9;
                System.out.printf("CYCLE COMPLETE in %.1fs: judgments=%d examined=%d open=%d tasks=%d "
                    +"promoted=%d rejected=%d composed=%d head=%d%n", total, cycle.sweepJudgments(),
                    cycle.queriesExamined(), cycle.queriesOpen(), cycle.tasksOpened(), cycle.promoted(),
                    cycle.rejected(), cycle.composed(), cycle.head());
                check(cycle.sweepJudgments() > 0, "no sweep judgments");
                check(cycle.tasksOpened() >= 1, "no rule task was opened");
                check(cycle.promoted() >= 1, "no rule was promoted");
                check(cycle.composed() >= 1, "no machine COMPOSE rule was built");
                check(cycle.head() > baseline, "head did not advance past baseline");
                System.out.println("PASS: production coordinator cycle completes fast, staged, offline");
            }finally{
                exec.shutdownNow();
            }
        }
    }

    /** Ordinary imported TRAIN corpus + a real learner on the demo grammar head; the loop must
     *  fork strictly from here (same fixture as CoordinatorTest). */
    private static long coldStart(Connection c, Path dir)throws Exception{
        Path train = dir.resolve("train.txt");
        Files.writeString(train, "red dogs run\nred cats sleep\ngreen birds fly\ngreen cats sing\n");
        new CorpusImporter(c).importFile(train, CorpusImporter.Split.TRAIN);
        long baseline = DemoGrammar.install(c).version();
        var ps = new PopulationStore(c);
        var learner = ps.defaultLearner();
        ps.setHead(learner.id(), baseline);
        return baseline;
    }

    /** Dump the sweep's pair/observation tables when the walk stalls, so the exact failing
     *  sequence is visible instead of a wall-clock number. */
    private static void dumpStall(java.sql.Connection c)throws Exception{
        System.err.println("--- dm_v2_pairs by (status,error) ---");
        try(var p=c.createStatement();var r=p.executeQuery(
            "SELECT status,error,COUNT(*) FROM dm_v2_pairs GROUP BY status,error ORDER BY 2")){
            while(r.next())System.err.println("  "+r.getString(1)+" error=["+r.getString(2)+"] count="+r.getInt(3));
        }
        System.err.println("--- non-complete pair rows (batch,ordinal,q,f,attempts,error) ---");
        try(var p=c.createStatement();var r=p.executeQuery(
            "SELECT batch,ordinal,query_id,fragment_id,attempts,error FROM dm_v2_pairs WHERE status<>'complete' ORDER BY batch,ordinal LIMIT 60")){
            while(r.next())System.err.println("  b"+r.getInt(1)+" o"+r.getInt(2)+" q"+r.getLong(3)+" f"+r.getLong(4)
                +" att"+r.getInt(5)+" err=["+r.getString(6)+"]");
        }
        System.err.println("--- observations (first 30 of total) ---");
        long total=0;
        try(var p=c.createStatement();var r=p.executeQuery(
            "SELECT query_id,fragment_id,judgment,source FROM dm_v2_observations ORDER BY query_id,fragment_id")){
            while(r.next()){
                total++;
                if(total<=30)System.err.println("  q"+r.getLong(1)+" f"+r.getLong(2)+" "+r.getString(3)+" "+r.getString(4));
            }
            System.err.println("  total="+total);
        }
        try(var p=c.createStatement();var r=p.executeQuery(
            "SELECT (SELECT COUNT(*) FROM (SELECT DISTINCT fragment_id FROM dm_v2_observations UNION SELECT DISTINCT st.token_id FROM sentence_tokens st JOIN sentences s ON s.id=st.sentence_id WHERE s.split='TRAIN')), (SELECT COUNT(*) FROM dm_v2_queries)")){
            r.next();
            System.err.println("--- pools: fragments="+r.getLong(1)+" queries="+r.getLong(2)+" ---");
        }
    }

    private static void deleteBestEffort(Path dir){
        for(int attempt = 0; attempt < 5; attempt++){
            boolean failed = false;
            try(var paths = Files.walk(dir)){
                for(var path : paths.sorted(Comparator.reverseOrder()).toList()){
                    try{Files.deleteIfExists(path);}catch(java.io.IOException e){failed = true;}
                }
            }catch(java.io.IOException e){failed = true;}
            if(!failed)return;
            try{Thread.sleep(300);}catch(InterruptedException ie){Thread.currentThread().interrupt();return;}
        }
    }
}
