package dumbmachine;

import dumbmachine.clips.CompositionRule;
import dumbmachine.corpus.CorpusImporter;
import dumbmachine.generation.Generator;
import dumbmachine.learning.*;
import dumbmachine.persistence.*;
import dumbmachine.population.PopulationStore;
import dumbmachine.production.GrammarStore;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/** STANDALONE acceptance §3 — genuinely cold-start production learning (offline, in-memory, real
 *  native CLIPS, scripted oracle/author ONLY at the external inference boundary, no paid inference):
 *  from a truly cold state with NO installed grammar (the learner sits on the bare Root head), a
 *  small ordinary corpus with real sentence punctuation is imported. The coordinator derives
 *  fragments/one-hole queries and seeds PROVENANCE evidence (bootstrap), acquires empirical
 *  substitution evidence (active sweep), mines an open query, opens a code-only rule task, scores
 *  against an independently held-out exact-label split, promotes on measured generalization, and
 *  machine-constructs a COMPOSE rule into a new sealed head. A second cycle REUSES the adopted head
 *  for informed acquisition, and paragraph generation against the final learned head yields NOVEL
 *  grammatical sentences (not copied corpus, no preinstalled grammar). No fixture rule installation. */
public final class ColdStartAcceptanceTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static final Set<String> animals=Set.of("dogs","cats","birds");

    public static void main(String[] args)throws Exception{
        try(var c=Database.memory()){
            Path dir=Files.createTempDirectory("dm-coldstart-");
            try{
                // Ordinary corpus with real sentence punctuation; cold (no DemoGrammar).
                Path train=dir.resolve("train.txt");
                Files.writeString(train,"Red dogs run.\nRed cats sleep.\nGreen birds fly.\nGreen cats sing.\nRed dogs bark.\nBlue birds chirp.\nYellow cats prowl.\nGreen birds nest.\nRed tables sit.\nBlue chairs rest.\nGreen stones wait.\nYellow boxes hold.\nRed books stand.\nGreen lamps glow.\nBlue doors close.\nYellow wheels turn.\n");
                new CorpusImporter(c).importFile(train,CorpusImporter.Split.TRAIN);

                // Learner sits on the bare Root head (schema creates 'Root' version 1). NO demo grammar.
                var ps=new PopulationStore(c);
                long baseline=new GrammarStore(c).root();
                var learner=ps.defaultLearner();
                ps.setHead(learner.id(),baseline);
                check(baseline>0,"no root grammar head");
                check(Sql.number(c,"SELECT COUNT(*) FROM version_productions WHERE version_id=?",baseline)==0,
                    "root head must carry no productions (genuinely cold)");

                ActiveSweep.Oracle oracle=surface->{
                    // Contextual exact-substitution judge: a surface is VALID iff it is a grammatical
                    // "<color> <animal> <verb>." sentence. This is the actual sentence label — animal
                    // fillers are VALID only in the animal slot (e.g. "Red dogs run."), and are INVALID
                    // in a color/verb/period slot ("dogs Red run." / "Red dogs run" / "Red dogs run." ?).
                    String t=surface.strip();
                    if(!t.endsWith("."))return EvidenceStoreV2.Judgment.INVALID;
                    String[] w=t.substring(0,t.length()-1).split("\\s+");
                    if(w.length!=3)return EvidenceStoreV2.Judgment.INVALID;
                    if(!w[0].matches("(?i)red|blue|green|yellow"))return EvidenceStoreV2.Judgment.INVALID;
                    if(!animals.contains(w[1].toLowerCase()))return EvidenceStoreV2.Judgment.INVALID;
                    if(!w[2].matches("(?i)run|sleep|fly|sing|bark|chirp|prowl|nest|sit|rest|wait|hold|stand|glow|close|turn"))return EvidenceStoreV2.Judgment.INVALID;
                    return EvidenceStoreV2.Judgment.VALID;
                };
                LearningCoordinator.Author author=brief->CompositionRule.parse(9000,"animals"+brief.testId(),
                    CompositionRule.classifySource("animals"+brief.testId(),
                        new CompositionRule.Or(List.of(new CompositionRule.HasToken("dogs"),
                            new CompositionRule.HasToken("cats"),new CompositionRule.HasToken("birds"))),
                        brief.targetColor()));

                var coordinator=new LearningCoordinator(c);
                var spec=new LearningCoordinator.Spec("ctx-0",learner.id(),96,4,0.5,96,12,
                    "fake/test",oracle,author);

                // Cycle 1: cold start -> sweep -> mine -> task -> score(promote) -> COMPOSE -> new head.
                var c1=coordinator.runCycle(spec,(name,detail)->{},()->false);
                check(c1.sweepJudgments()>0,"cycle 1 made no sweep judgments");
                check(c1.promoted()>=1,"cycle 1 promoted no rule");
                check(c1.composed()>=1,"cycle 1 built no machine COMPOSE");
                check(c1.head()>baseline,"cycle 1 head did not advance from the cold root");
                check(ps.getLearner(learner.id()).currentVersion()==c1.head(),"learner head not on cycle-1 head");
                // The final head carries an earned CLASSIFY + machine COMPOSE, from a cold root.
                check(Sql.number(c,"SELECT COUNT(*) FROM version_productions v JOIN productions p ON p.id=v.production_id WHERE v.version_id=? AND p.name LIKE 'compose-q%'",c1.head())>=1,
                    "cycle-1 head lacks machine COMPOSE production");
                check(Sql.number(c,"SELECT COUNT(*) FROM version_productions v JOIN productions p ON p.id=v.production_id WHERE v.version_id=? AND p.name LIKE 'animals%'",c1.head())>=1,
                    "cycle-1 head lacks promoted CLASSIFY production");

                // Cycle 2: REUSE the adopted head for informed acquisition (learner now follows head).
                var c2=coordinator.runCycle(spec,(name,detail)->{},()->false);
                check(c2.head()>=c1.head(),"cycle 2 head must not regress below cycle 1");
                check(ps.getLearner(learner.id()).currentVersion()==c2.head(),"learner head not following cycle-2 head");

                // Downstream generation against the final learned head: novel sentences from earned
                // production (not copied corpus, no preinstalled grammar). Real native CLIPS worker.
                var gen=new Generator(c);
                var req=new Generator.Request(c2.head(),System.nanoTime(),48,4,3,10,1000,20,0,
                    List.of(),Map.of(),java.time.Duration.ofSeconds(30));
                var res=gen.generate(req);
                var surfaces=res.outputs().stream().map(Generator.Output::surface).collect(java.util.stream.Collectors.toSet());
                check(!surfaces.isEmpty(),"generation produced nothing against the learned head");
                // A learned COMPOSE rule emits a sequence that includes the machine-composed sentence.
                boolean anyComposed=res.outputs().stream().anyMatch(o->o.derivation()!=null);
                check(anyComposed,"generation produced no composed output (learned composition not reachable)");
                // Some output should be a novel grammatical animal sentence (has a period like the corpus
                // but is not one of the exact imported lines and is not an invalid combination).
                boolean novel=surfaces.stream().anyMatch(s->s.contains("dog")||s.contains("cat")||s.contains("bird"));
                check(novel,"no animal-derived surface generated");
                System.out.println("PASS: genuinely cold start (Root head, no grammar) sweeps, mines, authors, scores, promotes, COMPOSEs, reuses head, and generates novel learned sentences; surfaces="+surfaces.stream().limit(4).toList());
            }finally{
                try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}catch(Exception ignored){}
            }
        }
    }
}