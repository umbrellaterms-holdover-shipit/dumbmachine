package dumbmachine;

import dumbmachine.author.OpenRouterAuthor;
import dumbmachine.corpus.CorpusImporter;
import dumbmachine.improvement.Improvement;
import dumbmachine.oracle.FakeOracle;
import dumbmachine.persistence.*;
import dumbmachine.population.*;
import java.io.IOException;
import java.nio.file.*;
import java.sql.Connection;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/** Wave B: population coordinator isolation, overlap and global concurrency limits. */
public final class MultiLearnerTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static final FakeOracle FAKE=new FakeOracle();
    private static String proposal(long a,long b){
        return """
            {"explanation":"Reusable phrase and verb","colors":[{"alias":"p","name":"test phrase","description":"subject"},{"alias":"v","name":"test verb","description":"predicate"},{"alias":"s","name":"test sentence","description":"utterance"}],
            "spans":[{"alias":"p1","sentence":%d,"start":1,"length":2},{"alias":"v1","sentence":%d,"start":3,"length":1},{"alias":"p2","sentence":%d,"start":1,"length":2},{"alias":"v2","sentence":%d,"start":3,"length":1}],
            "memberships":[{"fragment":"p1","color":"p"},{"fragment":"p2","color":"p"},{"fragment":"v1","color":"v"},{"fragment":"v2","color":"v"}],
            "rules":[{"name":"combine-test","clips":"(defrule combine-test (has-color ?a @p) (has-color ?b @v) => (assert (candidate (left ?a) (right ?b) (color @s) (production combine-test))))"}],"remove":[]}
            """.formatted(a,a,b,b);
    }
    private static Improvement.Config config(PopulationStore.Learner l){
        return new Improvement.Config(l.currentVersion(),"offline/scripted",FAKE.version(),l.cycleLimit(),512,0,10,0,20,0,0,0,l.seed(),l.offset());
    }
    /** P0 regression: normal budget exhaustion pauses learners in a clearly identified, resumable
     *  budget-limited state (never BLOCKED); raising the shared budget continues the same checkpoints
     *  without repeating paid work. */
    private static void budgetExhaustionPausesNotBlocks(Path dir)throws Exception{
        Path db=dir.resolve("budget.db");
        long[] ids;
        try(var c=Database.open(db)){
            corpus(dir,c);ids=ids(c);
            var ps=new PopulationStore(c);
            ps.setLearnerCount(2);ps.ensureLearnerCount();
            setLearnerCycles(c,1);
            ps.setBudget(1,1,-1,-1); // nothing fits: the first author reservation of each cycle is refused
            for(var l:ps.learners(1))new Improvement(c).create(configBudget(l),l.id());
        }
        var prop=proposal(ids[0],ids[1]);
        var dispatched=new AtomicInteger();
        try(var runner=new PopulationRunner(db)){
            runner.start(1,new PopulationRunner.Limits(2,2,1),(c,l)->prompt->{dispatched.incrementAndGet();throw new AssertionError("No paid dispatch may happen while the shared cap is exhausted: "+l.id());},
                FAKE,(c,l)->{throw new AssertionError("No new session creation for a budget-paused learner: "+l.id());},0,p->{});
            runner.await();
        }
        try(var c=Database.open(db)){
            var ps=new PopulationStore(c);
            for(var learner:ps.learners(1)){
                check(learner.state().equals("PAUSED"),"Budget exhaustion must pause, never block: "+learner.name()+"="+learner.state());
                check(learner.detail()!=null&&learner.detail().startsWith(dumbmachine.improvement.Improvement.BUDGET_LIMITED_PREFIX),
                    "Budget-limited pause is not clearly identified: "+learner.detail());
            }
            check(dispatched.get()==0,"Author contacted while the shared cap was exhausted");
            check(Sql.number(c,"SELECT COUNT(*) FROM improvement_sessions WHERE state='BLOCKED'")==0,"Budget exhaustion recorded as an infrastructure block");
        }
        // Raising the shared budget lets the same checkpoints continue; no paid work repeats.
        try(var c=Database.open(db)){new PopulationStore(c).setBudget(1,-1,-1,-1);}
        try(var runner=new PopulationRunner(db)){
            runner.start(1,new PopulationRunner.Limits(2,2,1),(c,l)->prompt->new OpenRouterAuthor.Reply(prop,0,0,0L,null),
                FAKE,(c,l)->{throw new AssertionError("Existing paused sessions must be resumed, not duplicated");},0,p->{});
            runner.await();
        }
        try(var c=Database.open(db)){
            var ps=new PopulationStore(c);
            for(var l:ps.learners(1))check(l.state().equals("COMPLETE"),"Learner did not complete after the budget was raised: "+l.name()+"="+l.state());
            check(dispatched.get()==0,"Author dispatched during the exhausted phase");
            check(Sql.number(c,"SELECT COUNT(*) FROM author_runs")==2,"Each learner ran exactly one paid author request: "+dispatched.get());
        }
    }
    private static Improvement.Config configBudget(PopulationStore.Learner l){
        // Population mode: session cap unlimited; the shared population cap governs spending.
        return new Improvement.Config(l.currentVersion(),"offline/scripted",FAKE.version(),l.cycleLimit(),512,10_000,10,0,20,0,1000,-1,l.seed(),l.offset());
    }
    private static Path corpus(Path dir,Connection c)throws Exception{
        Path train=dir.resolve("train.txt");Files.writeString(train,"red dogs run\nblue cats sleep\n");
        new CorpusImporter(c).importFile(train,CorpusImporter.Split.TRAIN);
        return train;
    }
    private static long[] ids(Connection c)throws java.sql.SQLException{return new long[]{
        Sql.number(c,"SELECT id FROM sentences WHERE surface='red dogs run'"),
        Sql.number(c,"SELECT id FROM sentences WHERE surface='blue cats sleep'")};
    }
    /** Learners default to unlimited cycles; tests need finite per-learner limits so sessions terminate. */
    private static void setLearnerCycles(Connection c,int limit)throws java.sql.SQLException{
        for(var l:new PopulationStore(c).learners(1))
            Sql.update(c,"UPDATE learners SET cycle_limit=?,updated_at=CURRENT_TIMESTAMP WHERE id=?",limit,l.id());
    }
    private static boolean waitUntil(long millis,java.util.function.BooleanSupplier condition)throws Exception{
        long deadline=System.currentTimeMillis()+millis;
        while(System.currentTimeMillis()<deadline){
            if(condition.getAsBoolean())return true;
            Thread.sleep(50);
        }
        return condition.getAsBoolean();
    }

    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-multi-test-");
        try{
            fourLearners(dir);
            latchesAndLimits(dir);
            pauseOneWhileOthersProgress(dir);
            concurrentNamespaces(dir);
            budgetExhaustionPausesNotBlocks(dir);
        }finally{try(var paths=Files.walk(dir)){for(var p:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(p);}}
        System.out.println("PASS: population coordinator isolation, overlap, limits, pause and per-attempt proposal namespaces");
    }

    /** P0 regression: concurrent author contexts must never share a proposal namespace (exp-r<runId>-),
     *  so identical local aliases with different definitions stage independently under real SQLite + native CLIPS. */
    private static void concurrentNamespaces(Path dir)throws Exception{
        Path db=dir.resolve("ns.db");
        long[] ids;
        try(var c=Database.open(db)){
            corpus(dir,c);ids=ids(c);
            var ps=new PopulationStore(c);
            ps.setLearnerCount(2);ps.ensureLearnerCount();
            setLearnerCycles(c,1);
            for(var l:ps.learners(1))ps.state(l.id(),"READY","");
        }
        var namespaces=new ConcurrentHashMap<Long,String>();
        var promptsSeen=new AtomicInteger();
        try(var runner=new PopulationRunner(db)){
            runner.start(1,PopulationRunner.Limits.defaults(),(c2,l)->prompt->{
                promptsSeen.incrementAndGet();
                String ns=namespaceOf(prompt);
                namespaces.put(l.id(),ns);
                return new dumbmachine.author.OpenRouterAuthor.Reply(namespaceProposal(ns,"learner "+l.id()+" definition",ids[0],ids[1]),0,0,0L,null);
            },FAKE,(c2,l)->new Improvement(c2).create(config(l),l.id()),1,p->{});
            runner.await();
        }
        check(namespaces.size()==2,"Both learners received a proposal namespace");
        check(!namespaces.get(1L).equals(namespaces.get(2L)),"Namespaces must be unique per attempt: "+namespaces);
        try(var c=Database.open(db)){
            var ps=new PopulationStore(c);
            var heads=new HashSet<Long>();
            for(var l:ps.learners(1)){
                check(l.state().equals("COMPLETE"),"Learner completed with an independent proposal: "+l.name()+"="+l.state());
                check(l.currentVersion()>1&&heads.add(l.currentVersion()),"Independent heads advanced");
            }
            check(Sql.number(c,"SELECT COUNT(*) FROM improvement_cycles cy JOIN improvement_sessions s ON s.id=cy.session_id WHERE s.learner_id IN (1,2) AND cy.detail LIKE '%Color name already has another definition%'")==0,
                "Staging collision must not block hypotheses");
            check(promptsSeen.get()==2,"Exactly one attempt per learner");
        }
    }
    private static String namespaceOf(String prompt){
        var m=java.util.regex.Pattern.compile("exp-r([0-9]+)-").matcher(prompt);
        return m.find()?"exp-r"+m.group(1)+"-":"EXP-NONE";
    }
    private static String namespaceProposal(String ns,String description,long a,long b){
        String rule="combine-"+ns.replace("-","_");
        return """
            {"explanation":"Independent namespace test","colors":[
                {"alias":"subject","name":"%ssubject","description":"%s"},
                {"alias":"verb","name":"%sverb","description":"%s"},
                {"alias":"sentence","name":"%ssentence","description":"%s"}],
            "spans":[{"alias":"s1","sentence":%d,"start":1,"length":2},{"alias":"s2","sentence":%d,"start":1,"length":2},{"alias":"v1","sentence":%d,"start":3,"length":1},{"alias":"v2","sentence":%d,"start":3,"length":1}],
            "memberships":[{"fragment":"s1","color":"subject"},{"fragment":"s2","color":"subject"},{"fragment":"v1","color":"verb"},{"fragment":"v2","color":"verb"}],
            "rules":[{"name":"%s","clips":"(defrule %s (has-color ?a @subject) (has-color ?b @verb) => (assert (candidate (left ?a) (right ?b) (color @sentence) (production %s))))"}],"remove":[]}
            """.formatted(ns,description,ns,description,ns,description,a,b,a,b,rule,rule,rule);
    }

    private static void fourLearners(Path dir)throws Exception{
        Path db=dir.resolve("four.db");
        long[] ids;
        try(var c=Database.open(db)){
            corpus(dir,c);ids=ids(c);
            var ps=new PopulationStore(c);
            ps.setLearnerCount(4);ps.ensureLearnerCount();
            setLearnerCycles(c,1);
        }
        var authors=new ConcurrentHashMap<Long,Improvement.Author>();
        try(var c=Database.open(db)){
            var ps=new PopulationStore(c);String p=proposal(ids[0],ids[1]);
            for(var learner:ps.learners(ps.defaultPopulation().id())){
                if(learner.id()==1){
                    authors.put(learner.id(),prompt->{throw new IOException("scripted connection failure");});
                }else{
                    var text=p;
                    authors.put(learner.id(),prompt->new OpenRouterAuthor.Reply(text,0,0,0L,null));
                }
                ps.state(learner.id(),"READY","");
            }
        }
        try(var runner=new PopulationRunner(db)){
            runner.start(1,PopulationRunner.Limits.defaults(),(c,l)->{
                var author=authors.get(l.id());
                if(author==null)throw new IllegalStateException("Missing scripted author for learner "+l.id());
                return author;
            },FAKE,(c,l)->new Improvement(c).create(config(l),l.id()),1,p->{});
            runner.await();
        }
        try(var c=Database.open(db)){
            var ps=new PopulationStore(c);
            var learners=ps.learners(1);
            check(learners.size()==4,"Expected four learners");
            var heads=new HashSet<Long>();
            for(var learner:learners){
                if(learner.id()==1){
                    check(learner.state().equals("BLOCKED"),"Failing author learner must be blocked: "+learner.state()+" detail="+learner.detail());
                    long failed=Sql.number(c,"SELECT COUNT(*) FROM author_runs a JOIN improvement_cycles cy ON cy.author_run=a.id JOIN improvement_sessions s ON s.id=cy.session_id WHERE s.learner_id=? AND a.state='FAILED'",learner.id());
                    long anyFailed=Sql.number(c,"SELECT COUNT(*) FROM author_runs WHERE state='FAILED'");
                    check(failed>=1||anyFailed>=1,"Failed author attempts recorded: linked="+failed+" total="+anyFailed);
                }else{
                    check(learner.state().equals("COMPLETE"),"Working learners complete: "+learner.id()+"="+learner.state()+" detail="+learner.detail());
                    check(learner.currentVersion()>1,"Head advanced past root");
                    check(heads.add(learner.currentVersion()),"Heads advanced independently");
                }
            }
            long promoted=Sql.number(c,"SELECT COUNT(*) FROM improvement_cycles cy JOIN improvement_sessions s ON s.id=cy.session_id WHERE s.learner_id!=1 AND cy.outcome='PROMOTED'");
            check(promoted==3,"All three working learners promoted: "+promoted);
            check(ps.runningSessions(1)==0,"No stale RUNNING sessions");
        }
    }

    private static void latchesAndLimits(Path dir)throws Exception{
        Path db=dir.resolve("latch.db");
        long[] ids;
        try(var c=Database.open(db)){
            corpus(dir,c);ids=ids(c);
            var ps=new PopulationStore(c);ps.setLearnerCount(2);ps.ensureLearnerCount();
            setLearnerCycles(c,1);
        }
        var entered=new CountDownLatch(2);var release=new CountDownLatch(1);
        var inflight=new AtomicInteger();var maxSeen=new AtomicInteger();
        String p=proposal(ids[0],ids[1]);
        Improvement.Author latched=prompt->{
            int now=inflight.incrementAndGet();maxSeen.accumulateAndGet(now,Math::max);
            try{entered.countDown();if(!release.await(15,TimeUnit.SECONDS))throw new IOException("latch timeout");return new OpenRouterAuthor.Reply(p,0,0,0L,null);}
            finally{inflight.decrementAndGet();}
        };
        try(var runner=new PopulationRunner(db)){
            runner.start(1,new PopulationRunner.Limits(2,2,1),(c,l)->latched,FAKE,
                (c,l)->new Improvement(c).create(config(l),l.id()),0,p2->{});
            check(entered.await(15,TimeUnit.SECONDS),"Two learner authors were not concurrently in flight");
            Thread.sleep(300); // allow both to remain resident and observe their count
            check(maxSeen.get()>=2,"Overlap observed: "+maxSeen.get());
            check(maxSeen.get()<=2,"Author concurrency limit exceeded: "+maxSeen.get());
            release.countDown();
            runner.await();
        }
        try(var c=Database.open(db)){
            var ps=new PopulationStore(c);
            for(var learner:ps.learners(1))check(learner.state().equals("COMPLETE"),"Latched learners complete: "+learner.id());
        }
    }

    private static void pauseOneWhileOthersProgress(Path dir)throws Exception{
        Path db=dir.resolve("pause.db");
        long[] ids;
        try(var c=Database.open(db)){
            corpus(dir,c);ids=ids(c);
            var ps=new PopulationStore(c);
            ps.setLearnerCount(3);ps.ensureLearnerCount();
            setLearnerCycles(c,1);
            for(var l:ps.learners(1))ps.state(l.id(),"READY","");
        }
        var started=new CountDownLatch(1);var release=new CountDownLatch(1);
        String p=proposal(ids[0],ids[1]);
        Map<Long,Improvement.Author> byId=new ConcurrentHashMap<>();
        try(var c=Database.open(db)){
            for(var l:new PopulationStore(c).learners(1)){
                if(l.id()==3)byId.put(l.id(),prompt->{started.countDown();if(!release.await(15,TimeUnit.SECONDS))throw new IOException("release timeout");return new OpenRouterAuthor.Reply(p,0,0,0L,null);});
                else byId.put(l.id(),prompt->new OpenRouterAuthor.Reply(p,0,0,0L,null));
            }
        }
        try(var runner=new PopulationRunner(db)){
            runner.start(1,new PopulationRunner.Limits(3,4,2),(c,l)->byId.get(l.id()),FAKE,
                (c,l)->new Improvement(c).create(config(l),l.id()),0,p2->{});
            check(started.await(15,TimeUnit.SECONDS),"Learner 3 never started its author request");
            runner.pause(3);
            release.countDown();
            check(waitUntil(30000,()->"PAUSED".equals(runner.learnerStates().get(3L))),"Learner 3 did not pause at a checkpoint");
            check(waitUntil(30000,()->"COMPLETE".equals(runner.learnerStates().get(1L))&&"COMPLETE".equals(runner.learnerStates().get(2L))),"Siblings did not progress while learner 3 paused");
            runner.resume(3);
            runner.await();
            check(waitUntil(5000,()->"COMPLETE".equals(runner.learnerStates().get(3L))),"Learner 3 did not complete after resume");
            try(var c=Database.open(db)){
                for(var learner:new PopulationStore(c).learners(1))
                    check(Sql.number(c,"SELECT COUNT(*) FROM grammar_versions WHERE id=?",learner.currentVersion())==1,"Valid learner head");
            }
        }
    }
}
