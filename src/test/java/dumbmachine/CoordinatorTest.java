package dumbmachine;

import dumbmachine.clips.CompositionRule;
import dumbmachine.constraints.*;
import dumbmachine.corpus.CorpusImporter;
import dumbmachine.fragments.Fragments;
import dumbmachine.generation.DemoGrammar;
import dumbmachine.learning.*;
import dumbmachine.persistence.*;
import dumbmachine.population.PopulationStore;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;

/** INTEGRATION_COMPLETION §3 acceptance — ONE end-to-end run through the production coordinator
 *  (offline, in-memory, real native CLIPS worker, scripted oracle/author at the external inference
 *  boundaries only, no paid inference). Verifies the closed loop on a fresh context cold-started
 *  from ordinary imported TRAIN corpus material:
 *  cold start -> active sweep judgments -> open-query mining -> machine rule task -> scripted
 *  author -> score -> promote (policy-gated) -> machine COMPOSE into a new sealed head.
 *  No hand-seeded sentence rule, no DemoGrammar productions added by the loop, no installed grammar. */
public final class CoordinatorTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}

    public static void main(String[] args)throws Exception{
        try(var c=Database.memory()){
            Path dir=Files.createTempDirectory("dm-coordinator-");
            try{
                Path train=dir.resolve("train.txt");
                Files.writeString(train,"red dogs run\nred cats sleep\ngreen birds fly\ngreen cats sing\n");
                new CorpusImporter(c).importFile(train,CorpusImporter.Split.TRAIN);

                // Sealed baseline head for the learner (the loop must fork strictly from here).
                long baseline=DemoGrammar.install(c).version();
                var ps=new PopulationStore(c);
                var learner=ps.defaultLearner();
                ps.setHead(learner.id(),baseline);

                Set<String> animals=Set.of("dogs","cats","birds");
                // Scripted oracle (external inference boundary): an animal filler is VALID anywhere,
                // any other filler is INVALID.
                ActiveSweep.Oracle oracle=surface->{
                    for(String a:animals)if(surface.contains(a))return EvidenceStoreV2.Judgment.VALID;
                    return EvidenceStoreV2.Judgment.INVALID;
                };
                // Scripted author (external inference boundary): emits a CLASSIFY rule recognizing
                // the animal slot population, targeting ONLY the machine-allocated color.
                LearningCoordinator.Author author=brief->{
                    return CompositionRule.parse(9000,"animals"+brief.testId(),CompositionRule.classifySource(
                        "animals"+brief.testId(),
                        new CompositionRule.Or(List.of(new CompositionRule.HasToken("dogs"),
                            new CompositionRule.HasToken("cats"),new CompositionRule.HasToken("birds"))),
                        brief.targetColor()));
                };

                var coordinator=new LearningCoordinator(c);
                var spec=new LearningCoordinator.Spec("ctx-0",learner.id(),48,4,0.8,96,3,
                    "fake/test",oracle,author);
                // The whole cycle is wall-clock bounded: a stall fails the gate in seconds, not
                // after minutes. Stages stream to stdout so the failing stage is always named.
                long t0=System.nanoTime();
                long[] last={t0};
                ExecutorService exec=Executors.newSingleThreadExecutor(r->{
                    Thread t=new Thread(r,"coordinator-test");t.setDaemon(true);return t;
                });
                LearningCoordinator.Cycle cycle;
                try{
                    cycle=exec.submit(()->
                        coordinator.runCycle(spec,(name,detail)->{
                            long now=System.nanoTime();
                            System.out.printf("[%8.2fs] %-14s (+%6.2fs) %s%n",(now-t0)/1e9,
                                name,(now-last[0])/1e9,detail==null?"":detail);
                            System.out.flush();
                            last[0]=now;
                        })).get(240,TimeUnit.SECONDS);
                }catch(TimeoutException stall){
                    throw new AssertionError("coordinated cycle exceeded 240s — the loop stalled");
                }finally{
                    exec.shutdownNow();
                }

                System.out.println("cycle: sweep="+cycle.sweepJudgments()+" examined="+cycle.queriesExamined()
                    +" open="+cycle.queriesOpen()+" tasks="+cycle.tasksOpened()+" promoted="+cycle.promoted()
                    +" rejected="+cycle.rejected()+" composed="+cycle.composed()+" head="+cycle.head());

                // The loop actually moved: judged, mined, authored, promoted and composed.
                check(cycle.sweepJudgments()>0,"coordinator made no sweep judgments");
                check(cycle.tasksOpened()>=1,"no rule task was opened");
                check(cycle.promoted()>=1,"no rule was promoted");
                check(cycle.composed()>=1,"no machine COMPOSE rule was built");
                check(cycle.head()>baseline,"head did not advance past the baseline");
                // Promotion reparented the learner head.
                check(ps.getLearner(learner.id()).currentVersion()==cycle.head(),
                    "learner head does not reflect the coordinated head");
                // The final head carries both the promoted CLASSIFY rule and the machine COMPOSE rule.
                check(Sql.number(c,"SELECT COUNT(*) FROM version_productions v JOIN productions p ON p.id=v.production_id WHERE v.version_id=? AND p.name LIKE 'compose-q%'",cycle.head())>=1,
                    "final head lacks a machine COMPOSE production");
                check(Sql.number(c,"SELECT COUNT(*) FROM version_productions v JOIN productions p ON p.id=v.production_id WHERE v.version_id=? AND p.name LIKE 'animals%'",cycle.head())>=1,
                    "final head lacks the promoted CLASSIFY production");
                // A promoted task is durably recorded as promoted, not authoring/scored.
                check(Sql.number(c,"SELECT COUNT(*) FROM dm_v2_rule_task_authors WHERE state='promoted'")>=1,
                    "no task recorded as promoted");
                System.out.println("PASS: coordinated loop cold-starts, sweeps, mines, authors, scores, promotes and composes into a new sealed head");
            }finally{
                try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}catch(Exception ignored){}
            }
        }
    }
}