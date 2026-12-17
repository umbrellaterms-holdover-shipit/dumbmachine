package dumbmachine.population;

import dumbmachine.evaluation.Benchmark;
import dumbmachine.oracle.OracleQueue;
import dumbmachine.persistence.Sql;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.util.*;

/** Population comparison: evaluate every enabled learner head with identical generation settings, oracle identity,
 *  seed and sample size; persist the profile and report uncertainty, boundedness, valid-novel productivity and
 *  payload efficiency per head. No global winner is ever chosen from incomparable runs. */
public final class PopulationCompare {
    public record Config(long seed,int pool,int depth,int minTokens,int maxTokens,int firingCap,int resultCap,
                         int sampleCap,long timeoutSeconds,OracleQueue.Config oracle){
        public Config{
            if(!oracle.selector().equals("RANDOM")||oracle.requests()!=0)
                throw new IllegalArgumentException("Comparison requires fixed RANDOM sampling and no extra request cap");
            new Benchmark.Config(1,null,seed,pool,depth,minTokens,maxTokens,firingCap,resultCap,sampleCap,Duration.ofSeconds(timeoutSeconds),oracle);
        }
    }
    public record Head(long comparison,long learner,String name,long version,long benchmark,long eligible,long sampled,
                       long valid,long invalid,long uncertain,long unknown,boolean bounded,double validNovelLow,
                       double validNovelHigh,double validity,Double efficiency,long intermediateFragments,long reusedIntermediates){
        public boolean judged(){return sampled>0;}
        public boolean fullyBinary(){return sampled>0&&valid+invalid==sampled;}
    }
    public record Result(long id,long population,String profile,List<Head> heads){
        public Optional<Head> head(long learner){return heads.stream().filter(h->h.learner()==learner).findFirst();}
    }
    private final Connection c;
    public PopulationCompare(Connection c){this.c=c;}

    /** Registers matched fixed benchmarks for each enabled learner head. No oracle requests are sent. */
    public long prepare(long population,Config config)throws Exception{
        OracleQueue.Config oracle=config.oracle();
        Benchmark.Config template=new Benchmark.Config(1,null,config.seed(),config.pool(),config.depth(),config.minTokens(),
            config.maxTokens(),config.firingCap(),config.resultCap(),config.sampleCap(),Duration.ofSeconds(config.timeoutSeconds()),oracle);
        String profile=profile(template);
        long id=Sql.transaction(c,()->{
            if(Sql.number(c,"SELECT COUNT(*) FROM populations WHERE id=?",population)==0)throw new SQLException("Unknown population");
            return Sql.insert(c,"INSERT INTO population_comparisons(population_id,oracle_version,seed,pool,depth,min_tokens,max_tokens,firing_cap,result_cap,sample_cap,timeout_ms,profile) VALUES(?,?,?,?,?,?,?,?,?,?,?,?) RETURNING id",
                population,oracle.oracleVersion(),config.seed(),config.pool(),config.depth(),config.minTokens(),config.maxTokens(),config.firingCap(),config.resultCap(),config.sampleCap(),config.timeoutSeconds(),profile);
        });
        var learners=new PopulationStore(c).learners(population).stream().filter(PopulationStore.Learner::enabled).toList();
        for(var learner:learners){
            try{
                var benchmark=new Benchmark(c).prepare(template.withVersion(learner.currentVersion()));
                Sql.update(c,"INSERT INTO population_comparison_heads(comparison_id,learner_id,version_id,benchmark_id) VALUES(?,?,?,?)",id,learner.id(),learner.currentVersion(),benchmark);
            }catch(Exception failure){
                // A failed head is recorded implicitly by its absence; the comparison persists what actually ran.
                dumbmachine.telemetry.SessionTelemetry.event("comparison.headFailed",Map.of("comparison",id,"learner",learner.id(),"reason",String.valueOf(failure.getMessage())));
            }
        }
        return id;
    }
    public List<Result> recent(int limit)throws SQLException{
        var ids=new ArrayList<Long>();
        try(var p=Sql.prepare(c,"SELECT id FROM population_comparisons ORDER BY id DESC LIMIT ?",limit);var r=p.executeQuery()){
            while(r.next())ids.add(r.getLong(1));
        }
        var out=new ArrayList<Result>();
        for(long id:ids)out.add(read(id));
        return List.copyOf(out);
    }
    public Result read(long id)throws SQLException{
        String population,profile;
        try(var p=Sql.prepare(c,"SELECT population_id,profile FROM population_comparisons WHERE id=?",id);var r=p.executeQuery()){
            if(!r.next())throw new SQLException("Unknown comparison "+id);
            population=r.getString(1);profile=r.getString(2);
        }
        var heads=new ArrayList<Head>();
        try(var p=Sql.prepare(c,"SELECT ch.learner_id,l.name,ch.version_id,ch.benchmark_id FROM population_comparison_heads ch JOIN learners l ON l.id=ch.learner_id WHERE ch.comparison_id=? ORDER BY ch.learner_id",id);var r=p.executeQuery()){
            while(r.next())heads.add(measure(r.getLong(1),r.getString(2),r.getLong(3),r.getLong(4)));
        }
        return new Result(id,Long.parseLong(population),profile,List.copyOf(heads));
    }
    private Head measure(long learner,String name,long version,long benchmark)throws SQLException{
        var m=new Benchmark(c).read(benchmark);
        double low=0,high=0,validity=0;
        double[] interval=m.sampled()>0&&m.sampleValidNovel()>=0?Benchmark.interval(m.sampleValidNovel(),m.sampled()):new double[]{0,1};
        if(m.fullyBinary()){
            low=interval[0];high=interval[1];
            validity=(double)m.valid()/m.sampled();
        }
        return new Head(0,learner,name,version,benchmark,m.eligible(),m.sampled(),m.valid(),m.invalid(),m.uncertain(),m.unknown(),
            m.bounded(),low,high,validity,m.efficiency(),m.intermediateFragments(),m.reusedIntermediates());
    }
    private static String profile(Benchmark.Config config){
        return "seed="+config.seed()+", pool="+config.pool()+", depth="+config.depth()+", tokens="+config.minTokens()+"–"+config.maxTokens()+
            ", firings="+config.firingCap()+", outputs="+config.resultCap()+", sample="+config.sampleCap()+", timeout ms="+config.timeout().toMillis();
    }
}
