package dumbmachine;

import dumbmachine.learning.*;
import dumbmachine.oracle.*;
import dumbmachine.persistence.*;
import java.util.*;

public final class ActiveLearningTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args)throws Exception{
        var a=new Committee.Hypothesis(1,1,Map.of(1L,Committee.Prediction.ALLOW,2L,Committee.Prediction.ALLOW));
        var b=new Committee.Hypothesis(2,1,Map.of(1L,Committee.Prediction.ALLOW,2L,Committee.Prediction.FORBID));
        var initial=new Committee(List.of(a,b),Map.of(),.08);
        check(initial.score(2).information()>initial.score(1).information(),"Disagreement not informative");
        var updated=new Committee(List.of(a,b),Map.of(2L,EvidenceStore.Judgment.INVALID),.08);
        check(updated.posterior().get(1).weight()>.9,"Counterexample did not update weights");
        check(new Committee(List.of(a,b),Map.of(2L,EvidenceStore.Judgment.UNCERTAIN),.08).posterior().get(1).weight()==.5,"Uncertain label changed posterior");
        check(initial.score(999).coverage()==0,"Missing prediction became negative");
        var cells=List.of(new SparseMembership.Cell("dog","the SLOT runs",true),new SparseMembership.Cell("cat","the SLOT runs",true),new SparseMembership.Cell("very","the SLOT runs",false));
        var model=new SparseMembership(cells,3,30,7);
        check(model.estimate("dog","the SLOT runs").probability()>model.estimate("very","the SLOT runs").probability(),"Membership fit");
        check(model.estimate("unseen","unseen").probability()==.5,"Unknown treated as negative");
        check(Frontier.mutations(List.of("red dogs run"),10,42).size()==2,"Mutation probes");
        // Synthetic theory identification: 99 shared predictions, one discriminatory probe.
        var p1=new LinkedHashMap<Long,Committee.Prediction>();var p2=new LinkedHashMap<Long,Committee.Prediction>();
        for(long q=1;q<=100;q++){p1.put(q,Committee.Prediction.ALLOW);p2.put(q,q==100?Committee.Prediction.FORBID:Committee.Prediction.ALLOW);}
        var committee=new Committee(List.of(new Committee.Hypothesis(1,1,p1),new Committee.Hypothesis(2,1,p2)),Map.of(),.08);
        var pool=new ArrayList<ExperimentStore.Candidate>();
        for(long q=1;q<=100;q++)pool.add(new ExperimentStore.Candidate(q,q,committee.score(q).information(),1,1,"synthetic"));
        int active=AcquisitionSelector.diverseImpact(0).select(pool,1,42).get(0).query()==100?1:0;
        int random=0;for(int seed=0;seed<100;seed++)if(AcquisitionSelector.random().select(pool,1,seed).get(0).query()==100)random++;
        check(active==1,"Active did not discriminate");check(random<100,"Random comparison invalid");
        System.out.println("Synthetic one-probe discovery: active "+active+"/1, random "+random+"/100 seeds");
        try(var c=Database.memory()){
            var queue=new OracleQueue(c);var fake=new FakeOracle();
            long exp=queue.create(1,List.of("red dogs run","blue cats sleep"),new OracleQueue.Config(fake.version(),2,0,0,"IMPACT",1),42,true);
            check(Sql.number(c,"SELECT COUNT(*) FROM experiment_candidates WHERE experiment_id=?",exp)>2,"No frontier");
            var before=new CommitteeStore(c).load(exp);
            check(before.posterior().size()==2,"No persisted committee");
            var result=queue.run(exp,fake,()->false,x->{});
            check(result.attempts()==2&&result.completed()==2,"Active dispatch");
            check(Sql.number(c,"SELECT COUNT(*) FROM oracle_attempts WHERE experiment_id=? AND selection_reason LIKE '%committee%'",exp)==2,"Selection explanation missing");
            check(new CommitteeStore(c).load(exp).posterior().stream().anyMatch(x->x.weight()>.5),"Posterior unchanged");
        }
        System.out.println("PASS: active learning, uncertainty, frontier and adaptive dispatch");
    }
}
