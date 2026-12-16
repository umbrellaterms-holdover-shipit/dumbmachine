package dumbmachine;

import dumbmachine.oracle.*;
import dumbmachine.persistence.*;
import dumbmachine.learning.*;
import java.util.*;

public final class OracleTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        var fake=new FakeOracle();
        try(var c=Database.memory()){
            var queue=new OracleQueue(c);
            var cfg=new OracleQueue.Config(fake.version(),2,0,0,"RANDOM",2);
            var samples=List.of("red dogs run","blue cats sleep","dogs red run");
            long experiment=queue.create(1,samples,cfg,42);
            var p=queue.run(experiment,fake,()->false,x->{});
            check(p.attempts()==2&&p.completed()==2&&p.pending()==1,"Request cap");
            check(queue.run(experiment,fake,()->false,x->{}).attempts()==2,"Resume exceeded cap");
            long second=queue.create(1,samples,new OracleQueue.Config(fake.version(),0,0,0,"RANDOM",2),42);
            var q=queue.run(second,fake,()->false,x->{});
            check(q.attempts()==1&&q.completed()==3,"Cache did not suppress duplicate calls");
            check(Sql.number(c,"SELECT COUNT(*) FROM observations")==3,"Observation count");
            Oracle failing=new Oracle(){
                public String version(){return "fake/failure";}
                public EvidenceStore.Observation judge(EvidenceStore.Query x)throws Exception{throw new java.io.IOException("ambiguous");}
            };
            long bad=queue.create(1,List.of("failure case"),new OracleQueue.Config(failing.version(),0,0,0,"RANDOM",1),42);
            check(queue.run(bad,failing,()->false,x->{}).unresolved()==1,"Failure not retained");
            check(queue.run(bad,failing,()->false,x->{}).attempts()==1,"Ambiguous replay");
            check(Sql.number(c,"SELECT COUNT(*) FROM observations")==3,"Failure became label");
            // Explicit recovery retains successful observations and the failed attempt's charge.
            var failOnce=new Oracle(){
                private final java.util.concurrent.atomic.AtomicBoolean failed=new java.util.concurrent.atomic.AtomicBoolean();
                public String version(){return "test/recovery";}
                public EvidenceStore.Observation judge(EvidenceStore.Query x)throws Exception{
                    if(x.candidate().equals("retry this")&&failed.compareAndSet(false,true))throw new java.net.http.HttpTimeoutException("fixture timeout");
                    return new EvidenceStore.Observation(EvidenceStore.Judgment.VALID,"VALID",version(),"fixture",2,1,20L,1);
                }
            };
            long recovery=queue.create(1,List.of("retry this","retain this","leave pending"),new OracleQueue.Config(failOnce.version(),2,1000,100,"RANDOM",2),42);
            var blocked=queue.run(recovery,failOnce,()->false,x->{});
            check(blocked.attempts()==2&&blocked.completed()==1&&blocked.unresolved()==1&&blocked.accountedMicros()==120,"Partial oracle experiment");
            check(queue.run(recovery,failOnce,()->false,x->{}).attempts()==2,"Unauthorized replay");
            check(queue.authorizeRetries(recovery)==1,"Failed attempt not released");
            var authorized=queue.progress(recovery,"");
            check(authorized.completed()==1&&authorized.pending()==2&&authorized.unresolved()==0&&authorized.accountedMicros()==120,"Recovery lost evidence or reservation");
            var recovered=queue.run(recovery,failOnce,()->false,x->{});
            check(recovered.attempts()==3&&recovered.completed()==2&&recovered.unresolved()==0&&recovered.accountedMicros()==140,"Recovery did not preserve prior charges and judgments");
            check(Sql.string(c,"SELECT q.candidate FROM oracle_attempts a JOIN queries q ON q.id=a.query_id WHERE a.experiment_id=? ORDER BY a.id DESC LIMIT 1",recovery).equals("retry this"),"Authorized recovery did not retry the failed query first");
            check(Sql.number(c,"SELECT COUNT(*) FROM oracle_attempts WHERE experiment_id=? AND retry_authorized_at IS NOT NULL",recovery)==1,"Retry audit history");
            try{queue.authorizeRetries(recovery);throw new AssertionError("Repeated authorization accepted");}catch(IllegalStateException expected){}
            // A fragment experiment must not consume judgments cached under the old criterion.
            String oldIdentity="openrouter/provider/test/natural-v1",newIdentity=OpenRouterOracle.versionFor("provider/test");
            long old=queue.create(1,List.of("the wall"),new OracleQueue.Config(oldIdentity,0,100,100,"RANDOM",1),42);
            long fresh=queue.create(1,List.of("the wall"),new OracleQueue.Config(newIdentity,0,100,100,"RANDOM",1),42);
            check(Sql.number(c,"SELECT COUNT(*) FROM queries WHERE candidate='the wall'")==2,"Oracle criteria conflated");
            check(Sql.string(c,"SELECT q.criterion FROM experiment_candidates ec JOIN queries q ON q.id=ec.query_id WHERE ec.experiment_id=?",fresh).equals(OpenRouterOracle.CRITERION),"Fragment criterion");
            check(OpenRouterOracle.minimumCompositionTokens(newIdentity)==2&&OpenRouterOracle.minimumCompositionTokens(oldIdentity)==3,"Versioned minimum");
            check(OpenRouterOracle.forVersion(oldIdentity,"fixture",128,"default").version().equals(oldIdentity),"Legacy identity");
            var paid=new Oracle(){
                public String version(){return "test/paid";}
                public EvidenceStore.Observation judge(EvidenceStore.Query x){return new EvidenceStore.Observation(EvidenceStore.Judgment.VALID,"VALID",version(),"test-id",2,1,100L,1);}
            };
            long budget=queue.create(1,List.of("one","two","three"),new OracleQueue.Config(paid.version(),0,150,100,"RANDOM",4),7);
            var result=queue.run(budget,paid,()->false,x->{});
            check(result.attempts()==1&&result.accountedMicros()==100,"Spend reservation");
            long paused=queue.create(1,List.of("pause fixture"),new OracleQueue.Config(fake.version(),0,0,0,"RANDOM",1),42);
            check(queue.run(paused,fake,()->true,x->{}).attempts()==0,"Pause");
            check(queue.run(paused,fake,()->false,x->{}).completed()==1,"Resume");
        }
        var parsed=OpenRouterOracle.decode("""
            {"id":"x","model":"test","choices":[{"finish_reason":"stop","message":{"content":"UNCERTAIN"}}],"usage":{"prompt_tokens":20,"completion_tokens":2,"cost":0.0000012}}
            """,5,"test");
        check(parsed.judgment()==EvidenceStore.Judgment.UNCERTAIN&&parsed.costMicros()==2,"Usage and label parsing");
        var oracle=OpenRouterOracle.forVersion(OpenRouterOracle.versionFor("provider/test"),"fixture-key",128,"none",600);
        var oracleClient=OpenRouterOracle.class.getDeclaredField("client");oracleClient.setAccessible(true);
        check(((java.net.http.HttpClient)oracleClient.get(oracle)).connectTimeout().orElseThrow().toSeconds()==600,"Oracle connection timeout ignored configured timeout");
        var author=new dumbmachine.author.OpenRouterAuthor("provider/test","fixture-key",128,"none",1200);
        var authorClient=dumbmachine.author.OpenRouterAuthor.class.getDeclaredField("client");authorClient.setAccessible(true);
        check(((java.net.http.HttpClient)authorClient.get(author)).connectTimeout().orElseThrow().toSeconds()==1200,"Author connection timeout ignored configured timeout");
        System.out.println("PASS: oracle queue budget, caching, failure isolation, pause/resume and response decoding");
    }
}
