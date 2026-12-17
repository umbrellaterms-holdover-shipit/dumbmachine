package dumbmachine;

import dumbmachine.improvement.Improvement;
import dumbmachine.learning.EvidenceStore;
import dumbmachine.oracle.*;
import dumbmachine.persistence.*;
import dumbmachine.population.*;
import java.nio.file.*;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/** Wave C: global reservations, shared-query wait/recovery and concurrency guarantees. */
public final class PopulationLedgerTest {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static final class CountingOracle implements Oracle {
        final String version;final AtomicInteger calls=new AtomicInteger();final long delayMs;
        CountingOracle(String version,long delayMs){this.version=version;this.delayMs=delayMs;}
        @Override public String version(){return version;}
        @Override public EvidenceStore.Observation judge(EvidenceStore.Query q)throws Exception{
            calls.incrementAndGet();
            if(delayMs>0)Thread.sleep(delayMs);
            boolean valid=Set.of("red dogs run","red dogs sleep","red cats run","red cats sleep","blue dogs run","blue dogs sleep","blue cats run","blue cats sleep").contains(q.candidate());
            return new EvidenceStore.Observation(valid?EvidenceStore.Judgment.VALID:EvidenceStore.Judgment.INVALID,valid?"VALID":"INVALID",version(),null,0,0,1000L,delayMs);
        }
    }
    private static final class CostedOracle implements Oracle {
        final long cost;CostedOracle(long cost){this.cost=cost;}
        @Override public String version(){return "fake/demo-v1";}
        @Override public EvidenceStore.Observation judge(EvidenceStore.Query q){
            return new EvidenceStore.Observation(EvidenceStore.Judgment.VALID,"VALID",version(),null,0,0,cost,0);
        }
    }
    private static OracleQueue.Config config(String version,long reserve,int requests){
        return new OracleQueue.Config(version,requests,200_000,reserve,"RANDOM",4);
    }
    private static final class SharedResult{OracleQueue.Progress pa;OracleQueue.Progress pb;}

    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("dm-ledger-test-");
        try{
            sharedQueryOneDispatchTwoConsumers(dir);
            distinctIdentitiesDispatchedSeparately(dir);
            ambiguousOwnerDoesNotDuplicate(dir);
            finalReservationRaceAndOverrun(dir);
            restartAndStaleOwnership(dir);
            authorReservationsSettle(dir);
            boundedAuthorRecoveryRecordsAttempts(dir);
        }finally{
            try{var paths=Files.walk(dir);
                try{for(var p:paths.sorted(Comparator.reverseOrder()).toList()){try{Files.deleteIfExists(p);}catch(java.io.IOException ignored){}}}
                finally{paths.close();}
            }catch(java.io.IOException ignored){}
        }
        System.out.println("PASS: global reservations, shared-query wait/recovery and concurrency accounting");
    }

    private static SharedResult runPair(Path db,long expA,long expB,Oracle oracleA,Oracle oracleB,long population,Duration sharedWait)throws Exception{
        ExecutorService pool=Executors.newFixedThreadPool(2);
        try{
            Future<OracleQueue.Progress> fa=pool.submit(()->{try(var c=Database.client(db)){return new OracleQueue(c).run(expA,oracleA,()->false,p->{},population,sharedWait);}});
            Future<OracleQueue.Progress> fb=pool.submit(()->{try(var c=Database.client(db)){return new OracleQueue(c).run(expB,oracleB,()->false,p->{},population,sharedWait);}});
            var out=new SharedResult();out.pa=fa.get(60,TimeUnit.SECONDS);out.pb=fb.get(60,TimeUnit.SECONDS);return out;
        }finally{pool.shutdown();}
    }
    private static void sharedQueryOneDispatchTwoConsumers(Path dir)throws Exception{
        Path db=dir.resolve("shared.db");
        long a,b;
        var counting=new CountingOracle("fake/demo-v1",250);
        try(var c=Database.open(db)){
            var q=new OracleQueue(c);
            a=q.create(1,List.of("red dogs run"),config("fake/demo-v1",1000,4),7);
            b=q.create(1,List.of("red dogs run"),config("fake/demo-v1",1000,4),7);
        }
        var r=runPair(db,a,b,counting,counting,1,Duration.ofSeconds(15));
        check(counting.calls.get()==1,"One paid dispatch for a shared query, got "+counting.calls.get());
        check(r.pa.attempts()+r.pb.attempts()==1,"Exactly one attempt across both consumers");
        check(r.pa.completed()==1&&r.pb.completed()==1,"Both consumers reuse the shared observation");
        try(var c=Database.open(db)){
            new OracleQueue(c).run(a,counting,()->false,p->{},1,Duration.ofSeconds(5));
            check(counting.calls.get()==1,"Cache reuse never recharges: "+counting.calls.get());
            check(Sql.number(c,"SELECT COUNT(*) FROM reservation_ledger WHERE population_id=1 AND ref_kind='ORACLE_ATTEMPT'")==1,"Shared evidence reserved once");
            var summary=new ResourceLedger(c).summary(1);
            check(summary.accountedMicros()>0&&summary.knownMicros()==summary.accountedMicros(),"Settled shared reservation consistent");
        }
    }
    private static void distinctIdentitiesDispatchedSeparately(Path dir)throws Exception{
        Path db=dir.resolve("distinct.db");
        long a,b;
        var v1=new CountingOracle("fake/demo-v1",0);
        var v2=new CountingOracle("fake/demo-v2",0);
        try(var c=Database.open(db)){
            var q=new OracleQueue(c);
            a=q.create(1,List.of("red dogs run"),config("fake/demo-v1",1000,4),7);
            b=q.create(1,List.of("red dogs run"),config("fake/demo-v2",1000,4),7);
        }
        var r=runPair(db,a,b,v1,v2,1,Duration.ofSeconds(10));
        check(v1.calls.get()==1&&v2.calls.get()==1,"Distinct oracle identities are judged separately");
        check(r.pa.completed()==1&&r.pb.completed()==1,"Both identities completed");
    }
    private static void ambiguousOwnerDoesNotDuplicate(Path dir)throws Exception{
        Path db=dir.resolve("ambig.db");
        long owner,waiter;
        Oracle failing=new Oracle(){
            @Override public String version(){return "fake/demo-v1";}
            @Override public EvidenceStore.Observation judge(EvidenceStore.Query q)throws Exception{throw new java.io.IOException("scripted delivery-uncertain failure");}
        };
        var waiterOracle=new CountingOracle("fake/demo-v1",0);
        try(var c=Database.open(db)){
            var q=new OracleQueue(c);
            owner=q.create(1,List.of("red dogs run"),config("fake/demo-v1",1000,4),7);
            waiter=q.create(1,List.of("red dogs run"),config("fake/demo-v1",1000,4),7);
        }
        try(var c=Database.open(db)){
            var p=new OracleQueue(c).run(owner,failing,()->false,p2->{},1,Duration.ofSeconds(2));
            check(p.unresolved()==1,"Owner attempt remains ambiguous");
        }
        try(var c=Database.open(db)){
            var p=new OracleQueue(c).run(waiter,waiterOracle,()->false,p2->{},1,Duration.ofSeconds(2));
            check(waiterOracle.calls.get()==0,"Dependent learner never duplicates an ambiguous dispatch");
            check(p.attempts()==0&&p.pending()==1,"Dependent learner is left waiting for the shared query");
        }
        try(var c=Database.open(db)){
            var summary=new ResourceLedger(c).summary(1);
            check(summary.accountedMicros()==1000&&summary.knownMicros()==0,"Unknown-cost reservation retained");
        }
    }
    private static void finalReservationRaceAndOverrun(Path dir)throws Exception{
        Path db=dir.resolve("race.db");
        long a,b;
        try(var c=Database.open(db)){
            new PopulationStore(c).setBudget(1,1999,-1,1999);
            var q=new OracleQueue(c);
            a=q.create(1,List.of("red dogs run"),config("fake/demo-v1",1000,4),7);
            b=q.create(1,List.of("blue cats sleep"),config("fake/demo-v1",1000,4),7);
        }
        var costed=new CostedOracle(2000);
        Future<?> fa,fb;
        var exceptions=new LinkedBlockingQueue<Exception>();
        ExecutorService pool=Executors.newFixedThreadPool(2);
        try{
            fa=pool.submit(()->{try(var c=Database.client(db)){new OracleQueue(c).run(a,costed,()->false,p->{},1,Duration.ofSeconds(4));}catch(Exception e){exceptions.add(e);}});
            fb=pool.submit(()->{try(var c=Database.client(db)){new OracleQueue(c).run(b,costed,()->false,p->{},1,Duration.ofSeconds(4));}catch(Exception e){exceptions.add(e);}});
            fa.get(60,TimeUnit.SECONDS);fb.get(60,TimeUnit.SECONDS);
        }finally{pool.shutdown();}
        try(var c=Database.open(db)){
            check(Sql.number(c,"SELECT COUNT(*) FROM oracle_attempts WHERE state='COMPLETE'")==1,"Only one worker wins the final reservation");
            var summary=new ResourceLedger(c).summary(1);
            check(summary.knownMicros()==2000&&summary.overrun(),"Actual overrun is explicit: "+summary);
            check(summary.accountedMicros()==2000,"Overrun counted against the population cap");
        }
        // The overrun stops further reservations explicitly rather than silently spending.
        long blocked;
        try(var c=Database.open(db)){blocked=new OracleQueue(c).create(1,List.of("green birds fly"),config("fake/demo-v1",1000,4),7);}
        boolean capError=false;
        try(var c=Database.open(db)){new OracleQueue(c).run(blocked,costed,()->false,p->{},1,Duration.ofSeconds(4));}
        catch(SQLException expected){capError=true;}
        check(capError,"Reservation after overrun is refused with an explicit cap error");
    }
    private static void restartAndStaleOwnership(Path dir)throws Exception{
        Path db=dir.resolve("restart.db");
        var calls=new AtomicInteger();
        long[] ids;
        try(var c=Database.open(db)){
            train(c,dir,"restart");ids=ids(c);
            var pop=new PopulationStore(c);pop.adoptLegacy();
            long session=new Improvement(c).create(new Improvement.Config(1,"offline/scripted","fake/demo-v1",1,512,0,10,0,20,0,0,1_000_000,42,0),pop.defaultLearner().id());
            var fake=new FakeOracle();
            String proposal=proposal(ids[0],ids[1]);
            new Improvement(c).run(session,ignored->{calls.incrementAndGet();return new dumbmachine.author.OpenRouterAuthor.Reply(proposal,0,0,0L,null);},fake,()->false,p->{},0,Improvement.GenerationGate.identity());
            check(calls.get()==1,"One dispatch before restart");
            try{new Improvement(c).run(session,ignored->{calls.incrementAndGet();return null;},fake,()->false,p->{},0,Improvement.GenerationGate.identity());throw new AssertionError("Completed session replayed");}
            catch(IllegalStateException expected){}
            check(calls.get()==1,"No paid dispatch after restart of a completed session");
            // Stale RUNNING ownership: a crashed coordinator leaves RUNNING; the next coordinator must not replay it.
            Sql.update(c,"UPDATE improvement_sessions SET state='RUNNING',detail='crashed mid-cycle' WHERE learner_id=1");
        }
        try(var runner=new PopulationRunner(db)){
            runner.start(1,PopulationRunner.Limits.defaults(),(c,l)->{calls.incrementAndGet();throw new AssertionError("Stale session must not dispatch");},
                new FakeOracle(),(c,l)->{throw new AssertionError("No session creation for a stale owner");},1,p->{});
            runner.await();
            try(var c=Database.open(db)){check(new PopulationStore(c).defaultLearner().state().equals("BLOCKED"),"Stale RUNNING rejected, learner blocked for review");}
        }
        check(calls.get()==1,"Author not contacted for a stale RUNNING session");
    }
    private static void authorReservationsSettle(Path dir)throws Exception{
        Path db=dir.resolve("author.db");
        long[] ids;
        try(var c=Database.open(db)){
            train(c,dir,"author");ids=ids(c);
            var ps=new PopulationStore(c);
            ps.setLearnerCount(2);ps.ensureLearnerCount();
            for(var l:ps.learners(1))Sql.update(c,"UPDATE learners SET cycle_limit=1 WHERE id=?",l.id());
            ps.setBudget(1,1_000_000,-1,1_000_000);
        }
        String proposalBlock=proposal(ids[0],ids[1]);
        try(var runner=new PopulationRunner(db)){
            runner.start(1,PopulationRunner.Limits.defaults(),(c,l)->prompt->new dumbmachine.author.OpenRouterAuthor.Reply(proposalBlock,0,0,0L,null),
                new FakeOracle(),(c,l)->new Improvement(c).create(new Improvement.Config(l.currentVersion(),"offline/scripted","fake/demo-v1",l.cycleLimit(),512,5000,10,0,20,0,0,1_000_000,l.seed(),l.offset()),l.id()),1,p->{});
            runner.await();
        }
        try(var c=Database.open(db)){
            long authorRows=Sql.number(c,"SELECT COUNT(*) FROM reservation_ledger WHERE population_id=1 AND kind='AUTHOR'");
            check(authorRows>=2,"Author reservations recorded per attempt: "+authorRows);
            long actual=Sql.number(c,"SELECT COUNT(*) FROM reservation_ledger WHERE population_id=1 AND kind='AUTHOR' AND state='ACTUAL' AND actual_micros=0");
            check(actual==authorRows,"Scripted author reservations settle with reported costs");
            check(new ResourceLedger(c).summary(1).knownMicros()==0,"Zero-cost scripted settle shows no known spend");
        }
    }
    private static Path train(Connection c,Path dir,String name)throws Exception{
        Path train=dir.resolve(name+".txt");Files.writeString(train,"red dogs run\nblue cats sleep\n");
        new dumbmachine.corpus.CorpusImporter(c).importFile(train,dumbmachine.corpus.CorpusImporter.Split.TRAIN);
        return train;
    }
    private static long[] ids(Connection c)throws java.sql.SQLException{return new long[]{
        Sql.number(c,"SELECT id FROM sentences WHERE surface='red dogs run'"),
        Sql.number(c,"SELECT id FROM sentences WHERE surface='blue cats sleep'")};
    }
    private static void boundedAuthorRecoveryRecordsAttempts(Path dir)throws Exception{
        Path db=dir.resolve("recover.db");
        long[] ids;
        try(var c=Database.open(db)){
            train(c,dir,"recover");ids=ids(c);
            var pop=new PopulationStore(c);pop.adoptLegacy();
            long session=new Improvement(c).create(new Improvement.Config(1,"offline/scripted","fake/demo-v1",1,512,0,10,0,20,0,0,1_000_000,7,0),pop.defaultLearner().id());
            try{
                new Improvement(c).run(session,prompt->{throw new java.io.IOException("scripted");},new FakeOracle(),()->false,p->{},1,Improvement.GenerationGate.identity());
            }catch(Exception expected){}
            var after=new Improvement(c).get(session);
            check(after.state().equals("BLOCKED"),"Bounded recovery ends blocked: "+after.state()+" "+after.detail());
            check(Sql.number(c,"SELECT COUNT(*) FROM author_runs WHERE state='FAILED'")==2,"Exactly two failed attempts recorded for one bounded recovery");
            long linked=Sql.number(c,"SELECT COUNT(*) FROM author_runs a JOIN improvement_cycles cy ON cy.author_run=a.id WHERE a.state='FAILED' AND cy.session_id=?",session);
            check(linked==1,"The exhausted attempt stays linked for review");
        }
    }
    private static String proposal(long a,long b){
        return """
            {"explanation":"Reusable phrase and verb","colors":[{"alias":"p","name":"test phrase","description":"subject"},{"alias":"v","name":"test verb","description":"predicate"},{"alias":"s","name":"test sentence","description":"utterance"}],
            "spans":[{"alias":"p1","sentence":%d,"start":1,"length":2},{"alias":"v1","sentence":%d,"start":3,"length":1},{"alias":"p2","sentence":%d,"start":1,"length":2},{"alias":"v2","sentence":%d,"start":3,"length":1}],
            "memberships":[{"fragment":"p1","color":"p"},{"fragment":"p2","color":"p"},{"fragment":"v1","color":"v"},{"fragment":"v2","color":"v"}],
            "rules":[{"name":"combine-test","clips":"(defrule combine-test (has-color ?a @p) (has-color ?b @v) => (assert (candidate (left ?a) (right ?b) (color @s) (production combine-test))))"}],"remove":[]}
            """.formatted(a,a,b,b);
    }
}
