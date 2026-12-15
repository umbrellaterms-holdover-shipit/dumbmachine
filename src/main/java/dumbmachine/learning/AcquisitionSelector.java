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
}
