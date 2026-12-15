package dumbmachine.learning;

import java.util.*;

/** Pure, deterministic selection against a supplied candidate pool. No oracle calls. */
public interface AcquisitionSelector {
    List<ExperimentStore.Candidate> select(List<ExperimentStore.Candidate> pool,int count,long seed);
    static AcquisitionSelector random(){
        return (pool,count,seed)->{
            var copy=new ArrayList<>(pool);
            copy.sort(Comparator.comparingLong(ExperimentStore.Candidate::id));
            Collections.shuffle(copy,new Random(seed));
            return List.copyOf(copy.subList(0,Math.min(Math.max(count,0),copy.size())));
        };
    }
    static AcquisitionSelector impact(){
        return (pool,count,seed)->pool.stream().sorted(Comparator
            .comparingDouble((ExperimentStore.Candidate x)->x.information()*x.reach()/x.cost()).reversed()
            .thenComparingLong(ExperimentStore.Candidate::id)).limit(Math.max(0,count)).toList();
    }
    /** Deterministic one-in-five exploratory selection, including across single-item batches. */
    static AcquisitionSelector diverseImpact(long priorAttempts){
        return (pool,count,seed)->{
            var remaining=new ArrayList<>(pool);
            var result=new ArrayList<ExperimentStore.Candidate>();
            var random=new Random(seed);
            remaining.sort(Comparator.comparingLong(ExperimentStore.Candidate::id));
            var rank=Comparator.comparingDouble((ExperimentStore.Candidate x)->x.information()*x.reach()/x.cost()).reversed().thenComparingLong(ExperimentStore.Candidate::id);
            for(int i=0;i<count&&!remaining.isEmpty();i++){
                boolean explore=(priorAttempts+i)%5==4;
                var selected=explore?remaining.get(random.nextInt(remaining.size())):remaining.stream().min(rank).orElseThrow();
                remaining.remove(selected);
                result.add(new ExperimentStore.Candidate(selected.id(),selected.query(),selected.information(),selected.reach(),selected.cost(),(explore?"exploration quota | ":"active rank | ")+selected.reason()));
            }
            return List.copyOf(result);
        };
    }
}
