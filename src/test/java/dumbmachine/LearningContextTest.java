package dumbmachine;

import dumbmachine.corpus.CorpusImporter;
import dumbmachine.learning.LearningContext;
import dumbmachine.persistence.*;
import dumbmachine.population.PopulationStore;
import dumbmachine.production.GrammarStore;
import java.nio.file.*;
import java.util.*;

/** Phase 1 acceptance (offline, in-memory): invalidation context, quarantine archive, fresh
 *  heads, corpus preservation and stale-worker fencing. */
public final class LearningContextTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-learning-context-");
        try(var c=Database.memory()){
            var ps=new PopulationStore(c);
            var pop=ps.defaultPopulation();
            var learner=ps.defaultLearner();
            var grammar=new GrammarStore(c);
            long root=grammar.root();
            // Learned state: a promoted head (rule + derived color) with the learner pointing at it.
            long color=grammar.color("ctx-fixture-red","fixture color for invalidation testing");
            var rule=new GrammarStore.Rule("paint-red","paint-red :: slot "+color+", lit \" dog\" => color "+color,"fixture");
            long learned=grammar.fork(root,"learned head",List.of(rule),List.of(),List.of());
            ps.setHead(learner.id(),learned);
            // Corpus byte-identity baseline.
            Path train=dir.resolve("train.txt");
            Files.writeString(train,"red dogs run\nblue cats sleep\n");
            new CorpusImporter(c).importFile(train,CorpusImporter.Split.TRAIN);
            long sentences=Sql.number(c,"SELECT COUNT(*) FROM sentences");
            long chars=Sql.number(c,"SELECT COALESCE(SUM(length(surface)),0) FROM sentences");
            long fragments=Sql.number(c,"SELECT COUNT(*) FROM fragments");
            // Stale worker captures the current context before the reset.
            var context=new LearningContext(c);
            String oldCaptured=context.capture();
            long oldEpoch=context.epoch();
            var reset=context.reset("test invalidation");
            check(reset.epoch()==oldEpoch+1,"Epoch did not advance");
            check(reset.contextKey().equals("ctx-"+(oldEpoch+1)),"Context key did not advance");
            check(!reset.freshHeads().isEmpty()&&reset.freshHeads().size()==ps.learners(pop.id()).size(),"Not every learner got a fresh head");
            check(reset.archivedRows()>=1,"No learner head archived to quarantine");
            check(reset.previousEpoch()==oldEpoch,"Previous epoch not recorded");
            // Quarantine history holds the old head under the old context.
            check(Sql.number(c,"SELECT COUNT(*) FROM quarantine_history WHERE context_key=? AND kind='LEARNER_HEAD' AND ref_id=?",oldCaptured,learner.id())==1,
                "Old learner head not archived under the old context");
            // Old learned state is unreadable in the fresh context: the learner head was re-forked.
            var after=ps.getLearner(learner.id());
            check(after.currentVersion()!=learned,"Old head still active in the fresh context");
            check(after.contextKey().equals(reset.contextKey()),"Learner not re-registered under the fresh context");
            check(grammar.root()==root,"Preserved root moved");
            // Fresh active head resolves for generation/Chat: sealed and forkable with preserved content.
            check(Sql.number(c,"SELECT COUNT(*) FROM grammar_versions WHERE id=? AND sealed=1",after.currentVersion())==1,"Fresh head not sealed");
            long descendant=grammar.fork(after.currentVersion(),"generation head",List.of(),List.of(),List.of());
            check(descendant>0,"Fresh head did not resolve for generation/Chat forks");
            // Corpus and provenance tables are byte-identical after reset.
            check(Sql.number(c,"SELECT COUNT(*) FROM sentences")==sentences,"Corpus sentences changed");
            check(Sql.number(c,"SELECT COALESCE(SUM(length(surface)),0) FROM sentences")==chars,"Corpus surfaces changed");
            check(Sql.number(c,"SELECT COUNT(*) FROM fragments")==fragments,"Fragment store changed");
            // A stale worker write under the old epoch fails its region check.
            boolean fenced=false;
            try{context.fence(oldCaptured);}catch(IllegalStateException expected){fenced=true;}
            check(fenced,"Stale worker write was not refused");
            check(context.current().equals(reset.contextKey()),"Current context did not move forward");
            // A write path targeting a learner stranded in a stale context is refused, then accepted
            // once the learner belongs to the current context.
            Sql.update(c,"UPDATE learners SET context_key='ctx-0' WHERE id=?",learner.id());
            boolean fencedWrite=false;
            try{ps.setHead(learner.id(),learned);}catch(IllegalStateException expected){fencedWrite=true;}
            check(fencedWrite,"Stale-context learner write was not refused");
            Sql.update(c,"UPDATE learners SET context_key=? WHERE id=?",reset.contextKey(),learner.id());
            long replacement=grammar.fork(root,"post-reset head",List.of(),List.of(),List.of());
            ps.setHead(learner.id(),replacement);
            check(ps.getLearner(learner.id()).currentVersion()==replacement,"Fresh-context head write refused");
            // State writes are fenced the same way.
            boolean fencedState=false;
            Sql.update(c,"UPDATE learners SET context_key='ctx-0' WHERE id=?",learner.id());
            try{ps.state(learner.id(),"READY","stale");}catch(IllegalStateException expected){fencedState=true;}
            check(fencedState,"Stale-context learner state write was not refused");
        }finally{try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}}
        System.out.println("PASS: invalidation context, quarantine, fresh heads, corpus preservation, stale-writer fencing");
    }
}
