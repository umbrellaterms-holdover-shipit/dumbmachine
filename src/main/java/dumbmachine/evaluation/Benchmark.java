package dumbmachine.evaluation;

import dumbmachine.generation.Generator;
import dumbmachine.oracle.*;
import dumbmachine.persistence.Sql;
import java.sql.*;
import java.time.Duration;
import java.util.*;

/** Fixed-budget development measurement. Random validation sample frozen before labels are read. */
public final class Benchmark {
    public record Config(long version,Long excludedRule,long seed,int pool,int depth,int minTokens,int maxTokens,
                         int firingCap,int resultCap,int sampleCap,Duration timeout,OracleQueue.Config oracle){
        public Config{
            if(sampleCap<1||sampleCap>500||!oracle.selector().equals("RANDOM")||oracle.requests()!=0)
                throw new IllegalArgumentException("Benchmark requires fixed sample size, RANDOM selector, and no additional request cap");
            new Generator.Request(version,seed,pool,depth,minTokens,maxTokens,firingCap,resultCap,0,List.of(),Map.of(),timeout);
        }
        Generator.Request request(){return new Generator.Request(version,seed,pool,depth,minTokens,maxTokens,firingCap,resultCap,0,List.of(),Map.of(),timeout);}
        public Config withVersion(long v){return new Config(v,excludedRule,seed,pool,depth,minTokens,maxTokens,firingCap,resultCap,sampleCap,timeout,oracle);}
    }
    public record Measurement(long id,long version,Long excludedRule,Long experiment,String oracleVersion,String profile,
                              long unique,long eligible,long novel,long sampled,long valid,long invalid,long uncertain,long unknown,
                              long sampleValidNovel,long sampleNovel,long firings,long derivations,long intermediateFragments,
                              long reusedIntermediates,long elapsedMs,boolean bounded,
                              long payloadBytes,long seedFragments,double meanSeedTokens,long heldoutHits,long heldoutTotal,
                              long attempts,long knownMicros,long accountedMicros){
        public boolean fullyBinary(){return sampled>0&&valid+invalid==sampled;}
        public Double validity(){return fullyBinary()?(double)valid/sampled:null;}
        public Double estimatedValidNovel(){return fullyBinary()?(double)eligible*sampleValidNovel/sampled:null;}
        public Double efficiency(){Double v=estimatedValidNovel();return v==null||payloadBytes==0?null:v*1024/payloadBytes;}
        public double novelty(){return eligible==0?0:(double)novel/eligible;}
        public double throughput(){return elapsedMs==0?0:unique*1000.0/elapsedMs;}
    }
    private record Surface(String text,boolean novel,boolean heldout){}
    private record Size(long bytes,long seeds,double mean){}
    private final Connection c;
    public Benchmark(Connection c){this.c=c;}
    public long prepare(Config config)throws Exception{
        verify(config);
        long start=System.nanoTime();
        var result=new Generator(c).generate(config.request(),config.excludedRule()==null?Set.of():Set.of(config.excludedRule()),true);
        long elapsed=(System.nanoTime()-start)/1_000_000;
        var surfaces=new TreeSet<String>();
        for(var x:result.outputs())if(x.derivation()!=null)surfaces.add(x.surface());
        return register(config,surfaces,result.firings(),result.candidates(),result.intermediateFragments(),result.reusedIntermediates(),elapsed,result.truncated());
    }
    private void verify(Config config)throws SQLException{
        if(Sql.number(c,"SELECT COUNT(*) FROM grammar_versions WHERE id=? AND sealed=1",config.version())!=1)throw new IllegalArgumentException("Unknown version");
        if(config.excludedRule()!=null&&Sql.number(c,"SELECT COUNT(*) FROM version_productions WHERE version_id=? AND production_id=?",config.version(),config.excludedRule())!=1)
            throw new IllegalArgumentException("Ablated rule must belong to version");
    }
    /** Also used by offline fixtures. Caller supplies distinct composed surfaces from the specified run. */
    public long register(Config config,Collection<String> raw,long firings,long derivations,long elapsedMs,boolean bounded)throws SQLException{
        return register(config,raw,firings,derivations,0,0,elapsedMs,bounded);
    }
    /** Full registration including intermediate-fragment productivity (0 when offline fixtures did not measure it). */
    public long register(Config config,Collection<String> raw,long firings,long derivations,
                         long intermediateFragments,long reusedIntermediates,long elapsedMs,boolean bounded)throws SQLException{
        verify(config);
        if(firings<0||derivations<0||elapsedMs<0||intermediateFragments<0||reusedIntermediates<0||raw.size()>config.resultCap())throw new IllegalArgumentException("Invalid benchmark result");
        return Sql.transaction(c,()->{
            var all=new ArrayList<Surface>();var eligible=new ArrayList<String>();
            for(String s:new TreeSet<>(raw)){
                // Canonical production outputs may carry exact literal material (tabs/newlines/indent),
                // so surfaces are validated as material, not as normalized English text. English
                // surfaces are unchanged (the renderer already normalizes them).
                if(s.isBlank()||s.length()>4096)throw new SQLException("Invalid generated surface");
                boolean held=heldoutMaterial(c,s);
                boolean novel=!trainingMaterial(c,s);
                all.add(new Surface(s,novel,held));if(!held)eligible.add(s);
            }
            // Separate seed stream from the generation seed; sample uniformly without replacement.
            Collections.shuffle(eligible,new Random(config.seed()^0x5DEECE66DL));
            var sample=new LinkedHashSet<>(eligible.subList(0,Math.min(eligible.size(),config.sampleCap())));
            Long experiment=sample.isEmpty()?null:new OracleQueue(c).createInTransaction(config.version(),sample,config.oracle(),config.seed(),false);
            Size size=size(config);
            long total=Sql.number(c,"SELECT COUNT(*) FROM sentences WHERE split='TEST'")+Sql.number(c,"SELECT COUNT(*) FROM source_spans sp JOIN source_files sf ON sf.id=sp.file_id JOIN corpus_sources cs ON cs.id=sf.source_id WHERE cs.split='TEST'");
            long hits=all.stream().filter(Surface::heldout).count();
            long id=Sql.insert(c,"INSERT INTO benchmark_runs(version_id,excluded_rule,oracle_version,experiment_id,seed,pool,depth,min_tokens,max_tokens,firing_cap,result_cap,sample_cap,timeout_ms,firings,derivations,intermediate_fragments,reused_intermediates,elapsed_ms,bounded,payload_bytes,seed_fragments,mean_seed_tokens,heldout_total,heldout_hits) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?) RETURNING id",
                config.version(),config.excludedRule(),config.oracle().oracleVersion(),experiment,config.seed(),config.pool(),config.depth(),config.minTokens(),config.maxTokens(),config.firingCap(),config.resultCap(),config.sampleCap(),config.timeout().toMillis(),firings,derivations,intermediateFragments,reusedIntermediates,elapsedMs,bounded?1:0,size.bytes(),size.seeds(),size.mean(),total,hits);
            try(var p=c.prepareStatement("INSERT INTO benchmark_surfaces VALUES(?,?,?,?,?)")){
                for(var s:all){p.setLong(1,id);p.setString(2,s.text());p.setInt(3,s.novel()?1:0);p.setInt(4,s.heldout()?1:0);p.setInt(5,sample.contains(s.text())?1:0);p.addBatch();}
                p.executeBatch();
            }
            var event=new LinkedHashMap<String,Object>();event.put("benchmark",id);event.put("version",config.version());event.put("excludedRule",config.excludedRule());event.put("seed",config.seed());event.put("experiment",experiment);event.put("outputs",all.size());event.put("eligible",eligible.size());event.put("sample",sample);event.put("payloadBytes",size.bytes());event.put("bounded",bounded);
            dumbmachine.telemetry.SessionTelemetry.event("benchmark.prepared",event);
            return id;
        });
    }
    private Size size(Config config)throws SQLException{
        // A documented payload proxy, not SQLite file size: UTF-8 production text,
        // unique seed surface text, referenced color definitions and 16 bytes per membership.
        long excluded=config.excludedRule()==null?0:config.excludedRule();
        long rules=Sql.number(c,"SELECT COALESCE(SUM(length(CAST(p.clips_text AS BLOB))),0) FROM version_productions vp JOIN productions p ON p.id=vp.production_id WHERE vp.version_id=? AND p.id!=?",config.version(),excluded);
        long memberships=Sql.number(c,"SELECT COUNT(*) FROM version_memberships WHERE version_id=?",config.version());
        long surfaces=Sql.number(c,"SELECT COALESCE(SUM(length(CAST(surface AS BLOB))),0) FROM fragments WHERE id IN (SELECT fragment_id FROM version_memberships WHERE version_id=?)",config.version());
        long colors=Sql.number(c,"SELECT COALESCE(SUM(length(CAST(name AS BLOB))+length(CAST(description AS BLOB))),0) FROM colors WHERE id IN (SELECT color_id FROM version_memberships WHERE version_id=?)",config.version());
        try(var p=Sql.prepare(c,"SELECT COUNT(*),COALESCE(AVG(token_count),0) FROM fragments WHERE id IN (SELECT fragment_id FROM version_memberships WHERE version_id=? AND state='VALID')",config.version());var r=p.executeQuery()){
            if(!r.next())throw new SQLException("Missing seed statistics");
            return new Size(rules+surfaces+colors+16*memberships,r.getLong(1),r.getDouble(2));
        }
    }
    /** Exact surface present as a TEST sentence or a TEST-corpus source span (immutable holdout material). */
    public static boolean heldoutMaterial(Connection c,String surface)throws SQLException{
        return Sql.number(c,"SELECT COUNT(*) FROM sentences WHERE surface=? AND split='TEST'",surface)!=0
            ||Sql.number(c,"SELECT COUNT(*) FROM source_spans sp JOIN source_files sf ON sf.id=sp.file_id JOIN corpus_sources cs ON cs.id=sf.source_id WHERE cs.split='TEST' AND sp.surface=?",surface)!=0;
    }
    /** Exact surface present as a TRAIN sentence or a TRAIN-corpus source span (seen training material). */
    public static boolean trainingMaterial(Connection c,String surface)throws SQLException{
        return Sql.number(c,"SELECT COUNT(*) FROM sentences WHERE surface=? AND split='TRAIN'",surface)!=0
            ||Sql.number(c,"SELECT COUNT(*) FROM source_spans sp JOIN source_files sf ON sf.id=sp.file_id JOIN corpus_sources cs ON cs.id=sf.source_id WHERE cs.split='TRAIN' AND sp.surface=?",surface)!=0;
    }
    public Measurement read(long id)throws SQLException{
        try(var p=Sql.prepare(c,"SELECT * FROM benchmark_runs WHERE id=?",id);var r=p.executeQuery()){
            if(!r.next())throw new SQLException("Unknown benchmark run");
            long version=r.getLong("version_id");Long excluded=r.getObject("excluded_rule")==null?null:r.getLong("excluded_rule");
            Long experiment=r.getObject("experiment_id")==null?null:r.getLong("experiment_id");
            String profile="seed="+r.getLong("seed")+", pool="+r.getInt("pool")+", depth="+r.getInt("depth")+", tokens="+r.getInt("min_tokens")+"–"+r.getInt("max_tokens")+", firings="+r.getInt("firing_cap")+", outputs="+r.getInt("result_cap")+", sample="+r.getInt("sample_cap")+", timeout ms="+r.getLong("timeout_ms");
            long unique=0,eligible=0,novel=0,sampled=0,valid=0,invalid=0,uncertain=0,unknown=0,sampleValidNovel=0,sampleNovel=0;
            try(var q=Sql.prepare(c,"SELECT s.novel,s.heldout,s.sampled,COALESCE(o.judgment,'UNKNOWN') FROM benchmark_surfaces s LEFT JOIN (experiment_candidates ec JOIN queries q ON q.id=ec.query_id LEFT JOIN observations o ON o.query_id=q.id) ON ec.experiment_id=? AND q.candidate=s.surface WHERE s.run_id=?",experiment,id);var rows=q.executeQuery()){
                while(rows.next()){
                    unique++;if(rows.getInt(2)!=0)continue;
                    eligible++;boolean isNovel=rows.getInt(1)!=0;if(isNovel)novel++;
                    if(rows.getInt(3)==0)continue;
                    sampled++;if(isNovel)sampleNovel++;
                    switch(rows.getString(4)){
                        case "VALID" -> {valid++;if(isNovel)sampleValidNovel++;}
                        case "INVALID" -> invalid++;
                        case "UNCERTAIN" -> uncertain++;
                        default -> unknown++;
                    }
                }
            }
            long attempts=0,known=0,accounted=0;
            if(experiment!=null){var progress=new OracleQueue(c).progress(experiment,"");attempts=progress.attempts();known=progress.knownCostMicros();accounted=progress.accountedMicros();}
            return new Measurement(id,version,excluded,experiment,r.getString("oracle_version"),profile,unique,eligible,novel,sampled,valid,invalid,uncertain,unknown,sampleValidNovel,sampleNovel,r.getLong("firings"),r.getLong("derivations"),r.getLong("intermediate_fragments"),r.getLong("reused_intermediates"),r.getLong("elapsed_ms"),r.getInt("bounded")!=0,r.getLong("payload_bytes"),r.getLong("seed_fragments"),r.getDouble("mean_seed_tokens"),r.getLong("heldout_hits"),r.getLong("heldout_total"),attempts,known,accounted);
        }
    }
    public List<Measurement> recent(int limit)throws SQLException{
        if(limit<1||limit>250)throw new IllegalArgumentException("Invalid limit");
        var ids=new ArrayList<Long>();
        try(var p=Sql.prepare(c,"SELECT id FROM benchmark_runs ORDER BY id DESC LIMIT ?",limit);var r=p.executeQuery()){while(r.next())ids.add(r.getLong(1));}
        var result=new ArrayList<Measurement>();
        for(long id:ids)result.add(read(id));
        return List.copyOf(result);
    }
    /** Wilson interval over sampled binary outcomes (approximate; conservative for finite pools). */
    public static double[] interval(long success,long total){
        if(total<1||success<0||success>total)throw new IllegalArgumentException("Invalid count");
        double p=(double)success/total,z=1.959963984540054,z2=z*z,denom=1+z2/total;
        double center=(p+z2/(2*total))/denom,half=z*Math.sqrt(p*(1-p)/total+z2/(4.0*total*total))/denom;
        return new double[]{Math.max(0,center-half),Math.min(1,center+half)};
    }
}
