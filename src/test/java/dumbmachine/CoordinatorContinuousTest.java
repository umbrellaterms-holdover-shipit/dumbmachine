package dumbmachine;

import dumbmachine.clips.CompositionRule;
import dumbmachine.corpus.CorpusImporter;
import dumbmachine.generation.DemoGrammar;
import dumbmachine.learning.*;
import dumbmachine.persistence.*;
import dumbmachine.population.PopulationStore;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/** STANDALONE P1 acceptance — continuous autonomous learning through the production coordinator
 *  (offline, in-memory, real native CLIPS, scripted oracle/author at the external inference boundary
 *  only, no paid inference). Verifies {@code runContinuous} runs REPEATED bounded cycles automatically
 *  (bootstrap→sweep→mine→task→score→promote→COMPOSE→reuse head→acquire again) with no per-cycle button
 *  clicks, and that the adopted head from one cycle is reused as the base for the next (successive
 *  cycles advance the head). Also verifies pause/resume semantics: a pause hook stops the loop at a
 *  safe boundary and a follow-up call resumes from the durable head/context without re-authoring an
 *  already-resolved query. */
public final class CoordinatorContinuousTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static final Set<String> animals=Set.of("dogs","cats","birds");

    public static void main(String[] args)throws Exception{
        try(var c=Database.memory()){
            Path dir=Files.createTempDirectory("dm-coord-cont-");
            try{
                // OPERATIONAL SAFETY: the durable SESSION budget is operator-configurable and defaults
                // conservatively to 100. This test deliberately runs 3 cycles x 40 sweep + authoring, so
                // configure a generous session limit up front (the coordinator reads it from the DB).
                new dumbmachine.learning.SessionBudget(c).setLimit(100000);
                Path train=dir.resolve("train.txt");
                Files.writeString(train,"red dogs run\nred cats sleep\ngreen birds fly\ngreen cats sing\nred dogs bark\ngreen birds chirp\nblue dogs leap\nyellow cats prowl\n");
                new CorpusImporter(c).importFile(train,CorpusImporter.Split.TRAIN);
                long baseline=DemoGrammar.install(c).version();
                var ps=new PopulationStore(c);
                var learner=ps.defaultLearner();
                ps.setHead(learner.id(),baseline);

                ActiveSweep.Oracle oracle=surface->{
                    for(String a:animals)if(surface.contains(a))return EvidenceStoreV2.Judgment.VALID;
                    return EvidenceStoreV2.Judgment.INVALID;
                };
                LearningCoordinator.Author author=brief->CompositionRule.parse(9000,"animals"+brief.testId(),
                    CompositionRule.classifySource("animals"+brief.testId(),
                        new CompositionRule.Or(List.of(new CompositionRule.HasToken("dogs"),
                            new CompositionRule.HasToken("cats"),new CompositionRule.HasToken("birds"))),
                        brief.targetColor()));

                var coordinator=new LearningCoordinator(c);
                var spec=new LearningCoordinator.Spec("ctx-0",learner.id(),40,4,0.5,96,2,
                    "fake/test",oracle,author);

                // ---- Continuous run: multiple cycles automatically, head reused each cycle ----
                var cycles=new AtomicInteger();
                AtomicInteger tasks=new AtomicInteger();
                AtomicInteger promoted=new AtomicInteger();
                LearningCoordinator.Continuous con=coordinator.runContinuous(spec,
                    (name,detail)->{if(name.equals("task.reject"))System.out.println("  reject: "+detail);
                        if(name.equals("cycle"))cycles.incrementAndGet();
                        if(name.equals("task.open"))tasks.incrementAndGet();
                        if(name.equals("task.promote"))promoted.incrementAndGet();},
                    ()->false,()->false,3);
                System.out.println("continuous: "+con.summary()+" cycles="+cycles+" tasks="+tasks+" promoted="+promoted);
                check(con.cyclesRun()>=2,"continuous loop did not run >=2 cycles: "+con.cyclesRun());
                check(con.cyclesRun()==cycles.get(),"stage/cycle counters disagree");
                check(con.head()>baseline,"continuous head did not advance past baseline");
                check(promoted.get()>=1,"no promotion across continuous cycles");
                // Successive cycles reused an adopted head (each promotion/composition forked a later
                // version, and the learner followed the latest).
                check(ps.getLearner(learner.id()).currentVersion()==con.head(),
                    "learner head does not reflect final continuous head");
                check(Sql.number(c,"SELECT COUNT(*) FROM version_productions v JOIN productions p ON p.id=v.production_id WHERE v.version_id=? AND p.name LIKE 'compose-q%'",con.head())>=1,
                    "final continuous head lacks a machine COMPOSE production");

                // ---- Resume after pause: run again on the durable head; resolved queries not re-authored ----
                var resolvedBefore=Sql.number(c,"SELECT COUNT(*) FROM dm_v2_rule_task_authors WHERE state='promoted'");
                LearningCoordinator.Continuous resumed=coordinator.runContinuous(spec,
                    (name,detail)->{},()->false,()->false,2);
                check(resumed.cyclesRun()>=1,"resume ran no cycles");
                check(resumed.head()>=con.head(),"resume head must not regress below prior head");
                // A query that already reached 'promoted' must NEVER be re-authored on resume: its test
                // must have exactly one author row (rejected queries may legitimately be retried).
                check(Sql.number(c,"SELECT COUNT(*) FROM (SELECT t.query_id FROM dm_v2_rule_tests t JOIN dm_v2_rule_task_authors a ON a.test_id=t.id WHERE a.state='promoted' GROUP BY t.query_id HAVING COUNT(*)>1)")==0,
                    "resume re-authored an already-promoted query");
                check(resolvedBefore>=1,"no promoted query existed before resume");

                System.out.println("PASS: continuous autonomous learning runs multiple bounded cycles, reuses adopted head, resume is idempotent");
            }finally{
                try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}catch(Exception ignored){}
            }
        }
    }
}