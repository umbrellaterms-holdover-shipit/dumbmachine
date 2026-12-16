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
        System.out.println("PASS: oracle queue budget, caching, failure isolation, pause/resume and response decoding");
    }
}
